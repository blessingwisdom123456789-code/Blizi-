package com.bliziagent.ai.provider

/**
 * Provider-independent AI boundary. Nothing above this interface may know which
 * vendor answered, and no vendor types may leak through it.
 *
 * This is what makes BLIZI survive a model swap: DeepSeek, Ollama and any future
 * Anthropic-compatible or OpenAI-compatible backend are interchangeable.
 */
interface ModelProvider {

    val id: String

    /** What this provider can actually do. Used by the capability registry. */
    val capabilities: ProviderCapabilities

    /** Short label for the dashboard. */
    val displayName: String

    /** One completion. Non-streaming for milestone 1; streaming arrives in phase 1b. */
    suspend fun complete(request: ModelRequest): ModelResponse
}

data class ProviderCapabilities(
    val supportsStreaming: Boolean = false,
    val supportsVision: Boolean = false,
    val supportsToolUse: Boolean = false,
    val maxContextTokens: Int = 8_192,
    val runsOnDevice: Boolean = false
)

data class ChatMessage(
    val role: Role,
    val content: String
) {
    enum class Role { SYSTEM, USER, ASSISTANT }
}

data class ModelRequest(
    val messages: List<ChatMessage>,
    val systemPrompt: String? = null,
    val maxTokens: Int = 1024,
    val temperature: Double = 0.7
)

sealed interface ModelResponse {
    data class Success(
        val text: String,
        val inputTokens: Int = 0,
        val outputTokens: Int = 0,
        val providerId: String = ""
    ) : ModelResponse

    data class Failure(
        val reason: FailureReason,
        val detail: String
    ) : ModelResponse
}

/**
 * Failure kinds BLIZI must distinguish, because the recovery action differs:
 * a missing key is not the same problem as a flat battery of credit, and neither
 * is the same as being offline.
 */
enum class FailureReason {
    NO_CREDENTIALS,
    INVALID_CREDENTIALS,
    OUT_OF_CREDIT,
    RATE_LIMITED,
    NETWORK_UNAVAILABLE,
    TIMEOUT,
    SERVER_ERROR,
    BAD_RESPONSE,
    PROVIDER_UNREACHABLE
}
