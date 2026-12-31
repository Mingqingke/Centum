package com.centum.app.core

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom

/** 改月限额前的验证密码：本机加盐 SHA-256，只存哈希 */
object PinLock {
    fun hasPin(): Boolean = AppPrefs.pinHash.isNotBlank()

    fun set(pin: String) {
        val salt = ByteArray(8).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        AppPrefs.pinSalt = salt
        AppPrefs.pinHash = hash(salt, pin)
    }

    fun verify(pin: String): Boolean {
        val salt = AppPrefs.pinSalt
        val target = AppPrefs.pinHash
        if (salt.isBlank() || target.isBlank()) return false
        return hash(salt, pin) == target
    }

    fun clear() {
        AppPrefs.pinSalt = ""
        AppPrefs.pinHash = ""
    }

    private fun hash(salt: String, pin: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest((salt + ":" + pin).toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
