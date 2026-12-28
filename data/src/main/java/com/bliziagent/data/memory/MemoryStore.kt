package com.bliziagent.data.memory

import kotlinx.coroutines.CoroutineScope

class MemoryStore(
    private val memoryDao: MemoryDao,
    private val scope: CoroutineScope
) {
    suspend fun init() {
        // Initialize memory store
    }

    suspend fun save(key: String, text: String) {
        val entry = MemoryEntry(key = key, text = text)
        memoryDao.insert(entry)
    }

    suspend fun saveIfNew(contextText: String, resultText: String) {
        val keyWords = listOf("mom", "mother", "favo", "fex", "olumide", "phone number", "address")
        val lower = (contextText + " " + resultText).lowercase()
        keyWords.forEach { kw ->
            if (lower.contains(kw) && memoryDao.countByKey(kw) == 0) {
                memoryDao.insert(MemoryEntry(key = kw, text = contextText))
            }
        }
    }

    suspend fun search(query: String, limit: Int): List<MemoryEntry> {
        return memoryDao.search(query, limit)
    }

    suspend fun getRecent(limit: Int): List<MemoryEntry> {
        return memoryDao.getRecent(limit)
    }

    suspend fun delete(key: String) {
        memoryDao.deleteByKey(key)
    }
}
