package com.lab.gharboard.core

data class Perk(
    val id: String = "",
    val title: String = "",
    val emoji: String = "🍿",
    val costStars: Int = 50,
    val active: Boolean = true,
)

data class Redemption(
    val id: String = "",
    val perkId: String = "",
    val perkTitle: String = "",
    val perkEmoji: String = "🍿",
    val kidId: String = "",
    val date: String = "",
    val costStars: Int = 0,
    val delivered: Boolean = false,
    val createdAt: Long = 0L,
)

data class LedgerEntry(
    val id: String = "",
    val kidId: String = "",
    val date: String = "",
    val ts: Long = 0L,
    val delta: Int = 0,
    val note: String = "",
    val kind: LedgerKind = LedgerKind.TASK,
)

data class Settings(
    val pinHash: String = "",
    val pinSalt: String = "",
    val autoApproveTasks: Boolean = false,
    val autoApproveMissions: Boolean = false,
    val interestRate: Int = 5,
    val syncToken: String = "",
    val pairCode: String = "",
    val lastInterestWeek: String = "",
    val pairCodeExpiresAt: Long = 0L,
    val pairedDeviceId: String = "",
)

data class SettingsPatch(
    val autoApproveTasks: Boolean? = null,
    val autoApproveMissions: Boolean? = null,
    val interestRate: Int? = null,
)

data class Action(
    val actionId: String = "",
    val type: String = "",
    val date: String = "",
    val kidId: String = "",
    val itemId: String = "",
    val text: String = "",
    val emoji: String = "",
    val number: Int = 0,
    val flag: Boolean = false,
    val task: Task? = null,
    val perk: Perk? = null,
    val kid: Kid? = null,
    val patch: SettingsPatch? = null,
    val expectedSyncVersion: Long = -1L,
)

data class FamilyState(
    val schema: Int = 1,
    val kids: List<Kid> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val perks: List<Perk> = emptyList(),
    val days: Map<String, DayRecord> = emptyMap(),
    val ledger: List<LedgerEntry> = emptyList(),
    val redemptions: List<Redemption> = emptyList(),
    val settings: Settings = Settings(),
    val rev: Long = 0L,
    val recentActionIds: List<String> = emptyList(),
    val syncVersions: Map<String, Long> = emptyMap(),
)
