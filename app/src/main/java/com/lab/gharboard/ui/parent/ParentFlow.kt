package com.lab.gharboard.ui.parent

import com.lab.gharboard.ui.ui
import com.lab.gharboard.R
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lab.gharboard.GharBoardApp
import com.lab.gharboard.core.Pins

@Composable
fun ParentFlow(app: GharBoardApp) {
    val projected by app.parentRepo.projected.collectAsState()
    val mirror by app.parentRepo.mirror.collectAsState()
    var showConnect by remember { mutableStateOf(false) }
    var syncMessage by remember { mutableStateOf("") }
    fun sync() {
        syncMessage = ui(R.string.ui_syncing_097)
        app.parentSyncNow { result ->
            syncMessage = when (result) {
                "ok" -> ui(R.string.ui_synced_098)
                "unreachable" -> ui(R.string.ui_sync_pending_keep_both_devices_on_the__116)
                "not_paired", "needs_pair" -> ui(R.string.ui_reconnect_the_children_s_device_117)
                else -> com.lab.gharboard.ui.connectionMessage(result)
            }
        }
    }
    LaunchedEffect(Unit) { if (mirror.token.isNotEmpty()) sync() }
    val st = projected
    if (st == null || showConnect) {
        PairScreen(app, onBack = if (st != null) ({ showConnect = false }) else null)
        return
    }
    Column(Modifier.fillMaxSize()) {
      if (mirror.outbox.isNotEmpty() || syncMessage.isNotEmpty()) {
        Text(
            (if (mirror.outbox.isNotEmpty()) ui(R.string.ui_mirror_outbox_size_changes_awaiting_sy_119, mirror.outbox.size) else "") + com.lab.gharboard.ui.uiMessage(syncMessage),
            style = MaterialTheme.typography.bodySmall,
            color = com.lab.gharboard.ui.GMuted,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
        )
      }
      Box(Modifier.weight(1f)) {
       ParentNav(
        state = st,
        dispatch = { a ->
            app.parentRepo.enqueue(a)
            sync()
        },
        localMode = false,
        onExit = null,
        syncSlot = { TextButton(onClick = { sync() }) { Text(ui(R.string.ui_sync_120)) } },
        onOpenConnect = { showConnect = true },
        pairCode = "",
        onRegenerateCode = null,
    )
      }
    }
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
