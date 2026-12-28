package com.bliziagent.ai.model

import com.bliziagent.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.parseToJsonElement

data class NvidiaModelConfig(
    val apiKey: String,
    val baseUrl: String = "https://integrate.api.nvidia.com/v1",
    val model: String = "nvidia/nemotron-4-340b-instruct",
    val temperature: Double = 0.7,
    val maxTokens: Int = 1024
)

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
    private val json = Json { ignoreUnknownKeys = true }
    private val JSON_TYPE = MediaType.Companion.parse("application/json")

    suspend fun planNextAction(
        systemPrompt: String,
        goal: String,
        screenSummary: String,
        previousActions: List<String>,
        availableTools: List<ToolSpec>
    ): ModelPlan {
        val config: NvidiaModelConfig = settings.currentModelConfig() ?: NvidiaModelConfig(apiKey = "")
        if (config.apiKey.isBlank()) {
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
            val fallbackConfig = NvidiaModelConfig(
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

    private suspend fun chat(systemPrompt: String, userPrompt: String, config: NvidiaModelConfig): String = withContext(Dispatchers.IO) {
        val body = buildJsonObject {
            put("model", config.model)
            put("messages", buildList {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                add(buildJsonObject {
                    put("role", "user")
                    put("content", userPrompt)
                })
            })
            put("temperature", config.temperature)
            put("max_tokens", config.maxTokens)
            put("stream", false)
        }

        val request = Request.Builder()
            .url("${config.baseUrl}/chat/completions")
            .header("Authorization", "Bearer ${config.apiKey}")
            .header("Content-Type", "application/json")
            .post(RequestBody.Companion.create(body.toString(), JSON_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw RuntimeException("HTTP ${response.code}: ${response.body?.string() ?: ""}")
            }
            val responseBody = response.body?.string() ?: ""
            val responseJson = json.parseToJsonElement(responseBody) as JsonObject
            val choices = responseJson["choices"]?.jsonObject?.jsonArray ?: emptyList()
            val message = choices.firstOrNull()?.jsonObject?.get("message") as? JsonObject ?: emptyMap()
            message["content"]?.toString() ?: ""
        }
    }

    private fun parsePlan(rawReply: String): ModelPlan {
        val trimmed = rawReply.trim()
        val jsonStart = trimmed.indexOf('{')
        val jsonEnd = trimmed.lastIndexOf('}')
        if (jsonStart >= 0 && jsonEnd > jsonStart) {
            val jsonStr = trimmed.substring(jsonStart, jsonEnd + 1)
            val parsed = json.parseToJsonElement(jsonStr) as JsonObject
            val toolName = parsed["tool"]?.toString() ?: ""
            val argsObj = parsed["arguments"] as? JsonObject
            val arguments = argsObj?.entries?.associate { it.key to it.value.toString() } ?: emptyMap()
            val expectedChange = parsed["expectedChange"]?.toString()
            val isComplete = parsed["isLikelyComplete"]?.toString()?.toBoolean() ?: false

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

    suspend fun verifyApiKey(apiKey: String): Boolean {
        return try {
            val testConfig = NvidiaModelConfig(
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
