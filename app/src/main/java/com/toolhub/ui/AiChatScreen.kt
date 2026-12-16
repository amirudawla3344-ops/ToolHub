package com.toolhub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.toolhub.model.ChatMessage
import com.toolhub.model.MessageType

@Composable
fun AiChatScreen(viewModel: MainViewModel, onOpenSettings: () -> Unit) {
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val error by viewModel.error.collectAsState()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .card3d(RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "// NET HUNTER",
                    color = Color(0xFF00FF9C),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    letterSpacing = 2.sp
                )
                Text("TOOLHUB AI", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                val modelLabel = if (settings.selectedModel.isBlank()) {
                    "Model select karo (Settings)"
                } else {
                    "${settings.selectedProvider?.label ?: ""} • ${settings.selectedModel}"
                }
                Text(
                    modelLabel,
                    color = Color(0xFF67E8F9),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { viewModel.clearChat() }) {
                Icon(Icons.Filled.Close, contentDescription = "Clear chat", tint = Color(0xFF94A3B8))
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, contentDescription = "API Settings", tint = Color(0xFF00D4FF))
            }
        }

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty()) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Namaste! Main ToolHub AI hoon.",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Settings me Groq / Gemini / OpenRouter API key add karo, phir kisi bhi model se baat karo. Aap ye bhi bol sakte ho:",
                        color = Color(0xFF94A3B8),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    listOf(
                        "Show me 50 tools",
                        "Add nmap tool",
                        "Download yt-dlp",
                        "Run yt-dlp",
                        "Favorite yt-dlp"
                    ).forEach { hint ->
                        Text(
                            "• $hint",
                            color = Color(0xFF67E8F9),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(messages) { message ->
                        ChatBubble(message)
                    }
                    if (isLoading) {
                        item { TypingBubble() }
                    }
                }
            }
        }

        if (isLoading) {
            LinearProgressIndicator(
                Modifier.fillMaxWidth(),
                color = Color(0xFF00D4FF),
                trackColor = Color(0xFF1E293B)
            )
        }

        error?.let { message ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF7F1D1D))
                    .padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    message,
                    color = Color(0xFFFEE2E2),
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = { viewModel.clearError() }) {
                    Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = Color.White)
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("AI se pucho...", color = Color(0xFF64748B)) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color(0xFF00D4FF),
                    unfocusedBorderColor = Color(0xFF334155),
                    cursorColor = Color(0xFF00D4FF),
                    focusedContainerColor = Color(0xFF121826),
                    unfocusedContainerColor = Color(0xFF121826)
                )
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val query = input.trim()
                    if (query.isNotEmpty()) {
                        viewModel.sendMessage(query)
                        input = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .background(Color(0xFF00D4FF), CircleShape)
            ) {
                Icon(Icons.Filled.Send, contentDescription = "Send", tint = Color(0xFF0A0E17))
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val isUser = message.isUser
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        val shape = RoundedCornerShape(18.dp)
        Box(
            Modifier
                .widthIn(max = 320.dp)
                .card3d(
                    shape = shape,
                    elevation = 8.dp,
                    topColor = when {
                        isUser -> Color(0xFF0E7490)
                        message.messageType == MessageType.ERROR -> Color(0xFF7F1D1D)
                        else -> Color(0xFF1B2740)
                    },
                    bottomColor = when {
                        isUser -> Color(0xFF164E63)
                        message.messageType == MessageType.ERROR -> Color(0xFF5B1616)
                        else -> Color(0xFF0E1525)
                    },
                    borderStart = if (isUser) NeonCyan.copy(alpha = 0.5f) else NeonPurple.copy(alpha = 0.4f),
                    borderEnd = NeonCyan.copy(alpha = 0.25f)
                )
                .padding(12.dp)
        ) {
            Text(
                message.content,
                color = Color(0xFFF8FAFC),
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun TypingBubble() {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = Color(0xFF1E293B),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = Color(0xFF00D4FF),
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text("AI soch raha hai...", color = Color(0xFFCBD5E1), fontSize = 12.sp)
            }
        }
    }
}
