package com.lab.gharboard.ui.parent

import com.lab.gharboard.ui.ui
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.lab.gharboard.R
import com.lab.gharboard.core.Action
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.Kid
import com.lab.gharboard.core.SettingsPatch
import com.lab.gharboard.ui.AppHeader
import com.lab.gharboard.ui.EmojiBadge
import com.lab.gharboard.ui.EmojiPickerRow
import com.lab.gharboard.ui.GMuted
import com.lab.gharboard.ui.GPrimary
import com.lab.gharboard.ui.ValueFooter
import com.lab.gharboard.ui.kidColor

@Composable
fun InterestScreen(state: FamilyState, dispatch: (Action) -> Unit, onBack: () -> Unit) {
    val rate = state.settings.interestRate
    Column(Modifier.fillMaxSize()) {
        AppHeader(ui(R.string.ui_interest_rate_148), onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            Text(ui(R.string.ui_interest_is_credited_after_each_comple_159), style = MaterialTheme.typography.bodyMedium, color = GMuted)
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { dispatch(Engine.newAction("SET_SETTINGS").copy(patch = SettingsPatch(interestRate = (rate - 1).coerceAtLeast(0)))) }, enabled = rate > 0) { Text("−") }
                Text(rate.toString() + "%", style = MaterialTheme.typography.headlineMedium, color = GPrimary, modifier = Modifier.padding(horizontal = 18.dp))
                OutlinedButton(onClick = { dispatch(Engine.newAction("SET_SETTINGS").copy(patch = SettingsPatch(interestRate = (rate + 1).coerceAtMost(20)))) }, enabled = rate < 20) { Text("+") }
            }
            for (k in state.kids) {
                val bal = Engine.balance(state, k.id)
                Text(k.emoji + " " + k.name + ui(R.string.ui_savings_160) + bal + ui(R.string.ui_next_interest_161) + (Engine.weeklyInterest(bal, rate)) + "⭐", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.height(20.dp))
        }
        ValueFooter(state, null)
    }
}

@Composable
fun AutoApproveScreen(state: FamilyState, dispatch: (Action) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        AppHeader(ui(R.string.ui_automatic_approval_153), onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            Text(ui(R.string.ui_when_enabled_completing_a_task_credits_162), style = MaterialTheme.typography.bodySmall, color = GMuted)
            SwitchRow(ui(R.string.ui_automatically_approve_daily_tasks_163), state.settings.autoApproveTasks) { on -> dispatch(Engine.newAction("SET_SETTINGS").copy(patch = SettingsPatch(autoApproveTasks = on))) }
            SwitchRow(ui(R.string.ui_automatically_approve_special_tasks_164), state.settings.autoApproveMissions) { on -> dispatch(Engine.newAction("SET_SETTINGS").copy(patch = SettingsPatch(autoApproveMissions = on))) }
        }
        ValueFooter(state, null)
    }
}

@Composable
fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun ProfilesScreen(state: FamilyState, dispatch: (Action) -> Unit, onBack: () -> Unit) {
    var editing by remember { mutableStateOf<Kid?>(null) }
    var adding by remember { mutableStateOf(false) }
    val emojis = listOf("🐯", "🦁", "🐼", "🐸", "🦊", "🐰", "🦄", "🐧", "🐨", "🐵")
    Column(Modifier.fillMaxSize()) {
        AppHeader(ui(R.string.ui_profiles_165) + state.kids.size + "/4)", onBack = onBack) {
            if (state.kids.size < 4) TextButton(onClick = { adding = true }) { Text("➕") }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            for (k in state.kids) {
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { editing = k }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        EmojiBadge(k.emoji, 44.dp, kidColor(k.colorIndex).copy(alpha = 0.22f))
                        Spacer(Modifier.width(10.dp))
                        Text(k.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text("✏️")
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        ValueFooter(state, null)
    }
    val e = editing
    if (e != null) key(e.id) {
        KidEditDialog(e, emojis, onDismiss = { editing = null }, onSave = { k -> dispatch(Engine.newAction("UPSERT_KID").copy(kid = k)); editing = null })
    }
    if (adding) {
        KidEditDialog(Kid(id = Engine.newId("kid"), name = "", colorIndex = state.kids.size), emojis, onDismiss = { adding = false }, onSave = { k -> dispatch(Engine.newAction("UPSERT_KID").copy(kid = k)); adding = false })
    }
}

@Composable
fun KidEditDialog(initial: Kid, emojis: List<String>, onDismiss: () -> Unit, onSave: (Kid) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var emoji by remember { mutableStateOf(initial.emoji) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.name.isEmpty()) ui(R.string.ui_add_profile_166) else ui(R.string.ui_edit_profile_167)) },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(ui(R.string.ui_name_168)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                EmojiPickerRow(emojis, emoji) { emoji = it }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(initial.copy(name = name.trim(), emoji = emoji)) }, enabled = name.isNotBlank()) { Text(ui(R.string.ui_save_169)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(ui(R.string.ui_cancel_048)) } },
    )
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        AppHeader(ui(R.string.ui_about_157), onBack = onBack)
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.about_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodyLarge, color = GPrimary, modifier = Modifier.padding(top = 8.dp))
            Text(stringResource(R.string.about_summary), style = MaterialTheme.typography.bodyMedium, color = GMuted, modifier = Modifier.padding(top = 8.dp))
        }
    }
}
