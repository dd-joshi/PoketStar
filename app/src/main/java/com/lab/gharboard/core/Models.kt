package com.lab.gharboard.core

enum class ItemStatus { PENDING, REPORTED, APPROVED }

enum class LedgerKind { TASK, MISSION, BONUS, PERK, REFUND, INTEREST, ADJUST }

data class Kid(
    val id: String = "",
    val name: String = "",
    val emoji: String = "🐯",
    val colorIndex: Int = 0,
)

data class Task(
    val id: String = "",
    val kidId: String = "",
    val title: String = "",
    val emoji: String = "🛏️",
    val stars: Int = 1,
    val weekdays: List<Boolean> = listOf(true, true, true, true, true, true, true),
    val active: Boolean = true,
    val createdAt: Long = 0L,
    val graduatedOn: String = "",
)

data class ItemState(
    val status: ItemStatus = ItemStatus.PENDING,
    val reportedAt: Long = 0L,
    val approvedAt: Long = 0L,
    val bonusStars: Int = 0,
    val starsAwarded: Int = 0,
)

data class Mission(
    val title: String = "",
    val emoji: String = "🎁",
    val stars: Int = 5,
    val revealed: Boolean = false,
    val item: ItemState = ItemState(),
)

data class DayRecord(
    val date: String = "",
    val paused: Boolean = false,
    val items: Map<String, ItemState> = emptyMap(),
    val mission: Map<String, Mission> = emptyMap(),
)
