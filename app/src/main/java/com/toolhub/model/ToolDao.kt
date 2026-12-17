package com.toolhub.model

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ToolDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTools(tools: List<Tool>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTool(tool: Tool)

    @Update
    suspend fun updateTool(tool: Tool)

    @Query("SELECT * FROM tools WHERE category = :category")
    fun getToolsByCategory(category: ToolCategory): Flow<List<Tool>>

    @Query("SELECT * FROM tools WHERE requiresRoot = 0")
    fun getUnrootTools(): Flow<List<Tool>>

    @Query("SELECT * FROM tools WHERE isInstalled = 1")
    fun getInstalledTools(): Flow<List<Tool>>

    @Query("SELECT * FROM tools ORDER BY stars DESC")
    fun getAllTools(): Flow<List<Tool>>

    @Query("SELECT * FROM tools WHERE isDownloaded = 1 ORDER BY name ASC")
    fun getDownloadedTools(): Flow<List<Tool>>

    @Query("SELECT * FROM tools WHERE isFavorite = 1 ORDER BY name ASC")
    fun getFavoriteTools(): Flow<List<Tool>>

    @Query("DELETE FROM tools WHERE id = :id")
    suspend fun deleteToolById(id: String)

    @Query("SELECT * FROM tools WHERE name LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%'")
    fun searchTools(query: String): Flow<List<Tool>>

    @Query("SELECT * FROM tools ORDER BY stars DESC LIMIT :limit")
    fun getTopTools(limit: Int): Flow<List<Tool>>

    @Query("SELECT * FROM tools WHERE id = :id")
    suspend fun getToolById(id: String): Tool?

    @Query("SELECT * FROM tools WHERE isDownloaded = 1")
    suspend fun getDownloadedToolsList(): List<Tool>

    @Query("DELETE FROM tools")
    suspend fun clearAllTools()
}

@Dao
interface ChatMessageDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<ChatMessage>)

    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<ChatMessage>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentMessages(limit: Int): Flow<List<ChatMessage>>

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteMessage(id: Long)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAllMessages()
}