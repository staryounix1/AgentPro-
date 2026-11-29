package com.example.auth

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class LocalAccount(
    val uid: String,
    val email: String,
    val displayName: String?
)

/**
 * On-device account store used when Firebase Auth cannot be reached
 * (missing or invalid google-services configuration). Accounts live only
 * on this device; nothing is synced.
 */
object LocalAuthStore {

    private const val PREFS_NAME = "local_auth"
    private const val KEY_SESSION = "session_email"
    private const val ACCOUNT_PREFIX = "account_"
    private const val SEP = "\u0001"
    private const val PBKDF2_ITERATIONS = 10_000
    private const val PBKDF2_KEY_BITS = 256

    private val secureRandom = SecureRandom()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun normalize(email: String) = email.trim().lowercase()

    fun current(context: Context): LocalAccount? {
        val email = prefs(context).getString(KEY_SESSION, null) ?: return null
        return readAccount(context, email)
    }

    fun signUp(
        context: Context,
        email: String,
        password: String,
        displayName: String?
    ): Result<LocalAccount> {
        val key = normalize(email)
        if (key.isEmpty()) {
            return Result.failure(IllegalStateException("Please enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalStateException("Password must be at least 6 characters."))
        }
        if (readAccount(context, key) != null) {
            return Result.failure(
                IllegalStateException("An account with this email already exists on this device. Try signing in.")
            )
        }
        val salt = ByteArray(16).apply { secureRandom.nextBytes(this) }.toHex()
        val account = LocalAccount(
            uid = "local_" + UUID.randomUUID().toString().replace("-", ""),
            email = key,
            displayName = displayName?.trim()?.take(60)?.takeIf { it.isNotEmpty() }
        )
        val record = listOf(
            account.uid,
            account.displayName ?: "",
            salt,
            hash(password, salt)
        ).joinToString(SEP)
        prefs(context).edit()
            .putString(ACCOUNT_PREFIX + key, record)
            .putString(KEY_SESSION, key)
            .apply()
        return Result.success(account)
    }

    fun signIn(context: Context, email: String, password: String): Result<LocalAccount> {
        val key = normalize(email)
        val raw = prefs(context).getString(ACCOUNT_PREFIX + key, null)
            ?: return Result.failure(
                IllegalStateException("No account for this email on this device. Create one first.")
            )
        val parts = raw.split(SEP)
        if (parts.size < 4) {
            return Result.failure(IllegalStateException("Account data is missing. Create it again."))
        }
        val expectedHash = hash(password, parts[2]).toByteArray()
        val storedHash = parts[3].toByteArray()
        if (!MessageDigest.isEqual(expectedHash, storedHash)) {
            return Result.failure(IllegalStateException("Invalid email or password."))
        }
        val account = readAccount(context, key)
            ?: return Result.failure(IllegalStateException("Account data is missing. Create it again."))
        prefs(context).edit().putString(KEY_SESSION, key).apply()
        return Result.success(account)
    }

    fun signOut(context: Context) {
        prefs(context).edit().remove(KEY_SESSION).apply()
    }

    private fun readAccount(context: Context, key: String): LocalAccount? {
        val raw = prefs(context).getString(ACCOUNT_PREFIX + key, null) ?: return null
        val parts = raw.split(SEP)
        if (parts.size < 4) return null
        return LocalAccount(
            uid = parts[0],
            email = key,
            displayName = parts[1].takeIf { it.isNotEmpty() }
        )
    }

    private fun hash(password: String, salt: String): String {
        val spec = PBEKeySpec(
            password.toCharArray(),
            salt.toByteArray(Charsets.UTF_8),
            PBKDF2_ITERATIONS,
            PBKDF2_KEY_BITS
        )
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
                .toHex()
        } finally {
            spec.clearPassword()
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}

/** True when the failure means Firebase Auth is not usable on this build. */
fun isFirebaseConfigurationError(message: String?): Boolean {
    val text = message?.lowercase() ?: return false
    return text.contains("api key not valid") ||
        text.contains("api_key_invalid") ||
        text.contains("firebaseapp is not initialized") ||
        text.contains("default firebaseapp") ||
        text.contains("configuration missing")
}
