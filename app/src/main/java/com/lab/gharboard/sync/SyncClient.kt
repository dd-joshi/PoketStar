package com.lab.gharboard.sync

import com.lab.gharboard.core.Action
import com.lab.gharboard.core.Json
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.NetworkInterface
import java.util.Collections

object SyncClient {

    fun discover(timeoutMs: Long = 2500): List<DiscoveredPhone> {
        val found = LinkedHashMap<String, DiscoveredPhone>()
        var sock: DatagramSocket? = null
        try {
            sock = DatagramSocket()
            sock.broadcast = true
            sock.soTimeout = 350
            val msg = DISCOVERY_MAGIC.toByteArray(Charsets.UTF_8)
            val deadline = System.currentTimeMillis() + timeoutMs
            var lastSend = 0L
            val buf = ByteArray(1024)
            val targets = linkedSetOf("255.255.255.255", "127.0.0.1")
            runCatching { Collections.list(NetworkInterface.getNetworkInterfaces()).filter { it.isUp }.flatMap { it.interfaceAddresses }.mapNotNull { it.broadcast?.hostAddress }.forEach { targets += it } }
            while (System.currentTimeMillis() < deadline) {
                val nowMs = System.currentTimeMillis()
                if (nowMs - lastSend > 700) {
                    lastSend = nowMs
                    for (t in targets) {
                        try { sock.send(DatagramPacket(msg, msg.size, InetAddress.getByName(t), UDP_PORT)) } catch (_: Exception) { }
                    }
                }
                try {
                    val packet = DatagramPacket(buf, buf.size)
                    sock.receive(packet)
                    val d = Json.gson.fromJson(String(packet.data, 0, packet.length, Charsets.UTF_8), DiscoveredPhone::class.java)
                    if (d != null && d.port in 1..65535 && d.name.length <= 160 && SyncPolicy.lanAddress(packet.address)) {
                        val host = packet.address.hostAddress ?: ""
                        found[host + ":" + d.port] = d.copy(host = host)
                    }
                } catch (_: Exception) { }
            }
        } catch (_: Exception) { } finally { try { sock?.close() } catch (_: Exception) { } }
        return found.values.toList()
    }
    fun send(host: String, port: Int, payload: SyncPayload, timeoutMs: Int = 20000): SyncResponse {
        if (port !in 1..65535 || !SyncPolicy.literalLanHost(host)) return SyncResponse(error = "LAN_ONLY")
        var conn: HttpURLConnection? = null
        return try {
            val bytes = Json.gson.toJson(payload).toByteArray(Charsets.UTF_8)
            if (bytes.size > MAX_REQUEST_BYTES) return SyncResponse(error = "TOO_LARGE")
            conn = (URI("http", null, host, port, "/sync", null, null).toURL().openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5000
                readTimeout = timeoutMs
                doOutput = true
                instanceFollowRedirects = false
                setFixedLengthStreamingMode(bytes.size)
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            conn.outputStream.use { it.write(bytes) }
            if (conn.responseCode !in 200..299) return SyncResponse(ok = false, error = "HTTP_" + conn.responseCode)
            val response = conn.inputStream.use { input ->
                val deadline = System.nanoTime() + timeoutMs.coerceIn(1, 30_000) * 1_000_000L
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val remaining = (deadline - System.nanoTime()) / 1_000_000L
                    require(remaining > 0L)
                    conn.readTimeout = remaining.coerceAtMost(20_000L).toInt().coerceAtLeast(1)
                    val count = input.read(buffer)
                    if (count < 0) break
                    require(output.size() + count <= MAX_RESPONSE_BYTES)
                    output.write(buffer, 0, count)
                }
                com.google.gson.JsonParser.parseString(output.toString("UTF-8")).asJsonObject
            }
            if (response.get("protocolVersion")?.toString() != SYNC_PROTOCOL.toString()) return SyncResponse(error = "VERSION")
            val result = Json.gson.fromJson(response, SyncResponse::class.java) ?: return SyncResponse(error = "EMPTY")
            if (result.ok && (response.getAsJsonObject("state")?.get("schema")?.toString() != SYNC_SCHEMA.toString() || result.state == null || !SyncPolicy.validState(result.state))) return SyncResponse(error = "BAD_STATE")
            result
        } catch (e: Exception) {
            SyncResponse(ok = false, error = "UNREACHABLE")
        } finally { try { conn?.disconnect() } catch (_: Exception) { } }
    }

    fun boundedBatch(token: String, deviceId: String, deviceName: String, candidates: List<Action>): List<Action> {
        val batch = mutableListOf<Action>()
        for (action in candidates.take(MAX_SYNC_ACTIONS)) {
            batch += action
            val bytes = Json.gson.toJson(SyncPayload(kind = "SYNC", token = token, deviceId = deviceId, deviceName = deviceName, actions = batch)).toByteArray(Charsets.UTF_8)
            if (bytes.size > MAX_REQUEST_BYTES) { batch.removeAt(batch.lastIndex); break }
        }
        return batch
    }

    fun pair(host: String, port: Int, code: String, deviceId: String, deviceName: String): SyncResponse =
        send(host, port, SyncPayload(kind = "PAIR", deviceId = deviceId, deviceName = deviceName, pairCode = code))

    fun sync(host: String, port: Int, token: String, deviceId: String, deviceName: String, actions: List<Action>): SyncResponse =
        send(host, port, SyncPayload(kind = "SYNC", deviceId = deviceId, deviceName = deviceName, token = token, actions = actions))
}
