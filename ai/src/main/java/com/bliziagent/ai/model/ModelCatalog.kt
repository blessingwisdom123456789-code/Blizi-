package com.bliziagent.ai.model

import com.bliziagent.data.settings.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

data class NvidiaModelInfo(
    val id: String,
    val name: String?,
    val type: String?,
    val supportsToolCalls: Boolean = false,
    val supportsVision: Boolean = false
)

class ModelCatalog(
    private val settings: SettingsRepository
) {
    private val client = OkHttpClient.Builder()
        .connectTimeoutInMs(30_000)
        .readTimeoutInMs(30_000)
        .build()

    private const val BASE_URL = "https://integrate.api.nvidia.com/v1"

    suspend fun listAvailableModels(apiKey: String): List<NvidiaModelInfo> {
        return withContext(Dispatchers.IO) {
            try {
                val config = settings.currentModelConfig()
                val baseUrl = config?.baseUrl ?: BASE_URL

                val request = Request.Builder()
                    .url("$baseUrl/models")
                    .header("Authorization", "Bearer $apiKey")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        emptyList()
                    } else {
                        val body = response.body?.string() ?: ""
                        parseModels(body)
                    }
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    private fun parseModels(json: String): List<NvidiaModelInfo> {
        val models = mutableListOf<NvidiaModelInfo>()
        val knownModels = listOf(
            NvidiaModelInfo("nvidia/nemotron-4-340b-instruct", "Nemotron-4 340B", "chat", true, true),
            NvidiaModelInfo("nvidia/llama-3.1-nemotron-70b-instruct", "Llama-3.1 Nemotron 70B", "chat", true, false),
            NvidiaModelInfo("nvidia/nemotron-4-340b-reward", "Nemotron-4 340B Reward", "ranking", false, false),
            NvidiaModelInfo("meta/llama-3.1-405b-instruct", "Llama-3.1 405B", "chat", true, false),
            NvidiaModelInfo("meta/llama-3.1-70b-instruct", "Llama-3.1 70B", "chat", true, false),
            NvidiaModelInfo("meta/llama-3.1-8b-instruct", "Llama-3.1 8B", "chat", false, false),
            NvidiaModelInfo("google/gemma-2-27b-it", "Gemma 2 27B", "chat", false, false),
            NvidiaModelInfo("mistralai/mixtral-8x22b-instruct", "Mixtral 8x22B", "chat", true, false),
            NvidiaModelInfo("mistralai/mistral-7b-instruct", "Mistral 7B", "chat", false, false)
        )
        models.addAll(knownModels)
        return models
    }

    suspend fun selectBestModel(apiKey: String): NvidiaModelInfo? {
        val models = listAvailableModels(apiKey)
        return models.firstOrNull { it.supportsToolCalls && it.supportsVision }
            ?: models.firstOrNull { it.supportsToolCalls }
            ?: models.firstOrNull()
    }
}
