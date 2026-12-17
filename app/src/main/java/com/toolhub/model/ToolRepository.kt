package com.toolhub.model

import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ToolRepository @Inject constructor(
    private val toolDao: ToolDao,
    private val chatMessageDao: ChatMessageDao
) {

    fun getToolsByCategory(category: ToolCategory): LiveData<List<Tool>> {
        return toolDao.getToolsByCategory(category).asLiveData()
    }

    fun getUnrootTools(): LiveData<List<Tool>> {
        return toolDao.getUnrootTools().asLiveData()
    }

    fun getInstalledTools(): LiveData<List<Tool>> {
        return toolDao.getInstalledTools().asLiveData()
    }

    fun searchTools(query: String): LiveData<List<Tool>> {
        return toolDao.searchTools(query).asLiveData()
    }

    fun getTopTools(limit: Int): LiveData<List<Tool>> {
        return toolDao.getTopTools(limit).asLiveData()
    }

    suspend fun insertTools(tools: List<Tool>) {
        toolDao.insertTools(tools)
    }

    suspend fun insertTool(tool: Tool) {
        toolDao.insertTool(tool)
    }

    suspend fun updateTool(tool: Tool) {
        toolDao.updateTool(tool)
    }

    suspend fun getToolById(id: String): Tool? {
        return toolDao.getToolById(id)
    }

    suspend fun getDownloadedToolsList(): List<Tool> {
        return toolDao.getDownloadedToolsList()
    }

    suspend fun clearAllTools() {
        toolDao.clearAllTools()
    }

    suspend fun deleteTool(id: String) {
        toolDao.deleteToolById(id)
    }

    fun getAllToolsFlow(): Flow<List<Tool>> = toolDao.getAllTools()

    fun getDownloadedToolsFlow(): Flow<List<Tool>> = toolDao.getDownloadedTools()

    fun getFavoriteToolsFlow(): Flow<List<Tool>> = toolDao.getFavoriteTools()

    fun getAllMessagesFlow(): Flow<List<ChatMessage>> = chatMessageDao.getAllMessages()

    fun getAllMessages(): LiveData<List<ChatMessage>> {
        return chatMessageDao.getAllMessages().asLiveData()
    }

    fun getRecentMessages(limit: Int): LiveData<List<ChatMessage>> {
        return chatMessageDao.getRecentMessages(limit).asLiveData()
    }

    suspend fun insertMessage(message: ChatMessage) {
        chatMessageDao.insertMessage(message)
    }

    suspend fun insertMessages(messages: List<ChatMessage>) {
        chatMessageDao.insertMessages(messages)
    }

    suspend fun deleteMessage(id: Long) {
        chatMessageDao.deleteMessage(id)
    }

    suspend fun clearAllMessages() {
        chatMessageDao.clearAllMessages()
    }
}