package com.bliziagent.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Insert suspend fun insert(message: MessageEntity): Long

    /** Rolling conversational window. */
    @Query("SELECT * FROM messages ORDER BY createdAt DESC LIMIT :limit")
    suspend fun recent(limit: Int): List<MessageEntity>

    @Query("SELECT * FROM messages ORDER BY createdAt DESC LIMIT :limit")
    fun recentFlow(limit: Int): Flow<List<MessageEntity>>

    @Query("DELETE FROM messages") suspend fun clearAll()
}

@Dao
interface MemoryDao {
    @Insert suspend fun insert(memory: MemoryEntity): Long

    /** Keyword search first; ranking by importance and recency happens in the assembler. */
    @Query(
        "SELECT * FROM memories WHERE subject LIKE '%' || :q || '%' " +
            "OR value LIKE '%' || :q || '%' ORDER BY importance DESC, lastUsedAt DESC LIMIT :limit"
    )
    suspend fun search(q: String, limit: Int): List<MemoryEntity>

    @Query("SELECT * FROM memories ORDER BY importance DESC, lastUsedAt DESC LIMIT :limit")
    fun allFlow(limit: Int): Flow<List<MemoryEntity>>

    @Query("UPDATE memories SET lastUsedAt = :t WHERE id = :id")
    suspend fun touch(id: Long, t: Long = System.currentTimeMillis())

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface TaskStepDao {
    @Insert suspend fun insert(step: TaskStepEntity): Long

    @Update suspend fun update(step: TaskStepEntity)

    @Query("SELECT * FROM task_steps WHERE taskId = :taskId ORDER BY stepIndex ASC")
    suspend fun forTask(taskId: String): List<TaskStepEntity>

    @Query("SELECT * FROM task_steps WHERE state != 'done' ORDER BY updatedAt DESC")
    suspend fun unfinished(): List<TaskStepEntity>

    @Query("DELETE FROM task_steps WHERE taskId = :taskId")
    suspend fun clearTask(taskId: String)
}
