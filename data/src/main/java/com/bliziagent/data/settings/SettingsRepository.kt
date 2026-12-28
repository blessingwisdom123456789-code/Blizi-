package com.bliziagent.data.settings

import android.content.Context
import android.content.SharedPreferences
import com.bliziagent.data.security.SecretCipher
import kotlinx.coroutines.CoroutineScope

data class ModelConfig(
    val apiKey: String,
    val baseUrl: String,
    val model: String,
    val temperature: Double,
    val maxTokens: Int
)

data class VoiceConfig(
    val fishAudioApiKey: String,
    val fishAudioModelId: String,
    val voiceEnabled: Boolean
)

data class AppSettings(
    val modelConfig: ModelConfig?,
    val voiceConfig: VoiceConfig?,
    val accessibilityEnabled: Boolean,
    val notificationAccessEnabled: Boolean
)

class SettingsRepository(
    private val context: Context,
    private val secretCipher: SecretCipher,
    private val scope: CoroutineScope
) {
    private val KEY_NVIDIA_API_KEY = "nvidia_api_key"
    private val KEY_NVIDIA_BASE_URL = "nvidia_base_url"
    private val KEY_NVIDIA_MODEL = "nvidia_model"
    private val KEY_FISH_API_KEY = "fish_audio_api_key"
    private val KEY_FISH_MODEL_ID = "fish_audio_model_id"
    private val KEY_VOICE_ENABLED = "voice_enabled"

    suspend fun saveNvidiaConfigSync(
        apiKey: String,
        baseUrl: String,
        model: String,
        temperature: Double,
        maxTokens: Int
    ) {
        val encrypted = secretCipher.encrypt(apiKey)
        val prefs = context.getSharedPreferences("blizi_settings_sync", Context.MODE_PRIVATE)
        val editor = prefs.edit()
        editor.putString(KEY_NVIDIA_API_KEY, encrypted)
        editor.putString(KEY_NVIDIA_BASE_URL, baseUrl)
        editor.putString(KEY_NVIDIA_MODEL, model)
        editor.putString("nvidia_temperature", temperature.toString())
        editor.putString("nvidia_max_tokens", maxTokens.toString())
        editor.apply()
    }

    suspend fun saveFishAudioConfigSync(apiKey: String, modelId: String, enabled: Boolean) {
        val encrypted = secretCipher.encrypt(apiKey)
        val prefs = context.getSharedPreferences("blizi_settings_sync", Context.MODE_PRIVATE)
        val editor = prefs.edit()
        editor.putString(KEY_FISH_API_KEY, encrypted)
        editor.putString(KEY_FISH_MODEL_ID, modelId)
        editor.putString(KEY_VOICE_ENABLED, enabled.toString())
        editor.apply()
    }

    fun currentModelConfig(): ModelConfig? {
        val prefs = context.getSharedPreferences("blizi_settings_sync", Context.MODE_PRIVATE)
        val encryptedKey = prefs.getString(KEY_NVIDIA_API_KEY, null) ?: return null
        val apiKey = secretCipher.decrypt(encryptedKey)
        val baseUrl = prefs.getString(KEY_NVIDIA_BASE_URL, "https://integrate.api.nvidia.com/v1")!!
        val model = prefs.getString(KEY_NVIDIA_MODEL, "nvidia/nemotron-4-340b-instruct")!!
        val temp = prefs.getString("nvidia_temperature", "0.7")!!.toDouble()
        val maxTokens = prefs.getString("nvidia_max_tokens", "1024")!!.toInt()

        return ModelConfig(
            apiKey = apiKey,
            baseUrl = baseUrl,
            model = model,
            temperature = temp,
            maxTokens = maxTokens
        )
    }

    fun currentVoiceConfig(): VoiceConfig? {
        val prefs = context.getSharedPreferences("blizi_settings_sync", Context.MODE_PRIVATE)
        val encryptedKey = prefs.getString(KEY_FISH_API_KEY, null) ?: return null
        val apiKey = secretCipher.decrypt(encryptedKey)
        val modelId = prefs.getString(KEY_FISH_MODEL_ID, "")!!
        val enabled = prefs.getString(KEY_VOICE_ENABLED, "true").toBoolean()

        return VoiceConfig(
            fishAudioApiKey = apiKey,
            fishAudioModelId = modelId,
            voiceEnabled = enabled
        )
    }
}
