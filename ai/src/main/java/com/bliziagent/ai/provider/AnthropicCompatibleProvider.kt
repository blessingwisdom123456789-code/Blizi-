package com.bliziagent.ai.provider

import com.bliziagent.ai.net.Transport
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * One implementation serves every backend that speaks the Anthropic Messages API.
 *
 * DeepSeek's endpoint and a local Ollama server both accept POST /v1/messages with
 * an anthropic-version header, so switching between cloud and offline is a base-URL
 * change rather than a code change. That is what keeps BLIZI model-independent.
 */
class AnthropicCompatibleProvider(
    override val id: String,
    override val displayName: String,
    private val baseUrl: String,
    private val apiKey: String,
    private val model: String,
    override val capabilities: ProviderCapabilities,
    private val transport: Transport = Transport(),
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true }
) : ModelProvider {

    override suspend fun complete(request: ModelRequest): ModelResponse {
        if (baseUrl.isBlank()) {
            return ModelResponse.Failure(FailureReason.NO_CREDENTIALS, "No endpoint configured for $displayName.")
        }
        // A local server legitimately runs without a key; a cloud one does not.
        if (apiKey.isBlank() && !capabilities.runsOnDevice) {
            return ModelResponse.Failure(
                FailureReason.NO_CREDENTIALS,
                "$displayName needs an API key. Open Settings to add one."
            )
        }

        val payload = buildJsonObject {
            put("model", model)
            put("max_tokens", request.maxTokens)
            request.systemPrompt?.let { put("system", it) }
            put("messages", buildJsonArray {
                request.messages.forEach { m ->
                    add(buildJsonObject {
                        put("role", if (m.role == ChatMessage.Role.ASSISTANT) "assistant" else "user")
                        put("content", m.content)
                    })
                }
            })
        }.toString()

        val headers = buildMap {
            put("Content-Type", "application/json")
            put("anthropic-version", "2023-06-01")
            if (apiKey.isNotBlank()) put("x-api-key", apiKey)
        }

        val url = baseUrl.trimEnd('/') + "/v1/messages"
        val result = transport.postJson(url, payload, headers)

        return result.fold(
            onSuccess = { http -> parse(http.code, http.body) },
            onFailure = { e ->
                val kind = if (e is java.net.UnknownHostException || e is java.net.ConnectException) {
                    FailureReason.NETWORK_UNAVAILABLE
                } else FailureReason.PROVIDER_UNREACHABLE
                ModelResponse.Failure(kind, e.message ?: e::class.java.simpleName)
            }
        )
    }

    private fun parse(code: Int, body: String): ModelResponse {
        if (code == 200) {
            return try {
                val root = json.parseToJsonElement(body).jsonObject
                val type = root["type"]?.jsonPrimitive?.contentOrNull
                if (type != "message") {
                    return ModelResponse.Failure(
                        FailureReason.BAD_RESPONSE,
                        "Endpoint replied in an unexpected shape (type=$type)."
                    )
                }
                val blocks = root["content"]?.jsonArray
                val text = buildString {
                    blocks?.forEach { b ->
                        val o = b.jsonObject
                        if (o["type"]?.jsonPrimitive?.contentOrNull == "text") {
                            append(o["text"]?.jsonPrimitive?.contentOrNull.orEmpty())
                        }
                    }
                }
                val usage = root["usage"]?.jsonObject
                ModelResponse.Success(
                    text = text.ifBlank { "(empty reply)" },
                    inputTokens = usage?.get("input_tokens")?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0,
                    outputTokens = usage?.get("output_tokens")?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0,
                    providerId = id
                )
            } catch (e: Exception) {
                ModelResponse.Failure(FailureReason.BAD_RESPONSE, e.message ?: "Could not read the reply.")
            }
        }

        // Map the status code to something the engine can act on.
        val reason = when (code) {
            401, 403 -> FailureReason.INVALID_CREDENTIALS
            402 -> FailureReason.OUT_OF_CREDIT
            429 -> FailureReason.RATE_LIMITED
            in 500..599 -> FailureReason.SERVER_ERROR
            else -> FailureReason.BAD_RESPONSE
        }
        return ModelResponse.Failure(reason, "HTTP $code: ${body.take(300)}")
    }
}
