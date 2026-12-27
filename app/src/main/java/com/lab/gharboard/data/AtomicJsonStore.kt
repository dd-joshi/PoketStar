package com.lab.gharboard.data

import android.util.AtomicFile
import com.lab.gharboard.core.Json
import java.io.File

/** Callers serialize reads/writes with their repository monitor. */
internal class AtomicJsonStore<T>(file: File, private val type: Class<T>, private val empty: () -> T) {
    private val atomic = AtomicFile(file)
    var loadFailed = false
        private set
    fun read(): T = try {
        if (atomic.baseFile.exists() || File(atomic.baseFile.path + ".bak").exists())
            Json.gson.fromJson(String(atomic.readFully(), Charsets.UTF_8), type) ?: error("Empty state")
        else empty()
    } catch (_: Exception) { loadFailed = true; empty() }

    fun write(value: T) {
        val stream = atomic.startWrite()
        try {
            stream.write(Json.gson.toJson(value).toByteArray(Charsets.UTF_8))
            atomic.finishWrite(stream)
            loadFailed = false
        } catch (error: Exception) { atomic.failWrite(stream); throw error }
    }
}
