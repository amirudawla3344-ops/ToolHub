package com.toolhub.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.toolhub.ai.KaliCommands
import com.toolhub.model.TerminalLineKind
import com.toolhub.util.TermuxManager

private val NHBlue = Color(0xFF36C5FF)
private val NHDeepBlue = Color(0xFF1B4FD8)
private val NHGreen = Color(0xFF00FF9C)

private enum class NHMode { TERMINAL, AI, COMMANDS }

@Composable
fun NetHunterScreen(viewModel: MainViewModel, onOpenSettings: () -> Unit) {
    val lines by viewModel.terminalLines.collectAsState()
    val running by viewModel.terminalRunning.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val suggested by viewModel.suggestedCommand.collectAsState()
    val error by viewModel.error.collectAsState()

    val ctx = LocalContext.current
    val setupCmd = "echo 'allow-external-apps=true' >> ~/.termux/termux.properties && termux-reload-settings && termux-setup-storage"
    var mode by remember { mutableStateOf(NHMode.TERMINAL) }
    var input by remember { mutableStateOf("") }
    var cmdQuery by remember { mutableStateOf("") }
    val history = remember { mutableStateListOf<String>() }
    var historyIndex by remember { mutableStateOf(0) }
    val listState = rememberLazyListState()

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            listState.animateScrollToItem(lines.size - 1)
        }
    }

    val submit: () -> Unit = {
        val q = input.trim()
        if (q.isNotEmpty()) {
            when {
                mode == NHMode.AI -> viewModel.suggestCommand(q)
                q.equals("nh", ignoreCase = true) ||
                    q.equals("opencode", ignoreCase = true) ||
                    q.equals("ai", ignoreCase = true) -> {
                    mode = NHMode.AI
                    viewModel.terminalNotice(
                        "NET HUNTER AI online. Hindi/English me kaam bolo, AI command suggest karega.",
                        TerminalLineKind.INFO
                    )
                }
                q.startsWith("ai ", ignoreCase = true) -> viewModel.suggestCommand(q.substring(3).trim())
                else -> {
                    history.add(q)
                    historyIndex = history.size
                    viewModel.runTerminalCommand(q)
                }
            }
            input = ""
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
                    topColor = Color(0xFF0C1B30),
                    bottomColor = Color(0xFF050B14),
                    borderStart = NHGreen.copy(alpha = 0.6f),
                    borderEnd = NHBlue.copy(alpha = 0.5f)
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(50.dp)
                    .shadow(10.dp, RoundedCornerShape(16.dp), clip = false)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(NHGreen, NHDeepBlue)))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("NH", color = Color(0xFF03140C), fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("NetHunter", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                Text(
                    "Kali-style terminal • Termux powered",
                    color = NHGreen,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { viewModel.clearTerminal() }) {
                Icon(Icons.Filled.Delete, contentDescription = "Clear terminal", tint = Color(0xFF94A3B8))
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = NHGreen)
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SetupChip("Termux Setup") {
                runCatching {
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Termux setup", setupCmd))
                }
                viewModel.terminalNotice("Setup command copy ho gaya. Termux kholo, paste karke Enter dabao — phir dobara Run karo.", TerminalLineKind.INFO)
                if (!TermuxManager.openTermux(ctx)) {
                    runCatching {
                        ctx.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://f-droid.org/packages/com.termux/"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            }
            SetupChip("Allow Files") {
                runCatching {
                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${ctx.packageName}"))
                    } else {
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
                    }
                    ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.onFailure {
                    runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            ctx.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryPill("TERMINAL", mode == NHMode.TERMINAL, onClick = { mode = NHMode.TERMINAL })
            CategoryPill("NH AI", mode == NHMode.AI, onClick = { mode = NHMode.AI })
            CategoryPill("KALI CMDS", mode == NHMode.COMMANDS, onClick = { mode = NHMode.COMMANDS })
        }

        if (mode == NHMode.AI) {
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(14.dp), clip = false)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF003B26), Color(0xFF001A12))))
                    .border(1.dp, NHGreen.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "NET HUNTER",
                    color = NHGreen,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    letterSpacing = 3.sp
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "AI ONLINE",
                    color = NHGreen.copy(alpha = 0.85f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (mode == NHMode.COMMANDS) {
            val filtered = remember(cmdQuery) { KaliCommands.search(cmdQuery) }
            OutlinedTextField(
                value = cmdQuery,
                onValueChange = { cmdQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        "Kali command search karo (${KaliCommands.commands.size} commands)...",
                        color = Color(0xFF64748B),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = NHGreen,
                    unfocusedBorderColor = Color(0xFF263349),
                    cursorColor = NHGreen,
                    focusedContainerColor = Color(0xFF0A1422),
                    unfocusedContainerColor = Color(0xFF0A1422)
                )
            )
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filtered, key = { it.name }) { cmd ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .card3d(
                                shape = RoundedCornerShape(14.dp),
                                elevation = 6.dp,
                                topColor = Color(0xFF0B1626),
                                bottomColor = Color(0xFF060C15)
                            )
                            .clickable {
                                input = cmd.example.ifBlank { cmd.name }
                                mode = NHMode.TERMINAL
                            }
                            .padding(10.dp)
                    ) {
                        Text(cmd.name, color = NHGreen, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            cmd.description,
                            color = Color(0xFFB6C2D4),
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (cmd.example.isNotBlank()) {
                            Text(
                                "example: ${cmd.example}",
                                color = NHBlue,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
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
                                TerminalLineKind.COMMAND -> NHGreen
                                TerminalLineKind.OUTPUT -> Color(0xFFD7E2F0)
                                TerminalLineKind.ERROR -> Color(0xFFFF7B7B)
                                TerminalLineKind.AI -> Color(0xFF9FD6FF)
                                TerminalLineKind.INFO -> NHGreen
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
        }

        if (running || (mode == NHMode.AI && isLoading)) {
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                Modifier.fillMaxWidth(),
                color = NHGreen,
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
                        topColor = Color(0xFF0E1F2E),
                        bottomColor = Color(0xFF081019),
                        borderStart = NHGreen.copy(alpha = 0.6f),
                        borderEnd = NHBlue.copy(alpha = 0.4f)
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "NET HUNTER AI SUGGESTION",
                    color = NHGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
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
                        },
                        startColor = NHGreen,
                        endColor = NHBlue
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
                                mode = NHMode.TERMINAL
                                viewModel.dismissSuggestedCommand()
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (mode == NHMode.AI) {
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

        if (mode == NHMode.TERMINAL) {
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
                    "help",
                    "clear"
                ).forEach { quick ->
                    CategoryPill(quick, false, onClick = { input = quick })
                }
            }
        }

        if (mode != NHMode.COMMANDS) {
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KeyCap("ESC") { input = "" }
                KeyCap("CTRL") { input += "^" }
                KeyCap("ALT") { input += "~" }
                KeyCap("TAB") { input += "  " }
                KeyCap("HOME") { input = "cd ~ && " }
                KeyCap("↑") {
                    if (history.isNotEmpty()) {
                        historyIndex = if (historyIndex > 0) historyIndex - 1 else 0
                        input = history[historyIndex]
                    }
                }
                KeyCap("↓") {
                    if (history.isNotEmpty()) {
                        historyIndex = if (historyIndex < history.lastIndex) historyIndex + 1 else history.lastIndex
                        input = history[historyIndex]
                    }
                }
                KeyCap("|") { input += " | " }
                KeyCap("&&") { input += " && " }
                KeyCap("-") { input += "-" }
                KeyCap("/") { input += "/" }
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
                            if (mode == NHMode.AI) "AI se bolo: git install karo" else "root@nethunter:~# command",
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
                        focusedBorderColor = NHGreen,
                        unfocusedBorderColor = Color(0xFF263349),
                        cursorColor = NHGreen,
                        focusedContainerColor = Color(0xFF0A1422),
                        unfocusedContainerColor = Color(0xFF0A1422)
                    )
                )
                GradientButton(
                    text = if (mode == NHMode.AI) "Ask AI" else "Run",
                    onClick = submit,
                    enabled = input.trim().isNotEmpty() && !running,
                    startColor = NHGreen,
                    endColor = NHBlue
                )
            }
        }
    }
}

@Composable
private fun KeyCap(label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier
            .clip(shape)
            .background(Color(0xFF0E1B30), shape)
            .border(1.dp, Color(0xFF24406B), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, color = Color(0xFF9FD6FF), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
    }
}


@Composable
private fun SetupChip(text: String, onClick: () -> Unit) {
    Text(
        text,
        color = NHGreen,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0E2233))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}
