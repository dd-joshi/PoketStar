package com.lab.gharboard.ui.parent

import com.lab.gharboard.ui.ui
import com.lab.gharboard.R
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
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.sp
import com.lab.gharboard.core.Action
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.Perk
import com.lab.gharboard.ui.AppHeader
import com.lab.gharboard.ui.EmojiBadge
import com.lab.gharboard.ui.EmojiPickerRow
import com.lab.gharboard.ui.ValueFooter

@Composable
fun ShopAdminScreen(state: FamilyState, dispatch: (Action) -> Unit, onBack: () -> Unit) {
    var editing by remember { mutableStateOf<Perk?>(null) }
    var adding by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        AppHeader(ui(R.string.ui_reward_store_041), onBack = onBack) { TextButton(onClick = { adding = true }) { Text("➕", fontSize = 18.sp) } }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            for (p in state.perks) {
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    EmojiBadge(p.emoji, 36.dp)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.title + if (!p.active) ui(R.string.ui_inactive_170) else "", style = MaterialTheme.typography.titleSmall)
                        Text("🎫 " + p.costStars, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                    Switch(checked = p.active, onCheckedChange = { on -> dispatch(Engine.newAction("SET_PERK_ACTIVE").copy(itemId = p.id, flag = on)) })
                    TextButton(onClick = { editing = p }) { Text("✏️") }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        ValueFooter(state, null)
    }
    val e = editing
    if (e != null) key(e.id) {
        PerkEditDialog(e, onDismiss = { editing = null }, onSave = { p -> dispatch(Engine.newAction("UPSERT_PERK").copy(perk = p)); editing = null })
    }
    if (adding) {
        PerkEditDialog(Perk(id = Engine.newId("perk"), title = "", costStars = 50), onDismiss = { adding = false }, onSave = { p -> dispatch(Engine.newAction("UPSERT_PERK").copy(perk = p)); adding = false })
    }
}

@Composable
fun PerkEditDialog(initial: Perk, onDismiss: () -> Unit, onSave: (Perk) -> Unit) {
    var title by remember { mutableStateOf(initial.title) }
    var emoji by remember { mutableStateOf(initial.emoji) }
    var cost by remember { mutableStateOf(initial.costStars.toString()) }
    val emojis = listOf("🍿", "🍫", "🍕", "🎬", "🌙", "🚲", "🎮", "🧁", "🏞️", "🎨", "⚽", "🛍️", "📺")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.title.isEmpty()) ui(R.string.ui_add_reward_171) else ui(R.string.ui_edit_reward_172)) },
        text = {
            Column {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(ui(R.string.ui_name_168)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                EmojiPickerRow(emojis, emoji) { emoji = it }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = cost, onValueChange = { v -> cost = v.filter { it.isDigit() }.take(4) }, label = { Text(ui(R.string.ui_point_cost_173)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = { onSave(initial.copy(title = title.trim(), emoji = emoji, costStars = (cost.toIntOrNull() ?: 50).coerceIn(1, 9999))) }, enabled = title.isNotBlank()) { Text(ui(R.string.ui_save_169)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(ui(R.string.ui_cancel_048)) } },
    )
}