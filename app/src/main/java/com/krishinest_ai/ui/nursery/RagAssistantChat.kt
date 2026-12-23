package com.krishinest_ai.ui.nursery

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.krishinest_ai.backend.NurseryBackendService.AssistantCitation
import com.krishinest_ai.backend.NurseryBackendService.AssistantReplyData
import com.krishinest_ai.backend.NurseryBackendService.AssistantTurn
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldDeep
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.Sun
import com.krishinest_ai.ui.session.toAssistantLanguage
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ConfettiSpec(
    val baseAngleDeg: Float,
    val baseRadiusFrac: Float,
    val sizeDp: Float,
    val color: Color,
    val isRect: Boolean,
    val speedMul: Float,
)

private val CONFETTI_SPECS = listOf(
    ConfettiSpec(18f, 0.72f, 5.5f, Sun, true, 1f),
    ConfettiSpec(64f, 0.80f, 4.5f, Color(0xFF38BDF8), false, -1f),
    ConfettiSpec(112f, 0.74f, 5.0f, AccentGreen, true, 1.2f),
    ConfettiSpec(158f, 0.82f, 4.5f, Color(0xFFFF7043), false, -0.8f),
    ConfettiSpec(212f, 0.76f, 5.5f, Color(0xFFA7F3D0), true, 1f),
    ConfettiSpec(264f, 0.80f, 4.5f, Sun, false, -1.2f),
    ConfettiSpec(308f, 0.74f, 5.0f, Color(0xFFF472B6), true, 0.9f),
    ConfettiSpec(346f, 0.84f, 4.0f, Color(0xFF38BDF8), false, -1f),
)

/**
 * Icon-only floating button with animated confetti sparkles for Home bottom-right.
 */
@Composable
fun RagConfettiFloatingIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "ragConfetti")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "confettiOrbit",
    )
    val twinkle by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "confettiTwinkle",
    )

    Box(
        modifier = modifier.size(84.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Confetti & sparkle halo painted cleanly around the circular icon
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f
            drawCircle(
                color = AccentGreen.copy(alpha = 0.16f * twinkle),
                radius = maxR * 0.78f,
                center = center,
            )
            CONFETTI_SPECS.forEachIndexed { idx, spec ->
                val angleRad = ((spec.baseAngleDeg + phase * spec.speedMul * 0.35f) * PI / 180.0)
                val radialWobble = 1f + 0.08f * sin((phase + idx * 45f) * PI / 180.0).toFloat()
                val r = maxR * spec.baseRadiusFrac * radialWobble
                val pt = Offset(
                    x = center.x + (r * cos(angleRad)).toFloat(),
                    y = center.y + (r * sin(angleRad)).toFloat(),
                )
                val pSize = spec.sizeDp.dp.toPx()
                val alpha = (0.55f + 0.45f * twinkle).coerceIn(0f, 1f)
                if (spec.isRect) {
                    rotate(degrees = phase * spec.speedMul + idx * 30f, pivot = pt) {
                        drawRect(
                            color = spec.color.copy(alpha = alpha),
                            topLeft = Offset(pt.x - pSize / 2f, pt.y - pSize * 0.32f),
                            size = Size(pSize * 1.15f, pSize * 0.64f),
                        )
                    }
                } else {
                    drawCircle(
                        color = spec.color.copy(alpha = alpha),
                        radius = pSize / 2f,
                        center = pt,
                    )
                }
            }
        }

        // Icon-only gradient circle trigger
        Box(
            modifier = Modifier
                .size(56.dp)
                .shadow(8.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDeep)))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Open AI RAG Chat",
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

private data class RagChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val citations: List<AssistantCitation> = emptyList(),
)

/**
 * Pure, distraction-free RAG Chat screen opened from the Home confetti icon button.
 * Only Q&A chat: answers strictly from retrieved nursery records + RAG knowledge base.
 */
@Composable
fun RagChatOnlyScreenDialog(
    language: String,
    isOnline: Boolean,
    onAskFull: suspend (String, String, List<AssistantTurn>) -> ApiResult<AssistantReplyData>,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val safeLang = toAssistantLanguage(language)

    val messages = remember { mutableStateListOf<RagChatMessage>() }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(messages.size, sending) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem((messages.size - 1).coerceAtLeast(0))
        }
    }

    fun sendQuestion(q: String) {
        val clean = q.trim()
        if (clean.isBlank() || sending || !isOnline) return
        scope.launch {
            val historySnapshot = messages.takeLast(8).map {
                AssistantTurn(role = if (it.isUser) "user" else "assistant", content = it.text)
            }
            messages.add(RagChatMessage(isUser = true, text = clean))
            input = ""
            errorMsg = null
            sending = true
            when (val res = onAskFull(clean, safeLang, historySnapshot)) {
                is ApiResult.Success -> {
                    messages.add(
                        RagChatMessage(
                            isUser = false,
                            text = res.data.answer,
                            citations = res.data.citations,
                        ),
                    )
                }
                is ApiResult.Error -> {
                    errorMsg = res.message
                }
            }
            sending = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .imePadding(),
        ) {
            // Minimal Chat Top Bar
            Surface(color = EmeraldPrimary, shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Sun, modifier = Modifier.size(20.dp))
                        Column {
                            Text(
                                text = "KrishiNest AI",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text(
                                text = "Nursery RAG Assistant",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f),
                            )
                        }
                    }
                    if (messages.isNotEmpty()) {
                        IconButton(onClick = { messages.clear(); errorMsg = null }) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = "New chat", tint = Color.White)
                        }
                    }
                }
            }

            // Chat Messages List
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                if (messages.isEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                color = colors.surfaceVariant,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = when (safeLang) {
                                        "te" -> "నమస్కారం! మీ నర్సరీ బ్యాచ్‌లు, విత్తనాలు, ఆర్డర్లు లేదా మొక్కల సంరక్షణ గురించి ప్రశ్న అడగండి."
                                        "hi" -> "नमस्ते! अपनी नर्सरी के बैच, बीज, ऑर्डर या पौधों की देखभाल से जुड़ा कोई भी प्रश्न पूछें।"
                                        else -> "Ask anything about your batches, seed stock, orders, or seedling care. Answers are grounded in your live nursery data and verified horticulture references."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    "Which batches are ready this week?",
                                    "Summarize my low stock seeds",
                                    "Pro-tray cocopeat & damping-off care",
                                ).forEach { sample ->
                                    FilterChip(
                                        selected = false,
                                        enabled = isOnline && !sending,
                                        onClick = { sendQuestion(sample) },
                                        label = { Text(sample) },
                                    )
                                }
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start,
                    ) {
                        Surface(
                            color = if (msg.isUser) EmeraldPrimary else colors.surfaceVariant,
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (msg.isUser) 16.dp else 4.dp,
                                bottomEnd = if (msg.isUser) 4.dp else 16.dp,
                            ),
                            border = if (msg.isUser) null else BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier.widthIn(max = 310.dp),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isUser) Color.White else colors.onSurface,
                                )
                                if (msg.citations.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        msg.citations.forEach { c ->
                                            Surface(
                                                color = colors.surface,
                                                shape = RoundedCornerShape(99.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .clickable {
                                                        if (c.sourceUrl.isNotBlank()) {
                                                            runCatching {
                                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(c.sourceUrl)))
                                                            }
                                                        }
                                                    },
                                            ) {
                                                Row(
                                                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(12.dp), tint = colors.primary)
                                                    Text(c.sourceName, style = MaterialTheme.typography.labelSmall, color = colors.onSurface)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (sending) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 4.dp),
                        ) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Text("Searching records & knowledge base…", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                    }
                }

                errorMsg?.let { err ->
                    item {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = colors.error)
                    }
                }
            }

            // Clean Bottom Input Bar
            Surface(color = colors.surface, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it; errorMsg = null },
                        placeholder = {
                            Text(if (isOnline) "Ask a question…" else "Offline — reconnect to chat")
                        },
                        enabled = isOnline && !sending,
                        singleLine = false,
                        maxLines = 4,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = colors.outlineVariant,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendQuestion(input) }),
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        color = if (isOnline && !sending && input.isNotBlank()) EmeraldPrimary else colors.surfaceVariant,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = isOnline && !sending && input.isNotBlank()) {
                                sendQuestion(input)
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = if (isOnline && !sending && input.isNotBlank()) Color.White else colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
