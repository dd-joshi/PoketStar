package com.lab.gharboard.sync

import com.lab.gharboard.core.*
import java.net.InetAddress

/** Sync preconditions. Points and task rules remain in Engine. */
object SyncPolicy {
    private val types = setOf("APPROVE_ITEM", "REVERT_ITEM", "GIVE_BONUS", "APPROVE_REDEMPTION", "CANCEL_REDEMPTION",
        "UPSERT_TASK", "ARCHIVE_TASK", "SET_TASK_DAY", "GRADUATE_TASK", "UPSERT_PERK", "SET_PERK_ACTIVE",
        "SET_MYSTERY", "CLEAR_MYSTERY", "PAUSE_DAY", "UNPAUSE_DAY", "SET_SETTINGS", "UPSERT_KID", "SET_CHILD_ITEM", "REVEAL_MISSION", "REQUEST_PERK")
    private val datedTypes = setOf("APPROVE_ITEM", "REVERT_ITEM", "GIVE_BONUS", "SET_MYSTERY", "CLEAR_MYSTERY", "PAUSE_DAY", "UNPAUSE_DAY", "GRADUATE_TASK", "SET_CHILD_ITEM", "REVEAL_MISSION")

    fun key(a: Action): String? = when (a.type) {
        "UPSERT_TASK" -> a.task?.id?.takeIf { it.isNotBlank() }?.let { "task:$it" }
        "ARCHIVE_TASK", "SET_TASK_DAY", "GRADUATE_TASK" -> "task:${a.itemId}"
        "UPSERT_PERK" -> a.perk?.id?.takeIf { it.isNotBlank() }?.let { "perk:$it" }
        "SET_PERK_ACTIVE", "REQUEST_PERK" -> "perk:${a.itemId}"
        "UPSERT_KID" -> a.kid?.id?.takeIf { it.isNotBlank() }?.let { "kid:$it" }
        "SET_SETTINGS" -> "settings"
        else -> null
    }

    fun prepare(state: FamilyState, a: Action): Action = key(a)?.let {
        if (a.expectedSyncVersion < 0) a.copy(expectedSyncVersion = state.syncVersions[it] ?: 0L) else a
    } ?: a

    private fun entities(s: FamilyState): Map<String, Any> = buildMap {
        s.tasks.forEach { put("task:${it.id}", it) }
        s.perks.forEach { put("perk:${it.id}", it) }
        s.kids.forEach { put("kid:${it.id}", it) }
        put("settings", SettingsPatch(s.settings.autoApproveTasks, s.settings.autoApproveMissions, s.settings.interestRate))
    }

    fun track(before: FamilyState, next: FamilyState): FamilyState {
        val a = entities(before); val b = entities(next)
        val changed = (a.keys + b.keys).filter { a[it] != b[it] }
        if (changed.isEmpty()) return next
        val versions = next.syncVersions.toMutableMap()
        changed.forEach { key ->
            val previous = before.syncVersions[key] ?: 0L
            if ((versions[key] ?: 0L) <= previous) versions[key] = previous + 1L
        }
        return next.copy(syncVersions = versions)
    }

    fun rejection(state: FamilyState, a: Action, today: String = Dates.today()): String? {
        if (a.actionId in state.recentActionIds) return null
        if (a.type in datedTypes && a.date.isNotEmpty() && a.date != today) return "PAST_DAY"
        val key = key(a)
        if (key != null && a.expectedSyncVersion != (state.syncVersions[key] ?: 0L)) return "STALE_EDIT"
        return null
    }

    fun apply(state: FamilyState, a: Action, today: String = Dates.today()): FamilyState {
        if (a.actionId in state.recentActionIds) return state
        if (rejection(state, a, today) != null) return state.copy(recentActionIds = state.recentActionIds + a.actionId, rev = state.rev + 1)
        return track(state, Engine.apply(state, a, today))
    }

    fun valid(payload: SyncPayload): Boolean = runCatching {
        payload.protocolVersion == SYNC_PROTOCOL && payload.schemaVersion == SYNC_SCHEMA &&
            payload.kind in setOf("PAIR", "SYNC") && payload.deviceId.matches(Regex("[A-Za-z0-9._:-]{1,160}")) &&
            payload.deviceName.length <= 160 && payload.token.length <= 160 && payload.pairCode.length <= 6 &&
            (payload.kind != "PAIR" || payload.actions.isEmpty()) && payload.actions.size <= MAX_SYNC_ACTIONS && payload.actions.all { a ->
                a.actionId.isNotBlank() && a.actionId.length <= 160 && a.type in types && a.kidId.length <= 160 && a.itemId.length <= 160 &&
                    (a.date.isEmpty() || runCatching { java.time.LocalDate.parse(a.date) }.isSuccess) &&
                    (key(a) == null || a.expectedSyncVersion >= 0L) &&
                    (a.type != "UPSERT_TASK" || a.task?.let { it.id.isNotBlank() && it.weekdays.size == 7 } == true) &&
                    (a.type != "UPSERT_PERK" || a.perk?.id?.isNotBlank() == true) &&
                    (a.type != "UPSERT_KID" || a.kid?.id?.isNotBlank() == true)
            }
    }.getOrDefault(false)

    fun validState(state: FamilyState): Boolean = runCatching {
        val ids = state.kids.map { it.id }.toSet()
        state.schema == SYNC_SCHEMA && state.kids.size in 1..4 && ids.size == state.kids.size &&
            state.kids.all { it.id.isNotBlank() && it.name.isNotBlank() && it.emoji.isNotEmpty() } &&
            state.tasks.all { it.id.isNotBlank() && it.kidId in ids && it.title.isNotBlank() && it.emoji.isNotEmpty() && it.weekdays.size == 7 && (it.weekdays as List<*>).all { day -> day is Boolean } } &&
            state.tasks.distinctBy { it.id }.size == state.tasks.size && state.perks.all { it.id.isNotBlank() && it.title.isNotBlank() && it.emoji.isNotEmpty() && it.costStars > 0 } &&
            state.perks.distinctBy { it.id }.size == state.perks.size &&
            state.ledger.all { it.id.isNotBlank() && it.kidId in ids && it.note.length <= MAX_REQUEST_BYTES && it.kind in LedgerKind.entries && runCatching { java.time.LocalDate.parse(it.date) }.isSuccess } &&
            state.ledger.distinctBy { it.id }.size == state.ledger.size &&
            state.redemptions.all { it.id.isNotBlank() && it.kidId in ids && it.perkId.isNotBlank() && it.perkTitle.isNotBlank() && it.perkEmoji.isNotEmpty() && it.costStars > 0 && runCatching { java.time.LocalDate.parse(it.date) }.isSuccess } &&
            state.redemptions.distinctBy { it.id }.size == state.redemptions.size &&
            state.days.all { (date, day) -> date == day.date && runCatching { java.time.LocalDate.parse(date) }.isSuccess &&
                day.items.values.all { it.status in ItemStatus.entries } && day.mission.all { (id, mission) -> id in ids && mission.title.isNotBlank() && mission.emoji.isNotEmpty() && mission.item.status in ItemStatus.entries } } &&
            state.settings.interestRate in 0..20 && state.settings.pinHash.length <= MAX_REQUEST_BYTES && state.settings.pinSalt.length <= MAX_REQUEST_BYTES &&
            state.settings.syncToken.length <= 160 && state.settings.pairedDeviceId.length <= 160 && state.settings.pairCode.length <= 6 &&
            (state.settings.lastInterestWeek.isEmpty() || runCatching { java.time.LocalDate.parse(state.settings.lastInterestWeek) }.isSuccess) &&
            state.recentActionIds.all { it.isNotBlank() && it.length <= 160 } && state.syncVersions.values.all { it >= 0L } &&
            state.kids.all { kid ->
                val balance = state.ledger.filter { it.kidId == kid.id }.sumOf { it.delta.toLong() }
                val holds = state.redemptions.filter { it.kidId == kid.id && !it.delivered }.sumOf { it.costStars.toLong() }
                balance in 0..Int.MAX_VALUE.toLong() && holds in 0..balance
            }
    }.getOrDefault(false)

    fun lanAddress(address: InetAddress): Boolean = address.isLoopbackAddress || address.isSiteLocalAddress || address.isLinkLocalAddress ||
        (address.address.size == 16 && (address.address[0].toInt() and 0xfe) == 0xfc)

    fun literalLanHost(host: String): Boolean = host.isNotBlank() &&
        (host.matches(Regex("[0-9.]+")) || host.contains(':')) && runCatching { lanAddress(InetAddress.getByName(host)) }.getOrDefault(false)
}

class PairingGuard {
    private var failures = 0
    private var blockedUntil = 0L
    fun blocked(now: Long): Boolean {
        if (now >= blockedUntil) { failures = 0; blockedUntil = 0L }
        return now < blockedUntil
    }
    fun failure(now: Long) {
        if (blockedUntil == 0L) blockedUntil = now + 60_000L
        failures++
        if (failures < 6) return
        blockedUntil = maxOf(blockedUntil, now + 60_000L)
    }
    fun allow(now: Long): Boolean = !blocked(now) || failures < 6
    fun clear() { failures = 0; blockedUntil = 0L }
}
