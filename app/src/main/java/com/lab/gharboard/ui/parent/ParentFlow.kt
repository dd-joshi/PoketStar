package com.lab.gharboard.ui.parent

import com.lab.gharboard.ui.ui
import com.lab.gharboard.R
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.widget.Toast
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lab.gharboard.GharBoardApp
import com.lab.gharboard.core.Pins
import com.lab.gharboard.ui.kids.KidsFlow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay

@Composable
fun ParentFlow(app: GharBoardApp) {
    val projected by app.parentRepo.projected.collectAsState()
    val mirror by app.parentRepo.mirror.collectAsState()
    var showConnect by remember { mutableStateOf(false) }
    fun sync(showFeedback: Boolean = false, onComplete: () -> Unit = {}) {
        app.parentSyncNow { result ->
            val message = when (result) {
                "ok" -> ui(R.string.ui_synced_098)
                "unreachable" -> ui(R.string.ui_sync_pending_keep_both_devices_on_the__116)
                "not_paired", "needs_pair" -> ui(R.string.ui_reconnect_the_children_s_device_117)
                else -> com.lab.gharboard.ui.connectionMessage(result)
            }
            if (showFeedback) Toast.makeText(app, message, Toast.LENGTH_LONG).show()
            onComplete()
        }
    }
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle?.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                if (app.parentRepo.mirror.value.token.isNotEmpty()) {
                    val complete = CompletableDeferred<Unit>()
                    sync { complete.complete(Unit) }
                    complete.await()
                }
                delay(15_000)
            }
        }
    }
    val st = projected
    if (st == null || showConnect) {
        PairScreen(app, onBack = if (st != null) ({ showConnect = false }) else null)
        return
    }
    KidsFlow(app, stateOverride = st, dispatch = { a -> app.parentRepo.enqueue(a); sync() }, parentScreen = { onExit ->
       ParentNav(
        state = st,
        dispatch = { a ->
            app.parentRepo.enqueue(a)
            sync()
        },
        localMode = false,
        onExit = onExit,
        syncSlot = { TextButton(onClick = { sync(showFeedback = true) }) { Text(ui(R.string.ui_sync_120)) } },
        onOpenConnect = { showConnect = true },
        pairCode = "",
        onRegenerateCode = null,
    )
    })
}

@Composable
fun ParentCorner(app: GharBoardApp, onExit: () -> Unit) {
    val state by app.kidsRepo.state.collectAsState()
    ParentNav(
        state = state,
        dispatch = { app.kidsRepo.apply(it) },
        localMode = true,
        onExit = onExit,
        syncSlot = {},
        onOpenConnect = null,
        pairCode = state.settings.pairCode,
        onRegenerateCode = { app.kidsRepo.update { it.copy(settings = it.settings.copy(pairCode = Pins.newPairCode())) } },
    )
}
