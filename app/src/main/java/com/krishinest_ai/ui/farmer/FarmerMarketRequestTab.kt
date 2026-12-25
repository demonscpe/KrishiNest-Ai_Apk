package com.krishinest_ai.ui.farmer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import com.krishinest_ai.backend.FarmerBackendService.PublicNurseryItem
import com.krishinest_ai.data.PlantRequestItem
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldDeep
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.Sun

private val POPULAR_REQUEST_CROPS = listOf(
    "Tomato", "Chilli", "Brinjal", "Marigold", "Capsicum",
    "Papaya", "Banana", "Mango", "Drumstick", "Onion", "Guava",
)

private val QUICK_QUANTITIES = listOf(100, 250, 500, 1000, 2500)
private val QUICK_DAYS = listOf(15, 30, 45, 60, 90)

@Composable
fun MarketPlantRequestTab(
    state: FarmerUiState,
    nurseries: List<PublicNurseryItem>,
    onCreatePlantRequest: (
        nurseryPublicId: String,
        crop: String,
        variety: String,
        qty: Int,
        days: Int,
        farmerName: String,
        notes: String,
        onError: (String) -> Unit,
        onDone: () -> Unit,
    ) -> Unit,
    onViewRequests: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    var nurserySearch by remember { mutableStateOf("") }
    var selectedNurseryId by remember(nurseries) {
        mutableStateOf(nurseries.firstOrNull { it.verified }?.publicId ?: nurseries.firstOrNull()?.publicId.orEmpty())
    }
    var verifiedOnly by remember { mutableStateOf(false) }

    var crop by remember { mutableStateOf("") }
    var variety by remember { mutableStateOf("") }
    var qtyInput by remember { mutableStateOf("500") }
    var daysInput by remember { mutableStateOf("30") }
    var farmerName by remember(state.farmerName) { mutableStateOf(state.farmerName) }
    var notes by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var submittedSummary by remember { mutableStateOf<String?>(null) }

    val matchingNurseries = remember(nurseries, nurserySearch, verifiedOnly) {
        val q = nurserySearch.trim().lowercase()
        nurseries.filter { n ->
            (!verifiedOnly || n.verified) &&
                (q.isEmpty() || "${n.nurseryName} ${n.location} ${n.district} ${n.specialties} ${n.listedCrops.joinToString(" ")}".lowercase().contains(q))
        }
    }
    val selectedNursery = nurseries.firstOrNull { it.publicId == selectedNurseryId }
        ?: matchingNurseries.firstOrNull()

    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Flow Hero Banner
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(EmeraldDeep, EmeraldPrimary))),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Eco, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        Text(stringResource(R.string.fmr_title), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    }
                    Text(
                        stringResource(R.string.fmr_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("1. Pick Nursery", "2. Plant Details", "3. Nursery Confirms", "4. Grow & Deliver").forEach { step ->
                            Surface(color = Color.White.copy(alpha = 0.18f), shape = RoundedCornerShape(99.dp)) {
                                Text(step, color = Color.White, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }

        // Step 1: Select Nursery
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outlineVariant),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.fmr_step_1), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        FilterChip(selected = verifiedOnly, onClick = { verifiedOnly = !verifiedOnly }, label = { Text(stringResource(R.string.verified_badge)) })
                    }
                    AppTextField(
                        value = nurserySearch,
                        onValueChange = { nurserySearch = it },
                        label = "Search nursery by name, city, or crop…",
                        leadingIcon = Icons.Filled.Search,
                    )
                    if (matchingNurseries.isEmpty()) {
                        Surface(color = colors.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                if (nurseries.isEmpty()) "No active nurseries available right now. Pull down to refresh."
                                else "No nurseries match \"$nurserySearch\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            matchingNurseries.take(8).forEach { n ->
                                val isSelected = selectedNursery?.publicId == n.publicId
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) colors.primaryContainer.copy(alpha = 0.65f) else colors.background,
                                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) EmeraldPrimary else colors.outlineVariant),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        selectedNurseryId = n.publicId
                                        err = null
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Surface(color = if (isSelected) EmeraldPrimary else colors.primaryContainer, shape = CircleShape, modifier = Modifier.size(38.dp)) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Filled.Storefront, null, tint = if (isSelected) Color.White else EmeraldPrimary, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(n.nurseryName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                                if (n.verified) Icon(Icons.Filled.Verified, null, tint = AccentGreen, modifier = Modifier.size(14.dp))
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Icon(Icons.Filled.LocationOn, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(12.dp))
                                                Text(
                                                    n.location.ifBlank { listOf(n.district, n.state).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "Partner Nursery" } },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (n.listedCrops.isNotEmpty() || n.deliveryAvailable || n.rating > 0) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    if (n.rating > 0) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(Icons.Filled.Star, null, tint = Sun, modifier = Modifier.size(12.dp))
                                                            Text("${"%.1f".format(n.rating)}", style = MaterialTheme.typography.labelSmall)
                                                        }
                                                    }
                                                    if (n.deliveryAvailable) Text("Delivery", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary, fontWeight = FontWeight.SemiBold)
                                                    if (n.listedCrops.isNotEmpty()) Text("· ${n.listedCrops.take(2).joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                        if (isSelected) {
                                            Icon(Icons.Filled.CheckCircle, "Selected", tint = EmeraldPrimary, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                }
                            }
                            if (matchingNurseries.size > 8) {
                                Text("Showing top 8 of ${matchingNurseries.size} nurseries. Use search to narrow down.", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Step 2: Plant & Order Details Form
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outlineVariant),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.fmr_step_2), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    selectedNursery?.let { sn ->
                        Surface(color = colors.primaryContainer.copy(alpha = 0.6f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("Sending to: ${sn.nurseryName}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                        }
                    }

                    Text("Quick pick crop", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        POPULAR_REQUEST_CROPS.forEach { c ->
                            FilterChip(selected = crop.equals(c, ignoreCase = true), onClick = { crop = c; err = null }, label = { Text(c, maxLines = 1) })
                        }
                    }
                    AppTextField(value = crop, onValueChange = { crop = it; err = null }, label = "Crop / Plant name (e.g., Hybrid Tomato)")
                    AppTextField(value = variety, onValueChange = { variety = it }, label = "Variety / Rootstock (optional)")

                    Text("Quantity (plants)", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        QUICK_QUANTITIES.forEach { q ->
                            FilterChip(selected = qtyInput == q.toString(), onClick = { qtyInput = q.toString(); err = null }, label = { Text("$q") })
                        }
                    }
                    AppTextField(value = qtyInput, onValueChange = { qtyInput = it.filter(Char::isDigit); err = null }, label = "Number of plants needed", keyboardType = KeyboardType.Number)

                    Text("Needed within (days)", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        QUICK_DAYS.forEach { d ->
                            FilterChip(selected = daysInput == d.toString(), onClick = { daysInput = d.toString(); err = null }, label = { Text("${d}d") })
                        }
                    }
                    AppTextField(value = daysInput, onValueChange = { daysInput = it.filter(Char::isDigit); err = null }, label = "Days until delivery/pickup", keyboardType = KeyboardType.Number)

                    AppTextField(value = farmerName, onValueChange = { farmerName = it; err = null }, label = "Your name")
                    AppTextField(value = notes, onValueChange = { notes = it }, label = "Delivery address / special notes (optional)")

                    err?.let {
                        Surface(color = colors.errorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer, modifier = Modifier.padding(10.dp))
                        }
                    }

                    Button(
                        enabled = state.isOnline && !busy && selectedNursery != null,
                        onClick = {
                            val target = selectedNursery ?: run { err = "Select a nursery first."; return@Button }
                            val qtyVal = qtyInput.toIntOrNull() ?: 0
                            val daysVal = daysInput.toIntOrNull() ?: 0
                            when {
                                crop.trim().isEmpty() -> { err = "Enter or pick a crop/plant name."; return@Button }
                                qtyVal <= 0 -> { err = "Enter a valid plant quantity."; return@Button }
                                daysVal !in 1..3650 -> { err = "Enter days between 1 and 3650."; return@Button }
                                farmerName.trim().isEmpty() -> { err = "Enter your name."; return@Button }
                            }
                            busy = true
                            err = null
                            onCreatePlantRequest(
                                target.publicId,
                                crop.trim(),
                                variety.trim(),
                                qtyVal,
                                daysVal,
                                farmerName.trim(),
                                notes.trim(),
                                { e -> busy = false; err = e },
                                {
                                    busy = false
                                    val varText = if (variety.isNotBlank()) " (${variety.trim()})" else ""
                                    submittedSummary = "$qtyVal × ${crop.trim()}$varText requested from ${target.nurseryName} (needed within $daysVal days)."
                                    crop = ""
                                    variety = ""
                                    notes = ""
                                },
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.fmr_submitting), fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (state.isOnline) stringResource(R.string.fmr_submit_btn) else stringResource(R.string.farmer_offline_upload_btn), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Recent Custom Plant Requests Preview
        if (state.plantRequests.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.fmr_recent_title, state.plantRequests.size), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    TextButton(onClick = onViewRequests) { Text(stringResource(R.string.see_all)) }
                }
            }
            items(state.plantRequests.take(3), key = { it.id }) { req ->
                RecentRequestMiniCard(req = req, onClick = onViewRequests)
            }
        }
    }

    submittedSummary?.let { summary ->
        AlertDialog(
            onDismissRequest = { submittedSummary = null },
            title = { Text(stringResource(R.string.fmr_sent_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(summary, fontWeight = FontWeight.SemiBold, color = EmeraldPrimary)
                    Text(
                        "The nursery will review your request, confirm it, update growth progress with photos, and notify you when ready for pickup or delivery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { submittedSummary = null }) { Text(stringResource(R.string.fmr_request_another)) }
            },
            confirmButton = {
                Button(onClick = { submittedSummary = null; onViewRequests() }) {
                    Text(stringResource(R.string.fm_btn_view_requests))
                }
            },
        )
    }
}

@Composable
private fun RecentRequestMiniCard(req: PlantRequestItem, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${req.crop}${if (req.variety.isNotBlank()) " · ${req.variety}" else ""}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                Surface(color = colors.primaryContainer, shape = RoundedCornerShape(99.dp)) {
                    Text(req.status.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
            Text(
                "${req.quantity} plants · ${req.neededWithinDays}d${if (req.nurseryName.isNotBlank()) " · ${req.nurseryName}" else ""}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
            if (req.updates.isNotEmpty()) {
                Text("Latest: ${req.updates.last().message}", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
