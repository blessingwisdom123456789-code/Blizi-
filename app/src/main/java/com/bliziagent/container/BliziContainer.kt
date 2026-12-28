package com.bliziagent.container

import android.content.Context
import com.bliziagent.ai.brain.BliziBrain
import com.bliziagent.ai.model.NvidiaModel
import com.bliziagent.ai.personality.BliziPersonality
import com.bliziagent.data.memory.BliziDatabase
import com.bliziagent.data.memory.MemoryStore
import com.bliziagent.data.settings.SettingsRepository
import com.bliziagent.data.security.SecretCipher
import com.bliziagent.tools.PhoneControl
import com.bliziagent.tools.ToolRegistry
import com.bliziagent.tools.Verifier
import com.bliziagent.voice.AndroidTtsFallback
import com.bliziagent.voice.FishAudioTts
import com.bliziagent.voice.SpeechToText
import com.bliziagent.voice.VoiceCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class BliziContainer(context: Context) {
    val applicationContext: Context = context.applicationContext
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settings = SettingsRepository(context, SecretCipher(context), applicationScope)
    val database = BliziDatabase.build(context)
    val memoryStore = MemoryStore(database.memoryDao(), applicationScope)
    val personality = BliziPersonality()
    val nvidiaModel = NvidiaModel(settings, applicationScope)
    val fishAudioTts = FishAudioTts(settings, applicationScope)
    val androidTtsFallback = AndroidTtsFallback(context, applicationScope)
    val speechToText = SpeechToText(context, applicationScope)
    val toolRegistry = ToolRegistry(context, applicationScope)
    val phoneControl = PhoneControl(context, applicationScope)
    val verifier = Verifier(phoneControl, toolRegistry)

    val brain = BliziBrain(
        personality = personality,
        model = nvidiaModel,
        tts = fishAudioTts,
        fallbackTts = androidTtsFallback,
        toolRegistry = toolRegistry,
        phoneControl = phoneControl,
        verifier = verifier,
        memoryStore = memoryStore,
        settings = settings,
        scope = applicationScope,
    )

    val voiceCoordinator = VoiceCoordinator(
        speechToText = speechToText,
        tts = fishAudioTts,
        fallbackTts = androidTtsFallback,
        brain = brain,
        scope = applicationScope,
        context = context
    )
}
