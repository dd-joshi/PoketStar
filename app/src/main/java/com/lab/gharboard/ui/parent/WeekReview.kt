package com.lab.gharboard.ui.parent

import com.lab.gharboard.ui.localizedMonthLabel
import com.lab.gharboard.ui.ui
import com.lab.gharboard.R
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lab.gharboard.core.Action
import com.lab.gharboard.ui.rememberToday
import com.lab.gharboard.core.Dates
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.ui.AppHeader
import com.lab.gharboard.ui.GMuted
import com.lab.gharboard.ui.SectionTitle
import com.lab.gharboard.ui.ValueFooter
import com.lab.gharboard.ui.kidColor
import com.lab.gharboard.ui.kids.WeekGrid

@Composable
fun WeekReviewScreen(state: FamilyState, dispatch: (Action) -> Unit, onBack: () -> Unit) {
    val today = rememberToday()
    var offset by remember { mutableStateOf(0) }
    val monday = Dates.addDays(Dates.weekStart(today), 7L * offset)
    val grads = Engine.graduationSuggestions(state, today)
    Column(Modifier.fillMaxSize()) {
        AppHeader(ui(R.string.ui_weekly_review_187), onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { offset -= 1 }) { Text("‹") }
                Text(localizedMonthLabel(monday) + " — " + localizedMonthLabel(Dates.addDays(monday, 6)), modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = { if (offset < 0) offset += 1 }) { Text("›") }
            }
            for (k in state.kids) {
                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Column(Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(k.emoji + " " + k.name, style = MaterialTheme.typography.titleSmall, color = kidColor(k.colorIndex), modifier = Modifier.weight(1f))
                            Text(ui(R.string.ui_completed_days_188) + Engine.weekDoneCount(state, monday, k.id) + "/7", style = MaterialTheme.typography.labelMedium)
                        }
                        WeekGrid(state, k.id, monday)
                        val bal = Engine.balance(state, k.id)
                        Text(ui(R.string.ui_savings_189) + bal + ui(R.string.ui_next_interest_190) + Engine.weeklyInterest(bal, state.settings.interestRate) + "⭐", style = MaterialTheme.typography.bodySmall, color = GMuted, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
            if (grads.isNotEmpty()) {
                SectionTitle(ui(R.string.ui_milestones_191))
                for (t in grads) {
                    val kid = state.kids.find { it.id == t.kidId }
                    Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(t.emoji + " " + (kid?.name ?: "") + ": " + t.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = { dispatch(Engine.newAction("GRADUATE_TASK").copy(itemId = t.id, date = today)) }) { Text(ui(R.string.ui_mark_as_achieved_192)) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        ValueFooter(state, null)
    }
}
