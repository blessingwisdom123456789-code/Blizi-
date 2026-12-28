package com.bliziagent.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [MessageEntity::class, MemoryEntity::class, TaskStepEntity::class],
    version = 1,
    exportSchema = false
)
abstract class BliziDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao
    abstract fun memoryDao(): MemoryDao
    abstract fun taskStepDao(): TaskStepDao

    companion object {
        private const val NAME = "blizi.db"

        @Volatile private var instance: BliziDatabase? = null

        fun get(context: Context): BliziDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                BliziDatabase::class.java,
                NAME
            ).fallbackToDestructiveMigration().build().also { instance = it }
        }
    }
}
