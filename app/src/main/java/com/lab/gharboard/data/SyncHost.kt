package com.lab.gharboard.data

import com.lab.gharboard.core.Engine
import com.lab.gharboard.sync.SyncPayload
import com.lab.gharboard.sync.SyncResponse
import com.lab.gharboard.sync.SyncPolicy
import com.lab.gharboard.sync.SYNC_PROTOCOL
import com.lab.gharboard.sync.SYNC_SCHEMA

object SyncHost {
    fun handle(repo: KidsRepo, payload: SyncPayload): SyncResponse = synchronized(repo) { handleLocked(repo, payload) }

    private fun handleLocked(repo: KidsRepo, payload: SyncPayload): SyncResponse {
        if (payload.protocolVersion != SYNC_PROTOCOL || payload.schemaVersion != SYNC_SCHEMA) return SyncResponse(error = "VERSION")
        if (!SyncPolicy.valid(payload)) return SyncResponse(error = "BAD_PAYLOAD")
        return when (payload.kind) {
            "PAIR" -> {
                val st = repo.state.value
                val code = st.settings.pairCode
                if (!repo.pairingGuard.allow(Engine.now())) return SyncResponse(error = "RATE_LIMIT")
                if (st.kids.isEmpty() || code.isEmpty() || payload.pairCode != code || st.settings.pairCodeExpiresAt <= Engine.now()) {
                    repo.pairingGuard.failure(Engine.now())
                    SyncResponse(error = "BAD_CODE")
                }
                else {
                    val saved = repo.update { s -> s.copy(settings = s.settings.copy(syncToken = java.util.UUID.randomUUID().toString(),
                        pairedDeviceId = payload.deviceId, pairCode = "", pairCodeExpiresAt = 0L)) }
                    if (!saved) return SyncResponse(error = "STORAGE")
                    repo.pairingGuard.clear()
                    val now = repo.state.value
                    SyncResponse(ok = true, token = now.settings.syncToken, state = now)
                }
            }
            "SYNC" -> {
                val token = repo.state.value.settings.syncToken
                val bound = repo.state.value.settings.pairedDeviceId
                if (token.isEmpty() || payload.token != token || (bound.isNotEmpty() && bound != payload.deviceId)) SyncResponse(ok = false, error = "PAIR")
                else {
                    val rejected = mutableListOf<String>()
                    val saved = repo.update { s ->
                        var x = s
                        for (a in payload.actions) {
                            if (SyncPolicy.rejection(x, a) != null) rejected += a.actionId
                            x = SyncPolicy.apply(x, a)
                        }
                        x.copy(settings = x.settings.copy(pairedDeviceId = payload.deviceId))
                    }
                    if (!saved) SyncResponse(error = "STORAGE") else SyncResponse(ok = true, state = repo.state.value, rejectedActionIds = rejected)
                }
            }
            else -> SyncResponse(ok = false, error = "UNKNOWN")
        }
    }
}
