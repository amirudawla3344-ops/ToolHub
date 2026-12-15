package com.toolhub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.toolhub.model.TerminalLineKind

private val NHBlue = Color(0xFF36C5FF)
private val NHDeepBlue = Color(0xFF1B4FD8)

@Composable
fun NetHunterScreen(viewModel: MainViewModel, onOpenSettings: () -> Unit) {
    val lines by viewModel.terminalLines.collectAsState()
    val running by viewModel.terminalRunning.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val suggested by viewModel.suggestedCommand.collectAsState()
    val error by viewModel.error.collectAsState()

    var aiMode by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            listState.animateScrollToItem(lines.size - 1)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 8.dp)
                .card3d(
                    shape = RoundedCornerShape(22.dp),
                    topColor = Color(0xFF10203A),
                    bottomColor = Color(0xFF070E1A),
                    borderStart = NHBlue.copy(alpha = 0.65f),
                    borderEnd = NHDeepBlue.copy(alpha = 0.5f)
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(50.dp)
                    .shadow(10.dp, RoundedCornerShape(16.dp), clip = false)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(NHBlue, NHDeepBlue)))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("NH", color = Color(0xFF030914), fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("NetHunter", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                Text(
                    "Kali-style terminal • Termux powered",
                    color = NHBlue,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { viewModel.clearTerminal() }) {
                Icon(Icons.Filled.Delete, contentDescription = "Clear terminal", tint = Color(0xFF94A3B8))
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = NHBlue)
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryPill("TERMINAL", !aiMode, onClick = { aiMode = false })
            CategoryPill("NH AI", aiMode, onClick = { aiMode = true })
            Spacer(Modifier.weight(1f))
            Text(
                if (aiMode) "AI suggests command" else "shell: toybox",
                color = Color(0xFF64748B),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(Modifier.height(8.dp))

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .card3d(
                    shape = RoundedCornerShape(18.dp),
                    elevation = 10.dp,
                    topColor = Color(0xFF05090F),
                    bottomColor = Color(0xFF020407),
                    borderStart = Color(0xFF1E3A5F),
                    borderEnd = Color(0xFF0E2A45)
                )
        ) {
            if (lines.isEmpty()) {
                Text(
                    "root@nethunter:~# terminal ready\nClear ke baad naya output yahan dikhega.",
                    color = Color(0xFF4B6A8A),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(lines, key = { it.id }) { line ->
                        val color = when (line.kind) {
                            TerminalLineKind.COMMAND -> NHBlue
                            TerminalLineKind.OUTPUT -> Color(0xFFD7E2F0)
                            TerminalLineKind.ERROR -> Color(0xFFFF7B7B)
                            TerminalLineKind.AI -> Color(0xFFC4A5FF)
                            TerminalLineKind.INFO -> NeonGreen
                        }
                        Text(
                            line.text,
                            color = color,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        if (running || (aiMode && isLoading)) {
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                Modifier.fillMaxWidth(),
                color = NHBlue,
                trackColor = Color(0xFF142033)
            )
        }

        suggested?.let { cmd ->
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .card3d(
                        shape = RoundedCornerShape(16.dp),
                        topColor = Color(0xFF14213B),
                        bottomColor = Color(0xFF0B1425),
                        borderStart = Color(0xFFC4A5FF).copy(alpha = 0.6f),
                        borderEnd = NHBlue.copy(alpha = 0.4f)
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "AI SUGGESTED COMMAND",
                    color = Color(0xFFC4A5FF),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    cmd,
                    color = NHBlue,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GradientButton(
                        text = "Run",
                        onClick = {
                            viewModel.dismissSuggestedCommand()
                            viewModel.runTerminalCommand(cmd)
                        }
                    )
                    GradientButton(
                        text = "Run in Termux",
                        onClick = {
                            viewModel.dismissSuggestedCommand()
                            viewModel.sendTerminalCommandToTermux(cmd)
                        },
                        startColor = NHBlue,
                        endColor = NHDeepBlue,
                        textColor = Color.White
                    )
                    Text(
                        "Edit",
                        color = Color(0xFFB6C2D4),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                input = cmd
                                viewModel.dismissSuggestedCommand()
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (aiMode) {
            error?.let { message ->
                Spacer(Modifier.height(4.dp))
                Text(
                    message,
                    color = Color(0xFFFCA5A5),
                    fontSize = 10.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { viewModel.clearError() }
                )
            }
        }

        if (!aiMode) {
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "pkg update",
                    "pkg install git",
                    "ls -la",
                    "whoami",
                    "uname -a",
                    "python --version",
                    "clear"
                ).forEach { quick ->
                    CategoryPill(quick, false, onClick = { input = quick })
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        if (aiMode) "AI se bolo: git install karo" else "root@nethunter:~# command",
                        color = Color(0xFF64748B),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                },
                textStyle = TextStyle(
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp
                ),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = NHBlue,
                    unfocusedBorderColor = Color(0xFF263349),
                    cursorColor = NHBlue,
                    focusedContainerColor = Color(0xFF0A1422),
                    unfocusedContainerColor = Color(0xFF0A1422)
                )
            )
            GradientButton(
                text = if (aiMode) "Ask AI" else "Run",
                onClick = {
                    val q = input.trim()
                    if (q.isNotEmpty()) {
                        if (aiMode) viewModel.suggestCommand(q) else viewModel.runTerminalCommand(q)
                        input = ""
                    }
                },
                enabled = input.trim().isNotEmpty() && !running,
                startColor = NHBlue,
                endColor = NHDeepBlue,
                textColor = Color.White
            )
        }
    }
}
