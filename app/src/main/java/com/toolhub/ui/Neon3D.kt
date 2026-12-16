package com.toolhub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val NeonCyan = Color(0xFF00FF9C)
val NeonPurple = Color(0xFF36C5FF)
val NeonPink = Color(0xFFEC4899)
val NeonGreen = Color(0xFF4ADE80)
val DeepBg = Color(0xFF070B14)
val CardTop = Color(0xFF0F1B2A)
val CardBottom = Color(0xFF080E18)

fun Modifier.card3d(
    shape: Shape = RoundedCornerShape(20.dp),
    elevation: Dp = 14.dp,
    topColor: Color = CardTop,
    bottomColor: Color = CardBottom,
    borderStart: Color = NeonCyan.copy(alpha = 0.45f),
    borderEnd: Color = NeonPurple.copy(alpha = 0.35f)
): Modifier = this
    .shadow(elevation, shape, clip = false)
    .clip(shape)
    .background(Brush.verticalGradient(listOf(topColor, bottomColor)), shape)
    .border(1.dp, Brush.linearGradient(listOf(borderStart, borderEnd)), shape)

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    startColor: Color = NeonCyan,
    endColor: Color = NeonPurple,
    textColor: Color = Color(0xFF06101F)
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .shadow(8.dp, shape, clip = false)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(startColor, endColor)), shape)
            .border(1.dp, Color.White.copy(alpha = 0.25f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = textColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
fun GlowHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Text(
            "// NET HUNTER",
            color = Color(0xFF00FF9C),
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            letterSpacing = 2.sp
        )
        Spacer(Modifier.height(4.dp))
        Text(
            title,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp
        )
        Spacer(Modifier.height(3.dp))
        Box(
            Modifier
                .fillMaxWidth(0.35f)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.horizontalGradient(listOf(NeonCyan, NeonPurple)))
        )
        Spacer(Modifier.height(4.dp))
        Text(
            subtitle,
            color = Color(0xFF8CA0BC),
            fontSize = 12.sp,
            maxLines = 2
        )
    }
}

@Composable
fun CategoryPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .shadow(if (selected) 6.dp else 0.dp, shape, clip = false)
            .clip(shape)
            .background(
                if (selected) Brush.horizontalGradient(listOf(NeonCyan.copy(alpha = 0.9f), NeonPurple.copy(alpha = 0.9f)))
                else Brush.horizontalGradient(listOf(Color(0xFF141D30), Color(0xFF141D30)))
            )
            .border(1.dp, if (selected) Color.White.copy(alpha = 0.3f) else Color(0xFF263349), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            label,
            color = if (selected) Color(0xFF06101F) else Color(0xFFB6C2D4),
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun EmptyStateBox(title: String, message: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
            .card3d(RoundedCornerShape(22.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.25f), NeonPurple.copy(alpha = 0.25f)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Build, contentDescription = null, tint = NeonCyan)
        }
        Spacer(Modifier.height(12.dp))
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, color = Color(0xFF94A3B8), fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}
