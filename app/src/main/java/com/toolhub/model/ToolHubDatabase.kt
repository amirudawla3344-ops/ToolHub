package com.toolhub.model

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [Tool::class, ChatMessage::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class ToolHubDatabase : RoomDatabase() {

    abstract fun toolDao(): ToolDao
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        @Volatile
        private var INSTANCE: ToolHubDatabase? = null

        fun getDatabase(context: Context): ToolHubDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ToolHubDatabase::class.java,
                    "toolhub_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class Converters {

    @androidx.room.TypeConverter
    fun fromToolCategory(value: ToolCategory?): String? {
        return value?.name
    }

    @androidx.room.TypeConverter
    fun toToolCategory(value: String?): ToolCategory? {
        return value?.let { ToolCategory.valueOf(it) }
    }

    @androidx.room.TypeConverter
    fun fromMessageType(value: MessageType?): String? {
        return value?.name
    }

    @androidx.room.TypeConverter
    fun toMessageType(value: String?): MessageType? {
        return value?.let { MessageType.valueOf(it) }
    }

    @androidx.room.TypeConverter
    fun fromDate(value: java.util.Date?): Long? {
        return value?.time
    }

    @androidx.room.TypeConverter
    fun toDate(value: Long?): java.util.Date? {
        return value?.let { java.util.Date(it) }
    }

    @androidx.room.TypeConverter
    fun fromStringList(value: List<String>?): String? {
        return value?.joinToString(",")
    }

    @androidx.room.TypeConverter
    fun toStringList(value: String?): List<String> {
        return value?.split(",") ?: emptyList()
    }
}