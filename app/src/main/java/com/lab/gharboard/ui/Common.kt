package com.lab.gharboard.ui

import com.lab.gharboard.ui.ui
import com.lab.gharboard.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lab.gharboard.core.Dates
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.ItemState
import com.lab.gharboard.core.ItemStatus
import kotlinx.coroutines.delay

@Composable
fun rememberToday(): String {
    val date by produceState(Dates.today()) {
        while (true) {
            value = Dates.today()
            delay(30_000)
        }
    }
    return date
}

@Composable
fun EmojiBadge(emoji: String, size: Dp = 44.dp, bg: Color = GSoft) {
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Text(emoji, fontSize = (size.value * 0.48f).sp)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
}

@Composable
fun AppHeader(title: String, onBack: (() -> Unit)? = null, tint: Color = MaterialTheme.colorScheme.onBackground, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) TextButton(onClick = onBack) { Text(ui(R.string.ui_back_005)) }
        Text(title, style = MaterialTheme.typography.titleLarge, color = tint, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        actions()
    }
}

@Composable
fun StatusLabel(item: ItemState, showStars: Boolean) {
    val text: String
    val color: Color
    when (item.status) {
        ItemStatus.PENDING -> { text = ui(R.string.ui_pending_006); color = GPending }
        ItemStatus.REPORTED -> { text = ui(R.string.ui_awaiting_review_007); color = GWaiting }
        ItemStatus.APPROVED -> {
            val total = item.starsAwarded + item.bonusStars
            text = if (showStars && total > 0) ui(R.string.ui_approved_008) + total + "⭐" else ui(R.string.ui_approved_009)
            color = GSuccess
        }
    }
    Text(text, color = color, style = MaterialTheme.typography.labelMedium)
}

@Composable
fun ValueFooter(state: FamilyState, kidId: String?) {
    val today = rememberToday()
    val week = if (kidId != null) Engine.weekEarned(state, kidId, today) else state.kids.sumOf { Engine.weekEarned(state, it.id, today) }
    val bal = if (kidId != null) Engine.balance(state, kidId) else state.kids.sumOf { Engine.balance(state, it.id) }
    val interest = if (kidId != null) Engine.interestTotal(state, kidId) else state.kids.sumOf { Engine.interestTotal(state, it.id) }
    Surface(color = Color(0xFFFFF3DC), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((label, value) in listOf(ui(R.string.ui_this_week_010) to ui(R.string.ui_week_pts_011, week), ui(R.string.ui_savings_012) to ui(R.string.ui_bal_013, bal), ui(R.string.ui_total_interest_014) to ui(R.string.ui_interest_015, interest))) {
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = GMuted)
                    Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = GInk)
                }
            }
        }
    }
}
