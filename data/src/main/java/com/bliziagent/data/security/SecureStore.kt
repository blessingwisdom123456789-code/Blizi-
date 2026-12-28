package com.bliziagent.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * API keys live only here, encrypted with a hardware-backed key.
 *
 * Rules enforced by this class: keys are never written to plain preferences,
 * never logged, never placed in source control and never returned for display
 * once stored.
 */
class SecureStore(context: Context) {

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun setApiKey(providerId: String, key: String) {
        prefs.edit().putString(keyName(providerId), key.trim()).apply()
    }

    fun getApiKey(providerId: String): String =
        prefs.getString(keyName(providerId), null).orEmpty()

    fun hasApiKey(providerId: String): Boolean = getApiKey(providerId).isNotBlank()

    /** Only the last four characters are ever shown, and only to confirm which key is loaded. */
    fun maskedKey(providerId: String): String {
        val k = getApiKey(providerId)
        return if (k.length <= 4) "not set" else "****" + k.takeLast(4)
    }

    fun clearApiKey(providerId: String) {
        prefs.edit().remove(keyName(providerId)).apply()
    }

    private fun keyName(providerId: String) = "api_key_$providerId"

    companion object {
        private const val FILE_NAME = "blizi_secure_prefs"
    }
}
