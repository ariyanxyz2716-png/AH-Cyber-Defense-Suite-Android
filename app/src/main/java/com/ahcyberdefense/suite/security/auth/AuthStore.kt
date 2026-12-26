package com.ahcyberdefense.suite.security.auth

import android.content.Context
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Single local admin account. Only a salted PBKDF2 hash is stored, never the password. */
class AuthStore(context: Context) {
    private val prefs = context.getSharedPreferences("ah_auth", Context.MODE_PRIVATE)

    /** Kept in memory only, so a fresh app process always asks for login. */
    var loggedIn by mutableStateOf(false)
        private set

    val hasAccount: Boolean get() = prefs.contains("hash")

    fun logout() { loggedIn = false }

    /** Returns null on success, otherwise a message for the user. */
    suspend fun createAccount(username: String, password: String, confirm: String): String? {
        val name = username.trim()
        if (hasAccount) return "An admin account already exists."
        if (name.length < 3) return "Username needs at least 3 characters."
        if (password.length < 8) return "Password needs at least 8 characters."
        if (password != confirm) return "Passwords do not match."
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hash(password, salt)
        prefs.edit()
            .putString("user", name)
            .putString("salt", encode(salt))
            .putString("hash", encode(hash))
            .apply()
        loggedIn = true
        return null
    }

    suspend fun login(username: String, password: String): String? {
        val waitMs = prefs.getLong("locked_until", 0L) - System.currentTimeMillis()
        if (waitMs > 0) return "Too many attempts. Try again in ${waitMs / 1000 + 1}s."
        val salt = decode(prefs.getString("salt", null) ?: return "Create an account first.")
        val expected = decode(prefs.getString("hash", "").orEmpty())
        val passwordOk = MessageDigest.isEqual(expected, hash(password, salt))
        val userOk = username.trim().equals(prefs.getString("user", ""), ignoreCase = true)
        if (passwordOk && userOk) {
            prefs.edit().remove("fails").remove("locked_until").apply()
            loggedIn = true
            return null
        }
        val fails = prefs.getInt("fails", 0) + 1
        val editor = prefs.edit().putInt("fails", fails)
        if (fails % 5 == 0) editor.putLong("locked_until", System.currentTimeMillis() + 30_000L)
        editor.apply()
        return "Wrong username or password."
    }

    private suspend fun hash(password: String, salt: ByteArray): ByteArray = withContext(Dispatchers.Default) {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(text: String) = Base64.decode(text, Base64.NO_WRAP)
}
