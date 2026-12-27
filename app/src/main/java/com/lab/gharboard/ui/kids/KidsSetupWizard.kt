package com.lab.gharboard.ui.kids

import com.lab.gharboard.ui.ui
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.lab.gharboard.R
import com.lab.gharboard.GharBoardApp
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.Kid
import com.lab.gharboard.core.Pins
import com.lab.gharboard.ui.EmojiBadge
import com.lab.gharboard.ui.GDanger
import com.lab.gharboard.ui.GMuted
import com.lab.gharboard.ui.SectionTitle
import com.lab.gharboard.ui.kidColor

@Composable
fun KidsSetupWizard(app: GharBoardApp) {
    val emojis = listOf("🐯", "🦁", "🐼", "🐸", "🦊", "🐰", "🦄", "🐧", "🐨", "🐵")
    var names by remember { mutableStateOf(listOf("", "")) }
    var emojisSel by remember { mutableStateOf(listOf(emojis[0], emojis[2])) }
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var starter by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }

    fun save() {
        val clean = names.map { it.trim() }
        when {
            clean.any { it.isEmpty() } -> error = ui(R.string.ui_enter_a_name_for_every_profile_049)
            pin1.length != 4 -> error = ui(R.string.ui_the_pin_must_contain_4_digits_050)
            pin1 != pin2 -> error = ui(R.string.ui_the_pin_entries_do_not_match_051)
            else -> {
                val salt = Pins.newSalt()
                val now = Engine.now()
                app.kidsRepo.update { st ->
                    var s = st.copy(
                        kids = clean.mapIndexed { i, n -> Kid(id = Engine.newId("kid"), name = n, emoji = emojisSel.getOrElse(i) { "🐯" }, colorIndex = i) },
                        settings = st.settings.copy(pinHash = Pins.hash(pin1, salt), pinSalt = salt, pairCode = Pins.newPairCode()),
                    )
                    if (starter) s = StarterPack.apply(s, now)
                    s
                }
                app.startLanListener()
            }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
        Text(stringResource(R.string.kids_setup_title), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(ui(R.string.ui_add_up_to_four_profiles_use_the_icon_b_052), style = MaterialTheme.typography.bodySmall, color = GMuted)
        com.lab.gharboard.ui.LanguageButton()
        for (i in names.indices) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                EmojiBadge(emojisSel[i], 44.dp, kidColor(i).copy(alpha = 0.25f))
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = names[i],
                    onValueChange = { v -> names = names.mapIndexed { idx, old -> if (idx == i) v else old } },
                    label = { Text(ui(R.string.ui_profile_053) + (i + 1) + ui(R.string.ui_name_054)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = {
                    val cur = emojis.indexOf(emojisSel[i])
                    emojisSel = emojisSel.mapIndexed { idx, old -> if (idx == i) emojis[(cur + 1) % emojis.size] else old }
                }) { Text("🔄") }
            }
        }
        if (names.size < 4) TextButton(onClick = {
            val ni = names.size
            names = names + ""
            emojisSel = emojisSel + emojis[ni % emojis.size]
        }) { Text(ui(R.string.ui_add_profile_055) + names.size + "/4)") }
        SectionTitle(ui(R.string.ui_parent_pin_056))
        OutlinedTextField(value = pin1, onValueChange = { pin1 = it.filter { c -> c.isDigit() }.take(4) }, label = { Text(ui(R.string.ui_create_a_4_digit_pin_057)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = pin2, onValueChange = { pin2 = it.filter { c -> c.isDigit() }.take(4) }, label = { Text(ui(R.string.ui_confirm_pin_058)) }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = starter, onCheckedChange = { starter = it })
            Spacer(Modifier.width(8.dp))
            Text(ui(R.string.ui_add_the_starter_tasks_and_rewards_you__059), style = MaterialTheme.typography.bodySmall)
        }
        if (error.isNotEmpty()) Text(com.lab.gharboard.ui.uiMessage(error), color = GDanger, modifier = Modifier.padding(top = 8.dp))
        Button(onClick = { save() }, modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) { Text(ui(R.string.ui_complete_setup_060), style = MaterialTheme.typography.titleMedium) }
        Spacer(Modifier.height(24.dp))
    }
}
