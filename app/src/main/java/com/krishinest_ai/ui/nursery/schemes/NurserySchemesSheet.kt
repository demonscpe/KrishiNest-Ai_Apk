package com.krishinest_ai.ui.nursery.schemes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.nursery.qr.PrintAndShareHelper
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.Sun
import kotlinx.coroutines.launch

private fun matchSchemeEligibility(
    scheme: HorticultureScheme,
    evaluation: SchemeEvaluationResult?,
): SchemeEligibilityItem? {
    val items = evaluation?.eligibleSchemes ?: return null
    val backendId = when (scheme.id) {
        "midh-plug", "midh-nursery", "midh-upgrade", "midh-tissue", "protected", "tg-polyhouse" -> "midh"
        "nhb-rating", "nhb-commercial", "clean-plant" -> "nhb-accreditation"
        "pdmc", "tg-micro" -> "pmksy"
        else -> return null
    }
    return items.firstOrNull { it.schemeId == backendId }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NurserySchemesSheet(
    evaluation: SchemeEvaluationResult?,
    initialSchemeId: String? = null,
    isOnline: Boolean = true,
    onRefreshEvaluation: (() -> Unit)? = null,
    onDownloadReadinessPdf: (suspend () -> ApiResult<ByteArray>)? = null,
    onLoadApplications: (suspend () -> ApiResult<List<NurseryBackendService.SchemeApplicationItem>>)? = null,
    onTrackApplication: (suspend (schemeId: String, schemeName: String, refNo: String, status: String, deadline: String?, notes: String) -> ApiResult<NurseryBackendService.SchemeApplicationItem>)? = null,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedRegion by remember { mutableStateOf("All") }
    var onlyEligible by remember { mutableStateOf(false) }
    var expandedId by remember(initialSchemeId) { mutableStateOf(initialSchemeId) }

    var pdfBusy by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var applications by remember { mutableStateOf<List<NurseryBackendService.SchemeApplicationItem>>(emptyList()) }
    var trackingTarget by remember { mutableStateOf<HorticultureScheme?>(null) }

    LaunchedEffect(Unit) {
        if (isOnline) {
            onRefreshEvaluation?.invoke()
            onLoadApplications?.let { loader ->
                (loader() as? ApiResult.Success)?.data?.let { applications = it }
            }
        }
    }

    val filtered = remember(searchQuery, selectedCategory, selectedRegion, onlyEligible, evaluation) {
        val term = searchQuery.trim().lowercase()
        HorticultureSchemeCatalog.schemes.filter { scheme ->
            val match = matchSchemeEligibility(scheme, evaluation)
            val eligiblePass = !onlyEligible || match?.eligible == true
            eligiblePass &&
                (selectedCategory == "All" || scheme.category == selectedCategory) &&
                (selectedRegion == "All" || scheme.region == selectedRegion) &&
                (term.isEmpty() || "${scheme.name} ${scheme.description} ${scheme.agency} ${scheme.keywords}".lowercase().contains(term))
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = colors.primary)
                    Text(
                        text = "Horticulture Schemes",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                }
                Surface(color = colors.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "Reviewed ${HorticultureSchemeCatalog.REVIEWED_DATE}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Live eligibility summary + 1-tap Official Readiness PDF download
            if (evaluation != null) {
                val eligibleCount = evaluation.eligibleSchemes.count { it.eligible }
                Surface(
                    color = AccentGreen.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AccentGreen.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(20.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "$eligibleCount of ${evaluation.eligibleSchemes.size} core schemes matched (${evaluation.state})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = "Capacity: ${evaluation.totalNurseryCapacity} plants · " +
                                        if (evaluation.nurseryVerified) "Verified Nursery" else "Verification pending",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                        if (onDownloadReadinessPdf != null) {
                            OutlinedButton(
                                enabled = isOnline && !pdfBusy,
                                onClick = {
                                    scope.launch {
                                        pdfBusy = true
                                        statusMsg = null
                                        when (val res = onDownloadReadinessPdf()) {
                                            is ApiResult.Success -> {
                                                PrintAndShareHelper.shareBytes(
                                                    context = context,
                                                    fileName = "horticulture-scheme-readiness.pdf",
                                                    mimeType = "application/pdf",
                                                    bytes = res.data,
                                                    chooserTitle = "Scheme Readiness Statement",
                                                )
                                                statusMsg = "Readiness PDF ready to save or share."
                                            }
                                            is ApiResult.Error -> statusMsg = res.message
                                        }
                                        pdfBusy = false
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                            ) {
                                if (pdfBusy) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text("  Generating PDF…")
                                } else {
                                    Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp))
                                    Text("  Download Official Readiness PDF", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            statusMsg?.let { msg ->
                Text(msg, style = MaterialTheme.typography.labelSmall, color = colors.primary)
            }

            AppTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "Search MIDH, NHB, polyhouse, drip, solar…",
                leadingIcon = Icons.Filled.Search,
                imeAction = ImeAction.Search,
            )

            // Region + Eligibility chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (evaluation != null) {
                    FilterChip(
                        selected = onlyEligible,
                        onClick = { onlyEligible = !onlyEligible },
                        label = { Text("Eligible for You") },
                    )
                }
                HorticultureSchemeCatalog.regions.forEach { region ->
                    FilterChip(
                        selected = selectedRegion == region,
                        onClick = { selectedRegion = region },
                        label = { Text(region) },
                    )
                }
            }

            // Category chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HorticultureSchemeCatalog.categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                    )
                }
            }

            Text(
                text = "Showing ${filtered.size} official schemes",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )

            LazyColumn(
                modifier = Modifier.heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Tracked Applications Summary
                if (applications.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Tracked Applications (${applications.size})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                                applications.take(4).forEach { app ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(app.schemeName, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("Ref: ${app.referenceNumber}${app.deadlineDate?.let { " · Due $it" }.orEmpty()}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                        }
                                        Surface(color = colors.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                                            Text(app.status.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Text(
                            text = "No matching schemes found. Try clearing filters.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp),
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { scheme ->
                        SchemeDetailCard(
                            scheme = scheme,
                            eligibility = matchSchemeEligibility(scheme, evaluation),
                            expanded = expandedId == scheme.id,
                            canTrack = onTrackApplication != null && isOnline,
                            onToggle = {
                                expandedId = if (expandedId == scheme.id) null else scheme.id
                            },
                            onTrack = { trackingTarget = scheme },
                            onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } },
                        )
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }

    trackingTarget?.let { target ->
        var refNo by remember { mutableStateOf("") }
        var appStatus by remember { mutableStateOf("submitted") }
        var deadline by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var saving by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { if (!saving) trackingTarget = null },
            title = { Text("Track Application") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(target.name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                    AppTextField(value = refNo, onValueChange = { refNo = it; err = null }, label = "Reference / Ack Number")
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("drafting", "submitted", "inspection", "approved").forEach { st ->
                            FilterChip(selected = appStatus == st, onClick = { appStatus = st }, label = { Text(st.replaceFirstChar(Char::uppercase)) })
                        }
                    }
                    AppTextField(value = deadline, onValueChange = { deadline = it }, label = "Deadline YYYY-MM-DD (optional)")
                    AppTextField(value = notes, onValueChange = { notes = it }, label = "Notes (optional)")
                    err?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = colors.error) }
                }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = { trackingTarget = null }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    enabled = !saving && refNo.isNotBlank(),
                    onClick = {
                        val tracker = onTrackApplication ?: return@Button
                        scope.launch {
                            saving = true
                            err = null
                            when (val res = tracker(target.id, target.name, refNo.trim(), appStatus, deadline.trim().ifBlank { null }, notes.trim())) {
                                is ApiResult.Success -> {
                                    applications = listOf(res.data) + applications.filterNot { it.id == res.data.id }
                                    statusMsg = "Tracking ${target.name} (#${res.data.referenceNumber})."
                                    trackingTarget = null
                                }
                                is ApiResult.Error -> err = res.message
                            }
                            saving = false
                        }
                    },
                ) {
                    Text(if (saving) "Saving…" else "Save")
                }
            },
        )
    }
}

@Composable
private fun SchemeDetailCard(
    scheme: HorticultureScheme,
    eligibility: SchemeEligibilityItem?,
    expanded: Boolean,
    canTrack: Boolean,
    onToggle: () -> Unit,
    onTrack: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, if (expanded) colors.primary else colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = scheme.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (eligibility != null) {
                            Surface(
                                color = if (eligibility.eligible) AccentGreen.copy(alpha = 0.18f) else Sun.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = if (eligibility.eligible) "Eligible" else "Check Norms",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (eligibility.eligible) EmeraldPrimary else colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "${scheme.region} · ${scheme.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary,
                    )
                    Text(
                        text = scheme.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = if (expanded) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = colors.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalDivider(color = colors.outlineVariant)
                    if (eligibility != null) {
                        Surface(
                            color = if (eligibility.eligible) AccentGreen.copy(alpha = 0.1f) else colors.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        imageVector = if (eligibility.eligible) Icons.Filled.CheckCircle else Icons.Filled.Info,
                                        contentDescription = null,
                                        tint = if (eligibility.eligible) AccentGreen else colors.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text("Your Nursery Match", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                Text(eligibility.reason, style = MaterialTheme.typography.bodySmall)
                                if (eligibility.documentsNeeded.isNotEmpty()) {
                                    Text("Documents needed:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                                    eligibility.documentsNeeded.forEach { d ->
                                        Text("• $d", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    SchemeField("Agency", scheme.agency)
                    SchemeField("Benefit / Subsidy", scheme.benefit)
                    SchemeField("Eligibility", scheme.eligibility)
                    SchemeField("Next step", scheme.action)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onOpenUrl(scheme.infoUrl) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Guidelines", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = { onOpenUrl(scheme.applyUrl) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Text("Apply / Portal", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (canTrack) {
                        OutlinedButton(
                            onClick = onTrack,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        ) {
                            Icon(Icons.Filled.BookmarkAdd, null, modifier = Modifier.size(16.dp))
                            Text("  Track My Application")
                        }
                    }
                    Text(
                        text = scheme.applyNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SchemeField(label: String, value: String) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
    }
}
