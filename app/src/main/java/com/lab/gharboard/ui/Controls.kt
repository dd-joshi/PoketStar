package com.lab.gharboard.ui

import com.lab.gharboard.ui.ui
import com.lab.gharboard.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lab.gharboard.GharBoardApp
import com.lab.gharboard.core.Pins
import kotlinx.coroutines.delay

@Composable
fun NumberPad(onDigit: (Char) -> Unit, onBackspace: () -> Unit, enabled: Boolean = true) {
    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("⌫", "0", ""))
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        for (row in rows) {
            Row {
                for (k in row) {
                    OutlinedButton(
                        onClick = { if (k == "⌫") onBackspace() else if (k.isNotEmpty()) onDigit(k[0]) },
                        enabled = enabled && k.isNotEmpty(),
                        modifier = Modifier.padding(4.dp).width(88.dp).height(56.dp),
                        contentPadding = PaddingValues(0.dp),
                    ) { Text(k, style = MaterialTheme.typography.titleLarge) }
                }
            }
        }
    }
}

@Composable
fun PinGate(app: GharBoardApp, title: String = ui(R.string.ui_parent_access_016), settings: com.lab.gharboard.core.Settings = app.kidsRepo.state.value.settings, onSuccess: () -> Unit, onCancel: () -> Unit) {
    var entry by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var fails by remember { mutableStateOf(0) }
    var lockUntil by remember { mutableStateOf(0L) }
    var tick by remember { mutableStateOf(System.currentTimeMillis()) }
    val locked = tick < lockUntil
    LaunchedEffect(lockUntil) {
        while (System.currentTimeMillis() < lockUntil) {
            tick = System.currentTimeMillis()
            delay(300)
        }
        tick = System.currentTimeMillis()
    }
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        AppHeader(title, onBack = onCancel)
        Spacer(Modifier.height(10.dp))
        Text(if (locked) ui(R.string.ui_try_again_in_017) + (((lockUntil - tick) / 1000) + 1) + "s" else ui(R.string.ui_enter_your_4_digit_pin_018), color = GMuted)
        Spacer(Modifier.height(10.dp))
        Row {
            repeat(4) { i ->
                Box(Modifier.padding(4.dp).size(46.dp).clip(RoundedCornerShape(10.dp)).background(GSoft), contentAlignment = Alignment.Center) {
                    Text(if (i < entry.length) "●" else "○", fontSize = 20.sp, color = if (i < entry.length) GPrimary else GPending)
                }
            }
        }
        if (message.isNotEmpty()) Text(com.lab.gharboard.ui.uiMessage(message), color = GDanger, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(12.dp))
        NumberPad(enabled = !locked, onBackspace = { if (entry.isNotEmpty()) entry = entry.dropLast(1) }, onDigit = { c ->
            if (!locked && entry.length < 4) {
                entry += c
                if (entry.length == 4) {
                    val s = settings
                    if (Pins.matches(entry, s.pinHash, s.pinSalt)) onSuccess()
                    else {
                        fails += 1
                        entry = ""
                        message = ui(R.string.ui_incorrect_pin_please_try_again_019)
                        if (fails >= 3) {
                            lockUntil = System.currentTimeMillis() + 30000L
                            message = ui(R.string.ui_too_many_attempts_try_again_in_30_seco_020)
                        }
                    }
                }
            }
        })
    }
}

@Composable
fun EmojiPickerRow(emojis: List<String>, selected: String, onPick: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 2.dp)) {
        for (e in emojis) {
            val bg = if (e == selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
            Box(Modifier.padding(2.dp).clip(CircleShape).background(bg).selectable(selected = e == selected, role = Role.RadioButton, onClick = { onPick(e) }).sizeIn(minWidth = 48.dp, minHeight = 48.dp), contentAlignment = Alignment.Center) {
                Text(e, fontSize = 22.sp)
            }
        }
    }
}
