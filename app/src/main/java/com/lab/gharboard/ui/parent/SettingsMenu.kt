package com.lab.gharboard.ui.parent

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.ui.AppHeader
import com.lab.gharboard.ui.GMuted
import com.lab.gharboard.ui.GPending
import com.lab.gharboard.ui.GPrimary
import com.lab.gharboard.ui.ValueFooter

@Composable
fun SettingsMenuScreen(
    state: FamilyState,
    localMode: Boolean,
    pairCode: String,
    onRegenerateCode: (() -> Unit)?,
    onOpenPair: () -> Unit,
    onOpen: (String) -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        AppHeader(ui(R.string.ui_settings_142), onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            if (localMode) {
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(ui(R.string.ui_pairing_code_143), style = MaterialTheme.typography.titleSmall)
                            Text(ui(R.string.ui_enter_this_code_on_the_parent_device_c_144), style = MaterialTheme.typography.bodySmall, color = GMuted)
                        }
                        Text(pairCode, style = MaterialTheme.typography.titleLarge, color = GPrimary)
                    }
                }
                if (onRegenerateCode != null) TextButton(onClick = onRegenerateCode) { Text(ui(R.string.ui_generate_pairing_code_145)) }
            } else {
                MenuRow(ui(R.string.ui_connect_children_s_device_146), ui(R.string.ui_pair_a_device_or_sync_recent_changes_147)) { onOpenPair() }
            }
            MenuRow(ui(R.string.ui_interest_rate_148), ui(R.string.ui_sunday_rate_149) + state.settings.interestRate + "%") { onOpen("interest") }
            MenuRow(ui(R.string.interface_language), com.lab.gharboard.ui.languageName()) { com.lab.gharboard.ui.UiCopy.toggle() }
            MenuRow(ui(R.string.ui_reward_store_041), state.perks.count { it.active }.toString() + ui(R.string.ui_active_rewards_150)) { onOpen("shop") }
            MenuRow(ui(R.string.ui_weekly_review_151), ui(R.string.ui_review_this_week_s_activity_152)) { onOpen("week") }
            MenuRow(ui(R.string.ui_automatic_approval_153), if (state.settings.autoApproveTasks || state.settings.autoApproveMissions) ui(R.string.ui_enabled_154) else ui(R.string.ui_disabled_155)) { onOpen("auto") }
            MenuRow(ui(R.string.ui_profiles_156), state.kids.size.toString() + "/4") { onOpen("profiles") }
            MenuRow(ui(R.string.ui_about_157), ui(R.string.ui_starpocket_1_4_offline_158)) { onOpen("about") }
            Spacer(Modifier.height(20.dp))
        }
        ValueFooter(state, null)
    }
}

@Composable
fun MenuRow(title: String, sub: String, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(sub, style = MaterialTheme.typography.bodySmall, color = GMuted)
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = GPending)
        }
    }
}
