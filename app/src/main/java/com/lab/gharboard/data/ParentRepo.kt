package com.lab.gharboard.data

import android.content.Context
import com.lab.gharboard.core.Action
import com.lab.gharboard.core.Dates
import com.lab.gharboard.core.Engine
import com.lab.gharboard.core.FamilyState
import com.lab.gharboard.core.Json
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import com.lab.gharboard.sync.SyncPolicy

data class ParentMirror(
    val state: FamilyState? = null,
    val outbox: List<Action> = emptyList(),
    val token: String = "",
    val host: String = "",
    val port: Int = 0,
    val kidPhoneName: String = "",
    val lastSyncAt: Long = 0L,
) {
    fun acknowledge(newState: FamilyState, sentActionIds: Set<String>, nowMs: Long): ParentMirror =
        copy(state = newState, outbox = outbox.filterNot { it.actionId in sentActionIds }, lastSyncAt = nowMs)
}

class ParentRepo(context: Context) {
    private val store = AtomicJsonStore(File(context.filesDir, "parent_mirror.json"), ParentMirror::class.java) { ParentMirror() }
    private val _mirror = MutableStateFlow(store.read())
    @Volatile var storageFailed: Boolean = store.loadFailed
        private set
    val mirror: StateFlow<ParentMirror> = _mirror
    private val _projected = MutableStateFlow<FamilyState?>(null)
    val projected: StateFlow<FamilyState?> = _projected

    init {
        recompute(_mirror.value)
        if (_mirror.value.outbox.any { SyncPolicy.key(it) != null && it.expectedSyncVersion < 0L }) update { mirror ->
            var state = mirror.state ?: return@update mirror
            mirror.copy(outbox = mirror.outbox.map { action ->
                val prepared = SyncPolicy.prepare(state, action)
                state = SyncPolicy.apply(state, prepared)
                prepared
            })
        }
    }

    @Synchronized
    fun update(fn: (ParentMirror) -> ParentMirror): Boolean {
        if (store.loadFailed) { storageFailed = true; return false }
        val next = fn(_mirror.value)
        if (next === _mirror.value) return true
        return try {
            store.write(next)
            _mirror.value = next
            recompute(next)
            storageFailed = false
            true
        } catch (_: Exception) { storageFailed = true; false }
    }

    private fun recompute(m: ParentMirror) {
        val base = m.state
        if (base == null) {
            _projected.value = null
            return
        }
        var s: FamilyState = Engine.applyDueInterest(base, Dates.today())
        for (a in m.outbox) s = SyncPolicy.apply(s, a)
        _projected.value = Engine.applyDueInterest(s, Dates.today())
    }

    fun enqueue(action: Action) = update { mirror ->
        if (mirror.outbox.any { it.actionId == action.actionId }) mirror else
            mirror.copy(outbox = mirror.outbox + (projected.value?.let { SyncPolicy.prepare(it, action) } ?: action))
    }

    fun acceptPairing(token: String, host: String, port: Int, state: FamilyState): Boolean = update { mirror ->
        val sameProfiles = mirror.state?.kids?.map { it.id }?.toSet() == state.kids.map { it.id }.toSet()
        check(sameProfiles || mirror.outbox.isEmpty()) { "Pending edits belong to a different master" }
        mirror.copy(state = state, token = token, host = host, port = port,
            kidPhoneName = state.kids.joinToString(" & ") { it.name }, lastSyncAt = System.currentTimeMillis())
    }

    fun setPairing(token: String, host: String, port: Int, kidPhoneName: String) =
        update { it.copy(token = token, host = host, port = port, kidPhoneName = kidPhoneName) }

    fun forgetPairing() = update { it.copy(token = "", host = "", port = 0, kidPhoneName = "") }

    fun onSyncOk(newState: FamilyState, sentActionIds: Set<String> = emptySet()) = update {
        it.acknowledge(newState, sentActionIds, System.currentTimeMillis())
    }

    @Synchronized
    fun retryStorage(): Boolean {
        if (store.loadFailed) return false
        if (!storageFailed) return true
        return try { store.write(_mirror.value); storageFailed = false; true } catch (_: Exception) { false }
    }

}
