package com.lab.gharboard.ui.kids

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
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import com.lab.gharboard.core.Dates
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.Kid
import com.lab.gharboard.core.LedgerKind
import com.lab.gharboard.ui.GMuted
import com.lab.gharboard.ui.GPrimary
import com.lab.gharboard.ui.SectionTitle

@Composable
fun KidSavingsTab(state: FamilyState, kid: Kid, today: String) {
    val bal = Engine.balance(state, kid.id)
    val interest = Engine.interestTotal(state, kid.id)
    val rate = state.settings.interestRate
    val next = Engine.weeklyInterest(bal, rate)
    val week = Dates.weekDates(today).toSet()
    val earned = state.ledger.filter { it.kidId == kid.id && it.date in week && it.delta > 0 && it.kind != LedgerKind.INTEREST }.sumOf { it.delta }
    val spent = -state.ledger.filter { it.kidId == kid.id && it.date in week && it.delta < 0 }.sumOf { it.delta }
    val weekInterest = state.ledger.filter { it.kidId == kid.id && it.date in week && it.kind == LedgerKind.INTEREST }.sumOf { it.delta }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        SectionTitle(ui(R.string.ui_my_savings_022))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(ui(R.string.ui_savings_023) + bal, style = MaterialTheme.typography.headlineMedium, color = GPrimary)
                Text(ui(R.string.ui_next_interest_credit_024) + next + "⭐ (" + rate + "%)", color = GMuted, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
            }
        }
        SectionTitle(ui(R.string.ui_this_week_s_activity_025))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                SavingsLine(ui(R.string.ui_earned_026), ui(R.string.ui_earned_027, earned))
                SavingsLine(ui(R.string.ui_redeemed_028), ui(R.string.ui_spent_029, spent))
                SavingsLine(ui(R.string.ui_interest_030), ui(R.string.ui_weekinterest_031, weekInterest))
            }
        }
        Text(ui(R.string.ui_total_interest_earned_032) + interest + ui(R.string.ui_interest_is_calculated_on_saved_points_033), color = GMuted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun SavingsLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = GMuted, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}
