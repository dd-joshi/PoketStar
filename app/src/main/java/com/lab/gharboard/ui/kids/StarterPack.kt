package com.lab.gharboard.ui.kids

import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.Perk
import com.lab.gharboard.core.Task

object StarterPack {
    fun apply(state: FamilyState, nowMs: Long): FamilyState {
        var s = state
        val paper = listOf(
            Triple("Homework", "📚", 5),
            Triple("Reading", "📖", 7),
            Triple("Water plants", "🌱", 5),
            Triple("Clean room", "🧹", 2),
            Triple("No fighting", "🤝", 5),
            Triple("Back before 10:30", "⏰", 2),
            Triple("Bag and books", "🎒", 4),
            Triple("Shoes in rack", "👟", 2),
            Triple("School dress", "👔", 3),
        )
        for (k in s.kids) {
            for ((title, emoji, pts) in paper) {
                s = s.copy(tasks = s.tasks + Task(id = Engine.newId("tsk"), kidId = k.id, title = title, emoji = emoji, stars = pts, createdAt = nowMs))
            }
        }
        val perks = listOf(
            Perk(title = "Chocolate", emoji = "🍫", costStars = 50),
            Perk(title = "30 min extra screen time", emoji = "📺", costStars = 75),
            Perk(title = "રવિવારનું ડિનર તારી પસંદનું", emoji = "🍕", costStars = 100),
            Perk(title = "New ball", emoji = "⚽", costStars = 150),
            Perk(title = "Movie + popcorn night", emoji = "🎬", costStars = 200),
            Perk(title = "Papa cycle trip", emoji = "🚲", costStars = 250),
        )
        for (p in perks) s = s.copy(perks = s.perks + p.copy(id = Engine.newId("perk")))
        return s.copy(rev = s.rev + 1)
    }
}