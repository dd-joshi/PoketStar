package com.lab.gharboard.ui

import com.lab.gharboard.ui.ui
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.lab.gharboard.ui.kids.KidsFlow
import com.lab.gharboard.ui.parent.ParentFlow

@Composable
fun AppRoot(app: GharBoardApp) {
    var role by remember { mutableStateOf(app.prefs.role) }
    val today = rememberToday()
    LaunchedEffect(today, role) {
        if (role == "KIDS") app.kidsRepo.update { Engine.ensureDay(it, today) }
        else if (role == "PARENT") app.parentRepo.update { it.copy() }
    }
    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        when (role) {
            "KIDS" -> KidsFlow(app)
            "PARENT" -> ParentFlow(app)
            else -> RoleSelectScreen(
                onKids = { app.prefs.role = "KIDS"; role = "KIDS" },
                onParent = { app.prefs.role = "PARENT"; role = "PARENT" },
            )
        }
    }
}

@Composable
fun RoleSelectScreen(onKids: () -> Unit, onParent: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(36.dp))
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
        Text(ui(R.string.ui_set_up_this_device_000), style = MaterialTheme.typography.titleMedium, color = GMuted, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(28.dp))
        RoleCard("🧒", ui(R.string.ui_children_s_device_001), ui(R.string.ui_point_chart_rewards_and_savings_002), onKids)
        Spacer(Modifier.height(14.dp))
        RoleCard("👨", ui(R.string.ui_parent_device_003), ui(R.string.ui_review_activity_manage_rewards_and_syn_004), onParent)
        LanguageButton()
    }
}

@Composable
private fun RoleCard(emoji: String, title: String, sub: String, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(emoji, 54.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(sub, style = MaterialTheme.typography.bodySmall, color = GMuted)
            }
        }
    }
}
