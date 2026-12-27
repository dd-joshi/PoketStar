package com.lab.gharboard

import com.lab.gharboard.core.*
import com.lab.gharboard.data.ParentMirror
import org.junit.Assert.*
import org.junit.Test

class EngineQcTest {
    private val today = "2026-12-26"
    private fun base() = FamilyState(
        kids = listOf(Kid("k1", "A"), Kid("k2", "B")),
        tasks = listOf(Task("t1", "k1", "Reading", stars = 5, createdAt = 1)),
        perks = listOf(Perk("p1", "Movie", costStars = 50), Perk("p2", "Outing", costStars = 60))
    )
    private fun apply(state: FamilyState, action: Action) = Engine.apply(state, action, todayKey = today)
    private fun approve(date: String = today, kidId: String = "k1") =
        Engine.newAction("APPROVE_ITEM").copy(date = date, kidId = kidId, itemId = "t1")
    private fun funded(amount: Int = 100) = base().copy(ledger = listOf(
        LedgerEntry("l1", "k1", today, 1, amount, "Savings", LedgerKind.BONUS)
    ))

    @Test fun pastAndFutureDayEditsAreReadOnly() {
        for (date in listOf("2026-12-25", "2026-12-27")) {
            val original = Engine.ensureDay(base(), date)
            for (type in listOf("APPROVE_ITEM", "GIVE_BONUS", "PAUSE_DAY", "SET_MYSTERY")) {
                val result = apply(original, approve(date).copy(type = type, number = 5, text = "Mystery"))
                assertEquals(original.days, result.days)
                assertEquals(original.ledger, result.ledger)
            }
            assertEquals(original, Engine.toggleTask(original, date, "t1", 1, todayKey = today))
        }
    }

    @Test fun parentCanApproveOnFirstVisitWithoutExistingDayRecord() {
        val result = apply(base(), approve())
        assertEquals(ItemStatus.APPROVED, result.days[today]!!.items["t1"]!!.status)
        assertEquals(5, Engine.balance(result, "k1"))
    }

    @Test fun approvalRejectsWrongKidPausedArchivedUnscheduledAndFutureTasks() {
        assertTrue(apply(base(), approve(kidId = "k2")).ledger.isEmpty())
        val paused = base().copy(days = mapOf(today to DayRecord(today, paused = true)))
        assertTrue(apply(paused, approve()).ledger.isEmpty())
        for (task in listOf(
            base().tasks.single().copy(active = false),
            base().tasks.single().copy(weekdays = List(7) { false }),
            base().tasks.single().copy(createdAt = java.time.LocalDate.parse(today).plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli())
        )) assertTrue(apply(base().copy(tasks = listOf(task)), approve()).ledger.isEmpty())
    }

    @Test fun archivedTaskCannotBeReportedByChild() {
        val state = Engine.ensureDay(base().copy(tasks = listOf(base().tasks.single().copy(active = false))), today)
        assertEquals(state, Engine.toggleTask(state, today, "t1", 1, todayKey = today))
    }

    @Test fun taskEditPreservesCreationAndAlreadyAwardedPoints() {
        val credited = apply(base(), approve())
        val edited = apply(credited, Engine.newAction("UPSERT_TASK").copy(task = credited.tasks.single().copy(stars = 99, createdAt = 0)))
        assertEquals(1L, edited.tasks.single().createdAt)
        assertEquals(5, Engine.balance(apply(edited, approve()), "k1"))
    }

    @Test fun unknownKidCannotReceiveBonusOrCreateTask() {
        assertTrue(apply(base(), Engine.newAction("GIVE_BONUS").copy(kidId = "missing", number = 5)).ledger.isEmpty())
        assertEquals(base().tasks, apply(base(), Engine.newAction("UPSERT_TASK").copy(task = Task(kidId = "missing", title = "Task"))).tasks)
    }

    @Test fun profileLimitAndBlankNamesAreEnforcedInEngine() {
        var state = base()
        repeat(2) { state = apply(state, Engine.newAction("UPSERT_KID").copy(kid = Kid(name = "New"))) }
        assertEquals(4, state.kids.size)
        assertEquals(4, apply(state, Engine.newAction("UPSERT_KID").copy(kid = Kid(name = "Fifth"))).kids.size)
        assertEquals(2, apply(base(), Engine.newAction("UPSERT_KID").copy(kid = Kid(name = "   "))).kids.size)
    }

    @Test fun invalidRewardPriceCannotCreateHoldOrCreditPoints() {
        for (cost in listOf(0, -50)) {
            val state = funded().copy(perks = listOf(Perk("p1", "Invalid", costStars = cost)))
            assertFalse(Engine.perkEligible(state, "k1", state.perks.single()))
            assertEquals(state, Engine.requestPerk(state, "k1", "p1", today, 1))
        }
    }

    @Test fun holdsPreventOverspendingAndCancellationReleasesOnlyThatHold() {
        var state = Engine.requestPerk(funded(), "k1", "p1", today, 1)
        state = Engine.requestPerk(state, "k1", "p2", today, 2)
        assertEquals(1, state.redemptions.size)
        assertEquals(50, Engine.available(state, "k1"))
        state = Engine.cancelRedemption(state, state.redemptions.single().id)
        assertEquals(100, Engine.available(state, "k1"))
    }

    @Test fun prizeApprovalDebitsOnApprovalDayAndOnlyOnce() {
        val requested = Engine.requestPerk(funded(), "k1", "p1", "2026-12-25", 1)
        val action = Engine.newAction("APPROVE_REDEMPTION").copy(itemId = requested.redemptions.single().id, date = "2026-12-25")
        val approved = apply(requested, action)
        assertEquals(today, approved.ledger.last().date)
        assertEquals(50, Engine.balance(apply(approved, action.copy(actionId = "another")), "k1"))
    }

    @Test fun largeLostResponseBatchIsStillIdempotent() {
        val actions = (1..130).map { Engine.newAction("GIVE_BONUS").copy(kidId = "k1", date = today, number = 1) }
        var state = base()
        repeat(2) { actions.forEach { state = apply(state, it) } }
        assertEquals(130, Engine.balance(state, "k1"))
        assertEquals(130, state.ledger.size)
    }

    @Test fun missingInterestCheckpointCatchesEveryMissedWeek() {
        val state = funded().copy(ledger = funded().ledger.map { it.copy(date = "2026-12-05") })
        val result = Engine.applyDueInterest(state, "2026-12-29")
        assertEquals(120, Engine.balance(result, "k1"))
        assertEquals(4, result.ledger.count { it.kind == LedgerKind.INTEREST })
        assertEquals(result, Engine.applyDueInterest(result, "2026-12-29"))
    }

    @Test fun disabledInterestAdvancesCheckpointWithoutRetroactiveAwards() {
        val state = funded().copy(settings = Settings(interestRate = 0, lastInterestWeek = "2026-12-06"))
        val closed = Engine.applyDueInterest(state, "2026-12-29")
        assertEquals("2026-12-27", closed.settings.lastInterestWeek)
        val enabled = closed.copy(settings = closed.settings.copy(interestRate = 5))
        assertEquals(100, Engine.balance(Engine.applyDueInterest(enabled, "2026-12-29"), "k1"))
        assertEquals(105, Engine.balance(Engine.applyDueInterest(enabled, "2027-01-04"), "k1"))
    }

    @Test fun interestUsesCompletedSundaysAndSafeMultiplication() {
        val state = funded().copy(settings = Settings(lastInterestWeek = "2026-12-20"))
        assertEquals(100, Engine.balance(Engine.applyDueInterest(state, "2026-12-27"), "k1"))
        assertEquals(105, Engine.balance(Engine.applyDueInterest(state, "2026-12-28"), "k1"))
        assertEquals(429496729, Engine.weeklyInterest(Int.MAX_VALUE, 20))
    }

    @Test fun unapprovedReportsDoNotQualifyForGraduation() {
        val state = base().copy(days = (1..21).associate { i ->
            val date = Dates.addDays(today, -i.toLong())
            date to DayRecord(date, items = mapOf("t1" to ItemState(ItemStatus.REPORTED)))
        })
        assertTrue(Engine.graduationSuggestions(state, today).isEmpty())
    }

    @Test fun syncAcknowledgementKeepsEditsQueuedDuringRequest() {
        val sent = Engine.newAction("GIVE_BONUS")
        val queuedLater = Engine.newAction("UPSERT_TASK")
        val mirror = ParentMirror(state = base(), outbox = listOf(sent, queuedLater))
        val result = mirror.acknowledge(funded(), setOf(sent.actionId), 123)
        assertEquals(listOf(queuedLater), result.outbox)
        assertEquals(funded(), result.state)
        assertEquals(123L, result.lastSyncAt)
    }
}
