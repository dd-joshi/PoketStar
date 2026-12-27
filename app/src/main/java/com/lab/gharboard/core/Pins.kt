package com.lab.gharboard.core

import java.security.MessageDigest
import java.util.UUID

object Pins {
    private val random = java.security.SecureRandom()
    fun newSalt(): String = UUID.randomUUID().toString()

    fun hash(pin: String, salt: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest((salt + "|" + pin).toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    fun matches(pin: String, hash: String, salt: String): Boolean =
        hash.isNotEmpty() && hash(pin, salt) == hash

    fun newPairCode(): String = (100000 + random.nextInt(900000)).toString()
}
