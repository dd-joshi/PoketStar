package com.lab.gharboard.ui.parent

import com.lab.gharboard.ui.ui
import com.lab.gharboard.R
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lab.gharboard.core.Task
import com.lab.gharboard.ui.EmojiPickerRow
import com.lab.gharboard.ui.GDanger

@Composable
fun TaskEditDialog(initial: Task, onDismiss: () -> Unit, onSave: (Task) -> Unit, onArchive: (() -> Unit)?) {
    var title by remember { mutableStateOf(initial.title) }
    var emoji by remember { mutableStateOf(initial.emoji) }
    var stars by remember { mutableStateOf(initial.stars.toString()) }
    val emojis = listOf("🛏️", "📚", "📖", "🌱", "🧹", "🤝", "⏰", "🎒", "👟", "👔", "🍽️", "🧺", "🚰", "🧦", "🪥")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.title.isEmpty()) ui(R.string.ui_add_task_174) else ui(R.string.ui_edit_task_175)) },
        text = {
            Column {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(ui(R.string.ui_name_168)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                EmojiPickerRow(emojis, emoji) { emoji = it }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = stars, onValueChange = { v -> stars = v.filter { it.isDigit() }.take(2) }, label = { Text(ui(R.string.ui_points_176)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = { onSave(initial.copy(title = title.trim(), emoji = emoji, stars = (stars.toIntOrNull() ?: 1).coerceIn(0, 99))) }, enabled = title.isNotBlank()) { Text(ui(R.string.ui_save_169)) } },
        dismissButton = {
            Row {
                if (onArchive != null) TextButton(onClick = onArchive) { Text(ui(R.string.ui_archive_task_177), color = GDanger) }
                TextButton(onClick = onDismiss) { Text(ui(R.string.ui_cancel_048)) }
            }
        },
    )
}

@Composable
fun MysteryDialog(kidName: String, onDismiss: () -> Unit, onSave: (String, String, Int) -> Unit) {
    var title by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("🎁") }
    var stars by remember { mutableStateOf("10") }
    val emojis = listOf("🎁", "🌱", "🍳", "🧺", "🚰", "👟", "🗑️", "🚗", "🪴", "🧽", "📦", "🧊")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(kidName + ui(R.string.ui_special_task_today_178)) },
        text = {
            Column {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(ui(R.string.ui_task_name_179)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                EmojiPickerRow(emojis, emoji) { emoji = it }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = stars, onValueChange = { v -> stars = v.filter { it.isDigit() }.take(2) }, label = { Text(ui(R.string.ui_points_176)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = { onSave(title.trim(), emoji, (stars.toIntOrNull() ?: 10).coerceIn(0, 99)) }, enabled = title.isNotBlank()) { Text(ui(R.string.ui_save_task_180)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(ui(R.string.ui_cancel_048)) } },
    )
}