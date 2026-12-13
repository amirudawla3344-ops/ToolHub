package com.toolhub.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.*

@Serializable
@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val content: String,
    val isUser: Boolean,
    val timestamp: Date = Date(),
    val messageType: MessageType = MessageType.TEXT,
    val relatedTools: List<String> = emptyList()
)

@Serializable
enum class MessageType {
    TEXT,
    TOOL_LIST,
    TOOL_CODE,
    TOOL_INSTALL,
    TOOL_RUN,
    ERROR,
    SYSTEM
}