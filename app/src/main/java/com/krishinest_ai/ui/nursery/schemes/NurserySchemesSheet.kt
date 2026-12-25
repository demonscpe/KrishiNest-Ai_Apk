package com.krishinest_ai.ui.nursery.schemes

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.krishinest_ai.ui.theme.EmeraldDeep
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

    // 0 = All, 1 = Eligible, 2 = Tracked
    var viewMode by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedRegion by remember { mutableStateOf("All") }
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

    val eligibleMatchesCount = remember(evaluation) {
        HorticultureSchemeCatalog.schemes.count { matchSchemeEligibility(it, evaluation)?.eligible == true }
    }

    val filtered = remember(searchQuery, selectedCategory, selectedRegion, viewMode, evaluation) {
        val term = searchQuery.trim().lowercase()
        HorticultureSchemeCatalog.schemes.filter { scheme ->
            val match = matchSchemeEligibility(scheme, evaluation)
            val eligiblePass = viewMode != 1 || match?.eligible == true
            eligiblePass &&
                (selectedCategory == "All" || scheme.category == selectedCategory) &&
                (selectedRegion == "All" || scheme.region == selectedRegion) &&
                (term.isEmpty() || "${scheme.name} ${scheme.description} ${scheme.agency} ${scheme.keywords}".lowercase().contains(term))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            // Pinned Header & Segmented Switch
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = colors.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.AccountBalance,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Horticulture Schemes",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${HorticultureSchemeCatalog.schemes.size} official schemes · Updated ${HorticultureSchemeCatalog.REVIEWED_DATE}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Segmented Pill Tabs: All | Eligible | Tracked
                Surface(
                    color = colors.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val tabs = listOf(
                            "All (${HorticultureSchemeCatalog.schemes.size})",
                            if (evaluation != null) "Eligible ($eligibleMatchesCount)" else "Eligible",
                            "Tracked (${applications.size})",
                        )
                        tabs.forEachIndexed { idx, label ->
                            val selected = viewMode == idx
                            Surface(
                                color = if (selected) EmeraldPrimary else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewMode = idx },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) Color.White else colors.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Single scrollable body so hero card, filters & scheme cards scroll smoothly together
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Hero Eligibility Summary Card
                if (evaluation != null && viewMode != 2) {
                    item {
                        val coreMatched = evaluation.eligibleSchemes.count { it.eligible }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = 3.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDeep)))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "$coreMatched of ${evaluation.eligibleSchemes.size} core schemes matched",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                        )
                                        Text(
                                            text = "${evaluation.state} · Capacity ${evaluation.totalNurseryCapacity} plants",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.86f),
                                        )
                                    }
                                    Surface(
                                        color = Color.White.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(99.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (evaluation.nurseryVerified) Icons.Filled.Verified else Icons.Filled.Info,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = if (evaluation.nurseryVerified) "Verified" else "Pending",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }

                                if (onDownloadReadinessPdf != null) {
                                    Surface(
                                        onClick = {
                                            if (isOnline && !pdfBusy) {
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
                                                                title = "Scheme Readiness Statement",
                                                            )
                                                            statusMsg = "Readiness PDF ready to save or share."
                                                        }
                                                        is ApiResult.Error -> statusMsg = res.message
                                                    }
                                                    pdfBusy = false
                                                }
                                            }
                                        },
                                        color = Color.White.copy(alpha = if (isOnline) 0.18f else 0.1f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (pdfBusy) {
                                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                                Spacer(Modifier.width(8.dp))
                                                Text("Generating Readiness PDF…", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                            } else {
                                                Icon(Icons.Filled.Download, null, tint = Color.White, modifier = Modifier.size(17.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text("Download Official Readiness PDF", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                statusMsg?.let { msg ->
                    item {
                        Surface(
                            color = AccentGreen.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                if (viewMode == 2) {
                    // Dedicated Tracked Applications view
                    if (applications.isEmpty()) {
                        item {
                            Surface(
                                color = colors.surfaceVariant.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(Icons.Filled.BookmarkAdd, null, tint = colors.primary, modifier = Modifier.size(28.dp))
                                    Text("No tracked applications yet", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = "Open any scheme in the All or Eligible tab and tap Track My Application to record your reference number and deadline.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        items(applications, key = { it.id }) { app ->
                            val statusColor = when (app.status.lowercase()) {
                                "approved" -> AccentGreen
                                "inspection" -> Sun
                                "rejected" -> colors.error
                                else -> EmeraldPrimary
                            }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.surface),
                                border = BorderStroke(1.dp, colors.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = app.schemeName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            modifier = Modifier.weight(1f),
                                        )
                                        Surface(
                                            color = statusColor.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(99.dp),
                                        ) {
                                            Text(
                                                text = app.status.replaceFirstChar(Char::uppercase),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = statusColor,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Ref: ${app.referenceNumber}" + (app.deadlineDate?.let { " · Due $it" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                    if (app.notes.isNotBlank()) {
                                        Text(app.notes, style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Search & Filters inside scrolling body
                    item {
                        AppTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = "Search MIDH, NHB, polyhouse, drip, solar…",
                            leadingIcon = Icons.Filled.Search,
                            imeAction = ImeAction.Search,
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                HorticultureSchemeCatalog.regions.forEach { region ->
                                    FilterChip(
                                        selected = selectedRegion == region,
                                        onClick = { selectedRegion = region },
                                        label = { Text(region, maxLines = 1) },
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                HorticultureSchemeCatalog.categories.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        label = { Text(cat, maxLines = 1) },
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Showing ${filtered.size} scheme${if (filtered.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.onBackground,
                            )
                            if (selectedCategory != "All" || selectedRegion != "All" || searchQuery.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        selectedCategory = "All"
                                        selectedRegion = "All"
                                        searchQuery = ""
                                    },
                                ) {
                                    Text("Clear filters")
                                }
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            Surface(
                                color = colors.surfaceVariant.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (viewMode == 1 && evaluation == null) {
                                        "Connect online to evaluate which schemes match your nursery profile."
                                    } else {
                                        "No matching schemes found. Try clearing your filters."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp),
                                )
                            }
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
                }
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
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(target.name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                    AppTextField(value = refNo, onValueChange = { refNo = it; err = null }, label = "Reference / Ack Number")
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("drafting", "submitted", "inspection", "approved").forEach { st ->
                            FilterChip(
                                selected = appStatus == st,
                                onClick = { appStatus = st },
                                label = { Text(st.replaceFirstChar(Char::uppercase), maxLines = 1) },
                            )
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
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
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
                                    viewMode = 2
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
        border = BorderStroke(1.dp, if (expanded) EmeraldPrimary else colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Metadata pills on their own row so titles get full width
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (eligibility != null) {
                            Surface(
                                color = if (eligibility.eligible) AccentGreen.copy(alpha = 0.18f) else Sun.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(99.dp),
                            ) {
                                Text(
                                    text = if (eligibility.eligible) "Eligible" else "Check Norms",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (eligibility.eligible) EmeraldPrimary else colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Surface(
                            color = colors.primaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(99.dp),
                        ) {
                            Text(
                                text = scheme.region,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Surface(
                            color = colors.surfaceVariant,
                            shape = RoundedCornerShape(99.dp),
                        ) {
                            Text(
                                text = scheme.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Text(
                        text = scheme.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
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
                    modifier = Modifier.padding(top = 2.dp),
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.7f))

                    if (eligibility != null) {
                        Surface(
                            color = if (eligibility.eligible) AccentGreen.copy(alpha = 0.12f) else colors.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (eligibility.eligible) AccentGreen.copy(alpha = 0.4f) else colors.outlineVariant,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        imageVector = if (eligibility.eligible) Icons.Filled.CheckCircle else Icons.Filled.Info,
                                        contentDescription = null,
                                        tint = if (eligibility.eligible) AccentGreen else colors.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text("Your Nursery Match", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                }
                                Text(eligibility.reason, style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
                                if (eligibility.documentsNeeded.isNotEmpty()) {
                                    Text("Required documents", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                                    eligibility.documentsNeeded.forEach { d ->
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Filled.Description, null, tint = EmeraldPrimary, modifier = Modifier.size(13.dp))
                                            Text(d, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Grouped Scheme Details Card
                    Surface(
                        color = colors.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SchemeField("Agency", scheme.agency)
                            SchemeField("Benefit / Subsidy", scheme.benefit)
                            SchemeField("Eligibility", scheme.eligibility)
                            SchemeField("Next step", scheme.action)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Text("Apply / Portal", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (canTrack) {
                        OutlinedButton(
                            onClick = onTrack,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                        ) {
                            Icon(Icons.Filled.BookmarkAdd, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Track My Application", fontWeight = FontWeight.SemiBold)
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
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
    }
}
