package com.lab.gharboard.sync

import com.lab.gharboard.core.Action
import com.lab.gharboard.core.FamilyState

const val SYNC_PROTOCOL = 3
const val SYNC_SCHEMA = 1
const val MAX_REQUEST_BYTES = 1024 * 1024
const val MAX_RESPONSE_BYTES = 32 * 1024 * 1024
const val MAX_SYNC_ACTIONS = 100
const val PAIRING_TTL_MS = 10 * 60 * 1000L

data class SyncPayload(
    val kind: String = "",
    val deviceId: String = "",
    val deviceName: String = "",
    val token: String = "",
    val pairCode: String = "",
    val actions: List<Action> = emptyList(),
    val protocolVersion: Int = SYNC_PROTOCOL,
    val schemaVersion: Int = SYNC_SCHEMA,
)

data class SyncResponse(
    val ok: Boolean = false,
    val error: String = "",
    val token: String = "",
    val state: FamilyState? = null,
    val protocolVersion: Int = SYNC_PROTOCOL,
    val rejectedActionIds: List<String> = emptyList(),
)

data class DiscoveredPhone(
    val name: String = "",
    val host: String = "",
    val port: Int = 0,
)

const val UDP_PORT = 45872
const val TCP_PORT_BASE = 45871
const val DISCOVERY_MAGIC = "GHARBOARD?"
