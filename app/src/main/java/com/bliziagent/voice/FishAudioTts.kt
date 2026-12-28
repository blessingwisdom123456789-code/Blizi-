package com.bliziagent.voice

import com.bliziagent.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class FishAudioTts(
    private val settings: SettingsRepository,
    private val scope: CoroutineScope
) {
    private val client = OkHttpClient.Builder()
        .connectTimeoutInMs(30_000)
        .readTimeoutInMs(30_000)
        .build()

    private const val BASE_URL = "https://api.fish.audio/v1"

    suspend fun synthesize(text: String): ByteArray? {
        val config = settings.currentVoiceConfig() ?: return null
        if (config.fishAudioApiKey.isBlank() || config.fishAudioModelId.isBlank()) return null

        return try {
            withContext(Dispatchers.IO) {
                val body = buildJsonObject {
                    put("text", text)
                    put("model", config.fishAudioModelId)
                    put("format", "mp3")
                    put("bit_rate", 128000)
                    put("sample_rate", 44100)
                    put("channel", 1)
                }

                val request = Request.Builder()
                    .url("$BASE_URL/tts")
                    .header("Authorization", "Bearer ${config.fishAudioApiKey}")
                    .header("Content-Type", "application/json")
                    .post(RequestBody.Companion.toMediaType(body.toString(), toMediaType("application/json")!!))
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    response.body?.bytes()
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    fun isAvailable(): Boolean {
        val config = settings.currentVoiceConfig()
        return config != null && config.fishAudioApiKey.isNotBlank() && config.fishAudioModelId.isNotBlank()
    }
}
