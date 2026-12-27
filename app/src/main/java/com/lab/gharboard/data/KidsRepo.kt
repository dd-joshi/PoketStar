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
import com.lab.gharboard.sync.PAIRING_TTL_MS
import com.lab.gharboard.sync.PairingGuard

class KidsRepo(context: Context) {
    private val store = AtomicJsonStore(File(context.filesDir, "family_state.json"), FamilyState::class.java) { FamilyState() }
    private val _state = MutableStateFlow(store.read())
    val state: StateFlow<FamilyState> = _state
    internal val pairingGuard = PairingGuard()

    @Synchronized
    fun update(fn: (FamilyState) -> FamilyState): Boolean {
        if (store.loadFailed) return false
        val cur = _state.value
        // Close missed weeks at the old rate before applying today's changes.
        var next = fn(Engine.applyDueInterest(cur, Dates.today()))
        next = Engine.applyDueInterest(next, Dates.today())
        if (next === cur) return true
        if (next.settings.pairCode.isNotEmpty() && next.settings.pairCode != cur.settings.pairCode) {
            next = next.copy(settings = next.settings.copy(pairCodeExpiresAt = Engine.now() + PAIRING_TTL_MS))
        }
        next = SyncPolicy.track(cur, next)
        return try { store.write(next); _state.value = next; true } catch (_: Exception) { false }
    }

    fun apply(action: Action) { update { Engine.apply(it, action) } }
}
