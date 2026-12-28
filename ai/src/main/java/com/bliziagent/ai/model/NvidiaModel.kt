package com.bliziagent.ai.model

import com.bliziagent.data.settings.ModelConfig
import com.bliziagent.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.parse
import okhttp3.MediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody

data class PlannedAction(
    val tool: String,
    val arguments: Map<String, Any>,
    val expectedChange: String?,
    val isLikelyComplete: Boolean
)

data class ModelPlan(
    val action: PlannedAction?,
    val reasoning: String?,
    val rawReply: String
)

class NvidiaModel(
    private val settings: SettingsRepository,
    private val scope: CoroutineScope
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    suspend fun planNextAction(
        systemPrompt: String,
        goal: String,
        screenSummary: String,
        previousActions: List<String>,
        availableTools: List<ToolSpec>
    ): ModelPlan {
        val config: ModelConfig? = settings.currentModelConfig()
        if (config == null || config.apiKey.isBlank()) {
            return ModelPlan(
                action = null,
                reasoning = null,
                rawReply = "No NVIDIA API key configured. Please add it in Settings."
            )
        }

        val toolsJson = availableTools.joinToString(separator = "\n") { "- ${it.name}: ${it.description}" }
        val previousJson = if (previousActions.isNotEmpty()) previousActions.joinToString("\n- ") else "None yet"

        val userPrompt = """
        GOAL: $goal

        SCREEN: $screenSummary

        PREVIOUS ACTIONS:
        $previousJson

        AVAILABLE TOOLS:
        $toolsJson

        Decide the NEXT SINGLE action. Reply with ONLY a JSON object:
        {
          "tool": "tool_name",
          "arguments": {"key": "value"},
          "expectedChange": "what should change on screen",
          "isLikelyComplete": true/false
        }

        If the task is already complete, set tool to "done" and arguments to {}.
        If you need more information, set tool to "ask_user" with arguments {"question": "..."}.
        Do not explain. JSON only.
        """.trimIndent()

        return try {
            val response = chat(systemPrompt, userPrompt, config)
            parsePlan(response)
        } catch (e: Exception) {
            val fallbackConfig = ModelConfig(
                apiKey = config.apiKey,
                baseUrl = config.baseUrl,
                model = "nvidia/nemotron-4-340b-instruct",
                temperature = config.temperature,
                maxTokens = config.maxTokens
            )
            try {
                val response = chat(systemPrompt, userPrompt, fallbackConfig)
                parsePlan(response)
            } catch (e2: Exception) {
                ModelPlan(
                    action = null,
                    reasoning = null,
                    rawReply = "Model unavailable: ${e2.message ?: e2.javaClass.simpleName}"
                )
            }
        }
    }

    private suspend fun chat(systemPrompt: String, userPrompt: String, config: ModelConfig): String = withContext(Dispatchers.IO) {
        val body = buildJsonBody(systemPrompt, userPrompt, config)
        val request = Request.Builder()
            .url("${config.baseUrl}/chat/completions")
            .header("Authorization", "Bearer ${config.apiKey}")
            .header("Content-Type", "application/json")
            .post(RequestBody.Companion.create(body, MediaType.Companion.parse("application/json")))
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw RuntimeException("HTTP ${response.code}: ${response.body?.string() ?: ""}")
            }
            response.body?.string() ?: ""
        }
    }

    private fun buildJsonBody(systemPrompt: String, userPrompt: String, config: ModelConfig): String {
        return """{
  "model": "${escapeJson(config.model)}",
  "messages": [
    {"role": "system", "content": "${escapeJson(systemPrompt)}"},
    {"role": "user", "content": "${escapeJson(userPrompt)}"}
  ],
  "temperature": ${config.temperature},
  "max_tokens": ${config.maxTokens},
  "stream": false
}"""
    }

    private fun escapeJson(s: String): String {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t")
    }

    private fun parsePlan(rawReply: String): ModelPlan {
        val trimmed = rawReply.trim()
        val jsonStart = trimmed.indexOf('{')
        val jsonEnd = trimmed.lastIndexOf('}')
        if (jsonStart >= 0 && jsonEnd > jsonStart) {
            val jsonStr = trimmed.substring(jsonStart, jsonEnd + 1)
            val toolName = extractJsonString(jsonStr, "tool") ?: ""
            val arguments = extractJsonMap(jsonStr, "arguments")
            val expectedChange = extractJsonString(jsonStr, "expectedChange")
            val isComplete = extractJsonString(jsonStr, "isLikelyComplete")?.toBoolean() ?: false

            return ModelPlan(
                action = if (toolName == "done") null else PlannedAction(
                    tool = toolName,
                    arguments = arguments,
                    expectedChange = expectedChange,
                    isLikelyComplete = isComplete
                ),
                reasoning = null,
                rawReply = rawReply
            )
        }

        return ModelPlan(
            action = null,
            reasoning = null,
            rawReply = rawReply
        )
    }

    private fun extractJsonString(json: String, key: String): String? {
        val pattern = "\"${key}\"\\s*:\\s*\"([^\"]*)\"".toRegex()
        return pattern.find(json)?.groupValues?.get(1)
    }

    private fun extractJsonMap(json: String, key: String): Map<String, Any> {
        val pattern = "\"${key}\"\\s*:\\s*\\{([^}]*)\\}".toRegex()
        val match = pattern.find(json)?.groupValues?.get(1)
        val result = mutableMapOf<String, Any>()
        if (match != null) {
            match.split(",").forEach { pair ->
                val kv = pair.split(":", limit = 2)
                if (kv.size == 2) {
                    val k = kv[0].trim().trim('"')
                    val v = kv[1].trim().trim('"')
                    result[k] = v
                }
            }
        }
        return result
    }

    suspend fun verifyApiKey(apiKey: String): Boolean {
        return try {
            val testConfig = ModelConfig(
                apiKey = apiKey,
                baseUrl = "https://integrate.api.nvidia.com/v1",
                model = "nvidia/nemotron-4-340b-instruct",
                temperature = 0.7,
                maxTokens = 10
            )
            chat("You are a test.", "Reply with: ok", testConfig)
            true
        } catch (e: Exception) {
            false
        }
    }
}

data class ToolSpec(
    val name: String,
    val description: String,
    val parameters: Map<String, Any> = emptyMap()
)
