package com.lab.gharboard

import com.lab.gharboard.core.Action
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.ItemStatus
import com.lab.gharboard.core.Kid
import com.lab.gharboard.core.Perk
import com.lab.gharboard.core.Settings
import com.lab.gharboard.core.Task
import org.junit.Assert.assertEquals
import org.junit.Test

class EngineTest {
    private fun applyOnDate(state: FamilyState, action: com.lab.gharboard.core.Action): FamilyState =
        Engine.apply(state, action, todayKey = action.date.ifEmpty { d })

    private fun toggleOnDate(state: FamilyState, date: String, taskId: String, nowMs: Long): FamilyState =
        Engine.toggleTask(state, date, taskId, nowMs, todayKey = date)

    private val d = "2026-12-26"

    private fun base(): FamilyState {
        val k1 = Kid(id = "k1", name = "Aarav", emoji = "🐯", colorIndex = 0)
        val k2 = Kid(id = "k2", name = "Diya", emoji = "🐼", colorIndex = 1)
        val t1 = Task(id = "t1", kidId = "k1", title = "Homework", stars = 5, createdAt = 1L)
        val t2 = Task(id = "t2", kidId = "k1", title = "Reading", stars = 7, createdAt = 1L)
        val t3 = Task(id = "t3", kidId = "k2", title = "Clean room", stars = 2, createdAt = 1L)
        return FamilyState(
            kids = listOf(k1, k2),
            tasks = listOf(t1, t2, t3),
            perks = listOf(Perk(id = "p1", title = "Chocolate", emoji = "🍫", costStars = 50)),
            settings = Settings(interestRate = 5),
        )
    }

    private fun approve(kidId: String, itemId: String, bonus: Int = 0): Action =
        Engine.newAction("APPROVE_ITEM").copy(date = d, kidId = kidId, itemId = itemId, number = bonus)

    @Test
    fun taskLifecycle_reportThenApproveCredits() {
        var s = Engine.ensureDay(base(), d)
        s = toggleOnDate(s, d, "t1", 100L)
        assertEquals(ItemStatus.REPORTED, s.days[d]!!.items["t1"]!!.status)
        assertEquals(0, Engine.balance(s, "k1"))
        s = applyOnDate(s, approve("k1", "t1"))
        assertEquals(ItemStatus.APPROVED, s.days[d]!!.items["t1"]!!.status)
        assertEquals(5, Engine.balance(s, "k1"))
    }

    @Test
    fun kidCanUnReportBeforeApproval() {
        var s = Engine.ensureDay(base(), d)
        s = toggleOnDate(s, d, "t1", 100L)
        s = toggleOnDate(s, d, "t1", 200L)
        assertEquals(ItemStatus.PENDING, s.days[d]!!.items["t1"]!!.status)
        assertEquals(0, Engine.balance(s, "k1"))
    }

    @Test
    fun approvedTaskIsLockedForKid() {
        var s = Engine.ensureDay(base(), d)
        s = toggleOnDate(s, d, "t1", 100L)
        s = applyOnDate(s, approve("k1", "t1"))
        val before = Engine.balance(s, "k1")
        s = toggleOnDate(s, d, "t1", 300L)
        assertEquals(ItemStatus.APPROVED, s.days[d]!!.items["t1"]!!.status)
        assertEquals(before, Engine.balance(s, "k1"))
    }

    @Test
    fun revertItem_silentlyBackToPending() {
        var s = Engine.ensureDay(base(), d)
        s = toggleOnDate(s, d, "t1", 100L)
        s = applyOnDate(s, Engine.newAction("REVERT_ITEM").copy(date = d, kidId = "k1", itemId = "t1"))
        assertEquals(ItemStatus.PENDING, s.days[d]!!.items["t1"]!!.status)
        assertEquals(0, Engine.balance(s, "k1"))
    }

    @Test
    fun revertItem_doesNothingOnApproved() {
        var s = Engine.ensureDay(base(), d)
        s = toggleOnDate(s, d, "t1", 100L)
        s = applyOnDate(s, approve("k1", "t1"))
        s = applyOnDate(s, Engine.newAction("REVERT_ITEM").copy(date = d, kidId = "k1", itemId = "t1"))
        assertEquals(ItemStatus.APPROVED, s.days[d]!!.items["t1"]!!.status)
        assertEquals(5, Engine.balance(s, "k1"))
    }

    @Test
    fun approveWithBonus_addsBoth() {
        var s = Engine.ensureDay(base(), d)
        s = toggleOnDate(s, d, "t1", 100L)
        s = applyOnDate(s, approve("k1", "t1", bonus = 2))
        assertEquals(7, Engine.balance(s, "k1"))
    }

    @Test
    fun approveByPapaWithoutKidTick_credits() {
        var s = Engine.ensureDay(base(), d)
        s = applyOnDate(s, approve("k1", "t1"))
        assertEquals(ItemStatus.APPROVED, s.days[d]!!.items["t1"]!!.status)
        assertEquals(5, Engine.balance(s, "k1"))
    }

    @Test
    fun duplicateApproval_neverDoubleCredits() {
        var s = Engine.ensureDay(base(), d)
        s = toggleOnDate(s, d, "t1", 100L)
        val a = approve("k1", "t1")
        s = applyOnDate(s, a)
        s = applyOnDate(s, a)
        s = applyOnDate(s, approve("k1", "t1"))
        assertEquals(5, Engine.balance(s, "k1"))
        assertEquals(1, s.ledger.size)
    }

    @Test
    fun autoApproveTasks_creditsInstantly() {
        val st = base().copy(settings = Settings(autoApproveTasks = true))
        var s = Engine.ensureDay(st, d)
        s = toggleOnDate(s, d, "t1", 100L)
        assertEquals(ItemStatus.APPROVED, s.days[d]!!.items["t1"]!!.status)
        assertEquals(5, Engine.balance(s, "k1"))
    }

    @Test
    fun giveBonus_addsStars() {
        var s = Engine.ensureDay(base(), d)
        s = applyOnDate(s, Engine.newAction("GIVE_BONUS").copy(date = d, kidId = "k2", number = 3))
        assertEquals(3, Engine.balance(s, "k2"))
    }

    @Test
    fun weekEarned_countsOnlyCurrentMonSunWeek() {
        var s = Engine.ensureDay(base(), d)
        s = applyOnDate(s, Engine.newAction("GIVE_BONUS").copy(date = "2026-12-20", kidId = "k1", number = 9))
        s = applyOnDate(s, Engine.newAction("GIVE_BONUS").copy(date = "2026-12-21", kidId = "k1", number = 4))
        s = applyOnDate(s, Engine.newAction("GIVE_BONUS").copy(date = d, kidId = "k1", number = 2))
        assertEquals(6, Engine.weekEarned(s, "k1", d))
    }
}