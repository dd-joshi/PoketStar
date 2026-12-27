package com.lab.gharboard.sync

import com.lab.gharboard.core.Json
import java.io.BufferedInputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

class SyncServer(private val handler: (SyncPayload) -> SyncResponse) {
    @Volatile var onEvent: (String) -> Unit = {}
    var deviceName: String = "Kids Phone"
    private val running = AtomicBoolean(false)
    private var tcp: ServerSocket? = null
    private var udp: DatagramSocket? = null
    @Volatile var port: Int = 0
        private set

    @Synchronized fun start(): Int {
        if (running.get()) return port
        var ss: ServerSocket? = null
        var p = TCP_PORT_BASE
        while (ss == null && p < TCP_PORT_BASE + 10) {
            ss = try { ServerSocket(p) } catch (e: Exception) { null }
            if (ss == null) p++
        }
        val bound = ss ?: throw IllegalStateException("no free port")
        running.set(true)
        tcp = bound
        port = bound.localPort
        Thread { acceptLoop(bound) }.apply { isDaemon = true; start() }
        try {
            val u = DatagramSocket(UDP_PORT)
            udp = u
            Thread { udpLoop(u) }.apply { isDaemon = true; start() }
        } catch (_: Exception) { }
        return port
    }

    @Synchronized fun stop() {
        running.set(false)
        try { tcp?.close() } catch (_: Exception) { }
        try { udp?.close() } catch (_: Exception) { }
        tcp = null
        udp = null
    }

    private fun acceptLoop(ss: ServerSocket) {
        while (running.get()) {
            val c = try { ss.accept() } catch (e: Exception) { break }
            try { handleClient(c) } catch (_: Exception) { } finally { try { c.close() } catch (_: Exception) { } }
        }
    }
    private fun handleClient(s: Socket) {
        if (!SyncPolicy.lanAddress(s.inetAddress)) { respond(s, SyncResponse(error = "LAN_ONLY"), 403); return }
        val deadline = System.nanoTime() + 5_000_000_000L
        fun remaining() {
            val ms = (deadline - System.nanoTime()) / 1_000_000L
            require(ms > 0) { "Request timed out" }
            s.soTimeout = ms.coerceAtMost(5000).toInt().coerceAtLeast(1)
        }
        val input = BufferedInputStream(s.getInputStream())
        val header = StringBuilder()
        var last4 = 0
        while (header.length < 8192 && last4 != 0x0D0A0D0A) {
            remaining()
            val value = input.read()
            if (value < 0) return
            header.append(value.toChar()); last4 = (last4 shl 8) or value
        }
        if (last4 != 0x0D0A0D0A) { respond(s, SyncResponse(error = "BAD_HEADERS"), 431); return }
        val lines = header.toString().split("\r\n")
        val lengths = lines.filter { it.substringBefore(':').equals("Content-Length", true) }
        val len = lengths.singleOrNull()?.substringAfter(':')?.trim()?.toIntOrNull()
        if (!lines.first().matches(Regex("POST /sync HTTP/1\\.[01]")) || lengths.size != 1 || len == null || len <= 0 ||
            lines.any { it.startsWith("Transfer-Encoding:", true) }) { respond(s, SyncResponse(error = "BAD_REQUEST"), 400); return }
        if (len > MAX_REQUEST_BYTES) { respond(s, SyncResponse(error = "TOO_LARGE"), 413); return }
        val body = ByteArray(len)
        var read = 0
        while (read < len) {
            remaining()
            val n = input.read(body, read, len - read)
            if (n < 0) { respond(s, SyncResponse(error = "TRUNCATED"), 400); return }
            read += n
        }
        val json = runCatching { com.google.gson.JsonParser.parseString(String(body, Charsets.UTF_8)).asJsonObject }.getOrNull()
        val versionOk = runCatching { json?.get("protocolVersion")?.toString() == SYNC_PROTOCOL.toString() && json.get("schemaVersion")?.toString() == SYNC_SCHEMA.toString() }.getOrDefault(false)
        val payload = runCatching { Json.gson.fromJson(json, SyncPayload::class.java) }.getOrNull()
        val response = when {
            payload == null -> SyncResponse(error = "BAD_JSON")
            !versionOk -> SyncResponse(error = "VERSION")
            else -> runCatching { handler(payload) }.getOrElse { SyncResponse(error = "ERR") }
        }
        if (response.ok) runCatching { onEvent(if (payload?.kind == "PAIR") "PAIRED" else "SYNCED") }
        respond(s, response)
    }

    private fun respond(socket: Socket, response: SyncResponse, status: Int = 200) {
        val bytes = Json.gson.toJson(response).toByteArray(Charsets.UTF_8)
        val output = socket.getOutputStream()
        output.write(("HTTP/1.1 $status Result\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n").toByteArray(Charsets.UTF_8))
        output.write(bytes); output.flush()
    }

    private fun udpLoop(u: DatagramSocket) {
        val buf = ByteArray(512)
        while (running.get()) {
            val packet = try { DatagramPacket(buf, buf.size).also { u.receive(it) } } catch (e: Exception) { break }
            val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
            if (text == DISCOVERY_MAGIC && SyncPolicy.lanAddress(packet.address)) {
                val reply = Json.gson.toJson(DiscoveredPhone(name = deviceName, host = "", port = port)).toByteArray(Charsets.UTF_8)
                try { u.send(DatagramPacket(reply, reply.size, packet.address, packet.port)) } catch (_: Exception) { }
            }
        }
    }
}
