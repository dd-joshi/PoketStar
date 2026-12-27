package com.lab.gharboard.ui.parent

import com.lab.gharboard.ui.localizedMonthLabel
import com.lab.gharboard.ui.localizedDayLabel
import com.lab.gharboard.ui.ui
import com.lab.gharboard.R
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.lab.gharboard.core.Action
import com.lab.gharboard.ui.rememberToday
import com.lab.gharboard.core.Dates
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.ItemStatus
import com.lab.gharboard.ui.AppHeader
import com.lab.gharboard.ui.EmojiBadge
import com.lab.gharboard.ui.GMuted
import com.lab.gharboard.ui.GPapa
import com.lab.gharboard.ui.GPending
import com.lab.gharboard.ui.GPrimary
import com.lab.gharboard.ui.GWaiting
import com.lab.gharboard.ui.ValueFooter
import com.lab.gharboard.ui.kidColor

@Composable
fun ParentNav(
    state: FamilyState,
    dispatch: (Action) -> Unit,
    localMode: Boolean,
    onExit: (() -> Unit)?,
    syncSlot: @Composable () -> Unit,
    onOpenConnect: (() -> Unit)?,
    pairCode: String,
    onRegenerateCode: (() -> Unit)?,
) {
    var screen by remember { mutableStateOf("home") }
    BackHandler(enabled = screen != "home" || onExit != null) {
        when {
            screen.startsWith("profile:") -> screen = "home"
            screen.startsWith("taskupdate:") -> screen = "profile:" + screen.removePrefix("taskupdate:")
            screen.startsWith("settings/") -> screen = "settings"
            screen == "settings" -> screen = "home"
            screen != "home" -> screen = "home"
            else -> onExit?.invoke()
        }
    }
    when {
        screen == "home" -> ParentHome(state, localMode, syncSlot, onExit, { screen = "profile:" + it }, { screen = "settings" }, { screen = "settings/profiles" })
        screen.startsWith("profile:") -> {
            val kidId = screen.removePrefix("profile:")
            ProfileDayScreen(state, kidId, dispatch, onBack = { screen = "home" }, onTaskUpdate = { screen = "taskupdate:" + kidId })
        }
        screen.startsWith("taskupdate:") -> {
            val kidId = screen.removePrefix("taskupdate:")
            TaskUpdateScreen(state, kidId, dispatch, onBack = { screen = "profile:" + kidId })
        }
        screen == "settings" -> SettingsMenuScreen(state, localMode, pairCode, onRegenerateCode,
            onOpenPair = { onOpenConnect?.invoke() },
            onOpen = { screen = "settings/" + it },
            onBack = { screen = "home" })
        screen == "settings/interest" -> InterestScreen(state, dispatch, onBack = { screen = "settings" })
        screen == "settings/shop" -> ShopAdminScreen(state, dispatch, onBack = { screen = "settings" })
        screen == "settings/week" -> WeekReviewScreen(state, dispatch, onBack = { screen = "settings" })
        screen == "settings/auto" -> AutoApproveScreen(state, dispatch, onBack = { screen = "settings" })
        screen == "settings/profiles" -> ProfilesScreen(state, dispatch, onBack = { screen = "settings" })
        screen == "settings/about" -> AboutScreen(onBack = { screen = "settings" })
        else -> ParentHome(state, localMode, syncSlot, onExit, { screen = "profile:" + it }, { screen = "settings" }, { screen = "settings/profiles" })
    }
}

@Composable
fun ParentHome(
    state: FamilyState,
    localMode: Boolean,
    syncSlot: @Composable () -> Unit,
    onExit: (() -> Unit)?,
    onOpenProfile: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onAddProfile: () -> Unit,
) {
    val today = rememberToday()
    val rec = state.days[today]
    Column(Modifier.fillMaxSize()) {
        AppHeader(if (localMode) ui(R.string.ui_parent_dashboard_121) else ui(R.string.ui_parent_dashboard_122), onBack = onExit, tint = GPapa) {
            syncSlot()
            TextButton(onClick = onOpenSettings, modifier = Modifier.testTag("parent-settings")) { Text("⚙️") }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            Text(localizedDayLabel(today) + " · " + localizedMonthLabel(today), style = MaterialTheme.typography.bodySmall, color = GMuted)
            for (k in state.kids) {
                val tasks = Engine.tasksForDay(state, k.id, today)
                val approved = tasks.count { (rec?.items?.get(it.id)?.status ?: ItemStatus.PENDING) == ItemStatus.APPROVED }
                val reported = tasks.count { (rec?.items?.get(it.id)?.status ?: ItemStatus.PENDING) == ItemStatus.REPORTED }
                val earned = Engine.weekEarned(state, k.id, today)
                val pendingReq = Engine.pendingRequests(state, k.id).size
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable { onOpenProfile(k.id) }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        EmojiBadge(k.emoji, 52.dp, kidColor(k.colorIndex).copy(alpha = 0.22f))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(k.name, style = MaterialTheme.typography.titleLarge)
                            Text(ui(R.string.ui_today_123) + approved + "/" + tasks.size + " ✓ · ⏳ " + reported + ui(R.string.ui_awaiting_review_week_124) + earned + ui(R.string.ui_pts_125), style = MaterialTheme.typography.bodySmall, color = GMuted)
                            if (pendingReq > 0) Text(ui(R.string.ui_reward_requests_126) + pendingReq, style = MaterialTheme.typography.labelMedium, color = GWaiting)
                        }
                        Text("›", style = MaterialTheme.typography.headlineSmall, color = GPending)
                    }
                }
            }
            if (state.kids.size < 4) {
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(onClick = onAddProfile)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(ui(R.string.ui_add_profile_127) + state.kids.size + "/4)", style = MaterialTheme.typography.titleMedium, color = GPrimary, modifier = Modifier.weight(1f))
                        Text(ui(R.string.ui_add_128), style = MaterialTheme.typography.bodySmall, color = GMuted)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        ValueFooter(state, null)
    }
}
