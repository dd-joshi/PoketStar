package com.lab.gharboard

import android.content.Context
import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import com.lab.gharboard.core.*
import com.lab.gharboard.data.*
import com.lab.gharboard.sync.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** Isolated fixture storage only; run on a QA emulator. */
class WifiPatchQcTest {
    private fun isolated(block: (Context, File) -> Unit) {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(app.cacheDir, "wifi-qc-${System.nanoTime()}").apply { mkdirs() }
        val context = object : ContextWrapper(app) { override fun getFilesDir() = dir }
        try { block(context, dir) } finally { dir.deleteRecursively() }
    }
    private fun fixture() = FamilyState(kids = listOf(Kid("k", "Test")),
        tasks = listOf(Task("t", "k", "Task", stars = 5, createdAt = 1)),
        settings = Settings(pairCode = "123456", lastInterestWeek = Dates.addDays(Dates.weekStart(Dates.today()), -1)))
    private fun pair(repo: KidsRepo): SyncResponse = SyncHost.handle(repo, SyncPayload(kind = "PAIR", deviceId = "parent-1", pairCode = "123456"))
    private fun sync(token: String, actions: List<Action> = emptyList()) = SyncPayload(kind = "SYNC", deviceId = "parent-1", token = token, actions = actions)

    @Test fun pairingExpiresIsSingleUseAndBindsTheDevice() = isolated { context, _ ->
        val repo = KidsRepo(context); repo.update { fixture() }
        assertTrue(repo.state.value.settings.pairCodeExpiresAt > Engine.now())
        repo.update { it.copy(settings = it.settings.copy(pairCodeExpiresAt = 1)) }
        assertEquals("BAD_CODE", pair(repo).error)
        repo.update { it.copy(settings = it.settings.copy(pairCode = "654321")) }
        val request = SyncPayload(kind = "PAIR", deviceId = "parent-1", pairCode = "654321")
        assertEquals("VERSION", SyncHost.handle(repo, request.copy(protocolVersion = 2)).error)
        val connected = SyncHost.handle(repo, request)
        assertTrue(connected.ok)
        assertTrue(connected.token.length >= 32)
        assertEquals("", repo.state.value.settings.pairCode)
        assertEquals("BAD_CODE", SyncHost.handle(repo, request).error)
        assertEquals("PAIR", SyncHost.handle(repo, sync(connected.token).copy(deviceId = "parent-2")).error)
        assertTrue(SyncHost.handle(repo, sync(connected.token)).ok)
        assertEquals("parent-1", KidsRepo(context).state.value.settings.pairedDeviceId)
    }

    @Test fun legacyPairTokenIsBoundOnFirstValidSync() = isolated { context, _ ->
        val repo = KidsRepo(context); repo.update { fixture().copy(settings = fixture().settings.copy(syncToken = "existing-token")) }
        assertTrue(SyncHost.handle(repo, sync("existing-token")).ok)
        assertEquals("parent-1", repo.state.value.settings.pairedDeviceId)
        assertEquals("PAIR", SyncHost.handle(repo, sync("existing-token").copy(deviceId = "another-device")).error)
    }

    @Test fun masterSaveFailureDoesNotPublishOrAcknowledgeAndReplayIsSafe() = isolated { context, dir ->
        val repo = KidsRepo(context); repo.update { fixture() }
        val token = pair(repo).token
        val action = Engine.newAction("GIVE_BONUS").copy(kidId = "k", number = 5, date = Dates.today())
        val before = repo.state.value
        val blocker = File(dir, "family_state.json.new").apply { mkdirs() }
        assertEquals("STORAGE", SyncHost.handle(repo, sync(token, listOf(action))).error)
        assertEquals(before, repo.state.value)
        assertEquals(before, KidsRepo(context).state.value)
        blocker.delete()
        val success = SyncHost.handle(repo, sync(token, listOf(action)))
        assertTrue(success.ok)
        assertEquals(5, Engine.balance(success.state!!, "k"))
        val workers = (1..8).map { Thread { assertTrue(SyncHost.handle(repo, sync(token, listOf(action))).ok) }.apply { start() } }
        workers.forEach { it.join() }
        assertEquals(5, Engine.balance(KidsRepo(context).state.value, "k"))
        assertEquals(1, repo.state.value.ledger.size)
    }

    @Test fun staleOfflineConfigurationIsRejectedAndRemovedOnlyAfterDurableAcknowledgement() = isolated { context, _ ->
        val master = KidsRepo(context); master.update { fixture() }
        val token = pair(master).token
        val parent = ParentRepo(context); parent.update { ParentMirror(state = master.state.value) }
        parent.enqueue(Engine.newAction("UPSERT_TASK").copy(task = master.state.value.tasks.single().copy(title = "Old edit")))
        val queued = parent.mirror.value.outbox.single()
        master.apply(Engine.newAction("ARCHIVE_TASK").copy(itemId = "t"))
        val result = SyncHost.handle(master, sync(token, listOf(queued)))
        assertTrue(result.ok)
        assertEquals(listOf(queued.actionId), result.rejectedActionIds)
        assertFalse(result.state!!.tasks.single().active)
        assertTrue(parent.onSyncOk(result.state, setOf(queued.actionId)))
        assertTrue(ParentRepo(context).mirror.value.outbox.isEmpty())
        assertFalse(parent.projected.value!!.tasks.single().active)
    }

    @Test fun failedParentAcknowledgementKeepsQueueUntilStorageRecovers() = isolated { context, dir ->
        val parent = ParentRepo(context)
        val action = Engine.newAction("GIVE_BONUS").copy(kidId = "k", number = 2, date = Dates.today())
        parent.update { ParentMirror(state = fixture(), outbox = listOf(action)) }
        val updated = Engine.apply(fixture(), action)
        val blocker = File(dir, "parent_mirror.json.new").apply { mkdirs() }
        assertFalse(parent.onSyncOk(updated, setOf(action.actionId)))
        assertEquals(listOf(action), parent.mirror.value.outbox)
        assertTrue(parent.storageFailed)
        blocker.delete()
        assertTrue(parent.retryStorage())
        assertTrue(parent.onSyncOk(updated, setOf(action.actionId)))
        assertTrue(ParentRepo(context).mirror.value.outbox.isEmpty())
        assertEquals(2, Engine.balance(parent.projected.value!!, "k"))
    }

    @Test fun interruptedHttpBatchRetriesWithoutDuplicatePointsAndDrainsInitialQueue() = isolated { context, _ ->
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as GharBoardApp
        val original = app.parentRepo.mirror.value
        val master = KidsRepo(context); master.update { fixture() }
        val paired = SyncHost.handle(master, SyncPayload(kind = "PAIR", deviceId = app.prefs.deviceId, pairCode = "123456"))
        assertTrue(paired.ok)
        val token = paired.token
        val calls = AtomicInteger()
        val server = SyncServer { payload ->
            val response = SyncHost.handle(master, payload)
            check(response.ok)
            if (calls.incrementAndGet() == 1) error("Simulate a response lost after committing")
            response
        }
        val port = server.start()
        val queue = (1..137).map { Engine.newAction("GIVE_BONUS").copy(kidId = "k", number = 1, date = Dates.today()) }
        try {
            app.parentRepo.update { ParentMirror(master.state.value, queue, token, "127.0.0.1", port) }
            val first = CountDownLatch(1)
            var firstStatus = ""
            app.parentSyncNow { firstStatus = it; first.countDown() }
            assertTrue(first.await(15, TimeUnit.SECONDS))
            assertEquals("ERR", firstStatus)
            assertEquals(100, Engine.balance(master.state.value, "k"))
            assertEquals(137, app.parentRepo.mirror.value.outbox.size)
            val second = CountDownLatch(1)
            var status = ""
            app.parentSyncNow { status = it; second.countDown() }
            assertTrue(second.await(15, TimeUnit.SECONDS))
            assertEquals("ok", status)
            assertEquals(137, Engine.balance(master.state.value, "k"))
            assertTrue(app.parentRepo.mirror.value.outbox.isEmpty())
            assertEquals(3, calls.get())
            assertEquals(137, Engine.balance(KidsRepo(context).state.value, "k"))
        } finally { app.parentRepo.update { original }; server.stop() }
    }
}
