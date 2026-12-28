package com.lab.gharboard

import com.lab.gharboard.core.*
import com.lab.gharboard.sync.*
import org.junit.Assert.*
import org.junit.Test
import java.net.Socket
import java.net.InetAddress
import java.util.concurrent.atomic.AtomicInteger

class WifiPatchTest {
    private val today = "2026-12-26"
    private fun state() = FamilyState(kids = listOf(Kid("k", "Test")),
        tasks = listOf(Task("t", "k", "Task", stars = 5, createdAt = 1)), perks = listOf(Perk("p", "Reward", costStars = 3)))

    @Test fun staleOfflineEditsCannotResurrectArchivedTasksOrRewards() {
        val original = state()
        val edit = SyncPolicy.prepare(original, Engine.newAction("UPSERT_TASK").copy(task = original.tasks.single().copy(title = "Old edit")))
        val archived = SyncPolicy.track(original, Engine.apply(original, Engine.newAction("ARCHIVE_TASK").copy(itemId = "t"), today))
        assertEquals("STALE_EDIT", SyncPolicy.rejection(archived, edit, today))
        val result = SyncPolicy.apply(archived, edit, today)
        assertFalse(result.tasks.single().active)
        assertEquals("Task", result.tasks.single().title)
        assertTrue(edit.actionId in result.recentActionIds)
        val perkEdit = SyncPolicy.prepare(original, Engine.newAction("UPSERT_PERK").copy(perk = original.perks.single().copy(title = "Old reward")))
        val removed = SyncPolicy.track(original, original.copy(perks = original.perks.map { it.copy(active = false) }))
        assertFalse(SyncPolicy.apply(removed, perkEdit, today).perks.single().active)
    }

    @Test fun sequentialQueuedEditsUseMonotonicEntityVersions() {
        val original = state()
        val first = SyncPolicy.prepare(original, Engine.newAction("UPSERT_TASK").copy(task = original.tasks.single().copy(title = "First")))
        val next = SyncPolicy.apply(original, first, today)
        val second = SyncPolicy.prepare(next, Engine.newAction("UPSERT_TASK").copy(task = next.tasks.single().copy(title = "Second")))
        assertEquals(0L, first.expectedSyncVersion)
        assertEquals(1L, second.expectedSyncVersion)
        val result = SyncPolicy.apply(next, second, today)
        assertEquals(2L, result.syncVersions["task:t"])
        assertEquals("Second", result.tasks.single().title)
        assertEquals(result, SyncPolicy.apply(result, second, today))
        assertEquals(result.syncVersions, SyncPolicy.track(next, result).syncVersions)
    }

    @Test fun lostResponseRetryDoesNotCreditApprovalTwice() {
        val original = Engine.ensureDay(state(), today)
        val action = Engine.newAction("APPROVE_ITEM").copy(date = today, kidId = "k", itemId = "t")
        val approved = SyncPolicy.apply(original, action, today)
        assertEquals(5, Engine.balance(approved, "k"))
        assertEquals(approved, SyncPolicy.apply(approved, action, today))
        assertTrue(action.actionId.length > 32)
    }

    @Test fun batchingKeepsOrderAndRespectsCountAndEncodedSize() {
        val queue = (1..250).map { Engine.newAction("GIVE_BONUS").copy(kidId = "k", number = 1) }
        val batch = SyncClient.boundedBatch("token", "device", "Parent", queue)
        assertEquals(MAX_SYNC_ACTIONS, batch.size)
        assertEquals(queue.take(MAX_SYNC_ACTIONS), batch)
        val huge = Engine.newAction("GIVE_BONUS").copy(text = "x".repeat(MAX_REQUEST_BYTES))
        assertTrue(SyncClient.boundedBatch("token", "device", "Parent", listOf(huge)).isEmpty())
    }

    @Test fun pairingBackoffExpiresAndSuccessfulPairingCanResetIt() {
        val guard = PairingGuard()
        repeat(6) { assertTrue(guard.allow(1000L + it)); guard.failure(1000L + it) }
        assertFalse(guard.allow(2000L))
        assertTrue(guard.allow(62_000L))
        guard.failure(62_001L); guard.clear()
        assertTrue(guard.allow(62_002L))
    }

    @Test fun schemasRequireKnownActionsAndConfigurationPreconditions() {
        val payload = SyncPayload(kind = "SYNC", deviceId = "parent")
        assertTrue(SyncPolicy.valid(payload))
        assertFalse(SyncPolicy.valid(payload.copy(protocolVersion = 2)))
        assertFalse(SyncPolicy.valid(payload.copy(actions = listOf(Engine.newAction("UNKNOWN")))))
        val edit = Engine.newAction("UPSERT_TASK").copy(task = state().tasks.single())
        assertFalse(SyncPolicy.valid(payload.copy(actions = listOf(edit))))
        assertTrue(SyncPolicy.valid(payload.copy(actions = listOf(SyncPolicy.prepare(state(), edit)))))
        assertFalse(SyncPolicy.validState(state().copy(ledger = listOf(LedgerEntry("bad", "k", today, 1, -1)))))
        assertFalse(SyncPolicy.validState(state().copy(schema = 99)))
        assertTrue(SyncPolicy.validState(state()))
        val malformed = com.google.gson.JsonParser.parseString(Json.gson.toJson(state())).asJsonObject
        malformed.getAsJsonArray("perks")[0].asJsonObject.add("emoji", com.google.gson.JsonNull.INSTANCE)
        assertFalse(SyncPolicy.validState(Json.gson.fromJson(malformed, FamilyState::class.java)))
        val invalidSettings = com.google.gson.JsonParser.parseString(Json.gson.toJson(state())).asJsonObject
        invalidSettings.getAsJsonObject("settings").add("lastInterestWeek", com.google.gson.JsonNull.INSTANCE)
        assertFalse(SyncPolicy.validState(Json.gson.fromJson(invalidSettings, FamilyState::class.java)))
    }

    @Test fun transportIsRestrictedToLiteralLanAddresses() {
        assertTrue(SyncPolicy.literalLanHost("127.0.0.1"))
        assertTrue(SyncPolicy.literalLanHost("192.168.1.10"))
        assertTrue(SyncPolicy.literalLanHost("10.0.0.2"))
        assertFalse(SyncPolicy.literalLanHost("8.8.8.8"))
        assertFalse(SyncPolicy.literalLanHost("example.com"))
        assertTrue(SyncPolicy.lanAddress(InetAddress.getByName("fd00::1")))
        assertEquals("LAN_ONLY", SyncClient.sync("8.8.8.8", 80, "token", "parent", "Parent", emptyList()).error)
    }

    private fun raw(port: Int, request: String): String = Socket("127.0.0.1", port).use { socket ->
        socket.soTimeout = 8000
        socket.getOutputStream().write(request.toByteArray(Charsets.UTF_8)); socket.shutdownOutput()
        socket.getInputStream().bufferedReader().readText()
    }

    @Test fun malformedAndTruncatedHttpNeverReachesTheSyncHandler() {
        val calls = AtomicInteger()
        val server = SyncServer { calls.incrementAndGet(); SyncResponse(ok = true, state = state()) }
        val port = server.start()
        try {
            for ((header, status) in listOf(
                "Content-Length: -1" to 400,
                "Content-Length: ${MAX_REQUEST_BYTES + 1}" to 413,
                "Content-Length: 2\r\nContent-Length: 2" to 400,
                "Transfer-Encoding: chunked\r\nContent-Length: 2" to 400,
                "Content-Length: 20" to 400)) {
                assertTrue(raw(port, "POST /sync HTTP/1.1\r\n$header\r\n\r\n{}").startsWith("HTTP/1.1 $status"))
            }
            val old = raw(port, "POST /sync HTTP/1.1\r\nContent-Length: 2\r\n\r\n{}")
            assertTrue(old.contains("VERSION"))
            for (version in listOf("$SYNC_PROTOCOL.5", "\"$SYNC_PROTOCOL\"", (SYNC_PROTOCOL - 1).toString(), "null")) {
                val body = "{\"protocolVersion\":$version,\"schemaVersion\":1}"
                assertTrue(raw(port, "POST /sync HTTP/1.1\r\nContent-Length: ${body.length}\r\n\r\n$body").contains("VERSION"))
            }
            assertEquals(0, calls.get())
            assertEquals(port, server.start())
        } finally { server.stop() }
    }
}
