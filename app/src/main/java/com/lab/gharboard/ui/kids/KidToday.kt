package com.lab.gharboard.ui.kids

import com.lab.gharboard.ui.ui
import com.lab.gharboard.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import com.lab.gharboard.GharBoardApp
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.Action
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.ItemState
import com.lab.gharboard.core.ItemStatus
import com.lab.gharboard.core.Kid
import com.lab.gharboard.ui.EmojiBadge
import com.lab.gharboard.ui.GCoral
import com.lab.gharboard.ui.GMuted
import com.lab.gharboard.ui.GPrimary
import com.lab.gharboard.ui.GSuccess
import com.lab.gharboard.ui.GSoft
import com.lab.gharboard.ui.SectionTitle

@Composable
fun KidTodayTab(app: GharBoardApp, state: FamilyState, kid: Kid, today: String, dispatch: (Action) -> Unit = { app.kidsRepo.apply(it) }) {
    val rec = state.days[today]
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
        if (rec?.paused == true) {
            Card(Modifier.fillMaxWidth().padding(top = 20.dp)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(ui(R.string.ui_activity_paused_today_061), style = MaterialTheme.typography.headlineSmall)
                    Text(ui(R.string.ui_today_s_tasks_are_paused_062), color = GMuted)
                }
            }
            return@Column
        }
        SectionTitle(ui(R.string.ui_today_s_tasks_063))
        val tasks = Engine.tasksForDay(state, kid.id, today)
        if (tasks.isEmpty()) Text(ui(R.string.ui_no_tasks_scheduled_today_064), color = GMuted)
        for (t in tasks) {
            val item = rec?.items?.get(t.id) ?: ItemState()
            KidTaskRow(t.emoji, t.title, item, t.stars) {
                dispatch(Engine.newAction("SET_CHILD_ITEM").copy(date = today, kidId = kid.id, itemId = t.id, flag = item.status == ItemStatus.PENDING))
            }
        }
        val m = rec?.mission?.get(kid.id)
        if (m != null) {
            SectionTitle(ui(R.string.ui_special_task_065))
            if (!m.revealed) {
                Card(modifier = Modifier.fillMaxWidth().clickable { dispatch(Engine.newAction("REVEAL_MISSION").copy(date = today, kidId = kid.id)) }) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🎁", fontSize = 38.sp)
                        Text(ui(R.string.ui_view_task_066), style = MaterialTheme.typography.titleLarge, color = GCoral)
                        Text(ui(R.string.ui_today_s_special_task_067), style = MaterialTheme.typography.bodySmall, color = GMuted)
                    }
                }
            } else {
                KidTaskRow(m.emoji, m.title, m.item, m.stars) {
                    dispatch(Engine.newAction("SET_CHILD_ITEM").copy(date = today, kidId = kid.id, itemId = "mission", flag = m.item.status == ItemStatus.PENDING))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun KidTaskRow(emoji: String, title: String, item: ItemState, stars: Int, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val marked = item.status != ItemStatus.PENDING
    val reportedInk = Color(0xFF704600)
    val statusColor = when (item.status) {
        ItemStatus.PENDING -> GPrimary
        ItemStatus.REPORTED -> reportedInk
        ItemStatus.APPROVED -> GSuccess
    }
    val bg = when (item.status) {
        ItemStatus.APPROVED -> Color(0xFFE7F4E5)
        ItemStatus.REPORTED -> Color(0xFFFFE08A)
        ItemStatus.PENDING -> MaterialTheme.colorScheme.surface
    }
    val description = when (item.status) {
        ItemStatus.PENDING -> ui(R.string.ui_pending_tap_when_the_task_is_complete_068)
        ItemStatus.REPORTED -> ui(R.string.ui_completed_awaiting_parent_approval_tap_069)
        ItemStatus.APPROVED -> ui(R.string.ui_approved_by_a_parent_070)
    }
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(MaterialTheme.shapes.medium)
            .toggleable(value = marked, enabled = item.status != ItemStatus.APPROVED, role = Role.Checkbox, onValueChange = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }).semantics { stateDescription = description },
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(if (marked) 2.dp else 1.dp, if (marked) statusColor else GSoft),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(emoji, 42.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                when (item.status) {
                    ItemStatus.PENDING -> Text(ui(R.string.ui_finished_tap_to_mark_complete_071), style = MaterialTheme.typography.labelMedium, color = GPrimary)
                    ItemStatus.REPORTED -> {
                        Text(ui(R.string.ui_completed_072), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = reportedInk)
                        Text(ui(R.string.ui_awaiting_parent_approval_073), style = MaterialTheme.typography.labelSmall, color = reportedInk)
                    }
                    ItemStatus.APPROVED -> {
                        val total = item.starsAwarded + item.bonusStars
                        Text(if (total > 0) ui(R.string.ui_approved_total_074, total) else ui(R.string.ui_approved_075), style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold, color = GSuccess)
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.width(52.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Checkbox(checked = marked, onCheckedChange = null,
                    modifier = Modifier.padding(vertical = 4.dp).clearAndSetSemantics { },
                    colors = CheckboxDefaults.colors(checkedColor = statusColor, uncheckedColor = GPrimary, checkmarkColor = Color.White))
                if (stars > 0 && item.status != ItemStatus.APPROVED) {
                    Text(ui(R.string.ui_stars_076, stars), style = MaterialTheme.typography.labelMedium, color = statusColor)
                }
            }
        }
    }
}
