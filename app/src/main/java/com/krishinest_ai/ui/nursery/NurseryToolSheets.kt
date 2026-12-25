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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
    val isPassportMode = !isQualityMode && !isGrowthMode && !isScanQrMode

    var qualitySubTab by remember { mutableIntStateOf(0) } // 0 = New Check, 1 = History

    // Optional measurements for AI Quality check
    var trayNumText by remember { mutableStateOf("") }
    var heightCmText by remember { mutableStateOf("") }
    var leafCountText by remember { mutableStateOf("") }

    // QR / Passport verify state
    var qrInput by remember { mutableStateOf("") }
    var verifiedPassport by remember { mutableStateOf<NurseryBackendService.PassportVerificationSummary?>(null) }

    val selectedBatch = activeBatches.firstOrNull { it.id == selectedBatchId }

    LaunchedEffect(selectedBatchId, isQualityMode, isOnline) {
        if (isQualityMode && selectedBatchId.isNotBlank() && isOnline) {
            (onLoadQualityHistory(selectedBatchId) as? ApiResult.Success)?.data?.let {
                qualityHistory = it
            }
        }
    }

    // Automatically load AI Growth Forecast when opened in Growth mode or when switching active batch
    LaunchedEffect(selectedBatchId, isGrowthMode, isOnline) {
        if (isGrowthMode && selectedBatchId.isNotBlank() && isOnline) {
            loading = true
            error = null
            when (val res = onFetchPrediction(selectedBatchId)) {
                is ApiResult.Success -> predictionText = res.data
                is ApiResult.Error -> error = res.message
            }
            loading = false
        }
    }

    // Automatically load existing passport in Passport mode when switching batch
    LaunchedEffect(selectedBatchId, isPassportMode, isOnline) {
        if (isPassportMode && selectedBatchId.isNotBlank() && isOnline) {
            loading = true
            error = null
            passport = (onFetchPassport(selectedBatchId, false) as? ApiResult.Success)?.data
            loading = false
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

    val headerTitle = when {
        isQualityMode -> "Plant Quality Assessment"
        isGrowthMode -> "AI Growth Forecast"
        isScanQrMode -> "Scan & Verify QR"
        else -> "Digital Plant Passports"
    }
    val headerSubtitle = when {
        isQualityMode -> "AI tray canopy grading & saved batch quality checks"
        isGrowthMode -> "Predicted ready date, confidence window & cycle factors"
        isScanQrMode -> "Verify tray codes or cryptographic plant passport chains"
        else -> "Issue & share traceable QR passports for active batches"
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = when {
                        isQualityMode -> Icons.Filled.AutoAwesome
                        isGrowthMode -> Icons.AutoMirrored.Filled.TrendingUp
                        isScanQrMode -> Icons.Filled.QrCodeScanner
                        else -> Icons.Filled.QrCode2
                    },
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(headerTitle, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                    Text(headerSubtitle, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }

            if (isQualityMode && activeBatches.isNotEmpty()) {
                PrimaryTabRow(selectedTabIndex = qualitySubTab) {
                    Tab(selected = qualitySubTab == 0, onClick = { qualitySubTab = 0 }, text = { Text("New Check", maxLines = 1) })
                    Tab(selected = qualitySubTab == 1, onClick = { qualitySubTab = 1 }, text = { Text("History (${qualityHistory.size})", maxLines = 1) })
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // ─────────────────────────────────────────────────────
                // DEDICATED MODE 1: SCAN & VERIFY QR
                // ─────────────────────────────────────────────────────
                if (isScanQrMode) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Verify Tray Code or Passport Token", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                            Text(
                                text = "Enter a tray QR link, batch code, crop name, or plant passport token.",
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
                                label = "Tray QR, batch code, or passport token",
                                imeAction = ImeAction.Search,
                            )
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
                                Text("  Verify Passport Hash Chain", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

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
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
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
                } else if (activeBatches.isEmpty()) {
                    Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No active batches yet. Create a seedling batch first to use ${headerTitle.lowercase()}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    // Shared clean Active Batch selector card for Quality, Growth & Passports
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("1. Active Batch", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
                                        label = { Text(b.batchName.ifBlank { "${b.crop} (${b.plantCount})" }, maxLines = 1) },
                                    )
                                }
                            }
                            selectedBatch?.let { sb ->
                                Surface(color = colors.primaryContainer.copy(alpha = 0.55f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "${sb.crop}${if (sb.variety.isNotBlank()) " · ${sb.variety}" else ""}  |  Stage: ${sb.growthStage.replaceFirstChar(Char::uppercase)}  |  ${sb.plantCount} plants" +
                                            (sb.sowingDate?.let { "  |  Sown $it" }.orEmpty()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }

                    // ─────────────────────────────────────────────────────
                    // DEDICATED MODE 2: PLANT QUALITY ASSESSMENT
                    // ─────────────────────────────────────────────────────
                    if (isQualityMode) {
                        if (qualitySubTab == 0) {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.surface),
                                border = BorderStroke(1.dp, colors.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("2. Sampled Tray Measurements (Optional)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                    Text(
                                        text = "Add optional physical readings from one tray to ground the AI check.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        AppTextField(
                                            value = trayNumText,
                                            onValueChange = { trayNumText = it.filter(Char::isDigit) },
                                            label = "Tray number",
                                            keyboardType = KeyboardType.Number,
                                            modifier = Modifier.weight(1f),
                                        )
                                        AppTextField(
                                            value = heightCmText,
                                            onValueChange = { heightCmText = it },
                                            label = "Height (cm)",
                                            keyboardType = KeyboardType.Decimal,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    AppTextField(
                                        value = leafCountText,
                                        onValueChange = { leafCountText = it.filter(Char::isDigit) },
                                        label = "True leaf count (optional)",
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done,
                                    )
                                }
                            }

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.surface),
                                border = BorderStroke(1.dp, colors.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("3. Grade Tray Photo", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                    Text(
                                        text = "Center one pro-tray in natural daylight for canopy vigour & uniformity analysis.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                            modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                                        ) {
                                            Icon(Icons.Filled.AddAPhoto, null, modifier = Modifier.size(18.dp))
                                            Text("  Gallery", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            enabled = isOnline && !loading && selectedBatchId.isNotBlank(),
                                            onClick = {
                                                runCatching { qualityCameraLauncher.launch(null) }.onFailure {
                                                    error = "Camera is unavailable on this device."
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                                        ) {
                                            Icon(Icons.Filled.CameraAlt, null, modifier = Modifier.size(18.dp))
                                            Text("  Camera", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            qualityResult?.let { qr ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(qr.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary, modifier = Modifier.weight(1f))
                                            if (qr.saved) {
                                                Surface(color = AccentGreen.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                                                    Text("Saved", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                                }
                                            }
                                        }
                                        Surface(color = colors.surface.copy(alpha = 0.85f), shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                text = "${qr.classifierLabel} · ${qr.classifierConfidencePct}% confidence",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.primary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                        Text(qr.assessment, style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer)
                                        if (qr.observations.isNotEmpty()) {
                                            Surface(color = colors.surface.copy(alpha = 0.85f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text("Visible Observations", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                                    qr.observations.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                                }
                                            }
                                        }
                                        if (qr.nextSteps.isNotEmpty()) {
                                            Surface(color = colors.surface.copy(alpha = 0.85f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text("Recommended Manual Checks", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                                    qr.nextSteps.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                                }
                                            }
                                        }
                                        if (qr.uncertainty.isNotBlank()) {
                                            Text("Advisory note: ${qr.uncertainty}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        } else {
                            if (qualityHistory.isEmpty()) {
                                Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "No saved quality checks for this batch yet. Switch to 'New Check' to grade a tray photo.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            } else {
                                qualityHistory.forEach { item ->
                                    Card(
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                                        border = BorderStroke(1.dp, colors.outlineVariant),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text(item.grade, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary, modifier = Modifier.weight(1f))
                                                Surface(color = AccentGreen.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                                    Text("${item.score.toInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                                }
                                            }
                                            if (item.createdAt.isNotBlank()) {
                                                Text("Recorded on ${item.createdAt.take(10)}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                            }
                                            if (item.summary.isNotBlank()) {
                                                Text(item.summary, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ─────────────────────────────────────────────────────
                    // DEDICATED MODE 3: AI GROWTH FORECAST
                    // ─────────────────────────────────────────────────────
                    if (isGrowthMode) {
                        predictionText?.let { pred ->
                            val lines = pred.lines().map { it.trim() }.filter { it.isNotBlank() }
                            val readyLine = lines.firstOrNull { it.startsWith("Predicted ready date:", true) }
                                ?.substringAfter(":")?.trim().orEmpty()
                            val daysLine = lines.firstOrNull { it.startsWith("Estimated days left:", true) }
                                ?.substringAfter(":")?.trim().orEmpty()
                            val confLine = lines.firstOrNull { it.startsWith("Confidence:", true) }
                                ?.substringAfter(":")?.trim().orEmpty()
                            val factorBullets = lines.filter { it.startsWith("•") }

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Ready-Date Projection", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                        if (confLine.isNotBlank()) {
                                            Surface(color = colors.surface, shape = RoundedCornerShape(8.dp)) {
                                                Text(
                                                    text = "$confLine confidence",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = colors.primary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (daysLine.isNotBlank()) {
                                        Text(daysLine, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = colors.onPrimaryContainer)
                                    }
                                    if (readyLine.isNotBlank()) {
                                        Text("Target window: $readyLine", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.onPrimaryContainer)
                                    }
                                    if (factorBullets.isNotEmpty()) {
                                        Surface(color = colors.surface.copy(alpha = 0.85f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text("Cycle Factors", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                                factorBullets.forEach { b ->
                                                    Text(b, style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                        }
                                    } else if (readyLine.isBlank()) {
                                        Text(pred, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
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
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.TrendingUp, null, modifier = Modifier.size(18.dp))
                            Text("  Refresh Growth Forecast", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // ─────────────────────────────────────────────────────
                    // DEDICATED MODE 4: DIGITAL PLANT PASSPORTS
                    // ─────────────────────────────────────────────────────
                    if (isPassportMode) {
                        passport?.let { p ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Active Digital Plant Passport · ${p.grade}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                    Text("${p.crop} (${p.variety}) · ${p.plantCount} plants · ${p.growthStage}", style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer)
                                    Surface(color = colors.surface.copy(alpha = 0.85f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text("Token: ${p.token}", style = MaterialTheme.typography.labelSmall, color = colors.primary, modifier = Modifier.padding(10.dp))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, "KrishiNest Digital Plant Passport (${p.grade}) for ${p.crop}: ${p.token}")
                                            }
                                            runCatching { context.startActivity(Intent.createChooser(share, "Share passport")) }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                                    ) {
                                        Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp))
                                        Text("  Share Passport Token")
                                    }
                                }
                            }
                        }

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
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.QrCode2, null, modifier = Modifier.size(18.dp))
                            Text(if (passport == null) "  Issue Digital Plant Passport" else "  Refresh / Rotate Passport", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (loading) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }

                error?.let { err ->
                    Surface(color = colors.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer, modifier = Modifier.padding(12.dp))
                    }
                }
            }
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
