package com.lab.gharboard

import com.lab.gharboard.core.*
import com.lab.gharboard.sync.*
import org.junit.Assert.*
import org.junit.Test

class SharedPhoneTest {
    private val today = "2026-12-26"
    private fun base(auto: Boolean = false) = FamilyState(
        kids = listOf(Kid("k", "A"), Kid("other", "B")),
        tasks = listOf(Task("t", "k", "Read", stars = 5, createdAt = 1)),
        perks = listOf(Perk("p", "Stickers", costStars = 50)),
        ledger = listOf(LedgerEntry("funds", "k", today, 1, 100, "Saved points", LedgerKind.BONUS)),
        settings = Settings(autoApproveTasks = auto),
    )
    private fun report(done: Boolean = true) = Engine.newAction("SET_CHILD_ITEM").copy(date = today, kidId = "k", itemId = "t", flag = done)
    private fun apply(s: FamilyState, a: Action) = Engine.apply(s, a, today)

    @Test fun reportingFromBothPhonesUsesDesiredStateAndAwardsOnlyOnce() {
        val action = report()
        val once = apply(base(true), action)
        assertEquals(105, Engine.balance(once, "k"))
        assertEquals(once, apply(once, action))
        val otherPhone = apply(once, report())
        assertEquals(105, Engine.balance(otherPhone, "k"))
        assertEquals(2, otherPhone.ledger.size)
        assertEquals(ItemStatus.APPROVED, otherPhone.days[today]!!.items["t"]!!.status)
    }

    @Test fun withdrawingAReportCannotUndoACompletedParentApproval() {
        val reported = apply(base(), report())
        val withdrawn = apply(reported, report(false))
        assertEquals(ItemStatus.PENDING, withdrawn.days[today]!!.items["t"]!!.status)
        val approved = apply(reported, Engine.newAction("APPROVE_ITEM").copy(kidId = "k", itemId = "t", date = today))
        val staleWithdrawal = apply(approved, report(false))
        assertEquals(ItemStatus.APPROVED, staleWithdrawal.days[today]!!.items["t"]!!.status)
        assertEquals(approved.ledger, staleWithdrawal.ledger)
    }

    @Test fun childReportsRespectDatesOwnershipScheduleAndPause() {
        val before = base()
        for (action in listOf(report().copy(date = "2026-12-25"), report().copy(date = "2026-12-27"), report().copy(kidId = "other"), report().copy(itemId = "missing"))) {
            val result = apply(before, action)
            assertEquals(before.days, result.days)
            assertEquals(before.ledger, result.ledger)
        }
        for (task in listOf(before.tasks.single().copy(active = false), before.tasks.single().copy(weekdays = List(7) { false }))) {
            assertTrue(apply(before.copy(tasks = listOf(task)), report()).days.isEmpty())
        }
        val paused = before.copy(days = mapOf(today to DayRecord(today, paused = true)))
        assertEquals(paused.days, apply(paused, report()).days)
    }

    @Test fun specialTaskMustBeRevealedAndRemoteRetriesDoNotDuplicatePoints() {
        val before = base().copy(days = mapOf(today to DayRecord(today, mission = mapOf("k" to Mission("Help", stars = 9)))),
            settings = Settings(autoApproveMissions = true))
        val done = report().copy(itemId = "mission")
        assertEquals(before.days, apply(before, done).days)
        val revealed = apply(before, Engine.newAction("REVEAL_MISSION").copy(kidId = "k", date = today))
        val credited = apply(revealed, done.copy(actionId = Engine.newAction("SET_CHILD_ITEM").actionId))
        assertEquals(109, Engine.balance(credited, "k"))
        assertEquals(credited.ledger, apply(credited, report().copy(itemId = "mission")).ledger)
    }

    @Test fun queuedRewardAndCancellationHaveTheSameIdOnBothPhones() {
        val before = base()
        val request = SyncPolicy.prepare(before, Engine.newAction("REQUEST_PERK").copy(kidId = "k", itemId = "p", date = today))
        val projected = SyncPolicy.apply(before, request, today)
        val master = SyncPolicy.apply(before, request, today)
        assertEquals(projected.redemptions.single().id, master.redemptions.single().id)
        assertEquals("red-" + request.actionId, master.redemptions.single().id)
        assertEquals(50, Engine.available(master, "k"))
        val cancel = Engine.newAction("CANCEL_REDEMPTION").copy(itemId = projected.redemptions.single().id)
        assertEquals(100, Engine.available(SyncPolicy.apply(master, cancel, today), "k"))
        assertEquals(master, SyncPolicy.apply(master, request, today))
    }

    @Test fun offlineRewardRequestIsRejectedIfItsPriceChanged() {
        val before = base()
        val request = SyncPolicy.prepare(before, Engine.newAction("REQUEST_PERK").copy(kidId = "k", itemId = "p"))
        val edited = SyncPolicy.track(before, before.copy(perks = before.perks.map { it.copy(costStars = 75) }))
        assertEquals("STALE_EDIT", SyncPolicy.rejection(edited, request, today))
        assertTrue(SyncPolicy.apply(edited, request, today).redemptions.isEmpty())
    }

    @Test fun repeatedRewardRequestsCannotReservePointsTwice() {
        val first = apply(base(), Engine.newAction("REQUEST_PERK").copy(kidId = "k", itemId = "p"))
        val second = apply(first, Engine.newAction("REQUEST_PERK").copy(kidId = "k", itemId = "p"))
        assertEquals(1, second.redemptions.size)
        assertEquals(50, Engine.holds(second, "k"))
        val poor = base().copy(ledger = emptyList())
        assertTrue(apply(poor, Engine.newAction("REQUEST_PERK").copy(kidId = "k", itemId = "p")).redemptions.isEmpty())
    }

    @Test fun sharedActionsRequireTheNewProtocolAndRewardRevision() {
        val payload = SyncPayload(kind = "SYNC", deviceId = "parent", actions = listOf(report()))
        assertTrue(SyncPolicy.valid(payload))
        assertFalse(SyncPolicy.valid(payload.copy(protocolVersion = 3)))
        val request = Engine.newAction("REQUEST_PERK").copy(kidId = "k", itemId = "p")
        assertFalse(SyncPolicy.valid(payload.copy(actions = listOf(request))))
        assertTrue(SyncPolicy.valid(payload.copy(actions = listOf(SyncPolicy.prepare(base(), request)))))
    }
}
