package com.toolhub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.toolhub.model.Tool

@Composable
fun ToolItem(
    tool: Tool,
    actionLabel: String,
    onAction: () -> Unit,
    onToggleFavorite: () -> Unit,
    actionEnabled: Boolean = true,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    onRun: (() -> Unit)? = null,
    runEnabled: Boolean = true
) {
    Column(
        Modifier
            .fillMaxWidth()
            .card3d(RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .shadow(6.dp, RoundedCornerShape(14.dp), clip = false)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(NeonCyan, NeonPurple))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    tool.name.take(2).uppercase(),
                    color = Color(0xFF06101F),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    tool.name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${tool.category.name.lowercase().replaceFirstChar { it.uppercase() }} • ${tool.language.ifBlank { "Tool" }}",
                    color = NeonCyan,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    if (tool.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                    contentDescription = "Favorite",
                    tint = if (tool.isFavorite) Color(0xFFFACC15) else Color(0xFF94A3B8)
                )
            }
        }
        if (tool.shortDescription.isNotBlank()) {
            Text(
                tool.shortDescription,
                color = Color(0xFFB6C2D4),
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (tool.whatItDoes.isNotBlank()) {
            Text(
                "Ye tool ye kaam karta hai: ${tool.whatItDoes}",
                color = NeonCyan,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (tool.botNote.isNotBlank()) {
            Text(
                "Bot: ${tool.botNote}",
                color = if (tool.isReady) Color(0xFFA7F3D0) else Color(0xFFFDE68A),
                fontSize = 10.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (tool.requiresRoot) Color(0xFF7F1D1D) else Color(0xFF064E3B))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    if (tool.requiresRoot) "Root" else "No Root",
                    color = if (tool.requiresRoot) Color(0xFFFECACA) else Color(0xFFA7F3D0),
                    fontSize = 10.sp
                )
            }
            if (tool.isDownloaded) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF164E63))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("Downloaded", color = NeonCyan, fontSize = 10.sp)
                }
            }
            if (tool.isReady) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF064E3B))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("Ready", color = Color(0xFFA7F3D0), fontSize = 10.sp)
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GradientButton(
                text = actionLabel,
                onClick = onAction,
                enabled = actionEnabled
            )
            if (tool.isDownloaded && onRun != null) {
                GradientButton(
                    text = "Run",
                    onClick = onRun,
                    enabled = runEnabled
                )
            }
            if (secondaryLabel != null && onSecondary != null) {
                val shape = RoundedCornerShape(14.dp)
                Box(
                    Modifier
                        .shadow(4.dp, shape, clip = false)
                        .clip(shape)
                        .background(Color(0xFF1E293B), shape)
                        .border(1.dp, Color(0xFF334155), shape)
                        .clickable(onClick = onSecondary)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        secondaryLabel,
                        color = Color(0xFFE2E8F0),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
