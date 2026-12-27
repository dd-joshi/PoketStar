package com.lab.gharboard.data

import android.content.Context
import com.lab.gharboard.core.Engine

class AppPrefs(context: Context) {
    private val sp = context.getSharedPreferences("gharboard", Context.MODE_PRIVATE)

    var language: String
        get() = sp.getString("language", "gu")?.takeIf { it == "gu" || it == "en" } ?: "gu"
        set(value) { require(value == "gu" || value == "en"); sp.edit().putString("language", value).apply() }

    var role: String
        get() = sp.getString("role", "") ?: ""
        set(v) {
            sp.edit().putString("role", v).apply()
        }

    val deviceId: String
        get() {
            val cur = sp.getString("deviceId", "") ?: ""
            if (cur.isNotEmpty()) return cur
            val id = "dev-" + java.util.UUID.randomUUID().toString()
            sp.edit().putString("deviceId", id).apply()
            return id
        }
}
