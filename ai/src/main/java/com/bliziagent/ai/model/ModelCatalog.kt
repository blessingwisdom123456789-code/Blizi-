package com.bliziagent.ai.model

import com.bliziagent.data.settings.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
    private const val BASE_URL = "https://integrate.api.nvidia.com/v1"

    suspend fun listAvailableModels(apiKey: String): List<NvidiaModelInfo> {
        // Known NVIDIA NIM models - no network parsing needed
        return listOf(
            NvidiaModelInfo("nvidia/nemotron-4-340b-instruct", "Nemotron-4 340B", "chat", true, true),
            NvidiaModelInfo("nvidia/llama-3.1-nemotron-70b-instruct", "Llama-3.1 Nemotron 70B", "chat", true, false),
            NvidiaModelInfo("meta/llama-3.1-405b-instruct", "Llama-3.1 405B", "chat", true, false),
            NvidiaModelInfo("meta/llama-3.1-70b-instruct", "Llama-3.1 70B", "chat", true, false),
            NvidiaModelInfo("meta/llama-3.1-8b-instruct", "Llama-3.1 8B", "chat", false, false),
            NvidiaModelInfo("google/gemma-2-27b-it", "Gemma 2 27B", "chat", false, false)
        )
    }

    suspend fun selectBestModel(apiKey: String): NvidiaModelInfo? {
        val models = listAvailableModels(apiKey)
        return models.firstOrNull { it.supportsToolCalls && it.supportsVision }
            ?: models.firstOrNull { it.supportsToolCalls }
            ?: models.firstOrNull()
    }
}
