package com.krishinest_ai.ui.nursery

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaPlayer
import android.net.Uri
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import java.io.File
import java.util.Locale
import java.util.UUID
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryIssue
import com.krishinest_ai.data.QualityAssessmentItem
import com.krishinest_ai.data.WeatherSummary
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.nursery.tools.ImageDataUriHelper
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.Sun
import com.krishinest_ai.ui.session.toAssistantLanguage
import kotlinx.coroutines.launch

private data class AssistantChatBubble(
    val id: String = UUID.randomUUID().toString(),
    val role: String, // "user" | "assistant"
    val content: String,
    val asOf: String = "",
    val citations: List<NurseryBackendService.AssistantCitation> = emptyList(),
    val preparedAction: NurseryBackendService.PreparedAssistantAction? = null,
    val actionAppliedMessage: String? = null,
)

/**
 * Interactive Nursery Assistant sheet matching Frontend `assistant/page.jsx`:
 * multi-turn Q&A with history & citations, Manage Records (`prepare-action`),
 * language picker (EN/TE/HI/TA/KN), Voice Speech-to-Text, and Spoken Audio replies.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantToolSheet(
    language: String,
    isOnline: Boolean,
    onAskFull: suspend (String, String, List<NurseryBackendService.AssistantTurn>) -> ApiResult<NurseryBackendService.AssistantReplyData>,
    onPrepareAction: suspend (String, String, List<NurseryBackendService.AssistantTurn>) -> ApiResult<NurseryBackendService.PreparedAssistantAction>,
    onExecuteAction: suspend (actionType: String, payloadJson: String) -> ApiResult<String>,
    onSynthesizeSpeech: suspend (String, String) -> ApiResult<ByteArray>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var selectedLang by remember(language) {
        mutableStateOf(toAssistantLanguage(language))
    }
    var manageMode by remember { mutableStateOf(false) }
    var autoSpeak by remember { mutableStateOf(false) }
    var prompt by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var executingId by remember { mutableStateOf<String?>(null) }
    var speakingId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val messages = remember { mutableStateListOf<AssistantChatBubble>() }

    // Audio playback (Backend MP3 via OpenRouter speech, with device TextToSpeech fallback)
    val mediaPlayer = remember { MediaPlayer() }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsEngine = engine
            }
        }
        onDispose {
            runCatching { mediaPlayer.stop() }
            runCatching { mediaPlayer.release() }
            runCatching { engine.stop() }
            runCatching { engine.shutdown() }
        }
    }

    fun stopSpeaking() {
        runCatching { if (mediaPlayer.isPlaying) mediaPlayer.stop() }
        runCatching { ttsEngine?.stop() }
        speakingId = null
    }

    fun speakBubble(bubbleId: String, text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        if (speakingId == bubbleId) {
            stopSpeaking()
            return
        }
        stopSpeaking()
        speakingId = bubbleId
        scope.launch {
            val cloudRes = if (isOnline) onSynthesizeSpeech(clean, selectedLang) else ApiResult.Error("Offline")
            if (cloudRes is ApiResult.Success && cloudRes.data.isNotEmpty()) {
                val played = runCatching {
                    val tmpFile = File.createTempFile("kn_voice_", ".mp3", context.cacheDir)
                    tmpFile.writeBytes(cloudRes.data)
                    mediaPlayer.reset()
                    mediaPlayer.setDataSource(tmpFile.absolutePath)
                    mediaPlayer.setOnCompletionListener {
                        speakingId = null
                        tmpFile.delete()
                    }
                    mediaPlayer.setOnErrorListener { _, _, _ ->
                        speakingId = null
                        tmpFile.delete()
                        true
                    }
                    mediaPlayer.prepare()
                    mediaPlayer.start()
                }.isSuccess
                if (played) return@launch
            }
            // Device TTS fallback
            val tts = ttsEngine
            if (tts != null) {
                val locale = when (selectedLang) {
                    "te" -> Locale.forLanguageTag("te-IN")
                    "hi" -> Locale.forLanguageTag("hi-IN")
                    "ta" -> Locale.forLanguageTag("ta-IN")
                    "kn" -> Locale.forLanguageTag("kn-IN")
                    else -> Locale.forLanguageTag("en-IN")
                }
                tts.language = locale
                tts.speak(clean.take(2000), TextToSpeech.QUEUE_FLUSH, null, bubbleId)
                speakingId = null
            } else {
                speakingId = null
                error = "Voice playback unavailable on this device."
            }
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotBlank()) {
                prompt = spoken
            }
        }
    }

    val quickPrompts = if (manageMode) {
        listOf(
            "Create a Tomato batch with 1200 plants",
            "Create a new Polyhouse space of capacity 5000",
            "Log an issue: Check drip line in Polyhouse 1",
        )
    } else {
        listOf(
            "Which batches are ready this week?",
            "Pro-tray cocopeat ratio & damping-off care",
            "Hardening schedule before seedling dispatch",
            "Summarize my low stock seeds & pending orders",
        )
    }

    fun submit(q: String) {
        val clean = q.trim()
        if (clean.isBlank() || loading) return
        scope.launch {
            loading = true
            error = null
            val historySnapshot = messages.takeLast(8).map {
                NurseryBackendService.AssistantTurn(it.role, it.content)
            }
            messages.add(AssistantChatBubble(role = "user", content = clean))
            prompt = ""

            if (manageMode) {
                when (val res = onPrepareAction(clean, selectedLang, historySnapshot)) {
                    is ApiResult.Success -> {
                        val prep = res.data
                        val bubble = AssistantChatBubble(
                            role = "assistant",
                            content = prep.answer,
                            preparedAction = prep.takeIf { !it.actionType.isNullOrBlank() && !it.payloadJson.isNullOrBlank() },
                        )
                        messages.add(bubble)
                        if (autoSpeak) speakBubble(bubble.id, bubble.content)
                    }
                    is ApiResult.Error -> error = res.message
                }
            } else {
                when (val res = onAskFull(clean, selectedLang, historySnapshot)) {
                    is ApiResult.Success -> {
                        val reply = res.data
                        val bubble = AssistantChatBubble(
                            role = "assistant",
                            content = reply.answer,
                            asOf = reply.asOf,
                            citations = reply.citations,
                        )
                        messages.add(bubble)
                        if (autoSpeak) speakBubble(bubble.id, bubble.content)
                    }
                    is ApiResult.Error -> error = res.message
                }
            }
            loading = false
        }
    }

    ModalBottomSheet(onDismissRequest = { stopSpeaking(); onDismiss() }, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = colors.primary)
                    Column {
                        Text("KrishiNest AI · RAG Assistant", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text("Retrieves live nursery records + ICAR/IIHR/TNAU/FAO KB", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                }
                if (messages.isNotEmpty()) {
                    TextButton(onClick = { stopSpeaking(); messages.clear(); error = null }) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" New")
                    }
                }
            }

            // Language + Mode row
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("en" to "EN", "te" to "తెలుగు", "hi" to "हिन्दी", "ta" to "தமிழ்", "kn" to "ಕನ್ನಡ").forEach { (code, label) ->
                    FilterChip(
                        selected = selectedLang == code,
                        onClick = { selectedLang = code },
                        label = { Text(label) },
                    )
                }
            }

            Surface(
                color = colors.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = !manageMode,
                            onClick = { manageMode = false },
                            label = { Text("Ask & Advise") },
                        )
                        FilterChip(
                            selected = manageMode,
                            onClick = { manageMode = true },
                            label = { Text("Manage Records") },
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Voice", style = MaterialTheme.typography.labelSmall)
                        Switch(checked = autoSpeak, onCheckedChange = { autoSpeak = it })
                    }
                }
            }

            // Conversation messages or initial RAG greeting
            if (messages.isEmpty()) {
                val greeting = when (selectedLang) {
                    "te" -> "నమస్కారం! పంటలు, నారు బ్యాచ్‌లు, విత్తనాలు, నీటిపారుదల లేదా ప్రో-ట్రేల గురించి అడగండి."
                    "hi" -> "नमस्ते! फसल, नर्सरी बैच, बीज, सिंचाई या प्रो-ट्रे देखभाल के बारे में पूछें।"
                    "ta" -> "வணக்கம்! நாற்றுகள், விதைகள், நீர்ப்பாசனம் அல்லது நர்சரி பராமரிப்பு பற்றி கேளுங்கள்."
                    "kn" -> "ನಮಸ್ಕಾರ! ಸಸಿಗಳು, ಬೀಜಗಳು, ನೀರಾವರಿ ಅಥವಾ ನರ್ಸರಿ ನಿರ್ವಹಣೆಯ ಬಗ್ಗೆ ಕೇಳಿ."
                    else -> "Hi! Ask about your live batches, seed stock, orders, or best practices — answers are grounded in your records and ICAR/IIHR/TNAU/FAO horticulture references with citations."
                }
                Surface(
                    color = colors.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            if (messages.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    messages.forEach { msg ->
                        val isUser = msg.role == "user"
                        Surface(
                            color = if (isUser) colors.primary.copy(alpha = 0.12f) else colors.primaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (isUser) "You" else "KrishiNest AI",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isUser) colors.primary else colors.onPrimaryContainer,
                                    )
                                    if (!isUser) {
                                        TextButton(
                                            onClick = { speakBubble(msg.id, msg.content) },
                                            modifier = Modifier.heightIn(min = 32.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (speakingId == msg.id) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (speakingId == msg.id) "Stop" else "Speak", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isUser) colors.onSurface else colors.onPrimaryContainer,
                                )

                                // Citations
                                if (msg.citations.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        msg.citations.forEach { c ->
                                            Surface(
                                                color = colors.surface.copy(alpha = 0.7f),
                                                shape = RoundedCornerShape(99.dp),
                                                modifier = Modifier.clickable {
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
                                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(12.dp))
                                                    Text(c.sourceName, style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }

                                // Confirm / Execute prepared record mutation
                                msg.preparedAction?.let { prep ->
                                    if (msg.actionAppliedMessage != null) {
                                        Surface(color = AccentGreen.copy(alpha = 0.18f), shape = RoundedCornerShape(10.dp)) {
                                            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Filled.CheckCircle, null, tint = AccentGreen, modifier = Modifier.size(16.dp))
                                                Text(msg.actionAppliedMessage, style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                                            }
                                        }
                                    } else {
                                        Surface(
                                            color = colors.surface,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)),
                                        ) {
                                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = prep.summary.ifBlank { "Action ready: ${prep.actionType}" },
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        enabled = isOnline && executingId == null,
                                                        onClick = {
                                                            val aType = prep.actionType ?: return@Button
                                                            val pJson = prep.payloadJson ?: return@Button
                                                            scope.launch {
                                                                executingId = msg.id
                                                                error = null
                                                                when (val execRes = onExecuteAction(aType, pJson)) {
                                                                    is ApiResult.Success -> {
                                                                        val idx = messages.indexOfFirst { it.id == msg.id }
                                                                        if (idx >= 0) {
                                                                            messages[idx] = messages[idx].copy(actionAppliedMessage = execRes.data)
                                                                        }
                                                                    }
                                                                    is ApiResult.Error -> error = execRes.message
                                                                }
                                                                executingId = null
                                                            }
                                                        },
                                                        modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                                                    ) {
                                                        if (executingId == msg.id) {
                                                            CircularProgressIndicator(color = colors.onPrimary, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                                        } else {
                                                            Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(16.dp))
                                                            Text(" Confirm & Apply")
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick prompts
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quickPrompts.forEach { sample ->
                    FilterChip(
                        selected = false,
                        enabled = isOnline && !loading,
                        onClick = { submit(sample) },
                        label = { Text(sample) },
                    )
                }
            }

            // Input bar with Mic button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppTextField(
                    value = prompt,
                    onValueChange = { prompt = it; error = null },
                    label = if (manageMode) "e.g., Create Tomato batch 1000 plants…" else "Ask about batches, orders, seeds, crops…",
                    imeAction = ImeAction.Send,
                    onDone = { submit(prompt) },
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    color = colors.primaryContainer,
                    shape = CircleShape,
                ) {
                    IconButton(
                        enabled = !loading,
                        onClick = {
                            val bcpTag = when (selectedLang) {
                                "te" -> "te-IN"
                                "hi" -> "hi-IN"
                                "ta" -> "ta-IN"
                                "kn" -> "kn-IN"
                                else -> "en-IN"
                            }
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, bcpTag)
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to KrishiNest Assistant")
                            }
                            runCatching { voiceLauncher.launch(intent) }.onFailure {
                                error = "Voice input not available on this device."
                            }
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = "Voice input", tint = colors.primary)
                    }
                }
            }

            Button(
                onClick = { submit(prompt) },
                enabled = isOnline && !loading && prompt.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                if (loading) {
                    CircularProgressIndicator(color = colors.onPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, null, modifier = Modifier.size(18.dp))
                    Text(if (manageMode) "  Prepare Record Action" else "  Ask Assistant", fontWeight = FontWeight.SemiBold)
                }
            }

            if (!isOnline) {
                Text("You are offline — connect to use AI Assistant.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }

            error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error)
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

/**
 * Interactive batch intelligence sheet for:
 * - Scan QR (tray code lookup + live `/passports/{token}/verify` cryptographic chain check)
 * - Plant Passports (`GET`/`POST /nursery/batches/{id}/passport`)
 * - AI Quality (`POST /quality/assess` with Gallery/Camera 1600px JPEG + saved assessments history)
 * - AI Growth Forecast (`GET /nursery/batches/{id}/prediction`)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchToolsSheet(
    title: String,
    batches: List<NurseryBatch>,
    isOnline: Boolean,
    onFetchPassport: suspend (batchId: String, issueIfMissing: Boolean) -> ApiResult<NurseryBackendService.BatchPassportSummary>,
    onFetchPrediction: suspend (batchId: String) -> ApiResult<String>,
    onAssessQuality: suspend (
        batchId: String,
        imageDataUri: String,
        trayNumber: Int?,
        heightCm: Double?,
        leafCount: Int?,
    ) -> ApiResult<NurseryBackendService.QualityCheckResult> = { _, _, _, _, _ ->
        ApiResult.Error("Quality assessment unavailable.")
    },
    onLoadQualityHistory: suspend (batchId: String) -> ApiResult<List<QualityAssessmentItem>> = {
        ApiResult.Success(emptyList())
    },
    onVerifyPassport: suspend (rawTokenOrUrl: String) -> ApiResult<NurseryBackendService.PassportVerificationSummary> = {
        ApiResult.Error("Passport verification unavailable.")
    },
    onOpenBatch: (NurseryBatch) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val activeBatches = remember(batches) { batches.filter { !it.isSample && it.status == "active" } }
    var selectedBatchId by remember(activeBatches) { mutableStateOf(activeBatches.firstOrNull()?.id.orEmpty()) }
    var loading by remember { mutableStateOf(false) }
    var passport by remember { mutableStateOf<NurseryBackendService.BatchPassportSummary?>(null) }
    var predictionText by remember { mutableStateOf<String?>(null) }
    var qualityResult by remember { mutableStateOf<NurseryBackendService.QualityCheckResult?>(null) }
    var qualityHistory by remember { mutableStateOf<List<QualityAssessmentItem>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    val isQualityMode = title.contains("Quality", ignoreCase = true)
    val isGrowthMode = title.contains("Growth", ignoreCase = true)
    val isScanQrMode = title.contains("Scan QR", ignoreCase = true)

    // Optional measurements for AI Quality check
    var trayNumText by remember { mutableStateOf("") }
    var heightCmText by remember { mutableStateOf("") }
    var leafCountText by remember { mutableStateOf("") }

    // QR / Passport verify state
    var qrInput by remember { mutableStateOf("") }
    var verifiedPassport by remember { mutableStateOf<NurseryBackendService.PassportVerificationSummary?>(null) }

    LaunchedEffect(selectedBatchId, isQualityMode, isOnline) {
        if (isQualityMode && selectedBatchId.isNotBlank() && isOnline) {
            (onLoadQualityHistory(selectedBatchId) as? ApiResult.Success)?.data?.let {
                qualityHistory = it
            }
        }
    }

    fun submitQualityDataUri(dataUri: String?) {
        if (dataUri == null || selectedBatchId.isBlank()) {
            error = "Unable to read selected tray photo."
            return
        }
        scope.launch {
            loading = true
            error = null
            qualityResult = null
            when (
                val res = onAssessQuality(
                    selectedBatchId,
                    dataUri,
                    trayNumText.toIntOrNull(),
                    heightCmText.toDoubleOrNull(),
                    leafCountText.toIntOrNull(),
                )
            ) {
                is ApiResult.Success -> {
                    qualityResult = res.data
                    (onLoadQualityHistory(selectedBatchId) as? ApiResult.Success)?.data?.let {
                        qualityHistory = it
                    }
                }
                is ApiResult.Error -> error = res.message
            }
            loading = false
        }
    }

    val qualityVisualLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { submitQualityDataUri(ImageDataUriHelper.uriToCompressedJpegDataUri(context, uri)) }
    }
    val qualityContentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch { submitQualityDataUri(ImageDataUriHelper.uriToCompressedJpegDataUri(context, uri)) }
    }
    val qualityDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { submitQualityDataUri(ImageDataUriHelper.uriToCompressedJpegDataUri(context, uri)) }
    }
    val qualityCameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp != null) scope.launch { submitQualityDataUri(ImageDataUriHelper.bitmapToCompressedJpegDataUri(bmp)) }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = when {
                        isQualityMode -> Icons.Filled.AutoAwesome
                        isGrowthMode -> Icons.AutoMirrored.Filled.TrendingUp
                        else -> Icons.Filled.QrCodeScanner
                    },
                    contentDescription = null,
                    tint = colors.primary,
                )
                Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            }

            if (isScanQrMode) {
                Text(
                    text = "Paste or enter a scanned Tray QR, Batch code, or Plant Passport token/link to verify provenance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                AppTextField(
                    value = qrInput,
                    onValueChange = {
                        qrInput = it
                        verifiedPassport = null
                        error = null
                    },
                    label = "Tray QR (krishinest://tray/…), Batch code, or Passport token",
                    imeAction = ImeAction.Search,
                )
                val q = qrInput.trim().lowercase()
                val matchedBatch = remember(q, batches) {
                    if (q.isBlank()) null
                    else batches.firstOrNull { b ->
                        val idLow = b.id.lowercase()
                        val nameLow = b.batchName.lowercase()
                        (idLow.isNotBlank() && (idLow.contains(q) || q.contains(idLow))) ||
                            (nameLow.isNotBlank() && (nameLow.contains(q) || q.contains(nameLow))) ||
                            b.crop.lowercase() == q
                    }
                }
                if (matchedBatch != null) {
                    Surface(color = colors.primaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Matched Nursery Batch", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                            Text("${matchedBatch.crop} (${matchedBatch.variety})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("${matchedBatch.shedName} / ${matchedBatch.section} · ${matchedBatch.plantCount} plants · ${matchedBatch.growthStage}", style = MaterialTheme.typography.bodySmall)
                            PrimaryButton(
                                text = "Open in Batches",
                                onClick = {
                                    onDismiss()
                                    onOpenBatch(matchedBatch)
                                },
                            )
                        }
                    }
                }
                Button(
                    enabled = isOnline && !loading && qrInput.trim().length >= 8,
                    onClick = {
                        scope.launch {
                            loading = true
                            error = null
                            verifiedPassport = null
                            when (val res = onVerifyPassport(qrInput)) {
                                is ApiResult.Success -> verifiedPassport = res.data
                                is ApiResult.Error -> error = res.message
                            }
                            loading = false
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(18.dp))
                    Text("  Verify Plant Passport Chain")
                }

                verifiedPassport?.let { vp ->
                    Surface(
                        color = if (vp.valid) AccentGreen.copy(alpha = 0.16f) else colors.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (vp.valid) AccentGreen else colors.error),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (vp.valid) "VERIFIED PASSPORT · ${vp.grade}" else "CHECK FAILED / REVOKED",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (vp.valid) colors.primary else colors.error,
                            )
                            Text("${vp.crop} (${vp.variety}) · ${vp.plantCount} plants · ${vp.growthStage}", style = MaterialTheme.typography.bodySmall)
                            Text("Nursery: ${vp.nurseryName}", style = MaterialTheme.typography.bodySmall)
                            Text(vp.chainStatus, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
                HorizontalDivider(color = colors.outlineVariant)
            }

            if (activeBatches.isEmpty()) {
                Text(
                    text = "Create an active batch first to use passports, AI tray quality grading, and ready-date predictions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                Text("Select active batch", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    activeBatches.forEach { b ->
                        FilterChip(
                            selected = selectedBatchId == b.id,
                            onClick = {
                                selectedBatchId = b.id
                                passport = null
                                predictionText = null
                                qualityResult = null
                                error = null
                            },
                            label = {
                                Text(b.batchName.ifBlank { "${b.crop} (${b.plantCount})" })
                            },
                        )
                    }
                }

                if (isQualityMode) {
                    Text(
                        text = "Optional sampled tray measurements (helps ground the AI vision check):",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(
                            value = trayNumText,
                            onValueChange = { trayNumText = it.filter(Char::isDigit) },
                            label = "Tray #",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        AppTextField(
                            value = heightCmText,
                            onValueChange = { heightCmText = it },
                            label = "Height cm",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f),
                        )
                        AppTextField(
                            value = leafCountText,
                            onValueChange = { leafCountText = it.filter(Char::isDigit) },
                            label = "Leaves",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = isOnline && !loading && selectedBatchId.isNotBlank(),
                            onClick = {
                                val err = ImageDataUriHelper.launchResilientImagePicker(
                                    visualMediaLauncher = qualityVisualLauncher,
                                    getContentLauncher = qualityContentLauncher,
                                    openDocumentLauncher = qualityDocLauncher,
                                    cameraLauncher = qualityCameraLauncher,
                                )
                                if (err != null) error = err
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.AddAPhoto, null, modifier = Modifier.size(18.dp))
                            Text("  Gallery Photo")
                        }
                        OutlinedButton(
                            enabled = isOnline && !loading && selectedBatchId.isNotBlank(),
                            onClick = {
                                runCatching { qualityCameraLauncher.launch(null) }.onFailure {
                                    error = "Camera is unavailable on this device."
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.CameraAlt, null, modifier = Modifier.size(18.dp))
                            Text("  Camera")
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                loading = true
                                error = null
                                when (val res = onFetchPassport(selectedBatchId, true)) {
                                    is ApiResult.Success -> passport = res.data
                                    is ApiResult.Error -> error = res.message
                                }
                                loading = false
                            }
                        },
                        enabled = isOnline && !loading && selectedBatchId.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.QrCode2, null, modifier = Modifier.size(18.dp))
                        Text("  Passport QR")
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                loading = true
                                error = null
                                when (val res = onFetchPrediction(selectedBatchId)) {
                                    is ApiResult.Success -> predictionText = res.data
                                    is ApiResult.Error -> error = res.message
                                }
                                loading = false
                            }
                        },
                        enabled = isOnline && !loading && selectedBatchId.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(18.dp))
                        Text("  AI Forecast")
                    }
                }

                if (loading) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }

                error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error)
                }

                qualityResult?.let { qr ->
                    Surface(
                        color = colors.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(qr.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                            Text(
                                "${qr.classifierLabel} (${qr.classifierConfidencePct}% confidence)" +
                                    if (qr.saved) " · Saved to batch history" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentGreen,
                            )
                            Text(qr.assessment, style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer)
                            if (qr.observations.isNotEmpty()) {
                                Text("Observations", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                qr.observations.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                            if (qr.nextSteps.isNotEmpty()) {
                                Text("Recommended checks", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                qr.nextSteps.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                            if (qr.uncertainty.isNotBlank()) {
                                Text("Note: ${qr.uncertainty}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }

                passport?.let { p ->
                    Surface(
                        color = colors.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Digital Plant Passport · ${p.grade}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.onPrimaryContainer)
                            Text("${p.crop} (${p.variety}) · ${p.plantCount} plants · ${p.growthStage}", style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer)
                            Text("Token: ${p.token}", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                            TextButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "KrishiNest Digital Plant Passport (${p.grade}) for ${p.crop}: ${p.token}")
                                    }
                                    runCatching { context.startActivity(Intent.createChooser(share, "Share passport")) }
                                },
                            ) {
                                Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp))
                                Text("  Share passport token")
                            }
                        }
                    }
                }

                predictionText?.let { pred ->
                    Surface(
                        color = colors.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(pred, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface, modifier = Modifier.padding(14.dp))
                    }
                }

                if (isQualityMode && qualityHistory.isNotEmpty()) {
                    HorizontalDivider(color = colors.outlineVariant)
                    Text("Saved quality checks (${qualityHistory.size})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    qualityHistory.take(5).forEach { item ->
                        Surface(
                            color = colors.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "${item.grade} (${item.score.toInt()}%) · ${item.createdAt.take(10)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                if (item.summary.isNotBlank()) {
                                    Text(item.summary, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

/**
 * Interactive Open Issues sheet: list open/resolved issues, mark resolved, or create a new issue.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IssuesToolSheet(
    issues: List<NurseryIssue>,
    defaultOwner: String,
    isOnline: Boolean,
    onCreateIssue: (title: String, owner: String, onDone: () -> Unit) -> Unit,
    onResolveIssue: (issue: NurseryIssue) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    var newTitle by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.BugReport, null, tint = colors.error)
                    Text("Nursery Issues", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                }
                TextButton(onClick = { adding = !adding }) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                    Text(if (adding) "Cancel" else "Log issue")
                }
            }

            if (adding) {
                var issueError by remember { mutableStateOf<String?>(null) }
                AppTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it; issueError = null },
                    label = "Issue summary (e.g., Leaf curl in Polyhouse 1)",
                    imeAction = ImeAction.Done,
                )
                issueError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error) }
                PrimaryButton(
                    text = "Save issue",
                    onClick = {
                        if (newTitle.trim().length < 2) {
                            issueError = "Enter an issue description (min 2 chars)."
                            return@PrimaryButton
                        }
                        onCreateIssue(newTitle.trim(), defaultOwner.ifBlank { "Owner" }) {
                            newTitle = ""
                            adding = false
                        }
                    },
                )
            }

            if (issues.isEmpty()) {
                Text(
                    text = "No issues recorded right now.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(issues, key = { it.id }) { issue ->
                        val isOpen = issue.status == "open"
                        Surface(
                            color = colors.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(issue.title, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                                    Text(
                                        text = "${issue.status.replaceFirstChar(Char::uppercase)} · ${issue.owner.ifBlank { "Owner" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                                if (isOpen) {
                                    OutlinedButton(
                                        onClick = { onResolveIssue(issue) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.heightIn(min = 40.dp),
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, null, tint = AccentGreen, modifier = Modifier.size(16.dp))
                                        Text(" Resolve", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/**
 * Detail sheet shown when tapping the Home Weather strip or Weather tool.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherDetailSheet(
    weather: WeatherSummary?,
    latitude: Double?,
    longitude: Double?,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isRainy = (weather?.rainChancePercent ?: 0) >= 40
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = if (isRainy) Icons.Filled.Umbrella else Icons.Filled.WbSunny,
                    contentDescription = null,
                    tint = if (isRainy) colors.primary else Sun,
                    modifier = Modifier.size(30.dp),
                )
                Text("Nursery Weather", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            }

            if (weather != null) {
                Surface(color = colors.primaryContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${weather.tempC}°C  ·  Rain ${weather.rainChancePercent}% ${weather.rainTimeLabel}".trim(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.onPrimaryContainer,
                        )
                        Text(weather.tip, style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer)
                    }
                }
                if (latitude != null && longitude != null) {
                    Text(
                        text = "Coordinates: ${"%.4f".format(latitude)}, ${"%.4f".format(longitude)} (Open-Meteo live forecast)",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            } else {
                Text(
                    text = "Set your nursery latitude & longitude in Profile -> Edit profile to see live weather forecasts and watering tips.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            HorizontalDivider(color = colors.outlineVariant)
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Close")
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
