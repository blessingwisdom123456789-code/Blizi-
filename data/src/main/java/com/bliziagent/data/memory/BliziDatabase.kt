package com.bliziagent.data.memory

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "memory_entries")
data class MemoryEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val key: String,
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface MemoryDao {
    @Insert
    suspend fun insert(memory: MemoryEntry): Long

    @Query("SELECT * FROM memory_entries ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<MemoryEntry>

    @Query("SELECT * FROM memory_entries WHERE text LIKE '%' || :query || '%' LIMIT :limit")
    suspend fun search(query: String, limit: Int): List<MemoryEntry>

    @Query("SELECT COUNT(*) FROM memory_entries WHERE key = :key")
    suspend fun countByKey(key: String): Int

    @Query("DELETE FROM memory_entries WHERE key = :key")
    suspend fun deleteByKey(key: String)
}

@Database(entities = [MemoryEntry::class], version = 1)
abstract class BliziDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao

    companion object {
        @Volatile private var instance: BliziDatabase? = null

        fun build(context: Context): BliziDatabase {
            return instance ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    BliziDatabase::class.java,
                    "blizi_memory.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
        }
    }
}
