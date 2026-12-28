package com.bliziagent.ai.provider

/**
 * Factories for the two shipped backends. Both go through the same class, so a
 * third vendor only needs a new factory here - no changes anywhere above.
 */
object Providers {

    const val DEEPSEEK_ID = "deepseek"
    const val OLLAMA_ID = "ollama"

    val DEEPSEEK_BASE_URL = "https://api.deepseek.com/anthropic"
    val DEEPSEEK_MODEL = "deepseek-flash"
    val OLLAMA_BASE_URL = "http://127.0.0.1:11434"
    val OLLAMA_MODEL = "qwen2.5-coder:1.5b"

    /** Cloud primary. Needs a key stored in encrypted preferences. */
    fun deepSeek(apiKey: String, model: String = DEEPSEEK_MODEL): ModelProvider =
        AnthropicCompatibleProvider(
            id = DEEPSEEK_ID,
            displayName = "DeepSeek Flash (cloud)",
            baseUrl = DEEPSEEK_BASE_URL,
            apiKey = apiKey,
            model = model,
            capabilities = ProviderCapabilities(
                supportsStreaming = true,
                supportsVision = true,
                supportsToolUse = true,
                maxContextTokens = 1_000_000,
                runsOnDevice = false
            )
        )

    /**
     * Offline fallback served by an Ollama instance the user runs separately in
     * Termux. It needs no key, but it is slow - measured at about 6.6 tokens/sec
     * on this device - so it is used only when the network is gone.
     */
    fun ollama(model: String = OLLAMA_MODEL): ModelProvider =
        AnthropicCompatibleProvider(
            id = OLLAMA_ID,
            displayName = "Ollama (on-device)",
            baseUrl = OLLAMA_BASE_URL,
            apiKey = "",
            model = model,
            capabilities = ProviderCapabilities(
                supportsStreaming = false,
                supportsVision = false,
                supportsToolUse = false,
                maxContextTokens = 4_096,
                runsOnDevice = true
            )
        )
}
