package com.lab.gharboard.ui.kids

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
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
import com.lab.gharboard.GharBoardApp
import com.lab.gharboard.ui.rememberToday
import com.lab.gharboard.core.Dates
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.Kid
import com.lab.gharboard.ui.GPrimary
import com.lab.gharboard.ui.GMuted
import com.lab.gharboard.ui.GSoft

@Composable
fun KidChartTab(app: GharBoardApp, state: FamilyState, kid: Kid) {
    var offset by remember { mutableStateOf(0) }
    val today = rememberToday()
    val monday = Dates.addDays(Dates.weekStart(today), 7L * offset)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
        Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Column(Modifier.padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { offset -= 1 }) { Text("‹") }
                    Text(localizedMonthLabel(monday) + " — " + localizedMonthLabel(Dates.addDays(monday, 6)), modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = { offset += 1 }, enabled = offset < 0) { Text("›") }
                }
                HorizontalDivider(color = GSoft, modifier = Modifier.padding(bottom = 8.dp))
                WeekGrid(state, kid.id, monday)
            }
        }
        Text(ui(R.string.ui_approved_awaiting_review_pending_021), style = MaterialTheme.typography.labelSmall,
            color = GMuted, modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp))
        Spacer(Modifier.height(16.dp))
    }
}
