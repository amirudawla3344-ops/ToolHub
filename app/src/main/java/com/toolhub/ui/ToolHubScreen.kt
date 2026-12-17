package com.toolhub.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ToolHubScreen(viewModel: MainViewModel) {
    var selectedTab by remember { mutableStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    val botStatus by viewModel.botStatus.collectAsState()
    val openTerminalSignal by viewModel.openTerminalSignal.collectAsState()

    LaunchedEffect(openTerminalSignal) {
        if (openTerminalSignal > 0) {
            showSettings = false
            selectedTab = 4
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF03060A), Color(0xFF07101C), Color(0xFF04070C))))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val step = 44.dp.toPx()
            val gridColor = Color(0xFF00FF9C).copy(alpha = 0.05f)
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
                y += step
            }
        }
        Box(
            Modifier
                .size(260.dp)
                .offset(x = (-90).dp, y = (-60).dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(NeonCyan.copy(alpha = 0.18f), Color.Transparent)))
        )
        Box(
            Modifier
                .size(240.dp)
                .offset(x = 200.dp, y = 420.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(NeonPurple.copy(alpha = 0.16f), Color.Transparent)))
        )
        Box(
            Modifier
                .size(220.dp)
                .offset(x = 180.dp, y = (-40).dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFF00FF9C).copy(alpha = 0.12f), Color.Transparent)))
        )

        if (showSettings) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                SettingsScreen(viewModel = viewModel, onClose = { showSettings = false })
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                BotStatusBar(botStatus)
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (selectedTab) {
                        0 -> AiChatScreen(viewModel = viewModel, onOpenSettings = { showSettings = true })
                        1 -> ToolsScreen(viewModel = viewModel)
                        2 -> DownloadsScreen(viewModel = viewModel)
                        3 -> FavoritesScreen(viewModel = viewModel)
                        else -> NetHunterScreen(viewModel = viewModel, onOpenSettings = { showSettings = true })
                    }
                }
                BottomNav(selectedTab = selectedTab, onSelect = { selectedTab = it })
            }
        }
    }
}

private data class NavItem(
    val label: String,
    val icon: ImageVector? = null,
    val badge: String = ""
)

@Composable
private fun BottomNav(selectedTab: Int, onSelect: (Int) -> Unit) {
    val items: List<NavItem> = listOf(
        NavItem("AI", icon = Icons.Filled.AutoAwesome),
        NavItem("Tools", icon = Icons.Filled.Build),
        NavItem("Downloads", icon = Icons.Filled.Download),
        NavItem("Favorites", icon = Icons.Filled.Star),
        NavItem("NH", badge = "NH")
    )
    val shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .shadow(18.dp, shape, clip = false)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF16223C), Color(0xFF0A1020))))
            .border(1.dp, Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.4f), NeonPurple.copy(alpha = 0.35f))), shape)
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val selected = selectedTab == index
                val itemShape = RoundedCornerShape(16.dp)
                Column(
                    Modifier
                        .weight(1f)
                        .clip(itemShape)
                        .background(
                            if (selected) Brush.verticalGradient(
                                listOf(NeonCyan.copy(alpha = 0.30f), NeonPurple.copy(alpha = 0.24f))
                            ) else Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Transparent)
                            )
                        )
                        .clickable { onSelect(index) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val icon = item.icon
                    if (icon != null) {
                        Icon(
                            icon,
                            contentDescription = item.label,
                            tint = if (selected) NeonCyan else Color(0xFF8CA0BC)
                        )
                    } else {
                        val badgeShape = RoundedCornerShape(6.dp)
                        Box(
                            Modifier
                                .height(24.dp)
                                .clip(badgeShape)
                                .background(
                                    if (selected) Brush.horizontalGradient(
                                        listOf(Color(0xFF36C5FF), Color(0xFF1B4FD8))
                                    ) else Brush.horizontalGradient(
                                        listOf(Color(0xFF26344B), Color(0xFF26344B))
                                    )
                                )
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                item.badge,
                                color = if (selected) Color(0xFF030914) else Color(0xFFB6C2D4),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Text(
                        item.label,
                        color = if (selected) Color.White else Color(0xFF8CA0BC),
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun BotStatusBar(status: String) {
    if (status.isBlank()) return
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0B1A14))
            .border(1.dp, Color(0xFF14532D), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(Color(0xFF22C55E))
        )
        Text(
            "BOT: $status",
            color = Color(0xFFA7F3D0),
            fontSize = 10.sp,
            maxLines = 1,
            fontWeight = FontWeight.SemiBold,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}
