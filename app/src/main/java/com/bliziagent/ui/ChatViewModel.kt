package com.bliziagent.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bliziagent.ai.provider.ChatMessage
import com.bliziagent.ai.provider.FailureReason
import com.bliziagent.ai.provider.ModelRequest
import com.bliziagent.ai.provider.ModelResponse
import com.bliziagent.ai.provider.Providers
import com.bliziagent.di.Container
import com.bliziagent.core.registry.Capability
import com.bliziagent.data.db.MessageEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiMessage(val role: String, val text: String, val isError: Boolean = false)

data class ChatUiState(
    val messages: List<UiMessage> = emptyList(),
    val input: String = "",
    val sending: Boolean = false,
    val providerLabel: String = "no model configured",
    val capabilityCount: Int = 0
)

/**
 * Milestone 1 scope: prove the spine. A message goes out to a real provider and a
 * real reply comes back; anything that fails is reported honestly rather than
 * hidden behind a friendly placeholder.
 */
class ChatViewModel(private val container: Container) : ViewModel() {

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    private val _capabilities = MutableStateFlow<List<Capability>>(emptyList())
    val capabilities: StateFlow<List<Capability>> = _capabilities.asStateFlow()

    init {
        refreshCapabilities()
        viewModelScope.launch {
            val recent = container.db.messageDao().recent(20).reversed()
            _state.update { st ->
                st.copy(messages = recent.map { UiMessage(it.role, it.content) })
            }
        }
    }

    fun refreshCapabilities() {
        val registry = container.capabilityRegistry()
        _capabilities.value = registry.all()
        val provider = container.activeProvider()
        _state.update {
            it.copy(
                providerLabel = provider?.displayName ?: "no model configured — add a key in Settings",
                capabilityCount = registry.usable().size
            )
        }
    }

    fun onInputChange(value: String) {
        _state.update { it.copy(input = value) }
    }

    fun send() {
        val text = _state.value.input.trim()
        if (text.isEmpty() || _state.value.sending) return

        _state.update {
            it.copy(
                input = "",
                sending = true,
                messages = it.messages + UiMessage("user", text)
            )
        }

        viewModelScope.launch {
            container.db.messageDao().insert(MessageEntity(role = "user", content = text))

            val provider = container.activeProvider()
            val response: ModelResponse = if (provider == null) {
                ModelResponse.Failure(
                    FailureReason.NO_CREDENTIALS,
                    "No model is configured. Open Settings and add a DeepSeek key, " +
                        "or start Ollama in Termux to use the offline model."
                )
            } else {
                provider.complete(
                    ModelRequest(
                        messages = listOf(ChatMessage(ChatMessage.Role.USER, text)),
                        systemPrompt = SYSTEM_PROMPT,
                        maxTokens = 1024
                    )
                )
            }

            when (response) {
                is ModelResponse.Success -> {
                    container.db.messageDao().insert(
                        MessageEntity(
                            role = "assistant",
                            content = response.text,
                            providerId = response.providerId
                        )
                    )
                    _state.update {
                        it.copy(
                            sending = false,
                            messages = it.messages + UiMessage("assistant", response.text)
                        )
                    }
                }
                is ModelResponse.Failure -> {
                    _state.update {
                        it.copy(
                            sending = false,
                            messages = it.messages + UiMessage(
                                "assistant",
                                explain(response),
                                isError = true
                            )
                        )
                    }
                }
            }
            refreshCapabilities()
        }
    }

    /**
     * Failures are translated into what the user can actually do about them.
     * BLIZI never pretends a broken call succeeded.
     */
    private fun explain(f: ModelResponse.Failure): String = when (f.reason) {
        FailureReason.NO_CREDENTIALS ->
            "I have no model configured yet, so I cannot answer.\n\n" +
                "Add a DeepSeek key in Settings, or run Ollama in Termux for offline use."
        FailureReason.INVALID_CREDENTIALS ->
            "The API key was rejected. Check it in Settings.\n\n${f.detail}"
        FailureReason.OUT_OF_CREDIT ->
            "The DeepSeek account has no balance. Top up, or switch to the offline model."
        FailureReason.RATE_LIMITED ->
            "I am being rate limited. Wait a moment and try again."
        FailureReason.NETWORK_UNAVAILABLE ->
            "There is no internet connection. Start Ollama in Termux to use the offline model."
        FailureReason.TIMEOUT ->
            "The request timed out. Try again, or send a shorter message."
        FailureReason.SERVER_ERROR ->
            "The provider had a server error. This is on their side, not yours.\n\n${f.detail}"
        FailureReason.PROVIDER_UNREACHABLE ->
            "I could not reach the provider endpoint.\n\n${f.detail}"
        FailureReason.BAD_RESPONSE ->
            "The provider replied in a format I could not read.\n\n${f.detail}"
    }

    companion object {
        private val SYSTEM_PROMPT = """
            You are BLIZI, a personal AI assistant living on the user's Android phone.
            Be direct and practical. Use plain language; Nigerian Pidgin is welcome when
            the user uses it. Keep answers short unless the user asks for detail.
            Never claim you performed an action on the phone — you cannot yet.
        """.trimIndent()
    }
}
