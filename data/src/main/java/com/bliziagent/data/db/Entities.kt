package com.bliziagent.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A chat turn. Short-term memory reads the newest rows; long-term memory keeps them all. */
@Entity(tableName = "messages", indices = [Index("createdAt")])
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String,               // user | assistant
    val content: String,
    val providerId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * A durable fact about the user or their world.
 *
 * `source` distinguishes something the user stated from something BLIZI inferred,
 * because inferred facts must be confirmed before they are trusted.
 */
@Entity(
    tableName = "memories",
    indices = [Index("kind"), Index("createdAt")]
)
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,               // fact | preference | episode | project
    val subject: String,
    val value: String,
    val source: String,             // stated | inferred
    val importance: Int = 3,        // 1..5, drives retrieval ranking
    val createdAt: Long = System.currentTimeMillis(),
    val lastUsedAt: Long = System.currentTimeMillis()
)

/** One step of a plan, checkpointed so a task survives the process being killed. */
@Entity(tableName = "task_steps", indices = [Index("taskId")])
data class TaskStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: String,
    val stepIndex: Int,
    val description: String,
    val actionName: String,
    val state: String,              // pending | running | done | failed
    val evidence: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)
