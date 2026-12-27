package com.lab.gharboard.ui.kids

import com.lab.gharboard.ui.ui
import com.lab.gharboard.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import com.lab.gharboard.core.Dates
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.ItemStatus
import com.lab.gharboard.core.Task
import com.lab.gharboard.ui.GCoral
import com.lab.gharboard.ui.GMuted
import com.lab.gharboard.ui.GPending
import com.lab.gharboard.ui.GPrimary
import com.lab.gharboard.ui.GSuccess
import com.lab.gharboard.ui.GWaiting
import com.lab.gharboard.ui.GSoft

@Composable
fun WeekGrid(state: FamilyState, kidId: String, mondayKey: String) {
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    Column(Modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val labelWidth = (maxWidth * 0.34f).coerceIn(104.dp, 128.dp) * fontScale.coerceAtMost(1.5f)
            val tableWidth = maxOf(maxWidth, labelWidth + 28.dp * 7 * fontScale)
            val scrollable = tableWidth > maxWidth
            Column {
                if (scrollable) Text(ui(R.string.ui_scroll_to_view_all_days_077), style = MaterialTheme.typography.labelSmall, color = GMuted)
                Column(Modifier.horizontalScroll(rememberScrollState())) {
                    WeekGridTable(state, kidId, mondayKey, Modifier.width(tableWidth), labelWidth)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(ui(R.string.ui_weekly_total_078), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Text(Engine.weekEarned(state, kidId, mondayKey).toString() + " ⭐", style = MaterialTheme.typography.titleMedium, color = GPrimary)
        }
    }
}

@Composable
private fun WeekGridTable(state: FamilyState, kidId: String, mondayKey: String, modifier: Modifier, labelWidth: Dp) {
    val week = Dates.weekDates(mondayKey)
    val today = com.lab.gharboard.ui.rememberToday()
    val rowHeight = 44.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
    val dayLabels = listOf(ui(R.string.ui_mon_079), ui(R.string.ui_tue_080), ui(R.string.ui_wed_081), ui(R.string.ui_thu_082), ui(R.string.ui_fri_083), ui(R.string.ui_sat_084), ui(R.string.ui_sun_085))
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(labelWidth))
            for ((index, d) in week.withIndex()) {
                Column(Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                    .background(if (d == today) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(dayLabels[index], style = MaterialTheme.typography.labelSmall, color = if (d == today) GPrimary else GMuted)
                    Text(Dates.dateNum(d), style = MaterialTheme.typography.labelSmall, color = GMuted)
                }
            }
        }
        val weekTasks = state.tasks.filter { t ->
            t.kidId == kidId && (t.active || week.any { state.days[it]?.items?.containsKey(t.id) == true }) && Engine.createdOnOrBefore(t.createdAt, week.last())
        }
        for (t in weekTasks) {
            Row(Modifier.fillMaxWidth().heightIn(min = rowHeight).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t.emoji + " " + t.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(labelWidth).padding(end = 8.dp))
                for (d in week) {
                    val rec = state.days[d]
                    val scheduled = rec?.items?.containsKey(t.id) == true || (Engine.isScheduled(t, d) && Engine.createdOnOrBefore(t.createdAt, d))
                    val st = rec?.items?.get(t.id)?.status ?: ItemStatus.PENDING
                    var sym = "·"
                    var col: Color = GPending
                    if (!scheduled) { sym = "–"; col = GPending.copy(alpha = 0.5f) }
                    else if (rec?.paused == true) { sym = "🎉"; col = GWaiting }
                    else if (st == ItemStatus.APPROVED) { sym = "✓"; col = GSuccess }
                    else if (st == ItemStatus.REPORTED) { sym = "⏳"; col = GWaiting }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(sym, color = col, style = MaterialTheme.typography.titleSmall, fontSize = 13.sp)
                    }
                }
            }
            HorizontalDivider(color = GSoft)
        }
        val hasMission = week.any { state.days[it]?.mission?.get(kidId) != null }
        if (hasMission) {
            Row(Modifier.fillMaxWidth().heightIn(min = rowHeight).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(ui(R.string.ui_special_task_086), maxLines = 1, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(labelWidth))
                for (d in week) {
                    val rec = state.days[d]
                    val m = rec?.mission?.get(kidId)
                    var sym = "·"
                    var col: Color = GPending
                    if (rec?.paused == true) { sym = "🎉"; col = GWaiting }
                    else if (m != null) {
                        when {
                            m.item.status == ItemStatus.APPROVED -> { sym = "✓"; col = GSuccess }
                            m.item.status == ItemStatus.REPORTED -> { sym = "⏳"; col = GWaiting }
                            m.revealed -> { sym = "○"; col = GPending }
                            else -> { sym = "🎁"; col = GCoral }
                        }
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(sym, color = col, style = MaterialTheme.typography.titleSmall, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

