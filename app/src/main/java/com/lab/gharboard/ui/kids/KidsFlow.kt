package com.lab.gharboard.ui.kids

import com.lab.gharboard.ui.ui
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.res.stringResource
import com.lab.gharboard.R
import com.lab.gharboard.GharBoardApp
import com.lab.gharboard.core.Dates
import com.lab.gharboard.core.Action
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.Kid
import com.lab.gharboard.ui.AppHeader
import com.lab.gharboard.ui.EmojiBadge
import com.lab.gharboard.ui.GMuted
import com.lab.gharboard.ui.GPending
import com.lab.gharboard.ui.PinGate
import com.lab.gharboard.ui.GSoft
import com.lab.gharboard.ui.rememberToday
import com.lab.gharboard.ui.kidColor
import com.lab.gharboard.ui.parent.ParentCorner

@Composable
fun KidsFlow(
    app: GharBoardApp,
    stateOverride: FamilyState? = null,
    dispatch: (Action) -> Unit = { app.kidsRepo.apply(it) },
    parentScreen: (@Composable (onExit: () -> Unit) -> Unit)? = null,
) {
    val localState by app.kidsRepo.state.collectAsState()
    val state = stateOverride ?: localState
    var screen by remember { mutableStateOf("picker") }
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && screen in setOf("parent", "pin")) screen = "picker"
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    BackHandler(enabled = screen != "picker") { screen = "picker" }
    if (state.kids.isEmpty()) {
        KidsSetupWizard(app)
        return
    }
    when {
        screen == "pin" -> PinGate(app, settings = state.settings, onSuccess = { screen = "parent" }, onCancel = { screen = "picker" })
        screen == "parent" -> if (parentScreen != null) parentScreen { screen = "picker" } else ParentCorner(app, onExit = { screen = "picker" })
        screen.startsWith("home:") -> {
            val kid = state.kids.find { it.id == screen.removePrefix("home:") }
            if (kid == null) KidPicker(state, onKid = { screen = "home:" + it }, onParent = { screen = "pin" })
            else KidHome(app, kid, stateOverride = stateOverride, dispatch = dispatch, onExit = { screen = "picker" })
        }
        else -> KidPicker(state, onKid = { screen = "home:" + it }, onParent = { screen = "pin" })
    }
}

@Composable
fun KidPicker(state: FamilyState, onKid: (String) -> Unit, onParent: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text(ui(R.string.ui_select_a_profile_034), style = MaterialTheme.typography.titleMedium, color = GMuted)
        Spacer(Modifier.height(18.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
          for (k in state.kids) {
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp).clickable { onKid(k.id) }) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    EmojiBadge(k.emoji, 58.dp, kidColor(k.colorIndex).copy(alpha = 0.22f))
                    Spacer(Modifier.width(16.dp))
                    Text(k.name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    Text("›", style = MaterialTheme.typography.headlineSmall, color = GPending)
                }
            }
          }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onParent) { Text(ui(R.string.ui_parent_access_016), color = GMuted) }
            com.lab.gharboard.ui.LanguageButton()
        }
    }
}

@Composable
fun KidHome(app: GharBoardApp, kid: Kid, stateOverride: FamilyState? = null, dispatch: (Action) -> Unit = { app.kidsRepo.apply(it) }, onExit: () -> Unit) {
    val localState by app.kidsRepo.state.collectAsState()
    val state = stateOverride ?: localState
    val today = rememberToday()
    LaunchedEffect(today) { if (stateOverride == null) app.kidsRepo.update { Engine.ensureDay(it, today) } }
    var tab by remember { mutableStateOf(0) }
    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0), bottomBar = {
        KidBottomBar(tab) { tab = it }
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            AppHeader(kid.emoji + " " + kid.name, onBack = onExit) {
                if (tab != 3) Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50)) {
                    Text(Engine.balance(state, kid.id).toString() + " ⭐", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
            Box(Modifier.weight(1f)) {
                when (tab) {
                    0 -> KidTodayTab(app, state, kid, today, dispatch)
                    1 -> KidChartTab(app, state, kid)
                    2 -> KidShopTab(app, state, kid, today, dispatch)
                    else -> KidSavingsTab(state, kid, today)
                }
            }
        }
    }
}

@Composable
private fun KidBottomBar(selected: Int, onSelect: (Int) -> Unit) {
    val tabs = listOf(
        Triple("🗓️", ui(R.string.ui_today_035), "kids-today-tab"),
        Triple("📅", ui(R.string.ui_chart_036), "kids-chart-tab"),
        Triple("🎁", ui(R.string.ui_store_037), "kids-shop-tab"),
        Triple("🏦", ui(R.string.ui_savings_012), "kids-savings-tab"),
    )
    Column {
        HorizontalDivider(color = GSoft)
        NavigationBar(modifier = Modifier.height(72.dp), containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp, windowInsets = WindowInsets(0, 0, 0, 0)) {
            tabs.forEachIndexed { index, (emoji, label, tag) ->
                NavigationBarItem(
                    modifier = Modifier.testTag(tag), selected = selected == index, onClick = { onSelect(index) },
                    icon = {
                        Box(Modifier.size(24.dp).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
                            Text(emoji, fontSize = 20.sp)
                        }
                    },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedTextColor = GMuted,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                )
            }
        }
    }
}
