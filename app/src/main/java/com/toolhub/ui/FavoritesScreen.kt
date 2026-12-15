package com.toolhub.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FavoritesScreen(viewModel: MainViewModel) {
    val favorites by viewModel.favoriteTools.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var query by remember { mutableStateOf("") }

    val filtered = remember(favorites, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) favorites
        else favorites.filter {
            it.name.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.repoOwner.lowercase().contains(q)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        GlowHeader(
            title = "Favorites",
            subtitle = "${favorites.size} favorite tools • Star icon se favorite add/remove karo",
            modifier = Modifier.padding(top = 12.dp, bottom = 10.dp)
        )

        androidx.compose.material3.OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Favorite tools search karo...", color = Color(0xFF64748B), fontSize = 13.sp) },
            singleLine = true,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = NeonCyan,
                unfocusedBorderColor = Color(0xFF334155),
                cursorColor = NeonCyan,
                focusedContainerColor = Color(0xFF0E1525),
                unfocusedContainerColor = Color(0xFF0E1525)
            )
        )

        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            EmptyStateBox(
                title = if (favorites.isEmpty()) "Favorites khali hai" else "Kuch nahi mila",
                message = if (favorites.isEmpty()) {
                    "Tools page pe kisi tool ke star icon par tap karo, wo yahan favorites me aa jayega."
                } else {
                    "Search ke hisaab se koi favorite tool nahi mila."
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
                        actionLabel = if (tool.isDownloaded) "Run" else "Download",
                        onAction = {
                            if (tool.isDownloaded) viewModel.runTool(tool) else viewModel.downloadTool(tool)
                        },
                        onToggleFavorite = { viewModel.toggleFavorite(tool) },
                        actionEnabled = !isLoading,
                        secondaryLabel = "Remove",
                        onSecondary = { viewModel.removeTool(tool) }
                    )
                }
            }
        }
    }
}
