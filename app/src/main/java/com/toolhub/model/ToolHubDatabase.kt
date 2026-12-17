package com.toolhub.model

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Tool::class, ChatMessage::class],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class ToolHubDatabase : RoomDatabase() {

    abstract fun toolDao(): ToolDao
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        @Volatile
        private var INSTANCE: ToolHubDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tools ADD COLUMN whatItDoes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tools ADD COLUMN isReady INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE tools ADD COLUMN botNote TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getDatabase(context: Context): ToolHubDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ToolHubDatabase::class.java,
                    "toolhub_database"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .build()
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