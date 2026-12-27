package com.lab.gharboard.ui.parent

import com.lab.gharboard.ui.localizedMonthLabel
import com.lab.gharboard.ui.localizedDayLabel
import com.lab.gharboard.ui.ui
import com.lab.gharboard.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lab.gharboard.core.Action
import com.lab.gharboard.core.Dates
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.ItemState
import com.lab.gharboard.core.ItemStatus
import com.lab.gharboard.ui.AppHeader
import com.lab.gharboard.ui.EmojiBadge
import com.lab.gharboard.ui.GDanger
import com.lab.gharboard.ui.GMuted
import com.lab.gharboard.ui.GPapa
import com.lab.gharboard.ui.GPending
import com.lab.gharboard.ui.GSoft
import com.lab.gharboard.ui.GSuccess
import com.lab.gharboard.ui.GWaiting
import com.lab.gharboard.ui.SectionTitle
import com.lab.gharboard.ui.ValueFooter
import com.lab.gharboard.ui.rememberToday

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileDayScreen(state: FamilyState, kidId: String, dispatch: (Action) -> Unit, onBack: () -> Unit, onTaskUpdate: () -> Unit) {
    val kid = state.kids.find { it.id == kidId } ?: return
    val today = rememberToday()
    val rec = state.days[today]
    val tasks = Engine.tasksForDay(state, kidId, today)
    val mission = rec?.mission?.get(kidId)
    val requests = Engine.pendingRequests(state, kidId)
    val paused = rec?.paused == true
    val desired = remember(kidId, today) { mutableStateMapOf<String, Boolean>() }

    fun initial(item: ItemState) = item.status != ItemStatus.PENDING
    val initialItems = HashMap<String, ItemState>()
    for (t in tasks) initialItems[t.id] = rec?.items?.get(t.id) ?: ItemState()
    if (mission != null) initialItems["mission"] = mission.item
    fun checked(key: String) = desired[key] ?: initial(initialItems[key] ?: ItemState())
    fun plannedAction(key: String, item: ItemState): String? {
        if (paused) return null
        if (item.status == ItemStatus.APPROVED) return null
        val want = desired[key] ?: (item.status != ItemStatus.PENDING)
        return when {
            item.status == ItemStatus.REPORTED && want -> "APPROVE_ITEM"
            item.status == ItemStatus.REPORTED && !want -> "REVERT_ITEM"
            item.status == ItemStatus.PENDING && want -> "APPROVE_ITEM"
            else -> null
        }
    }
    val changeCount = initialItems.keys.count { plannedAction(it, initialItems[it] ?: ItemState()) != null }

    fun submit() {
        for (key in initialItems.keys) {
            val act = plannedAction(key, initialItems[key] ?: ItemState()) ?: continue
            dispatch(Engine.newAction(act).copy(date = today, kidId = kidId, itemId = key))
        }
        desired.clear()
    }

    Column(Modifier.fillMaxSize()) {
        AppHeader(ui(R.string.ui_activity_review_129) + kid.emoji + " " + kid.name, onBack = onBack, tint = GPapa) {
            TextButton(onClick = onTaskUpdate, modifier = Modifier.testTag("manage-tasks")) { Text("⚙️", fontSize = 18.sp) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(localizedDayLabel(today) + " · " + localizedMonthLabel(today), style = MaterialTheme.typography.bodySmall, color = GMuted, modifier = Modifier.weight(1f))
                Text(ui(R.string.ui_pause_today_130), style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.width(6.dp))
                Switch(checked = paused, onCheckedChange = { on -> dispatch(Engine.newAction(if (on) "PAUSE_DAY" else "UNPAUSE_DAY").copy(date = today)) })
            }
            if (paused) {
                Card(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    Text(ui(R.string.ui_today_s_activity_is_paused_131), modifier = Modifier.padding(16.dp), color = GMuted)
                }
            } else {
                for (t in tasks) {
                    val item = rec?.items?.get(t.id) ?: ItemState()
                    PapaCheckRow(kid.name, t.emoji, t.title, item, t.stars, checked = checked(t.id), locked = item.status == ItemStatus.APPROVED) {
                        desired[t.id] = !checked(t.id)
                    }
                }
                if (mission != null) {
                    SectionTitle(ui(R.string.ui_today_s_special_task_132))
                    PapaCheckRow(kid.name, mission.emoji, mission.title, mission.item, mission.stars, checked = checked("mission"), locked = mission.item.status == ItemStatus.APPROVED) {
                        desired["mission"] = !checked("mission")
                    }
                    if (mission.item.status != ItemStatus.APPROVED) {
                        Text(ui(R.string.ui_remove_task_133), style = MaterialTheme.typography.labelLarge, color = GDanger, modifier = Modifier.clickable { dispatch(Engine.newAction("CLEAR_MYSTERY").copy(date = today, kidId = kidId)) }.padding(8.dp))
                    }
                }
            }
            if (requests.isNotEmpty()) {
                SectionTitle(ui(R.string.ui_reward_requests_134) + requests.size + ")")
                for (r in requests) {
                    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text(r.perkEmoji + " " + r.perkTitle + " · 🎫 " + r.costStars + " · " + r.date, style = MaterialTheme.typography.bodyMedium)
                            FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { dispatch(Engine.newAction("APPROVE_REDEMPTION").copy(date = today, itemId = r.id)) }) { Text(ui(R.string.ui_approve_135) + r.costStars + ui(R.string.ui__136)) }
                                OutlinedButton(onClick = { dispatch(Engine.newAction("CANCEL_REDEMPTION").copy(itemId = r.id)) }) { Text(ui(R.string.ui_cancel_048)) }
                            }
                        }
                    }
                }
            }
            SectionTitle(ui(R.string.ui_bonus_points_137))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(ui(R.string.ui_bonus_138), style = MaterialTheme.typography.labelLarge)
                for (b in listOf(1, 2, 3)) OutlinedButton(onClick = { dispatch(Engine.newAction("GIVE_BONUS").copy(date = today, kidId = kidId, number = b)) }, modifier = Modifier.padding(start = 6.dp)) { Text("+" + b + "⭐") }
            }
            Spacer(Modifier.height(70.dp))
        }
        Surface(color = GSoft, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(10.dp)) {
                if (changeCount > 0) Text(changeCount.toString() + ui(R.string.ui_changes_to_save_139), style = MaterialTheme.typography.labelMedium, color = GWaiting)
                Button(onClick = { submit() }, enabled = changeCount > 0, modifier = Modifier.fillMaxWidth().testTag("save-review")) { Text(ui(R.string.ui_save_review_140) + changeCount + ")") }
            }
        }
        ValueFooter(state, kidId)
    }
}

@Composable
fun PapaCheckRow(kidName: String, emoji: String, title: String, item: ItemState, stars: Int, checked: Boolean, locked: Boolean, onClick: () -> Unit) {
    val bg = when {
        locked || checked -> Color(0xFFE7F4E5)
        else -> MaterialTheme.colorScheme.surface
    }
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).toggleable(value = checked, enabled = !locked, role = Role.Checkbox, onValueChange = { onClick() }), colors = CardDefaults.cardColors(containerColor = bg)) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (checked) "☑" else "☐", fontSize = 22.sp, color = if (checked) GSuccess else GPending)
            Spacer(Modifier.width(8.dp))
            EmojiBadge(emoji, 36.dp)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                when (item.status) {
                    ItemStatus.REPORTED -> Text("⏳ " + kidName + ui(R.string.ui_reported_this_task_141), style = MaterialTheme.typography.labelSmall, color = GWaiting)
                    ItemStatus.APPROVED -> Text(ui(R.string.ui_approved_008) + (item.starsAwarded + item.bonusStars) + "⭐", style = MaterialTheme.typography.labelSmall, color = GSuccess)
                    ItemStatus.PENDING -> { }
                }
            }
            if (stars > 0) Text("+" + stars + "⭐", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelMedium)
        }
    }
}
