package com.lab.gharboard

import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.ItemStatus
import com.lab.gharboard.core.Kid
import com.lab.gharboard.core.Settings
import com.lab.gharboard.core.Task
import com.lab.gharboard.sync.SyncClient
import com.lab.gharboard.sync.SyncResponse
import com.lab.gharboard.sync.SyncServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicReference

class SyncTest {

    @Test
    fun pairThenSync_appliesOutboxOnMaster_andDedupes() {
        val d = "2026-12-26"
        val code = "123456"
        var st = FamilyState(
            kids = listOf(Kid(id = "k1", name = "Aarav")),
            tasks = listOf(Task(id = "t1", kidId = "k1", title = "Homework", stars = 5, createdAt = 1L)),
            settings = Settings(pairCode = code),
        )
        st = Engine.ensureDay(st, d)
        st = Engine.toggleTask(st, d, "t1", 10L, todayKey = d)
        val holder = AtomicReference(st)

        val server = SyncServer { payload ->
            when (payload.kind) {
                "PAIR" -> {
                    val cur = holder.get()
                    if (payload.pairCode != cur.settings.pairCode) SyncResponse(ok = false, error = "BAD_CODE")
                    else {
                        if (cur.settings.syncToken.isEmpty()) holder.set(cur.copy(settings = cur.settings.copy(syncToken = "tok1")))
                        val now = holder.get()
                        SyncResponse(ok = true, token = now.settings.syncToken, state = now)
                    }
                }
                "SYNC" -> {
                    val cur = holder.get()
                    if (cur.settings.syncToken.isEmpty() || payload.token != cur.settings.syncToken) SyncResponse(ok = false, error = "PAIR")
                    else {
                        var s = cur
                        for (a in payload.actions) s = Engine.apply(s, a, todayKey = d)
                        holder.set(s)
                        SyncResponse(ok = true, state = s)
                    }
                }
                else -> SyncResponse(ok = false, error = "UNKNOWN")
            }
        }
        val port = server.start()
        try {
            val bad = SyncClient.pair("127.0.0.1", port, "000000", "d1", "Papa")
            assertFalse(bad.ok)
            val paired = SyncClient.pair("127.0.0.1", port, code, "d1", "Papa")
            assertTrue(paired.ok)
            assertEquals("tok1", paired.token)
            assertNotNull(paired.state)
            val action = Engine.newAction("APPROVE_ITEM").copy(date = d, kidId = "k1", itemId = "t1", number = 1)
            val sync = SyncClient.sync("127.0.0.1", port, paired.token, "d1", "Papa", listOf(action))
            assertTrue(sync.ok)
            val ns = sync.state!!
            assertEquals(ItemStatus.APPROVED, ns.days[d]!!.items["t1"]!!.status)
            assertEquals(6, Engine.balance(ns, "k1"))
            val replay = SyncClient.sync("127.0.0.1", port, paired.token, "d1", "Papa", listOf(action))
            assertTrue(replay.ok)
            assertEquals(6, Engine.balance(replay.state!!, "k1"))
            val badTok = SyncClient.sync("127.0.0.1", port, "nope", "d1", "Papa", emptyList())
            assertFalse(badTok.ok)
            assertEquals("PAIR", badTok.error)
        } finally {
            server.stop()
        }
    }
}