package com.lab.gharboard.core

import java.time.LocalDate
import java.util.UUID

object Engine {

    fun newId(prefix: String): String = prefix + "-" + UUID.randomUUID().toString().take(8)

    fun now(): Long = System.currentTimeMillis()

    fun newAction(type: String): Action = Action(actionId = "act-" + UUID.randomUUID().toString(), type = type)

    fun taskWeekdaysAll(): List<Boolean> = listOf(true, true, true, true, true, true, true)

    // ---------- helpers ----------

    private fun FamilyState.withRecord(date: String, rec: DayRecord): FamilyState =
        copy(days = days + (date to rec))

    private fun FamilyState.record(date: String): DayRecord = days[date] ?: DayRecord(date = date)

    private fun addLedger(state: FamilyState, kidId: String, date: String, ts: Long, delta: Int, note: String, kind: LedgerKind): FamilyState {
        if (delta == 0) return state
        val e = LedgerEntry(id = newId("led"), kidId = kidId, date = date, ts = ts, delta = delta, note = note, kind = kind)
        return state.copy(ledger = state.ledger + e)
    }

    // ---------- day record ----------

    fun ensureDay(state: FamilyState, date: String): FamilyState {
        if (state.days.containsKey(date)) return state
        return state.copy(days = state.days + (date to DayRecord(date = date)))
    }

    // ---------- kid (local master) ops ----------

    fun toggleTask(state: FamilyState, date: String, taskId: String, nowMs: Long, todayKey: String = Dates.today()): FamilyState {
        if (date != todayKey) return state
        val rec = state.days[date] ?: return state
        if (rec.paused) return state
        val task = state.tasks.find { it.id == taskId } ?: return state
        if (!task.active || !isScheduled(task, date) || !createdOnOrBefore(task.createdAt, date)) return state
        val cur = rec.items[taskId] ?: ItemState()
        return when (cur.status) {
            ItemStatus.PENDING -> {
                val auto = state.settings.autoApproveTasks
                val item = if (auto) ItemState(ItemStatus.APPROVED, reportedAt = nowMs, approvedAt = nowMs, starsAwarded = task.stars)
                           else ItemState(ItemStatus.REPORTED, reportedAt = nowMs)
                var st = state.withRecord(date, rec.copy(items = rec.items + (taskId to item)))
                if (auto) st = addLedger(st, task.kidId, date, nowMs, task.stars, "કામ: " + task.title, LedgerKind.TASK)
                st
            }
            ItemStatus.REPORTED -> state.withRecord(date, rec.copy(items = rec.items + (taskId to ItemState())))
            ItemStatus.APPROVED -> state
        }
    }

    fun revealMission(state: FamilyState, date: String, kidId: String, todayKey: String = Dates.today()): FamilyState {
        if (date != todayKey) return state
        val rec = state.days[date] ?: return state
        val m = rec.mission[kidId] ?: return state
        if (m.revealed) return state
        return state.withRecord(date, rec.copy(mission = rec.mission + (kidId to m.copy(revealed = true))))
    }
    fun toggleMission(state: FamilyState, date: String, kidId: String, nowMs: Long, todayKey: String = Dates.today()): FamilyState {
        if (date != todayKey) return state
        val rec = state.days[date] ?: return state
        if (rec.paused) return state
        val m = rec.mission[kidId] ?: return state
        if (!m.revealed) return state
        return when (m.item.status) {
            ItemStatus.PENDING -> {
                val auto = state.settings.autoApproveMissions
                val item = if (auto) ItemState(ItemStatus.APPROVED, reportedAt = nowMs, approvedAt = nowMs, starsAwarded = m.stars)
                           else ItemState(ItemStatus.REPORTED, reportedAt = nowMs)
                var st = state.withRecord(date, rec.copy(mission = rec.mission + (kidId to m.copy(item = item))))
                if (auto) st = addLedger(st, kidId, date, nowMs, m.stars, "🎁 " + m.title, LedgerKind.MISSION)
                st
            }
            ItemStatus.REPORTED -> state.withRecord(date, rec.copy(mission = rec.mission + (kidId to m.copy(item = ItemState()))))
            ItemStatus.APPROVED -> state
        }
    }

    fun requestPerk(state: FamilyState, kidId: String, perkId: String, dateKey: String, nowMs: Long, redemptionId: String = newId("red")): FamilyState {
        val perk = state.perks.find { it.id == perkId && it.active && it.costStars > 0 } ?: return state
        if (state.kids.none { it.id == kidId }) return state
        if (state.redemptions.any { it.id == redemptionId }) return state
        if (state.redemptions.any { it.kidId == kidId && it.perkId == perkId && !it.delivered }) return state
        if (available(state, kidId) < perk.costStars) return state
        val r = Redemption(id = redemptionId, perkId = perk.id, perkTitle = perk.title, perkEmoji = perk.emoji,
            kidId = kidId, date = dateKey, costStars = perk.costStars, delivered = false, createdAt = nowMs)
        return state.copy(redemptions = state.redemptions + r)
    }

    fun cancelRedemption(state: FamilyState, redemptionId: String): FamilyState {
        val r = state.redemptions.find { it.id == redemptionId } ?: return state
        if (r.delivered) return state
        return state.copy(redemptions = state.redemptions - r)
    }
    // ---------- queries ----------

    fun isScheduled(task: Task, date: String): Boolean = task.weekdays.getOrNull(Dates.dayIndex(date)) ?: true

    fun createdOnOrBefore(createdAt: Long, date: String): Boolean =
        createdAt <= 0L || !Dates.dateOf(createdAt).isAfter(LocalDate.parse(date))

    fun tasksForDay(state: FamilyState, kidId: String, date: String): List<Task> =
        state.tasks.filter { it.kidId == kidId && it.active && isScheduled(it, date) && createdOnOrBefore(it.createdAt, date) }

    fun balance(state: FamilyState, kidId: String): Int = state.ledger.filter { it.kidId == kidId }.sumOf { it.delta }

    fun holds(state: FamilyState, kidId: String): Int =
        state.redemptions.filter { it.kidId == kidId && !it.delivered }.sumOf { it.costStars }

    fun available(state: FamilyState, kidId: String): Int = balance(state, kidId) - holds(state, kidId)

    fun weekEarned(state: FamilyState, kidId: String, dateKey: String): Int {
        val w = Dates.weekDates(dateKey).toSet()
        return state.ledger.filter { it.kidId == kidId && it.date in w && it.delta > 0 }.sumOf { it.delta }
    }

    fun interestTotal(state: FamilyState, kidId: String): Int =
        state.ledger.filter { it.kidId == kidId && it.kind == LedgerKind.INTEREST }.sumOf { it.delta }

    fun dayDone(state: FamilyState, date: String, kidId: String): Boolean {
        val rec = state.days[date] ?: return false
        if (rec.paused) return false
        val tasks = tasksForDay(state, kidId, date)
        if (tasks.isEmpty()) return false
        return tasks.all { (rec.items[it.id]?.status ?: ItemStatus.PENDING) != ItemStatus.PENDING }
    }

    fun weekDoneCount(state: FamilyState, dateKey: String, kidId: String): Int =
        Dates.weekDates(dateKey).count { dayDone(state, it, kidId) }

    fun perkEligible(state: FamilyState, kidId: String, perk: Perk): Boolean =
        perk.active && perk.costStars > 0 && state.kids.any { it.id == kidId } &&
            state.redemptions.none { it.kidId == kidId && it.perkId == perk.id && !it.delivered } &&
            available(state, kidId) >= perk.costStars

    fun pendingRequests(state: FamilyState, kidId: String): List<Redemption> =
        state.redemptions.filter { it.kidId == kidId && !it.delivered }

    fun graduationSuggestions(state: FamilyState, todayKey: String): List<Task> {
        val today = LocalDate.parse(todayKey)
        return state.tasks.filter { t ->
            t.active && t.graduatedOn.isEmpty() &&
                (t.createdAt <= 0L || !Dates.dateOf(t.createdAt).plusDays(21).isAfter(today)) &&
                run {
                    var done = 0
                    var recorded = 0
                    for (i in 1..21) {
                        val d = today.minusDays(i.toLong()).toString()
                        val rec = state.days[d] ?: continue
                        if (rec.paused || !isScheduled(t, d)) continue
                        recorded++
                        if (rec.items[t.id]?.status == ItemStatus.APPROVED) done++
                    }
                    recorded >= 14 && done * 100 >= recorded * 80
                }
        }
    }
    // ---------- interest (lazy, weekly Sunday close) ----------

    fun applyDueInterest(state: FamilyState, todayKey: String): FamilyState {
        val rate = state.settings.interestRate.coerceIn(0, 20)
        if (state.kids.isEmpty()) return state
        val monday = LocalDate.parse(Dates.weekStart(todayKey))
        val lastSunday = monday.minusDays(1)
        val lastDone = state.settings.lastInterestWeek
        // A migrated or restored state may not have a checkpoint. Start at the
        // first ledger week so reopening after several weeks catches every close.
        val firstDate = state.ledger.minOfOrNull { it.date }
        var s: LocalDate = if (lastDone.isEmpty()) {
            if (firstDate == null) lastSunday else LocalDate.parse(Dates.weekStart(firstDate)).plusDays(6)
        } else LocalDate.parse(lastDone).plusWeeks(1)
        if (s.isAfter(lastSunday)) return state
        var st = state
        val ts = now()
        while (!s.isAfter(lastSunday)) {
            val sk = s.toString()
            for (kid in st.kids) {
                val bal = st.ledger.filter { it.kidId == kid.id && it.date <= sk }.sumOf { it.delta }
                if (bal > 0) {
                    val interest = weeklyInterest(bal, rate)
                    if (interest > 0) st = addLedger(st, kid.id, sk, ts, interest, "વ્યાજ " + rate + "%", LedgerKind.INTEREST)
                }
            }
            s = s.plusWeeks(1)
        }
        return st.copy(settings = st.settings.copy(lastInterestWeek = lastSunday.toString()), rev = st.rev + 1)
    }

    // ---------- parent -> master actions ----------

    fun weeklyInterest(balance: Int, rate: Int): Int =
        (balance.coerceAtLeast(0).toLong() * rate.coerceIn(0, 20) / 100).toInt()

    private fun setChildItem(state: FamilyState, a: Action): FamilyState {
        if (state.kids.none { it.id == a.kidId }) return state
        val rec = state.days[a.date]
        val current = if (a.itemId == "mission") {
            val mission = rec?.mission?.get(a.kidId) ?: return state
            if (!mission.revealed) return state
            mission.item
        } else {
            val task = state.tasks.find { it.id == a.itemId && it.kidId == a.kidId } ?: return state
            if (!task.active || !isScheduled(task, a.date) || !createdOnOrBefore(task.createdAt, a.date)) return state
            rec?.items?.get(a.itemId) ?: ItemState()
        }
        if (rec?.paused == true || current.status == ItemStatus.APPROVED || (current.status == ItemStatus.REPORTED) == a.flag) return state
        val ready = ensureDay(state, a.date)
        return if (a.itemId == "mission") toggleMission(ready, a.date, a.kidId, now(), a.date)
               else toggleTask(ready, a.date, a.itemId, now(), a.date)
    }

    fun apply(state: FamilyState, a: Action, todayKey: String = Dates.today()): FamilyState {
        if (a.actionId.isNotEmpty() && state.recentActionIds.contains(a.actionId)) return state
        val dailyEdit = a.type in setOf("APPROVE_ITEM", "REVERT_ITEM", "GIVE_BONUS", "SET_MYSTERY", "CLEAR_MYSTERY", "PAUSE_DAY", "UNPAUSE_DAY", "GRADUATE_TASK", "SET_CHILD_ITEM", "REVEAL_MISSION")
        val dated = a.copy(date = if (a.type in setOf("APPROVE_REDEMPTION", "REQUEST_PERK")) todayKey else a.date.ifEmpty { todayKey })
        val next = if (dailyEdit && dated.date != todayKey) state else applyInner(state, dated)
        // Keep acknowledgements across a lost response, including batches >100.
        val ids = if (a.actionId.isEmpty()) next.recentActionIds else next.recentActionIds + a.actionId
        return next.copy(rev = state.rev + 1, recentActionIds = ids)
    }

    private fun applyInner(state: FamilyState, a: Action): FamilyState = when (a.type) {
        "SET_CHILD_ITEM" -> setChildItem(state, a)
        "REVEAL_MISSION" -> revealMission(state, a.date, a.kidId, a.date)
        "REQUEST_PERK" -> requestPerk(state, a.kidId, a.itemId, a.date, now(), "red-" + a.actionId)
        "APPROVE_ITEM" -> approveItem(state, a.date, a.kidId, a.itemId, a.number.coerceIn(0, 99), now())
        "REVERT_ITEM" -> revertItem(state, a.date, a.itemId, a.kidId)
        "GIVE_BONUS" -> if (state.kids.none { it.id == a.kidId }) state else addLedger(state, a.kidId, a.date, now(), a.number.coerceIn(1, 9999), a.text.ifEmpty { "Caught being good ⭐" }, LedgerKind.BONUS)
        "APPROVE_REDEMPTION" -> approveRedemption(state, a.itemId, a.date, now())
        "CANCEL_REDEMPTION" -> cancelRedemption(state, a.itemId)
        "UPSERT_TASK" -> upsertTask(state, a.task)
        "ARCHIVE_TASK" -> state.copy(tasks = state.tasks.map { if (it.id == a.itemId) it.copy(active = false) else it })
        "SET_TASK_DAY" -> setTaskDay(state, a.itemId, a.number, a.flag)
        "GRADUATE_TASK" -> state.copy(tasks = state.tasks.map { if (it.id == a.itemId) it.copy(active = false, graduatedOn = a.date.ifEmpty { Dates.today() }) else it })
        "UPSERT_PERK" -> upsertPerk(state, a.perk)
        "SET_PERK_ACTIVE" -> state.copy(perks = state.perks.map { if (it.id == a.itemId) it.copy(active = a.flag) else it })
        "SET_MYSTERY" -> setMystery(state, a.date.ifEmpty { Dates.today() }, a.kidId, a.text.trim(), a.emoji, a.number)
        "CLEAR_MYSTERY" -> clearMystery(state, a.date.ifEmpty { Dates.today() }, a.kidId)
        "PAUSE_DAY" -> setPaused(state, a.date, true)
        "UNPAUSE_DAY" -> setPaused(state, a.date, false)
        "SET_SETTINGS" -> applyPatch(state, a.patch)
        "UPSERT_KID" -> upsertKid(state, a.kid)
        else -> state
    }
    private fun approveItem(state: FamilyState, date: String, kidId: String, itemId: String, bonus: Int, nowMs: Long): FamilyState {
        if (state.kids.none { it.id == kidId }) return state
        val rec = state.record(date)
        if (rec.paused) return state
        if (itemId == "mission") {
            val m = rec.mission[kidId] ?: return state
            if (m.item.status == ItemStatus.APPROVED) return state
            val item = m.item.copy(status = ItemStatus.APPROVED, approvedAt = nowMs, bonusStars = bonus, starsAwarded = m.stars)
            val st = state.withRecord(date, rec.copy(mission = rec.mission + (kidId to m.copy(item = item))))
            return addLedger(st, kidId, date, nowMs, m.stars + bonus, "🎁 " + m.title, LedgerKind.MISSION)
        }
        val task = state.tasks.find { it.id == itemId } ?: return state
        if (task.kidId != kidId || !task.active || !isScheduled(task, date) || !createdOnOrBefore(task.createdAt, date)) return state
        val cur = rec.items[itemId] ?: ItemState()
        if (cur.status == ItemStatus.APPROVED) return state
        val item = cur.copy(status = ItemStatus.APPROVED, approvedAt = nowMs, bonusStars = bonus, starsAwarded = task.stars)
        val st = state.withRecord(date, rec.copy(items = rec.items + (itemId to item)))
        return addLedger(st, task.kidId, date, nowMs, task.stars + bonus, "કામ: " + task.title, LedgerKind.TASK)
    }

    private fun revertItem(state: FamilyState, date: String, itemId: String, kidId: String): FamilyState {
        val rec = state.days[date] ?: return state
        if (itemId == "mission") {
            val m = rec.mission[kidId] ?: return state
            if (m.item.status != ItemStatus.REPORTED) return state
            return state.withRecord(date, rec.copy(mission = rec.mission + (kidId to m.copy(item = ItemState()))))
        }
        if (state.tasks.none { it.id == itemId && it.kidId == kidId }) return state
        val cur = rec.items[itemId] ?: return state
        if (cur.status != ItemStatus.REPORTED) return state
        return state.withRecord(date, rec.copy(items = rec.items + (itemId to ItemState())))
    }

    private fun approveRedemption(state: FamilyState, redemptionId: String, dateKey: String, nowMs: Long): FamilyState {
        val r = state.redemptions.find { it.id == redemptionId } ?: return state
        if (r.delivered || r.costStars <= 0) return state
        if (balance(state, r.kidId) < r.costStars) return state
        val st = state.copy(redemptions = state.redemptions.map { if (it.id == redemptionId) it.copy(delivered = true) else it })
        return addLedger(st, r.kidId, dateKey, nowMs, -r.costStars, "ઇનામ: " + r.perkTitle, LedgerKind.PERK)
    }
    private fun upsertTask(state: FamilyState, t: Task?): FamilyState {
        if (t == null || t.title.isBlank() || state.kids.none { it.id == t.kidId }) return state
        val existing = state.tasks.find { it.id == t.id }
        val e = when {
            t.id.isEmpty() -> t.copy(id = newId("tsk"), createdAt = if (t.createdAt > 0L) t.createdAt else now())
            existing != null -> t.copy(kidId = existing.kidId, createdAt = existing.createdAt)
            t.createdAt <= 0L -> t.copy(createdAt = now())
            else -> t
        }
        val valid = e.copy(title = e.title.trim(), stars = e.stars.coerceIn(0, 99), weekdays = List(7) { e.weekdays.getOrNull(it) ?: true })
        return if (existing != null) state.copy(tasks = state.tasks.map { if (it.id == valid.id) valid else it })
               else state.copy(tasks = state.tasks + valid)
    }

    private fun setTaskDay(state: FamilyState, taskId: String, dayIndex: Int, value: Boolean): FamilyState {
        if (dayIndex !in 0..6) return state
        return state.copy(tasks = state.tasks.map { t ->
            if (t.id != taskId) t
            else t.copy(weekdays = List(7) { i -> if (i == dayIndex) value else (t.weekdays.getOrNull(i) ?: true) })
        })
    }

    private fun upsertPerk(state: FamilyState, p: Perk?): FamilyState {
        if (p == null || p.title.isBlank()) return state
        val e = p.copy(id = p.id.ifEmpty { newId("perk") }, title = p.title.trim(), costStars = p.costStars.coerceIn(1, 9999))
        return if (state.perks.any { it.id == e.id }) state.copy(perks = state.perks.map { if (it.id == e.id) e else it })
               else state.copy(perks = state.perks + e)
    }

    private fun setMystery(state: FamilyState, date: String, kidId: String, title: String, emoji: String, stars: Int): FamilyState {
        if (title.isEmpty() || state.kids.none { it.id == kidId }) return state
        val rec = state.record(date)
        val existing = rec.mission[kidId]
        if (existing != null && existing.item.status == ItemStatus.APPROVED) return state
        val m = Mission(title = title, emoji = emoji.ifEmpty { "🎁" }, stars = stars.coerceIn(0, 99), revealed = false)
        return state.withRecord(date, rec.copy(mission = rec.mission + (kidId to m)))
    }

    private fun clearMystery(state: FamilyState, date: String, kidId: String): FamilyState {
        val rec = state.days[date] ?: return state
        val m = rec.mission[kidId] ?: return state
        if (m.item.status == ItemStatus.APPROVED) return state
        return state.withRecord(date, rec.copy(mission = rec.mission - kidId))
    }

    private fun setPaused(state: FamilyState, date: String, paused: Boolean): FamilyState {
        val rec = state.record(date)
        return state.withRecord(date, rec.copy(paused = paused))
    }

    private fun applyPatch(state: FamilyState, p: SettingsPatch?): FamilyState {
        if (p == null) return state
        val s = state.settings
        return state.copy(settings = s.copy(
            autoApproveTasks = p.autoApproveTasks ?: s.autoApproveTasks,
            autoApproveMissions = p.autoApproveMissions ?: s.autoApproveMissions,
            interestRate = (p.interestRate ?: s.interestRate).coerceIn(0, 20),
        ))
    }

    private fun upsertKid(state: FamilyState, k: Kid?): FamilyState {
        if (k == null || k.name.isBlank()) return state
        if (state.kids.none { it.id == k.id } && state.kids.size >= 4) return state
        val e = k.copy(id = k.id.ifEmpty { newId("kid") }, name = k.name.trim())
        return if (state.kids.any { it.id == e.id }) state.copy(kids = state.kids.map { if (it.id == e.id) e else it })
               else state.copy(kids = state.kids + e)
    }
}
