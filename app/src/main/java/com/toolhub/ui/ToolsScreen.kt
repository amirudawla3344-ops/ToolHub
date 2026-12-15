package com.toolhub.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.toolhub.model.ToolCategory

@Composable
fun ToolsScreen(viewModel: MainViewModel) {
    val tools by viewModel.toolList.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val error by viewModel.error.collectAsState()
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ToolCategory?>(null) }

    val filtered = remember(tools, query, selectedCategory) {
        val q = query.trim().lowercase()
        tools.filter { tool ->
            (selectedCategory == null || tool.category == selectedCategory) &&
                (
                    q.isEmpty() ||
                        tool.name.lowercase().contains(q) ||
                        tool.description.lowercase().contains(q) ||
                        tool.repoOwner.lowercase().contains(q) ||
                        tool.tags.any { it.lowercase().contains(q) }
                    )
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        GlowHeader(
            title = "Tools Library",
            subtitle = "${tools.size} tools • ${tools.count { it.isDownloaded }} downloaded • Search karo ya naya GitHub tool Add karo",
            modifier = Modifier.padding(top = 12.dp, bottom = 10.dp)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Search tool ya GitHub repo...", color = Color(0xFF64748B), fontSize = 13.sp) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = Color(0xFF334155),
                    cursorColor = NeonCyan,
                    focusedContainerColor = Color(0xFF0E1525),
                    unfocusedContainerColor = Color(0xFF0E1525)
                )
            )
            GradientButton(
                text = "Add",
                onClick = {
                    val q = query.trim()
                    if (q.isNotEmpty()) {
                        viewModel.addToolFromGitHub(q)
                        query = ""
                    }
                },
                enabled = query.trim().isNotEmpty() && !isLoading
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CategoryPill("All", selectedCategory == null, onClick = { selectedCategory = null })
            ToolCategory.values().forEach { category ->
                val label = category.name.lowercase().replaceFirstChar { it.uppercase() }
                CategoryPill(label, selectedCategory == category, onClick = {
                    selectedCategory = if (selectedCategory == category) null else category
                })
            }
        }

        if (isLoading) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                Modifier.fillMaxWidth(),
                color = NeonCyan,
                trackColor = Color(0xFF1E293B)
            )
        }

        if (statusMessage.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(statusMessage, color = NeonCyan, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }

        error?.let { message ->
            Spacer(Modifier.height(6.dp))
            Text(message, color = Color(0xFFFCA5A5), fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }

        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            EmptyStateBox(
                title = if (query.isBlank()) "Koi tool nahi mila" else "Search result khali hai",
                message = if (query.isBlank()) {
                    "Upar search me tool ka naam likh ke Add dabao, naya GitHub tool list me add ho jayega."
                } else {
                    "'$query' ke liye koi tool nahi. Add dabao to GitHub se search karke list me add kar dega."
                }
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 18.dp)
            ) {
                items(filtered, key = { it.id }) { tool ->
                    ToolItem(
                        tool = tool,
                        actionLabel = if (tool.isDownloaded) "Downloaded" else "Download",
                        onAction = { viewModel.downloadTool(tool) },
                        onToggleFavorite = { viewModel.toggleFavorite(tool) },
                        actionEnabled = !tool.isDownloaded && !isLoading,
                        secondaryLabel = "Remove",
                        onSecondary = { viewModel.removeTool(tool) }
                    )
                }
            }
        }
    }
}
