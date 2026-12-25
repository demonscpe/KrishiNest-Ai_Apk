package com.krishinest_ai.ui.nursery.market

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.data.NurseryReviewItem
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.theme.EmeraldDeep
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.Sun
import java.util.Locale

@Composable
fun MarketReviewsTab(
    state: NurseryHomeState,
    busy: Boolean,
    onReplyToReview: (reviewId: String, reply: String, onError: (String) -> Unit, onDone: () -> Unit) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var filter by rememberSaveable { mutableStateOf("all") }
    var activeReplyTarget by remember { mutableStateOf<NurseryReviewItem?>(null) }
    var replyText by remember { mutableStateOf("") }
    var replyError by remember { mutableStateOf<String?>(null) }

    val reviews = state.reviews
    val avgRating = remember(reviews) {
        if (reviews.isEmpty()) 0.0 else reviews.map { it.rating }.average()
    }
    val filtered = remember(reviews, filter) {
        when (filter) {
            "needs_reply" -> reviews.filter { it.reply.isNullOrBlank() }
            "5" -> reviews.filter { it.rating == 5 }
            "4" -> reviews.filter { it.rating == 4 }
            "3_below" -> reviews.filter { it.rating <= 3 }
            else -> reviews
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Modern Hero Rating Breakdown Card
        item {
            Surface(shape = RoundedCornerShape(20.dp), shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDeep)))
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (reviews.isEmpty()) "—" else String.format(Locale.US, "%.1f", avgRating),
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        Row {
                            (1..5).forEach { star ->
                                Icon(
                                    Icons.Filled.Star,
                                    null,
                                    tint = if (star <= avgRating.toInt()) Sun else Color.White.copy(alpha = 0.25f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${reviews.size} review${if (reviews.size != 1) "s" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        (5 downTo 1).forEach { stars ->
                            val count = reviews.count { it.rating == stars }
                            val frac = if (reviews.isEmpty()) 0f else count.toFloat() / reviews.size.toFloat()
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("$stars ★", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.9f))
                                LinearProgressIndicator(
                                    progress = { frac },
                                    modifier = Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(99.dp)),
                                    color = Sun,
                                    trackColor = Color.White.copy(alpha = 0.22f),
                                    strokeCap = StrokeCap.Round,
                                )
                                Text(count.toString(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Filter chips
        item {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "all" to "All (${reviews.size})",
                    "needs_reply" to "Needs reply (${reviews.count { it.reply.isNullOrBlank() }})",
                    "5" to "5 ★",
                    "4" to "4 ★",
                    "3_below" to "3 ★ & below",
                ).forEach { (k, label) ->
                    FilterChip(
                        selected = filter == k,
                        onClick = { filter = k },
                        label = { Text(label, maxLines = 1) },
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(color = colors.surfaceVariant.copy(alpha = 0.7f), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (reviews.isEmpty()) "No farmer reviews yet. Delivered orders can be reviewed by farmers." else "No reviews in this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { rev ->
                val initial = rev.reviewerName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "F"
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Surface(
                                    color = colors.primaryContainer,
                                    shape = CircleShape,
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(initial, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                                    }
                                }
                                Column {
                                    Text(rev.reviewerName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(rev.createdAt.take(10), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                }
                            }
                            Surface(color = Sun.copy(alpha = 0.16f), shape = RoundedCornerShape(99.dp)) {
                                Row(
                                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(Icons.Filled.Star, null, tint = Sun, modifier = Modifier.size(14.dp))
                                    Text("${rev.rating}.0", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }

                        if (rev.crop.isNotBlank()) {
                            Surface(color = colors.primaryContainer.copy(alpha = 0.65f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = rev.crop,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        if (rev.comment.isNotBlank()) {
                            Text("\"${rev.comment}\"", style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                        }

                        if (!rev.reply.isNullOrBlank()) {
                            Surface(
                                color = colors.primaryContainer.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("Your public reply", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                                    Text(rev.reply, style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    activeReplyTarget = rev
                                    replyText = ""
                                    replyError = null
                                },
                                enabled = state.isOnline && !busy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 44.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Reply, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reply publicly", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    activeReplyTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { if (!busy) activeReplyTarget = null },
            title = { Text("Reply to ${target.reviewerName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("You can post one public reply per review.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    AppTextField(value = replyText, onValueChange = { replyText = it; replyError = null }, label = "Your public reply", singleLine = false)
                    replyError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error) }
                }
            },
            dismissButton = { TextButton(onClick = { activeReplyTarget = null }, enabled = !busy) { Text("Cancel") } },
            confirmButton = {
                Button(
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    onClick = {
                        val cleaned = replyText.trim()
                        if (cleaned.isBlank()) {
                            replyError = "Enter a reply message."
                            return@Button
                        }
                        onReplyToReview(target.id, cleaned, { replyError = it }, { activeReplyTarget = null })
                    },
                ) { Text(if (busy) "Posting…" else "Post reply", fontWeight = FontWeight.Bold) }
            },
        )
    }
}
