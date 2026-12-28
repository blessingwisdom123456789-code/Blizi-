package com.bliziagent.di

import android.content.Context
import com.bliziagent.ai.provider.ModelProvider
import com.bliziagent.ai.provider.Providers
import com.bliziagent.core.registry.CapabilityRegistry
import com.bliziagent.data.db.BliziDatabase
import com.bliziagent.data.security.SecureStore

/**
 * Manual dependency wiring. Deliberately not a DI framework yet: at milestone 1
 * the graph is tiny, and a simple container is easier to test and reason about.
 */
class Container(context: Context) {

    val db: BliziDatabase = BliziDatabase.get(context)
    val secureStore: SecureStore = SecureStore(context)

    fun capabilityRegistry(): CapabilityRegistry {
        val granted = buildSet {
            if (secureStore.hasApiKey(Providers.DEEPSEEK_ID)) add("ai.key.deepseek")
        }
        return CapabilityRegistry(granted)
    }

    /** The provider BLIZI should use right now, or null when none is configured. */
    fun activeProvider(): ModelProvider? {
        val key = secureStore.getApiKey(Providers.DEEPSEEK_ID)
        return if (key.isNotBlank()) Providers.deepSeek(key) else null
    }

    fun offlineProvider(): ModelProvider = Providers.ollama()
}
