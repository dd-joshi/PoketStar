package com.lab.gharboard.ui.parent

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lab.gharboard.GharBoardApp
import com.lab.gharboard.sync.DiscoveredPhone
import com.lab.gharboard.sync.SyncClient
import com.lab.gharboard.ui.AppHeader
import com.lab.gharboard.ui.GMuted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PairScreen(app: GharBoardApp, onBack: (() -> Unit)?) {
    val mirror by app.parentRepo.mirror.collectAsState()
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<List<DiscoveredPhone>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var askFor by remember { mutableStateOf<DiscoveredPhone?>(null) }
    var showManual by remember { mutableStateOf(false) }
    var mHost by remember { mutableStateOf("") }
    var mPort by remember { mutableStateOf("45871") }
    var mCode by remember { mutableStateOf("") }
    BackHandler(enabled = onBack != null) { onBack?.invoke() }

    fun connect(host: String, port: Int, code: String) {
        status = ui(R.string.ui_connecting_087)
        app.parentPair(code, host, port) { res ->
            status = when (res) {
                "ok" -> ui(R.string.ui_connected_and_synced_088)
                "BAD_CODE" -> ui(R.string.ui_incorrect_pairing_code_generate_a_new__089)
                "unreachable" -> ui(R.string.ui_unable_to_connect_check_that_both_devi_090)
                else -> com.lab.gharboard.ui.connectionMessage(res)
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        AppHeader(ui(R.string.ui_device_connection_092), onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            if (mirror.token.isNotEmpty()) {
                Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(ui(R.string.ui_connected_to_093) + mirror.kidPhoneName.ifEmpty { ui(R.string.ui_children_s_device_094) }, style = MaterialTheme.typography.titleSmall)
                        Text(ui(R.string.ui_last_synced_095) + if (mirror.lastSyncAt == 0L) ui(R.string.ui_not_yet_synced_096) else fmtTime(mirror.lastSyncAt), style = MaterialTheme.typography.bodySmall, color = GMuted)
                    }
                }
                Row {
                    Button(onClick = {
                        status = ui(R.string.ui_syncing_097)
                        app.parentSyncNow { res ->
                            status = when (res) {
                                "ok" -> ui(R.string.ui_synced_098)
                                "unreachable" -> ui(R.string.ui_children_s_device_unavailable_check_th_099)
                                else -> com.lab.gharboard.ui.connectionMessage(res)
                            }
                        }
                    }) { Text(ui(R.string.ui_sync_now_100)) }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { app.parentRepo.forgetPairing(); found = emptyList(); status = ui(R.string.ui_connection_removed_101) }) { Text(ui(R.string.ui_disconnect_102)) }
                }
            } else {
                Text(ui(R.string.ui_1_connect_both_devices_to_the_same_wi__103), style = MaterialTheme.typography.bodySmall, color = GMuted)
                Button(onClick = {
                    searching = true
                    status = ui(R.string.ui_searching_104)
                    found = emptyList()
                    scope.launch {
                        val list = withContext(Dispatchers.IO) { runCatching { SyncClient.discover(3000) }.getOrDefault(emptyList()) }
                        searching = false
                        found = list
                        status = if (list.isEmpty()) ui(R.string.ui_no_device_found_try_entering_the_ip_ad_105) else list.size.toString() + ui(R.string.ui_devices_found_select_one_to_connect_106)
                    }
                }, enabled = !searching, modifier = Modifier.padding(top = 10.dp)) { Text(ui(R.string.ui_find_children_s_device_107)) }
                for (d in found) {
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { askFor = d }) {
                        Row(Modifier.padding(12.dp)) {
                            Text("📱 " + d.name, modifier = Modifier.weight(1f))
                            Text(d.host + ":" + d.port, color = GMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (status.isNotEmpty()) Text(com.lab.gharboard.ui.uiMessage(status), modifier = Modifier.padding(top = 10.dp), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = { showManual = !showManual }, modifier = Modifier.padding(top = 6.dp)) { Text(ui(R.string.ui_enter_connection_details_108)) }
            if (showManual) {
                OutlinedTextField(value = mHost, onValueChange = { mHost = it.trim() }, label = { Text(ui(R.string.ui_ip_address_109)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mPort, onValueChange = { mPort = it.filter { c -> c.isDigit() } }, label = { Text(ui(R.string.ui_port_110)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mCode, onValueChange = { mCode = it.filter { c -> c.isDigit() }.take(6) }, label = { Text(ui(R.string.ui_6_digit_pairing_code_111)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(onClick = { connect(mHost, mPort.toIntOrNull() ?: 45871, mCode) }, enabled = mHost.isNotEmpty() && mCode.length == 6) { Text(ui(R.string.ui_connect_112)) }
            }
            Spacer(Modifier.height(20.dp))
            com.lab.gharboard.ui.LanguageButton()
        }
    }
    val target = askFor
    if (target != null) {
        var code by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { askFor = null },
            title = { Text(ui(R.string.ui_enter_pairing_code_113)) },
            text = { OutlinedTextField(value = code, onValueChange = { c -> code = c.filter { it.isDigit() }.take(6) }, label = { Text(ui(R.string.ui_6_digit_pairing_code_114)) }, singleLine = true) },
            confirmButton = { TextButton(onClick = { val t = target; askFor = null; connect(t.host, t.port, code) }, enabled = code.length == 6) { Text(ui(R.string.ui_connect_112)) } },
            dismissButton = { TextButton(onClick = { askFor = null }) { Text(ui(R.string.ui_cancel_048)) } },
        )
    }
}

private fun fmtTime(ts: Long): String =
    java.text.SimpleDateFormat("dd MMM HH:mm", java.util.Locale.forLanguageTag(com.lab.gharboard.ui.UiCopy.language)).format(java.util.Date(ts))
