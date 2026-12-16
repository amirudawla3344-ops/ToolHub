package com.toolhub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.toolhub.ai.ApiProvider
import com.toolhub.ai.ModelCatalog
import com.toolhub.data.AppSettings

@Composable
fun SettingsScreen(viewModel: MainViewModel, onClose: () -> Unit) {
    val settings by viewModel.settings.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val error by viewModel.error.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Column(Modifier.weight(1f)) {
                Text("API & Models", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
                Text(
                    "Groq • Gemini • OpenRouter — multiple keys allowed",
                    color = NeonCyan,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            GradientButton(
                text = if (isLoading) "Testing..." else "Test AI",
                onClick = { viewModel.testAiConnection() },
                enabled = !isLoading
            )
        }

        if (error != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                error ?: "",
                color = Color(0xFFFCA5A5),
                fontSize = 11.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable { viewModel.clearError() }
            )
        }
        if (statusMessage.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                statusMessage,
                color = NeonCyan,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ApiProvider.values().forEach { provider ->
                ProviderSection(provider = provider, settings = settings, viewModel = viewModel)
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun ProviderSection(
    provider: ApiProvider,
    settings: AppSettings,
    viewModel: MainViewModel
) {
    val keys = settings.keysFor(provider)
    val isSelectedProvider = settings.selectedProvider == provider
    var newKey by remember { mutableStateOf("") }
    var customModel by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxWidth()
            .card3d(RoundedCornerShape(22.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                provider.label,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp,
                modifier = Modifier.weight(1f)
            )
            if (isSelectedProvider) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.horizontalGradient(listOf(NeonCyan, NeonPurple)))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("ACTIVE", color = Color(0xFF06101F), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text("${keys.size} API key(s) added", color = Color(0xFF94A3B8), fontSize = 11.sp)

        keys.forEachIndexed { index, key ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    maskKey(key),
                    color = Color(0xFFCBD5E1),
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = { viewModel.removeApiKey(provider, index) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Remove key", tint = Color(0xFFF87171))
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newKey,
                onValueChange = { newKey = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Paste ${provider.label} API key", color = Color(0xFF64748B), fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors()
            )
            GradientButton(
                text = "Add Key",
                onClick = {
                    val clean = newKey.trim()
                    if (clean.isNotEmpty()) {
                        viewModel.addApiKey(provider, clean)
                        newKey = ""
                    }
                },
                enabled = newKey.isNotBlank()
            )
        }

        Spacer(Modifier.height(2.dp))
        Text("Models (free / powerful)", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)

        ModelCatalog.modelsFor(provider).forEach { option ->
            val selected = isSelectedProvider && settings.selectedModel == option.id
            val shape = RoundedCornerShape(14.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(
                        if (selected) {
                            Brush.horizontalGradient(listOf(NeonCyan.copy(alpha = 0.28f), NeonPurple.copy(alpha = 0.28f)))
                        } else {
                            Brush.horizontalGradient(listOf(Color(0xFF131C2E), Color(0xFF131C2E)))
                        }
                    )
                    .border(1.dp, if (selected) NeonCyan else Color(0xFF263349), shape)
                    .clickable { viewModel.selectModel(provider, option.id) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(option.label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(
                        option.id,
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (selected) {
                    Text("Selected", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Text(
            "Agar model list me error aaye to niche exact model id likh ke Use Custom Model dabao.",
            color = Color(0xFF8CA0BC),
            fontSize = 10.sp
        )
        OutlinedTextField(
            value = customModel,
            onValueChange = { customModel = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Custom model id...", color = Color(0xFF64748B), fontSize = 12.sp) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors()
        )
        GradientButton(
            text = "Use Custom Model",
            onClick = {
                val clean = customModel.trim()
                if (clean.isNotEmpty()) {
                    viewModel.selectModel(provider, clean)
                    customModel = ""
                }
            },
            enabled = customModel.isNotBlank(),
            modifier = Modifier.align(Alignment.End)
        )
    }
}

private fun maskKey(key: String): String =
    if (key.length <= 8) "••••••••" else "${key.take(4)}••••••••${key.takeLast(4)}"

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = NeonCyan,
    unfocusedBorderColor = Color(0xFF334155),
    cursorColor = NeonCyan,
    focusedContainerColor = Color(0xFF0E1525),
    unfocusedContainerColor = Color(0xFF0E1525)
)
