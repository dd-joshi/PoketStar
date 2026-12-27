package com.lab.gharboard.ui.parent

import com.lab.gharboard.ui.localizedDayLabel
import com.lab.gharboard.ui.ui
import com.lab.gharboard.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lab.gharboard.core.Action
import com.lab.gharboard.core.Dates
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.ItemStatus
import com.lab.gharboard.core.Mission
import com.lab.gharboard.core.Task
import com.lab.gharboard.ui.AppHeader
import com.lab.gharboard.ui.EmojiBadge
import com.lab.gharboard.ui.GDanger
import com.lab.gharboard.ui.GMuted
import com.lab.gharboard.ui.GPending
import com.lab.gharboard.ui.SectionTitle
import com.lab.gharboard.ui.rememberToday

@Composable
fun TaskUpdateScreen(state: FamilyState, kidId: String, dispatch: (Action) -> Unit, onBack: () -> Unit) {
    val kid = state.kids.find { it.id == kidId } ?: return
    val today = rememberToday()
    val tasks = state.tasks.filter { it.kidId == kidId && it.active }
    var editing by remember { mutableStateOf<Task?>(null) }
    var adding by remember { mutableStateOf(false) }
    var mysteryDialog by remember { mutableStateOf(false) }
    val rec = state.days[today]
    val mission = rec?.mission?.get(kidId)
    val dayNames = listOf(ui(R.string.ui_mon_079), ui(R.string.ui_tue_080), ui(R.string.ui_wed_081), ui(R.string.ui_thu_082), ui(R.string.ui_fri_083), ui(R.string.ui_sat_084), ui(R.string.ui_sun_085))

    Column(Modifier.fillMaxSize()) {
        AppHeader(kid.emoji + " " + kid.name + ui(R.string.ui_task_management_181), onBack = onBack) {
            TextButton(onClick = { adding = true }) { Text("➕", fontSize = 18.sp) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            for (t in tasks) {
                Column(Modifier.padding(vertical = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmojiBadge(t.emoji, 36.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(t.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        Text(t.stars.toString() + "⭐", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = { editing = t }) { Text("✏️") }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        for (i in 0..6) {
                            val on = t.weekdays.getOrNull(i) ?: true
                            val bg = if (on) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            val col = if (on) MaterialTheme.colorScheme.onPrimaryContainer else GPending
                            Box(Modifier.padding(end = 3.dp).clip(RoundedCornerShape(8.dp)).background(bg).toggleable(value = on, role = Role.Checkbox, onValueChange = {
                                dispatch(Engine.newAction("SET_TASK_DAY").copy(itemId = t.id, number = i, flag = !on))
                            }).semantics { contentDescription = t.title + ", " + localizedDayLabel(Dates.addDays(Dates.weekStart(today), i.toLong())) }.sizeIn(minWidth = 48.dp, minHeight = 48.dp), contentAlignment = Alignment.Center) { Text(dayNames[i], color = col, style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }
            if (tasks.isEmpty()) Text(ui(R.string.ui_no_tasks_available_select_add_to_creat_182), color = GMuted)
            SectionTitle(ui(R.string.ui_special_task_183))
            if (mission != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(ui(R.string.ui_today_184) + mission.emoji + " " + mission.title + " +" + mission.stars + "⭐", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    if (mission.item.status != ItemStatus.APPROVED) TextButton(onClick = { dispatch(Engine.newAction("CLEAR_MYSTERY").copy(date = today, kidId = kidId)) }) { Text("✖", color = GDanger) }
                }
            }
            Button(onClick = { mysteryDialog = true }) { Text(ui(R.string.ui_add_special_task_185)) }
            val recents = LinkedHashMap<String, Mission>()
            for (d in state.days.keys.sortedDescending()) {
                val m = state.days[d]?.mission?.get(kidId) ?: continue
                if (!recents.containsKey(m.title)) recents[m.title] = m
            }
            val recentsList = recents.values.take(6)
            if (recentsList.isNotEmpty()) {
                Text(ui(R.string.ui_recent_tasks_186), style = MaterialTheme.typography.labelMedium, color = GMuted, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    for (m in recentsList) OutlinedButton(onClick = {
                        dispatch(Engine.newAction("SET_MYSTERY").copy(date = today, kidId = kidId, text = m.title, emoji = m.emoji, number = m.stars))
                    }, modifier = Modifier.padding(end = 6.dp)) { Text(m.emoji + " " + m.title) }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    val e = editing
    if (e != null) key(e.id) {
        TaskEditDialog(e, onDismiss = { editing = null }, onSave = { t -> dispatch(Engine.newAction("UPSERT_TASK").copy(task = t)); editing = null }, onArchive = { dispatch(Engine.newAction("ARCHIVE_TASK").copy(itemId = e.id)); editing = null })
    }
    if (adding) {
        TaskEditDialog(Task(kidId = kidId, id = Engine.newId("tsk"), createdAt = Engine.now()), onDismiss = { adding = false }, onSave = { t -> dispatch(Engine.newAction("UPSERT_TASK").copy(task = t)); adding = false }, onArchive = null)
    }
    if (mysteryDialog) {
        MysteryDialog(kid.name, onDismiss = { mysteryDialog = false }, onSave = { title, emoji, stars ->
            dispatch(Engine.newAction("SET_MYSTERY").copy(date = today, kidId = kidId, text = title, emoji = emoji, number = stars))
            mysteryDialog = false
        })
    }
}
