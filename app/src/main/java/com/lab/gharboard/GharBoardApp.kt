package com.lab.gharboard

import android.app.Application
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.lab.gharboard.data.AppPrefs
import com.lab.gharboard.data.KidsRepo
import com.lab.gharboard.data.ParentRepo
import com.lab.gharboard.service.LanListenerService
import com.lab.gharboard.sync.SyncClient
import com.lab.gharboard.sync.MAX_SYNC_ACTIONS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class GharBoardApp : Application() {
    lateinit var prefs: AppPrefs
    lateinit var kidsRepo: KidsRepo
    lateinit var parentRepo: ParentRepo
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val syncMutex = Mutex()
    val deviceName: String get() = (Build.MANUFACTURER + " " + Build.MODEL).trim()

    override fun onCreate() {
        super.onCreate()
        prefs = AppPrefs(this)
        com.lab.gharboard.ui.UiCopy.initialize(this, prefs)
        kidsRepo = KidsRepo(this)
        parentRepo = ParentRepo(this)
        if (prefs.role == "KIDS" && kidsRepo.state.value.kids.isNotEmpty()) startLanListener()
    }

    fun startLanListener() {
        try {
            ContextCompat.startForegroundService(this, Intent(this, LanListenerService::class.java))
        } catch (_: Exception) { }
    }

    fun parentSyncNow(onResult: (String) -> Unit) {
        scope.launch {
          syncMutex.withLock {
            val m = parentRepo.mirror.value
            if (!parentRepo.retryStorage()) { onResult("STORAGE"); return@withLock }
            if (m.token.isEmpty() || m.host.isEmpty()) {
                onResult("not_paired")
                return@withLock
            }
            val initialIds = m.outbox.map { it.actionId }.toSet()
            var first = true
            while (first || parentRepo.mirror.value.outbox.any { it.actionId in initialIds }) {
            first = false
            val candidates = parentRepo.mirror.value.outbox.filter { it.actionId in initialIds }.take(MAX_SYNC_ACTIONS)
            val batch = withContext(Dispatchers.IO) { SyncClient.boundedBatch(m.token, prefs.deviceId, deviceName, candidates) }
            if (candidates.isNotEmpty() && batch.isEmpty()) { onResult("TOO_LARGE"); return@withLock }
            val r = withContext(Dispatchers.IO) {
                runCatching { SyncClient.sync(m.host, m.port, m.token, prefs.deviceId, deviceName, batch) }.getOrNull()
            }
            val current = parentRepo.mirror.value
            if (current.token != m.token || current.host != m.host || current.port != m.port) {
                onResult("not_paired")
                return@withLock
            }
            when {
                r == null || r.error == "UNREACHABLE" -> { onResult("unreachable"); return@withLock }
                !r.ok && r.error == "PAIR" -> { parentRepo.forgetPairing(); onResult("needs_pair"); return@withLock }
                !r.ok -> { onResult(r.error.ifEmpty { "error" }); return@withLock }
                r.state == null -> { onResult("error"); return@withLock }
                else -> {
                    if (!parentRepo.onSyncOk(r.state, batch.map { it.actionId }.toSet())) { onResult("STORAGE"); return@withLock }
                    if (r.rejectedActionIds.isNotEmpty()) { onResult("REVIEW"); return@withLock }
                }
            }
            }
            onResult("ok")
          }
        }
    }

    fun parentPair(code: String, host: String, port: Int, onResult: (String) -> Unit) {
        scope.launch {
          syncMutex.withLock {
            val r = withContext(Dispatchers.IO) {
                runCatching { SyncClient.pair(host, port, code, prefs.deviceId, deviceName) }.getOrNull()
            }
            if (r == null || !r.ok || r.state == null) {
                onResult(if (r == null || r.error == "UNREACHABLE") "unreachable" else r.error.ifEmpty { "error" })
                return@withLock
            }
            val saved = runCatching { parentRepo.acceptPairing(r.token, host, port, r.state) }.getOrDefault(false)
            onResult(if (saved) "ok" else "STORAGE")
          }
        }
    }
}
