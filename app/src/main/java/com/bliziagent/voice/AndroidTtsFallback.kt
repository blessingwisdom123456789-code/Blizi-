package com.bliziagent.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineScope

class AndroidTtsFallback(
    private val context: Context,
    private val scope: CoroutineScope
) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var isSpeaking = false

    init {
        tts = TextToSpeech(context, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            // TTS ready
        }
    }

    fun speak(text: String) {
        tts?.let { t ->
            isSpeaking = true
            t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "BliziTts")
            isSpeaking = false
        }
    }

    fun stop() {
        tts?.stop()
        isSpeaking = false
    }

    fun isSpeaking(): Boolean = isSpeaking

    fun destroy() {
        tts?.shutdown()
        tts = null
    }
}
