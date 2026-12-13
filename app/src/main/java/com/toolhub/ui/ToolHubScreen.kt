package com.toolhub.ui

import android.graphics.Color
import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.dragDetection
import androidx.compose.foundation.gestures.tap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotateX
import androidx.compose.ui.draw.rotateY
import androidx.compose.ui.draw.rotateZ
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradient
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.brush.horizontalGradient
import androidx.compose.ui.graphics.brush.linearGradient
import androidx.compose.ui.graphics.brush.verticalGradient
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotateX
import androidx.compose.ui.draw.rotateY
import androidx.compose.ui.draw.rotateZ
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradient
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.brush.horizontalGradient
import androidx.compose.ui.graphics.brush.linearGradient
import androidx.compose.ui.graphics.brush.verticalGradient
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.toolhub.R
import com.toolhub.model.Tool
import com.toolhub.model.ToolCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolHubScreen(
    viewModel: MainViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val tools by viewModel.filteredTools.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val showCode by viewModel.showCode.collectAsState()
    val codeContent by viewModel.codeContent.collectAsState()
    val selectedTool by viewModel.selectedTool.collectAsState()
    val currentCategory by viewModel.currentCategory.collectAsState()

    val scrollState = rememberLazyListState()
    val textFieldValue = remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // 3D Background with animated gradient
        AnimatedBackground()

        // Floating particles
        FloatingParticles()

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Top Bar with 3D Effect
            TopBar3D(
                currentCategory = currentCategory,
                onClearClick = { viewModel.clearChat() }
            )

            // Main Content Area
            Box(modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .padding(16.dp)
            ) {
                if (showCode && selectedTool != null) {
                    CodeView3D(
                        tool = selectedTool,
                        code = codeContent,
                        onClose = { viewModel.closeCodeView() }
                    )
                } else {
                    ToolList3D(
                        tools = tools,
                        isLoading = isLoading,
                        onToolClick = { tool -> viewModel.onToolClick(tool) },
                        onGetCodeClick = { tool -> viewModel.onGetCodeClick(tool) },
                        onRunToolClick = { tool -> viewModel.onRunToolClick(tool) }
                    )
                }
            }

            // AI Brain Chat Box at Bottom
            AiBrainChatBox3D(
                messages = messages,
                textFieldValue = textFieldValue,
                isLoading = isLoading,
                onSend = { query ->
                    viewModel.processUserQuery(query)
                    textFieldValue.value = ""
                }
            )
        }

        // Error Snackbar
        error?.let { msg ->
            ErrorSnackbar3D(message = msg, onDismiss = { viewModel._error.value = null })
        }
    }
}

@Composable
fun AnimatedBackground() {
    val animation = animateFloatAsState(0f, targetValue = 360f, animationSpec = tween(20000, delayMillis = 0, easing = androidx.compose.animation.core.LinearEasing))
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationZ = animation.value
            }
            .background(
                brush = linearGradient(
                    colors = listOf(
                        Color(0xFF0A0E17),
                        Color(0xFF121826),
                        Color(0xFF0F172A),
                        Color(0xFF1A2234)
                    ),
                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                    end = androidx.compose.ui.geometry.Offset(400f, 800f)
                )
            )
    ) {
        // Glowing orbs
        Box(
            modifier = Modifier
                .size(300.dp)
                .graphicsLayer {
                    translationX = -150.dp.toPx()
                    translationY = -150.dp.toPx()
                    rotationZ = -animation.value
                }
                .background(
                    brush = linearGradient(
                        colors = listOf(
                            Color(0x3300D4FF),
                            Color.Transparent
                        ),
                        start = androidx.compose.ui.geometry.Offset(0f, 0f),
                        end = androidx.compose.ui.geometry.Offset(300f, 300f)
                    )
                )
                .clip(RoundedCornerShape(150.dp))
        )

        Box(
            modifier = Modifier
                .size(200.dp)
                .graphicsLayer {
                    translationX = 200.dp.toPx()
                    translationY = 400.dp.toPx()
                    rotationZ = animation.value * 0.5f
                }
                .background(
                    brush = linearGradient(
                        colors = listOf(
                            Color(0x33A855F7),
                            Color.Transparent
                        ),
                        start = androidx.compose.ui.geometry.Offset(0f, 0f),
                        end = androidx.compose.ui.geometry.Offset(200f, 200f)
                    )
                )
                .clip(RoundedCornerShape(100.dp))
        )
    }
}

@Composable
fun FloatingParticles() {
    val scope = rememberCoroutineScope()
    val particles = remember { mutableStateListOf<Particle>() }

    // Initialize particles
    if (particles.isEmpty()) {
        repeat(20) {
            particles.add(Particle())
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        particles.forEach { particle ->
            ParticleView(particle = particle)
        }
    }
}

data class Particle(
    val x: Float = (Math.random() * 400).toFloat(),
    val y: Float = (Math.random() * 800).toFloat(),
    val size: Float = (Math.random() * 4 + 1).toFloat(),
    val speed: Float = (Math.random() * 0.5 + 0.1).toFloat(),
    val color: Color = listOf(
        Color(0x8800D4FF),
        Color(0x88A855F7),
        Color(0x8806B6D4),
        Color(0x8822C55E)
    ).random()
)

@Composable
fun ParticleView(particle: Particle) {
    val animatedY by animateFloatAsState(
        targetValue = particle.y,
        animationSpec = tween(3000, delayMillis = 0, easing = androidx.compose.animation.core.LinearEasing)
    )

    Box(
        modifier = Modifier
            .size(particle.size.dp)
            .graphicsLayer {
                translationX = particle.x.dp.toPx()
                translationY = animatedY.dp.toPx()
            }
            .background(particle.color.copy(alpha = 0.3f))
            .clip(RoundedCornerShape(particle.size.dp / 2))
    )
}

@Composable
fun TopBar3D(
    currentCategory: ToolCategory?,
    onClearClick: () -> Unit
) {
    val rotationX by animateFloatAsState(0f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 100f))
    val rotationY by animateFloatAsState(0f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 100f))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .padding(16.dp)
            .graphicsLayer {
                this.rotationX = rotationX
                this.rotationY = rotationY
                cameraDistance = 800f
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    rotationX = (rotationX - dragAmount.y * 0.1f).coerceIn(-15f, 15f)
                    rotationY = (rotationY + dragAmount.x * 0.1f).coerceIn(-15f, 15f)
                }
            }
    ) {
        // 3D Card Background
        Card(
            modifier = Modifier.fillMaxSize(),
            elevation = 20.dp,
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xCC121826),
                surfaceColor = Color(0xCC121826)
            ),
            border = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 1.dp,
                color = Color(0x4400D4FF)
            )
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // App Title with Gradient Text
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ToolHub",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Transparent,
                        style = androidx.compose.ui.text.TextStyle(
                            brush = linearGradient(
                                colors = listOf(Color(0xFF00D4FF), Color(0xFFA855F7), Color(0xFF06B6D4)),
                                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                                end = androidx.compose.ui.geometry.Offset(200f, 0f)
                            )
                        )
                    )

                    // Category Filter Chips
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CategoryChip3D(
                            label = "All",
                            isSelected = currentCategory == null,
                            onClick = { /* handled by AI */ }
                        )
                        CategoryChip3D(
                            label = "Net",
                            isSelected = currentCategory == ToolCategory.NETWORK,
                            onClick = { /* handled by AI */ }
                        )
                        CategoryChip3D(
                            label = "Unroot",
                            isSelected = currentCategory == ToolCategory.NETWORK, // placeholder
                            onClick = { /* handled by AI */ }
                        )
                        CategoryChip3D(
                            label = "Web",
                            isSelected = currentCategory == ToolCategory.WEBSITE,
                            onClick = { /* handled by AI */ }
                        )
                    }
                }

                // Action Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ActionButton3D(
                        text = "Run Tool",
                        icon = "play",
                        color = Color(0xFF22C55E),
                        onClick = { /* handled by tool selection */ }
                    )
                    ActionButton3D(
                        text = "Get Code",
                        icon = "code",
                        color = Color(0xFF00D4FF),
                        onClick = { /* handled by tool selection */ }
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryChip3D(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(if (isSelected) 1.05f else 1f, spring(dampingRatio = 0.7f, stiffness = 200f))

    Card(
        modifier = Modifier
            .padding(4.dp)
            .graphicsLayer { scale = scale },
        onClick = onClick,
        elevation = if (isSelected) 8.dp else 2.dp,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFF00D4FF) else Color(0xFF1A2234),
            contentColor = if (isSelected) Color(0xFF0A0E17) else Color(0xFF94A3B8)
        ),
        border = if (isSelected) null else androidx.compose.ui.graphics.drawscope.Stroke(1.dp, Color(0x4400D4FF))
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun ActionButton3D(
    text: String,
    icon: String,
    color: Color,
    onClick: () -> Unit
) {
    val pressed = remember { mutableStateOf(false) }
    val elevation = if (pressed.value) 2.dp else 8.dp

    Card(
        modifier = Modifier
            .weight(1f)
            .height(56.dp)
            .fillMaxWidth(),
        onClick = onClick,
        elevation = elevation,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = color,
            contentColor = Color(0xFF0A0E17)
        ),
        border = androidx.compose.ui.graphics.drawscope.Stroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = getIcon(icon),
                contentDescription = null,
                tint = Color(0xFF0A0E17),
                modifier = Modifier.size(20.dp)
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0A0E17)
            )
        }
    }
}

fun getIcon(name: String) = androidx.compose.material.icons.Icons.Default.Add // placeholder

@Composable
fun ToolList3D(
    tools: List<Tool>,
    isLoading: Boolean,
    onToolClick: (Tool) -> Unit,
    onGetCodeClick: (Tool) -> Unit,
    onRunToolClick: (Tool) -> Unit
) {
    if (isLoading) {
        LoadingView3D()
        return
    }

    if (tools.isEmpty()) {
        EmptyState3D()
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp, 0.dp, 0.dp, 100.dp)
    ) {
        itemsIndexed(tools) { index, tool ->
            ToolCard3D(
                tool = tool,
                index = index,
                onClick = { onToolClick(tool) },
                onGetCodeClick = { onGetCodeClick(tool) },
                onRunToolClick = { onRunToolClick(tool) }
            )
        }
    }
}

@Composable
fun ToolCard3D(
    tool: Tool,
    index: Int,
    onClick: () -> Unit,
    onGetCodeClick: () -> Unit,
    onRunToolClick: () -> Unit
) {
    val pressed = remember { mutableStateOf(false) }
    val hoverScale = if (pressed.value) 0.98f else 1f
    val elevation = if (pressed.value) 4.dp else 12.dp
    val rotationY = (index % 3 - 1) * 2f // slight 3D stagger

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .graphicsLayer {
                scaleX = hoverScale
                scaleY = hoverScale
                rotationY = rotationY
                cameraDistance = 800f
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { pressed.value = true },
                    onDragEnd = { pressed.value = false },
                    onDragCancel = { pressed.value = false }
                )
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = { /* show options */ }
            ),
        elevation = elevation,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF0F172A),
            surfaceColor = Color(0xFF0F172A)
        ),
        border = androidx.compose.ui.graphics.drawscope.Stroke(
            width = 1.dp,
            color = if (tool.requiresRoot) Color(0x66EF4444) else Color(0x6622C55E)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(crossAxisAlignment = androidx.compose.ui.Alignment.Start) {
                    Text(
                        text = tool.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF8FAFC),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Root Status Badge
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .background(
                                    color = if (tool.requiresRoot) Color(0x66EF4444) else Color(0x6622C55E),
                                    shape = RoundedCornerShape(8.dp)
                                )
                        ) {
                            Text(
                                text = tool.rootStatus,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (tool.requiresRoot) Color(0xFFEF4444) else Color(0xFF22C55E),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        // Category Badge
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .background(
                                    color = Color(0x6600D4FF),
                                    shape = RoundedCornerShape(8.dp)
                                )
                        ) {
                            Text(
                                text = tool.category.name,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF00D4FF),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        // Language Badge
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .background(
                                    color = Color(0x66A855F7),
                                    shape = RoundedCornerShape(8.dp)
                                )
                        ) {
                            Text(
                                text = tool.language,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFA855F7),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Stars
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = tool.stars.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFFBBF24)
                    )
                }
            }

            // Description
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = tool.shortDescription,
                fontSize = 14.sp,
                color = Color(0xFF94A3B8),
                maxLines = 2,
                overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
            )

            // Action Buttons
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button3D(
                    text = "Get Code",
                    icon = "code",
                    color = Color(0xFF00D4FF),
                    onClick = onGetCodeClick,
                    modifier = Modifier.weight(1f)
                )
                Button3D(
                    text = if (tool.isInstalled) "Run" else "Install",
                    icon = if (tool.isInstalled) "play" else "download",
                    color = if (tool.isInstalled) Color(0xFF22C55E) else Color(0xFFF97316),
                    onClick = onRunToolClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun Button3D(
    text: String,
    icon: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pressed = remember { mutableStateOf(false) }
    val elevation = if (pressed.value) 1.dp else 4.dp

    Card(
        modifier = modifier
            .height(44.dp)
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = if (pressed.value) 0.97f else 1f
                scaleY = if (pressed.value) 0.97f else 1f
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { pressed.value = true },
                    onDragEnd = { pressed.value = false },
                    onDragCancel = { pressed.value = false }
                )
            },
        onClick = onClick,
        elevation = elevation,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.9f),
            contentColor = Color(0xFF0A0E17)
        ),
        border = androidx.compose.ui.graphics.drawscope.Stroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.Icon(
                imageVector = getIcon(icon),
                contentDescription = null,
                tint = Color(0xFF0A0E17),
                modifier = Modifier.size(18.dp)
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0A0E17)
            )
        }
    }
}

@Composable
fun LoadingView3D() {
    val rotation by animateFloatAsState(0f, targetValue = 360f, animationSpec = tween(1000, delayMillis = 0, easing = androidx.compose.animation.core.LinearEasing))

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(80.dp)
                    .graphicsLayer { rotationZ = rotation }
                    .background(
                        brush = linearGradient(
                            colors = listOf(Color(0xFF00D4FF), Color(0xFFA855F7), Color(0xFF06B6D4)),
                            start = androidx.compose.ui.geometry.Offset(0f, 0f),
                            end = androidx.compose.ui.geometry.Offset(80f, 80f)
                        ),
                        shape = RoundedCornerShape(40.dp)
                    )
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Tools dhoondh rahe hain...",
                fontSize = 16.sp,
                color = Color(0xFF94A3B8)
            )
        }
    }
}

@Composable
fun EmptyState3D() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.material3.Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.SearchOff,
                contentDescription = null,
                tint = Color(0xFF64748B),
                modifier = Modifier.size(64.dp)
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Koi tool nahi mila",
                fontSize = 18.sp,
                color = Color(0xFF94A3B8)
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Try: \"Show me 300 tools\" ya \"Only net tools\"",
                fontSize = 14.sp,
                color = Color(0xFF64748B)
            )
        }
    }
}

@Composable
fun CodeView3D(
    tool: Tool,
    code: String,
    onClose: () -> Unit
) {
    val rotationX by animateFloatAsState(0f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 100f))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .graphicsLayer {
                rotationX = rotationX
                cameraDistance = 800f
            }
    ) {
        Card(
            modifier = Modifier.fillMaxSize(),
            elevation = 20.dp,
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF0A0E17),
                surfaceColor = Color(0xFF0A0E17)
            ),
            border = androidx.compose.ui.graphics.drawscope.Stroke(1.dp, Color(0x4400D4FF))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(crossAxisAlignment = androidx.compose.ui.Alignment.Start) {
                        Text(
                            text = tool.name,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00D4FF)
                        )
                        Text(
                            text = "Original GitHub Code",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                    IconButton(onClick = onClick) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Code Content
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .background(
                            color = Color(0xFF020617),
                            shape = RoundedCornerShape(12.dp)
                        )
                ) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        androidx.compose.foundation.text.BasicTextField(
                            value = code,
                            onValueChange = {},
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            singleLine = false,
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = Color(0xFFE2E8F0),
                                lineHeight = 20.sp
                            ),
                            readOnly = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AiBrainChatBox3D(
    messages: List<ChatMessage>,
    textFieldValue: androidx.compose.runtime.MutableState<String>,
    isLoading: Boolean,
    onSend: (String) -> Unit
) {
    val rotationX by animateFloatAsState(0f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 100f))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(16.dp)
            .graphicsLayer {
                rotationX = rotationX
                cameraDistance = 800f
            }
    ) {
        Card(
            modifier = Modifier.fillMaxSize(),
            elevation = 20.dp,
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xCC121826),
                surfaceColor = Color(0xCC121826)
            ),
            border = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 1.dp,
                color = Color(0x66A855F7)
            )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(
                                    brush = linearGradient(
                                        colors = listOf(Color(0xFFA855F7), Color(0xFF00D4FF)),
                                        start = androidx.compose.ui.geometry.Offset(0f, 0f),
                                        end = androidx.compose.ui.geometry.Offset(12f, 12f)
                                    ),
                                    shape = RoundedCornerShape(6.dp)
                                )
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AI Brain",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFA855F7)
                        )
                    }

                    if (isLoading) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    brush = linearGradient(
                                        colors = listOf(Color(0xFF00D4FF), Color(0xFFA855F7)),
                                        start = androidx.compose.ui.geometry.Offset(0f, 0f),
                                        end = androidx.compose.ui.geometry.Offset(8f, 8f)
                                    ),
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .graphicsLayer {
                                    rotationZ = animateFloatAsState(0f, targetValue = 360f, animationSpec = tween(1000, delayMillis = 0, easing = androidx.compose.animation.core.LinearEasing)).value
                                }
                        )
                    }
                }

                // Messages List
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .weight(1f),
                    reverseLayout = true,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages.reversed()) { message ->
                        ChatMessageBubble3D(message = message)
                    }
                }

                // Input Area
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.TextField(
                        value = textFieldValue.value,
                        onValueChange = { textFieldValue.value = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .weight(1f),
                        placeholder = {
                            Text(
                                text = "Ask Brain... (e.g. \"Show me 300 tools\")",
                                color = Color(0xFF64748B),
                                fontSize = 14.sp
                            )
                        },
                        singleLine = true,
                        colors = androidx.compose.material3.TextFieldDefaults.textFieldColors(
                            containerColor = Color(0xFF0A0E17),
                            focusedContainerColor = Color(0xFF0F172A),
                            unfocusedContainerColor = Color(0xFF0A0E17),
                            textColor = Color(0xFFF8FAFC),
                            placeholderTextColor = Color(0xFF64748B),
                            cursorColor = Color(0xFF00D4FF),
                            focusedIndicatorColor = Color(0xFF00D4FF),
                            unfocusedIndicatorColor = Color(0x4400D4FF),
                            disabledIndicatorColor = Color.Transparent
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )

                    IconButton(
                        onClick = { onSend(textFieldValue.value) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    brush = linearGradient(
                                        colors = listOf(Color(0xFF00D4FF), Color(0xFFA855F7)),
                                        start = androidx.compose.ui.geometry.Offset(0f, 0f),
                                        end = androidx.compose.ui.geometry.Offset(48f, 48f)
                                    ),
                                    shape = RoundedCornerShape(16.dp)
                                )
                        ) {
                            androidx.compose.material3.Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.Send,
                                contentDescription = "Send",
                                tint = Color(0xFF0A0E17),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatMessageBubble3D(message: ChatMessage) {
    val isUser = message.isUser
    val bubbleColor = if (isUser) {
        linearGradient(
            colors = listOf(Color(0xFF00D4FF), Color(0xFF06B6D4)),
            start = androidx.compose.ui.geometry.Offset(0f, 0f),
            end = androidx.compose.ui.geometry.Offset(200f, 0f)
        )
    } else {
        Color(0xFF1A2234)
    }

    val textColor = if (isUser) Color(0xFF0A0E17) else Color(0xFFF8FAFC)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 60.dp, max = 280.dp)
                .padding(12.dp)
                .background(
                    brush = if (isUser) bubbleColor else Color(0xFF1A2234),
                    shape = RoundedCornerShape(16.dp)
                )
                .graphicsLayer {
                    rotationY = if (isUser) 5f else -5f
                    cameraDistance = 800f
                }
        ) {
            Text(
                text = message.content,
                fontSize = 13.sp,
                color = textColor,
                style = if (message.messageType == com.toolhub.model.MessageType.TOOL_CODE) {
                    androidx.compose.ui.text.TextStyle(
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                } else {
                    androidx.compose.ui.text.TextStyle.Default
                }
            )
        }
    }
}

@Composable
fun ErrorSnackbar3D(message: String, onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .align(Alignment.BottomCenter)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = 20.dp,
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFEF4444),
                contentColor = Color(0xFFF8FAFC)
            )
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = message,
                    fontSize = 14.sp,
                    color = Color(0xFFF8FAFC)
                )
                IconButton(onClick = onDismiss) {
                    androidx.compose.material3.Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = Color(0xFFF8FAFC),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}