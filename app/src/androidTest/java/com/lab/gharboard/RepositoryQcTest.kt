package com.lab.gharboard

import android.content.Context
import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import com.lab.gharboard.core.*
import com.lab.gharboard.data.KidsRepo
import com.lab.gharboard.data.ParentMirror
import com.lab.gharboard.sync.SyncResponse
import com.lab.gharboard.sync.SyncServer
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class RepositoryQcTest {
    @Test fun repositoryClosesMissedWeeksAtOldRateBeforeRateChange() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "qc-interest-${System.nanoTime()}").apply { mkdirs() }
        val isolatedContext = object : ContextWrapper(context) {
            override fun getFilesDir() = directory
        }
        val lastSunday = Dates.addDays(Dates.weekStart(Dates.today()), -1)
        val original = FamilyState(
            kids = listOf(Kid("k1", "Test")),
            ledger = listOf(LedgerEntry("l1", "k1", Dates.addDays(lastSunday, -21), 1, 100, "Savings", LedgerKind.BONUS)),
            settings = Settings(interestRate = 5, lastInterestWeek = Dates.addDays(lastSunday, -14))
        )
        File(directory, "family_state.json").writeText(Json.gson.toJson(original))
        try {
            val repo = KidsRepo(isolatedContext)
            repo.apply(Engine.newAction("SET_SETTINGS").copy(patch = SettingsPatch(interestRate = 20)))
            assertEquals(110, Engine.balance(repo.state.value, "k1"))
            assertEquals(20, repo.state.value.settings.interestRate)
            assertEquals(110, Engine.balance(KidsRepo(isolatedContext).state.value, "k1"))
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test fun androidHttpSyncPreservesEditsQueuedDuringRequest() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as GharBoardApp
        val original = app.parentRepo.mirror.value
        val requestArrived = CountDownLatch(1)
        val releaseResponse = CountDownLatch(1)
        val completed = CountDownLatch(1)
        val state = FamilyState(kids = listOf(Kid("k1", "Test")), settings = Settings(lastInterestWeek = Dates.addDays(Dates.weekStart(Dates.today()), -1)))
        val sent = Engine.newAction("GIVE_BONUS").copy(kidId = "k1", number = 1, date = Dates.today())
        val later = Engine.newAction("GIVE_BONUS").copy(kidId = "k1", number = 2, date = Dates.today())
        val server = SyncServer { payload ->
            requestArrived.countDown()
            check(releaseResponse.await(10, TimeUnit.SECONDS))
            SyncResponse(ok = true, state = payload.actions.fold(state) { s, action -> Engine.apply(s, action) })
        }
        val port = server.start()
        var result = ""
        try {
            app.parentRepo.update { ParentMirror(state, listOf(sent), "qc-token", "127.0.0.1", port) }
            app.parentSyncNow { result = it; completed.countDown() }
            assertTrue("Android HTTP request did not reach the LAN server", requestArrived.await(10, TimeUnit.SECONDS))
            app.parentRepo.enqueue(later)
            releaseResponse.countDown()
            assertTrue(completed.await(10, TimeUnit.SECONDS))
            assertEquals("ok", result)
            assertEquals(listOf(later), app.parentRepo.mirror.value.outbox)
            assertEquals(3, Engine.balance(app.parentRepo.projected.value!!, "k1"))
        } finally {
            releaseResponse.countDown()
            completed.await(2, TimeUnit.SECONDS)
            app.parentRepo.update { original }
            server.stop()
        }
    }
}
