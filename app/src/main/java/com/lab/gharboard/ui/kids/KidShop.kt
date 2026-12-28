package com.lab.gharboard.ui.kids

import com.lab.gharboard.ui.ui
import com.lab.gharboard.R
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lab.gharboard.GharBoardApp
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.Action
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.Kid
import com.lab.gharboard.ui.EmojiBadge
import com.lab.gharboard.ui.GMuted
import com.lab.gharboard.ui.GPrimary
import com.lab.gharboard.ui.GSuccess
import com.lab.gharboard.ui.GSun
import com.lab.gharboard.ui.GWaiting
import com.lab.gharboard.ui.SectionTitle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KidShopTab(app: GharBoardApp, state: FamilyState, kid: Kid, today: String, dispatch: (Action) -> Unit = { app.kidsRepo.apply(it) }) {
    val avail = Engine.available(state, kid.id)
    val holds = Engine.holds(state, kid.id)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
        FlowRow(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(ui(R.string.ui_savings_038) + Engine.balance(state, kid.id), style = MaterialTheme.typography.titleSmall)
            Text(ui(R.string.ui_available_039) + avail, style = MaterialTheme.typography.titleSmall, color = GPrimary)
            if (holds > 0) {
                Text(ui(R.string.ui_reserved_040) + holds + ")", style = MaterialTheme.typography.labelSmall, color = GWaiting)
            }
        }
        SectionTitle(ui(R.string.ui_reward_store_041))
        val perks = state.perks.filter { it.active }
        if (perks.isEmpty()) Text(ui(R.string.ui_no_rewards_available_yet_042), color = GMuted)
        for (p in perks) {
            val eligible = Engine.perkEligible(state, kid.id, p)
            val pendingSame = state.redemptions.any { it.kidId == kid.id && it.perkId == p.id && !it.delivered }
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    EmojiBadge(p.emoji, 42.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.title, style = MaterialTheme.typography.titleSmall)
                        Text("🎫 " + p.costStars, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        if (!eligible && !pendingSame && avail < p.costStars) {
                            Text(ui(R.string.ui_need_043) + (p.costStars - avail) + "⭐", style = MaterialTheme.typography.labelSmall, color = GMuted)
                            LinearProgressIndicator(progress = { (avail.toFloat() / p.costStars).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(6.dp), color = GSun)
                        }
                    }
                    if (pendingSame) Text(ui(R.string.ui_awaiting_approval_044), color = GWaiting, style = MaterialTheme.typography.labelLarge)
                    else Button(onClick = { dispatch(Engine.newAction("REQUEST_PERK").copy(date = today, kidId = kid.id, itemId = p.id)) }, enabled = eligible) { Text(ui(R.string.ui_request_045)) }
                }
            }
        }
        val mine = state.redemptions.filter { it.kidId == kid.id }.sortedByDescending { it.createdAt }
        if (mine.isNotEmpty()) {
            SectionTitle(ui(R.string.ui_my_reward_requests_046))
            for (r in mine) {
                Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(r.perkEmoji + " " + r.perkTitle, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        if (r.delivered) Text(ui(R.string.ui_approved_047), color = GSuccess, style = MaterialTheme.typography.labelLarge)
                        else {
                            Text(ui(R.string.ui_awaiting_approval_044), color = GWaiting, style = MaterialTheme.typography.labelLarge)
                            TextButton(onClick = { dispatch(Engine.newAction("CANCEL_REDEMPTION").copy(kidId = kid.id, itemId = r.id)) }) { Text(ui(R.string.ui_cancel_048)) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
