package com.bliziagent.voice

import android.content.Context
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.os.Bundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class SpeechToText(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
    private val results = MutableSharedFlow<String>(extraBufferCapacity = 1)

    fun startListening(listener: RecognitionListener) {
        val intent = android.content.Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        recognizer.startListening(intent)
        recognizer.setRecognitionListener(listener)
    }

    fun stopListening() {
        recognizer.stopListening()
        recognizer.cancel()
    }

    fun destroy() {
        recognizer.destroy()
    }

    val resultFlow = results.asSharedFlow()

    fun emitResult(text: String) {
        scope.launch { results.tryEmit(text) }
    }
}
