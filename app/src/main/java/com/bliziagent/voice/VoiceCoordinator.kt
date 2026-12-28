package com.bliziagent.voice

import android.content.Context
import android.speech.RecognitionListener
import android.speech.SpeechRecognizer
import android.os.Bundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

enum class VoiceState {
    IDLE, LISTENING, THINKING, SPEAKING, ERROR
}

class VoiceCoordinator(
    private val speechToText: SpeechToText,
    private val tts: FishAudioTts,
    private val fallbackTts: AndroidTtsFallback,
    private val brain: BliziBrain,
    private val scope: CoroutineScope,
    private val context: Context
) {
    private var state = VoiceState.IDLE
    private var onStateChange: ((VoiceState) -> Unit)? = null
    private var onPartialTranscript: ((String) -> Unit)? = null
    private var onFinalTranscript: ((String) -> Unit)? = null
    private var onSpokenResponse: ((String) -> Unit)? = null
    private var onError: ((String) -> Unit)? = null

    fun setStateListener(listener: (VoiceState) -> Unit) {
        onStateChange = listener
    }

    fun setTranscriptListeners(partial: ((String) -> Unit)?, final: ((String) -> Unit)?) {
        onPartialTranscript = partial
        onFinalTranscript = final
    }

    fun setResponseListener(listener: (String) -> Unit) {
        onSpokenResponse = listener
    }

    fun setErrorListener(listener: (String) -> Unit) {
        onError = listener
    }

    fun startListening() {
        if (state == VoiceState.SPEAKING) {
            stopSpeaking()
        }
        state = VoiceState.LISTENING
        onStateChange?.invoke(state)

        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                state = VoiceState.IDLE
                onStateChange?.invoke(state)
                onError?.invoke("Speech recognition error: $error")
            }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: emptyList()
                if (matches.isNotEmpty()) {
                    val text = matches.first()
                    onFinalTranscript?.invoke(text)
                    scope.launch {
                        processVoiceInput(text)
                    }
                }
            }
            override fun onPartialResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: emptyList()
                if (matches.isNotEmpty()) {
                    onPartialTranscript?.invoke(matches.first())
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        }

        speechToText.startListening(listener)
    }

    fun stopListening() {
        speechToText.stopListening()
        state = VoiceState.IDLE
        onStateChange?.invoke(state)
    }

    private suspend fun processVoiceInput(text: String) {
        state = VoiceState.THINKING
        onStateChange?.invoke(state)

        try {
            val response = brain.handleRequest(text)
            state = VoiceState.SPEAKING
            onStateChange?.invoke(state)
            onSpokenResponse?.invoke(response)

            val config = context.getSharedPreferences("blizi_settings_sync", Context.MODE_PRIVATE)
            val encryptedKey = config.getString("fish_audio_api_key", null)
            val modelId = config.getString("fish_audio_model_id", "")
            val enabled = config.getString("voice_enabled", "true").toBoolean()

            if (enabled && encryptedKey != null && modelId.isNotEmpty()) {
                val audio = tts.synthesize(response)
                if (audio == null) {
                    fallbackTts.speak(response)
                }
            } else {
                fallbackTts.speak(response)
            }

            state = VoiceState.IDLE
            onStateChange?.invoke(state)
        } catch (e: Exception) {
            state = VoiceState.ERROR
            onStateChange?.invoke(state)
            onError?.invoke(e.message ?: "Unknown error")
        }
    }

    fun speakText(text: String) {
        state = VoiceState.SPEAKING
        onStateChange?.invoke(state)
        fallbackTts.speak(text)
        state = VoiceState.IDLE
        onStateChange?.invoke(state)
    }

    fun stopSpeaking() {
        fallbackTts.stop()
        state = VoiceState.IDLE
        onStateChange?.invoke(state)
    }

    fun destroy() {
        speechToText.destroy()
        fallbackTts.destroy()
    }
}
