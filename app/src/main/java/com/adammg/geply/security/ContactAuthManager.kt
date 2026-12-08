package com.adammg.geply.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.SecureRandom

object ContactAuthManager {

    private const val PREF_NAME = "geply_secure_auth_prefs"
    private const val FAILED_ATTEMPTS_PREFIX = "fails_"
    private const val LOCKOUT_TIME_PREFIX = "lockout_"
    private const val MAX_FAILED_ATTEMPTS = 5
    private const val LOCKOUT_DURATION_MS = 15 * 60 * 1000L // 15 minutes

    private fun getEncryptedPrefs(context: Context): android.content.SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            EncryptedSharedPreferences.create(
                context,
                PREF_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            // Fallback to standard prefs if hardware-backed keystore fails on specific emulators
            context.getSharedPreferences(PREF_NAME + "_fallback", Context.MODE_PRIVATE)
        }
    }

    fun getOrCreatePassword(context: Context, lookupKey: String): String {
        val prefs = getEncryptedPrefs(context)
        val existing = prefs.getString("pwd_$lookupKey", null)
        if (!existing.isNullOrBlank()) {
            return existing
        }

        // Generate a random 6-digit secure password
        val randomNum = 100000 + SecureRandom().nextInt(900000)
        val newPassword = randomNum.toString()
        prefs.edit().putString("pwd_$lookupKey", newPassword).apply()
        return newPassword
    }

    fun regeneratePassword(context: Context, lookupKey: String): String {
        val randomNum = 100000 + SecureRandom().nextInt(900000)
        val newPassword = randomNum.toString()
        getEncryptedPrefs(context).edit().putString("pwd_$lookupKey", newPassword).apply()
        return newPassword
    }

    fun verifyPassword(context: Context, lookupKey: String, enteredPassword: String): Boolean {
        val prefs = getEncryptedPrefs(context)
        
        // Check rate limiting lockout
        val lockoutKey = LOCKOUT_TIME_PREFIX + lookupKey
        val lockoutUntil = prefs.getLong(lockoutKey, 0L)
        val now = System.currentTimeMillis()
        if (now < lockoutUntil) {
            return false // Locked out due to brute force rate limiting
        }

        val storedPassword = getOrCreatePassword(context, lookupKey)
        val isMatch = storedPassword.equals(enteredPassword.trim(), ignoreCase = true)

        val failKey = FAILED_ATTEMPTS_PREFIX + lookupKey
        if (isMatch) {
            // Reset failed attempts on success
            prefs.edit().remove(failKey).remove(lockoutKey).apply()
            return true
        } else {
            val currentFails = prefs.getInt(failKey, 0) + 1
            if (currentFails >= MAX_FAILED_ATTEMPTS) {
                prefs.edit()
                    .putInt(failKey, currentFails)
                    .putLong(lockoutKey, now + LOCKOUT_DURATION_MS)
                    .apply()
            } else {
                prefs.edit().putInt(failKey, currentFails).apply()
            }
            return false
        }
    }
}
