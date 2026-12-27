package com.lab.gharboard

import com.lab.gharboard.core.DayRecord
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.ItemState
import com.lab.gharboard.core.ItemStatus
import com.lab.gharboard.core.Kid
import com.lab.gharboard.core.LedgerKind
import com.lab.gharboard.core.Perk
import com.lab.gharboard.core.Pins
import com.lab.gharboard.core.Settings
import com.lab.gharboard.core.SettingsPatch
import com.lab.gharboard.core.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineTest2 {
    private fun applyOnDate(state: FamilyState, action: com.lab.gharboard.core.Action): FamilyState =
        Engine.apply(state, action, todayKey = action.date.ifEmpty { d })

    private fun toggleOnDate(state: FamilyState, date: String, taskId: String, nowMs: Long): FamilyState =
        Engine.toggleTask(state, date, taskId, nowMs, todayKey = date)

    private val d = "2026-12-26"

    private fun base(): FamilyState = FamilyState(
        kids = listOf(Kid(id = "k1", name = "Aarav"), Kid(id = "k2", name = "Diya")),
        tasks = listOf(
            Task(id = "t1", kidId = "k1", title = "Homework", stars = 5, createdAt = 1L),
            Task(id = "t2", kidId = "k1", title = "Reading", stars = 7, createdAt = 1L),
        ),
        perks = listOf(Perk(id = "p1", title = "Chocolate", emoji = "🍫", costStars = 50)),
    )

    @Test
    fun perkHold_andApproveAutoDeduct() {
        var s = Engine.ensureDay(base(), d)
        s = applyOnDate(s, Engine.newAction("GIVE_BONUS").copy(date = d, kidId = "k1", number = 60))
        s = Engine.requestPerk(s, "k1", "p1", d, 100L)
        assertEquals(1, s.redemptions.size)
        assertEquals(60, Engine.balance(s, "k1"))
        assertEquals(10, Engine.available(s, "k1"))
        s = Engine.requestPerk(s, "k1", "p1", d, 101L)
        assertEquals(1, s.redemptions.size)
        s = applyOnDate(s, Engine.newAction("APPROVE_REDEMPTION").copy(date = d, itemId = s.redemptions[0].id))
        assertTrue(s.redemptions[0].delivered)
        assertEquals(10, Engine.balance(s, "k1"))
        assertEquals(-50, s.ledger.last().delta)
        assertEquals(LedgerKind.PERK, s.ledger.last().kind)
    }

    @Test
    fun perkCancel_releasesHold_noDeduction() {
        var s = Engine.ensureDay(base(), d)
        s = applyOnDate(s, Engine.newAction("GIVE_BONUS").copy(date = d, kidId = "k1", number = 60))
        s = Engine.requestPerk(s, "k1", "p1", d, 100L)
        s = Engine.cancelRedemption(s, s.redemptions[0].id)
        assertTrue(s.redemptions.isEmpty())
        assertEquals(60, Engine.balance(s, "k1"))
    }

    @Test
    fun perkNotAffordable_cannotRequest() {
        var s = Engine.ensureDay(base(), d)
        s = applyOnDate(s, Engine.newAction("GIVE_BONUS").copy(date = d, kidId = "k1", number = 49))
        s = Engine.requestPerk(s, "k1", "p1", d, 100L)
        assertTrue(s.redemptions.isEmpty())
    }

    @Test
    fun interest_weeklyClose_andLazyCatchUp() {
        var s = base()
        s = applyOnDate(s, Engine.newAction("GIVE_BONUS").copy(date = "2026-12-19", kidId = "k1", number = 100))
        s = Engine.applyDueInterest(s, "2026-12-22")
        assertEquals(105, Engine.balance(s, "k1"))
        assertEquals(5, Engine.interestTotal(s, "k1"))
        assertEquals("2026-12-20", s.settings.lastInterestWeek)
        s = Engine.applyDueInterest(s, "2026-12-22")
        assertEquals(105, Engine.balance(s, "k1"))
        s = Engine.applyDueInterest(s, "2026-12-29")
        assertEquals(110, Engine.balance(s, "k1"))
        assertEquals(10, Engine.interestTotal(s, "k1"))
    }

    @Test
    fun interest_roundsDown_andSkipsZeroBalance() {
        var s = base()
        s = applyOnDate(s, Engine.newAction("GIVE_BONUS").copy(date = "2026-12-19", kidId = "k1", number = 99))
        s = Engine.applyDueInterest(s, "2026-12-22")
        assertEquals(99 + 4, Engine.balance(s, "k1"))
        assertEquals(0, Engine.balance(s, "k2"))
    }

    @Test
    fun weekdayFilter_onlyScheduledDays() {
        val weekdays = listOf(true, false, false, false, false, false, false)
        val st = base().copy(tasks = listOf(Task(id = "t1", kidId = "k1", title = "HW", stars = 5, weekdays = weekdays, createdAt = 1L)))
        var s = Engine.ensureDay(st, "2026-12-21")
        assertEquals(1, Engine.tasksForDay(s, "k1", "2026-12-21").size)
        s = Engine.ensureDay(s, "2026-12-22")
        assertEquals(0, Engine.tasksForDay(s, "k1", "2026-12-22").size)
        s = toggleOnDate(s, "2026-12-22", "t1", 100L)
        assertEquals(ItemStatus.PENDING, s.days["2026-12-22"]!!.items["t1"]?.status ?: ItemStatus.PENDING)
    }

    @Test
    fun pauseDay_blocksTicks_andNotDone() {
        var s = Engine.ensureDay(base(), d)
        s = applyOnDate(s, Engine.newAction("PAUSE_DAY").copy(date = d))
        assertTrue(s.days[d]!!.paused)
        s = toggleOnDate(s, d, "t1", 100L)
        assertEquals(ItemStatus.PENDING, s.days[d]!!.items["t1"]?.status ?: ItemStatus.PENDING)
        assertFalse(Engine.dayDone(s, d, "k1"))
        s = applyOnDate(s, Engine.newAction("UNPAUSE_DAY").copy(date = d))
        s = toggleOnDate(s, d, "t1", 100L)
        s = toggleOnDate(s, d, "t2", 100L)
        assertTrue(Engine.dayDone(s, d, "k1"))
        assertEquals(1, Engine.weekDoneCount(s, d, "k1"))
    }

    @Test
    fun mystery_manualRevealReportApprove() {
        var s = Engine.ensureDay(base(), d)
        s = applyOnDate(s, Engine.newAction("SET_MYSTERY").copy(date = d, kidId = "k1", text = "Water plants", emoji = "🌱", number = 10))
        assertEquals("Water plants", s.days[d]!!.mission["k1"]!!.title)
        assertFalse(s.days[d]!!.mission["k1"]!!.revealed)
        s = Engine.toggleMission(s, d, "k1", 100L, todayKey = d)
        assertEquals(ItemStatus.PENDING, s.days[d]!!.mission["k1"]!!.item.status)
        s = Engine.revealMission(s, d, "k1", todayKey = d)
        s = Engine.toggleMission(s, d, "k1", 100L, todayKey = d)
        assertEquals(ItemStatus.REPORTED, s.days[d]!!.mission["k1"]!!.item.status)
        s = applyOnDate(s, Engine.newAction("APPROVE_ITEM").copy(date = d, kidId = "k1", itemId = "mission"))
        assertEquals(ItemStatus.APPROVED, s.days[d]!!.mission["k1"]!!.item.status)
        assertEquals(10, Engine.balance(s, "k1"))
        s = applyOnDate(s, Engine.newAction("CLEAR_MYSTERY").copy(date = d, kidId = "k1"))
        assertTrue(s.days[d]!!.mission.containsKey("k1"))
    }

    @Test
    fun mystery_clearBeforeApproval() {
        var s = Engine.ensureDay(base(), d)
        s = applyOnDate(s, Engine.newAction("SET_MYSTERY").copy(date = d, kidId = "k1", text = "Water", emoji = "🌱", number = 10))
        s = applyOnDate(s, Engine.newAction("CLEAR_MYSTERY").copy(date = d, kidId = "k1"))
        assertFalse(s.days[d]!!.mission.containsKey("k1"))
    }

    @Test
    fun autoApproveMissions_creditsInstantly() {
        val st = base().copy(settings = Settings(autoApproveMissions = true))
        var s = Engine.ensureDay(st, d)
        s = applyOnDate(s, Engine.newAction("SET_MYSTERY").copy(date = d, kidId = "k2", text = "Kitchen", emoji = "🍳", number = 8))
        s = Engine.revealMission(s, d, "k2", todayKey = d)
        s = Engine.toggleMission(s, d, "k2", 100L, todayKey = d)
        assertEquals(ItemStatus.APPROVED, s.days[d]!!.mission["k2"]!!.item.status)
        assertEquals(8, Engine.balance(s, "k2"))
    }

    @Test
    fun graduationSuggestions_80PercentOver21Days() {
        val today = "2026-12-26"
        val task = Task(id = "t1", kidId = "k1", title = "Reading", stars = 7, createdAt = 1L)
        val days = HashMap<String, DayRecord>()
        for (i in 1..16) {
            val dk = java.time.LocalDate.parse(today).minusDays(i.toLong()).toString()
            days[dk] = DayRecord(date = dk, items = mapOf("t1" to ItemState(ItemStatus.APPROVED)))
        }
        val st = FamilyState(kids = listOf(Kid(id = "k1", name = "A")), tasks = listOf(task), days = days)
        assertTrue(Engine.graduationSuggestions(st, today).any { it.id == "t1" })
    }

    @Test
    fun graduationSuggestions_notEnoughRecordedDays() {
        val today = "2026-12-26"
        val task = Task(id = "t1", kidId = "k1", title = "Reading", stars = 7, createdAt = 1L)
        val days = HashMap<String, DayRecord>()
        for (i in 1..10) {
            val dk = java.time.LocalDate.parse(today).minusDays(i.toLong()).toString()
            days[dk] = DayRecord(date = dk, items = mapOf("t1" to ItemState(ItemStatus.APPROVED)))
        }
        val st = FamilyState(kids = listOf(Kid(id = "k1", name = "A")), tasks = listOf(task), days = days)
        assertTrue(Engine.graduationSuggestions(st, today).isEmpty())
    }

    @Test
    fun upsertTask_setDay_archive_graduate() {
        var s = base()
        s = applyOnDate(s, Engine.newAction("UPSERT_TASK").copy(task = Task(id = "t9", kidId = "k2", title = "New task", stars = 4)))
        assertTrue(s.tasks.any { it.id == "t9" })
        s = applyOnDate(s, Engine.newAction("SET_TASK_DAY").copy(itemId = "t9", number = 6, flag = false))
        assertFalse(s.tasks.first { it.id == "t9" }.weekdays[6])
        s = applyOnDate(s, Engine.newAction("GRADUATE_TASK").copy(itemId = "t9", date = d))
        assertFalse(s.tasks.first { it.id == "t9" }.active)
        assertEquals(d, s.tasks.first { it.id == "t9" }.graduatedOn)
        s = applyOnDate(s, Engine.newAction("ARCHIVE_TASK").copy(itemId = "t1"))
        assertFalse(s.tasks.first { it.id == "t1" }.active)
    }

    @Test
    fun upsertPerk_andSettingsPatch() {
        var s = base()
        s = applyOnDate(s, Engine.newAction("UPSERT_PERK").copy(perk = Perk(id = "p2", title = "Movie", emoji = "🎬", costStars = 200)))
        assertTrue(s.perks.any { it.id == "p2" })
        s = applyOnDate(s, Engine.newAction("SET_PERK_ACTIVE").copy(itemId = "p2", flag = false))
        assertFalse(s.perks.first { it.id == "p2" }.active)
        s = applyOnDate(s, Engine.newAction("SET_SETTINGS").copy(patch = SettingsPatch(interestRate = 9, autoApproveTasks = true)))
        assertEquals(9, s.settings.interestRate)
        assertTrue(s.settings.autoApproveTasks)
        s = applyOnDate(s, Engine.newAction("SET_SETTINGS").copy(patch = SettingsPatch(interestRate = 99)))
        assertEquals(20, s.settings.interestRate)
    }

    @Test
    fun upsertKid_addsAndRenames() {
        var s = base()
        s = applyOnDate(s, Engine.newAction("UPSERT_KID").copy(kid = Kid(id = "k3", name = "Nanu", emoji = "🐸", colorIndex = 2)))
        assertEquals(3, s.kids.size)
        s = applyOnDate(s, Engine.newAction("UPSERT_KID").copy(kid = Kid(id = "k3", name = "Nanu2", emoji = "🐸", colorIndex = 2)))
        assertEquals(3, s.kids.size)
        assertEquals("Nanu2", s.kids.first { it.id == "k3" }.name)
    }

    @Test
    fun pinHash_matchesOnlyCorrectPin() {
        val salt = Pins.newSalt()
        val h = Pins.hash("1234", salt)
        assertTrue(Pins.matches("1234", h, salt))
        assertFalse(Pins.matches("9999", h, salt))
    }
}
