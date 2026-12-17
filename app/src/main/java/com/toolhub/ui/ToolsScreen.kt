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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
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
    val botStatus by viewModel.botStatus.collectAsState()
    val addToolState by viewModel.addToolState.collectAsState()
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ToolCategory?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var toolName by remember { mutableStateOf("") }
    var toolDesc by remember { mutableStateOf("") }
    var toolPurpose by remember { mutableStateOf("") }
    var dialogMessage by remember { mutableStateOf("") }

    LaunchedEffect(addToolState) {
        when (val s = addToolState) {
            is AddToolState.Found -> {
                showAddDialog = false
                dialogMessage = ""
                toolName = ""
                toolDesc = ""
                toolPurpose = ""
                query = ""
                viewModel.resetAddToolState()
            }
            is AddToolState.NotFound -> {
                dialogMessage = s.message
                viewModel.resetAddToolState()
            }
            is AddToolState.Failed -> {
                dialogMessage = s.message
                viewModel.resetAddToolState()
            }
            else -> {}
        }
    }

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
                text = "Add Tool",
                onClick = {
                    toolName = query.trim()
                    toolDesc = ""
                    toolPurpose = ""
                    dialogMessage = ""
                    viewModel.resetAddToolState()
                    showAddDialog = true
                },
                enabled = !isLoading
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

        if (botStatus.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(botStatus, color = Color(0xFFA7F3D0), fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                        onSecondary = { viewModel.removeTool(tool) },
                        onRun = { viewModel.runTool(tool) },
                        runEnabled = !isLoading
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isLoading) {
                    showAddDialog = false
                    dialogMessage = ""
                    viewModel.resetAddToolState()
                }
            },
            containerColor = Color(0xFF0E1525),
            title = {
                Text("Add Tool", color = Color.White, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = toolName,
                        onValueChange = { toolName = it },
                        label = { Text("Tool name ya owner/repo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = dialogFieldColors()
                    )
                    OutlinedTextField(
                        value = toolDesc,
                        onValueChange = { toolDesc = it },
                        label = { Text("Description") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        colors = dialogFieldColors()
                    )
                    OutlinedTextField(
                        value = toolPurpose,
                        onValueChange = { toolPurpose = it },
                        label = { Text("Ye tool ye kaam karta hai (ek line)") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        colors = dialogFieldColors()
                    )
                    Text(
                        "Bot pehle GitHub pe check karega. Tool mojood hua to save hoga, warna 'Ye tool GitHub pe mojood nahi hai' dikhega.",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                    if (addToolState is AddToolState.Checking) {
                        Text(
                            "Bot GitHub pe dhoond raha hai...",
                            color = NeonCyan,
                            fontSize = 11.sp
                        )
                    }
                    if (dialogMessage.isNotBlank()) {
                        Text(
                            dialogMessage,
                            color = Color(0xFFFCA5A5),
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                GradientButton(
                    text = if (addToolState is AddToolState.Checking) "Checking..." else "Save",
                    onClick = {
                        dialogMessage = ""
                        viewModel.addCustomTool(toolName, toolDesc, toolPurpose)
                    },
                    enabled = toolName.trim().isNotEmpty() && addToolState !is AddToolState.Checking && !isLoading
                )
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddDialog = false
                        dialogMessage = ""
                        viewModel.resetAddToolState()
                    },
                    enabled = !isLoading
                ) {
                    Text("Cancel", color = Color(0xFF94A3B8))
                }
            }
        )
    }
}

@Composable
private fun dialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = NeonCyan,
    unfocusedBorderColor = Color(0xFF334155),
    cursorColor = NeonCyan,
    focusedContainerColor = Color(0xFF0E1525),
    unfocusedContainerColor = Color(0xFF0E1525),
    focusedLabelColor = NeonCyan,
    unfocusedLabelColor = Color(0xFF8CA0BC)
)
