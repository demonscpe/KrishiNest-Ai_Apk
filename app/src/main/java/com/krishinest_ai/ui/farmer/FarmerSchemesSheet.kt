package com.krishinest_ai.ui.farmer

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldDeep
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.Sun
import org.json.JSONArray
import org.json.JSONObject

data class FarmerSchemeDef(
    val id: String,
    val name: String,
    val category: String,
    val region: String,
    val benefit: String,
    val eligibility: String,
    val howToApply: String,
    val requiredDocKeys: List<String>,
    val portalUrl: String,
    val portalLabel: String,
)

private data class SavedFarmerSchemeApp(
    val schemeId: String,
    val status: String, // Planning | Applied | Approved
    val reference: String,
    val notes: String,
)

private val DOC_SHORT_LABELS = mapOf(
    "patta" to "Patta",
    "ror_1b" to "1-B",
    "adangal_1a" to "1-A",
    "aadhaar" to "Aadhaar",
    "bank_passbook" to "Bank Passbook",
)

val FARMER_SCHEMES_CATALOG: List<FarmerSchemeDef> = listOf(
    FarmerSchemeDef(
        id = "pm_kisan",
        name = "PM-KISAN Samman Nidhi",
        category = "Income & Credit",
        region = "Central",
        benefit = "₹6,000/year paid in 3 equal installments directly to bank account",
        eligibility = "Small and marginal landholding farmer families with cultivable land records.",
        howToApply = "Register online via pmkisan.gov.in or your nearest CSC / village revenue office with e-KYC.",
        requiredDocKeys = listOf("ror_1b", "aadhaar", "bank_passbook"),
        portalUrl = "https://pmkisan.gov.in/",
        portalLabel = "Open PM-KISAN Portal",
    ),
    FarmerSchemeDef(
        id = "state_dbt_rythu",
        name = "State Farmer DBT (Rythu Bharosa / Bandhu)",
        category = "Income & Credit",
        region = "AP / TS & State",
        benefit = "Seasonal per-acre crop input grant before Kharif & Rabi sowing",
        eligibility = "Cultivating landowners registered in state revenue land records (ROR 1-B / Pattadar).",
        howToApply = "Verify land record linkage with village secretariat / Rythu Seva Kendra before season cutoff.",
        requiredDocKeys = listOf("ror_1b", "aadhaar", "bank_passbook"),
        portalUrl = "https://www.myscheme.gov.in/",
        portalLabel = "Check State Portal",
    ),
    FarmerSchemeDef(
        id = "pmfby",
        name = "PMFBY Crop Insurance",
        category = "Crop Insurance",
        region = "Central",
        benefit = "Low farmer premium (2% Kharif, 1.5% Rabi) covering drought, flood, hail & pests",
        eligibility = "All loanee and non-loanee farmers growing notified crops in the season.",
        howToApply = "Enroll via pmfby.gov.in, bank branch, or CSC before the seasonal insurance deadline.",
        requiredDocKeys = listOf("adangal_1a", "aadhaar", "bank_passbook"),
        portalUrl = "https://pmfby.gov.in/",
        portalLabel = "Open PMFBY Portal",
    ),
    FarmerSchemeDef(
        id = "kcc",
        name = "Kisan Credit Card (KCC)",
        category = "Income & Credit",
        region = "Central",
        benefit = "Short-term crop loan up to ₹3 lakh at ~4% effective interest on timely repayment",
        eligibility = "Owner-cultivators, tenant farmers, and sharecroppers with valid cropping proof.",
        howToApply = "Apply at any nationalized, cooperative, or regional rural bank with land & sowing records.",
        requiredDocKeys = listOf("patta", "adangal_1a", "aadhaar", "bank_passbook"),
        portalUrl = "https://www.myscheme.gov.in/",
        portalLabel = "View KCC Details",
    ),
    FarmerSchemeDef(
        id = "miss",
        name = "Interest Subvention Scheme (MISS)",
        category = "Income & Credit",
        region = "Central",
        benefit = "Extra 3% interest rebate on prompt repayment of short-term crop loans",
        eligibility = "Farmers holding an active KCC account who repay within the due date.",
        howToApply = "Automatic through your lending bank when KCC dues are cleared on schedule.",
        requiredDocKeys = listOf("aadhaar", "bank_passbook"),
        portalUrl = "https://www.myscheme.gov.in/",
        portalLabel = "Learn More",
    ),
    FarmerSchemeDef(
        id = "pmksy",
        name = "PMKSY — Per Drop More Crop",
        category = "Irrigation & Solar",
        region = "Central",
        benefit = "55%–90% subsidy on drip & sprinkler irrigation systems (varies by state)",
        eligibility = "Farmers owning or leasing agricultural land with a dependable water source.",
        howToApply = "Submit application via state micro-irrigation portal with Patta/1-B & bank passbook.",
        requiredDocKeys = listOf("patta", "ror_1b", "bank_passbook"),
        portalUrl = "https://pmksy.gov.in/",
        portalLabel = "Open PMKSY Portal",
    ),
    FarmerSchemeDef(
        id = "pm_kusum",
        name = "PM-KUSUM Solar Water Pumps",
        category = "Irrigation & Solar",
        region = "Central",
        benefit = "Up to 60% subsidy for standalone or grid-connected solar irrigation pumps",
        eligibility = "Individual farmers, farmer groups, or cooperatives with active farm plots.",
        howToApply = "Apply through your state renewable energy agency (NREDCAP / TGREDCO / state portal).",
        requiredDocKeys = listOf("patta", "aadhaar", "bank_passbook"),
        portalUrl = "https://pmkusum.mnre.gov.in/",
        portalLabel = "Open PM-KUSUM Portal",
    ),
    FarmerSchemeDef(
        id = "soil_health",
        name = "Soil Health Card Scheme",
        category = "Seeds & Soil",
        region = "Central",
        benefit = "Free soil testing (NPK, pH, EC, micronutrients) & tailored fertilizer advice",
        eligibility = "Every farmer with cultivable land (testing cycle every 2 years).",
        howToApply = "Submit soil sample through your local Agriculture Officer or soilhealth.dac.gov.in.",
        requiredDocKeys = listOf("aadhaar", "adangal_1a"),
        portalUrl = "https://soilhealth.dac.gov.in/",
        portalLabel = "Open Soil Health Portal",
    ),
    FarmerSchemeDef(
        id = "nfsm",
        name = "NFSM Seed & Input Subsidy",
        category = "Seeds & Soil",
        region = "Central",
        benefit = "Subsidized certified seeds, bio-fertilizers, micronutrients & field demos",
        eligibility = "Farmers cultivating rice, wheat, pulses, coarse cereals, or commercial crops.",
        howToApply = "Contact district Agriculture Office / Rythu Seva Kendra with seasonal crop entry (1-A).",
        requiredDocKeys = listOf("adangal_1a", "aadhaar", "bank_passbook"),
        portalUrl = "https://www.nfsm.gov.in/",
        portalLabel = "Open NFSM Portal",
    ),
    FarmerSchemeDef(
        id = "smam",
        name = "SMAM Farm Mechanization Subsidy",
        category = "Machinery & Market",
        region = "Central",
        benefit = "40%–50% subsidy on tractors, power tillers, sprayers, weeders & harvesters",
        eligibility = "Individual farmers (higher slab for SC/ST, women & small/marginal farmers).",
        howToApply = "Register on agrimachinery.nic.in before purchasing approved farm equipment.",
        requiredDocKeys = listOf("patta", "aadhaar", "bank_passbook"),
        portalUrl = "https://agrimachinery.nic.in/",
        portalLabel = "Open DBT Machinery Portal",
    ),
    FarmerSchemeDef(
        id = "enam",
        name = "e-NAM Online Mandi Trading",
        category = "Machinery & Market",
        region = "Central",
        benefit = "Sell harvests directly to buyers nationwide with transparent DBT payment",
        eligibility = "Farmers selling produce at e-NAM integrated APMC mandis.",
        howToApply = "Create a free farmer trading ID at enam.gov.in or at your local mandi desk.",
        requiredDocKeys = listOf("aadhaar", "bank_passbook"),
        portalUrl = "https://www.enam.gov.in/",
        portalLabel = "Open e-NAM Portal",
    ),
    FarmerSchemeDef(
        id = "pkvy",
        name = "PKVY Organic Farming Support",
        category = "Seeds & Soil",
        region = "Central",
        benefit = "Financial grant per hectare for organic inputs, cluster training & certification",
        eligibility = "Farmers forming or joining a local organic farming cluster (PGS-India).",
        howToApply = "Enroll via your block Agriculture Officer or pgsindia-ncof.gov.in.",
        requiredDocKeys = listOf("patta", "adangal_1a", "bank_passbook"),
        portalUrl = "https://pgsindia-ncof.gov.in/",
        portalLabel = "Open PKVY Portal",
    ),
)

private val FARMER_SCHEME_CATEGORIES = listOf(
    "All",
    "Income & Credit",
    "Crop Insurance",
    "Irrigation & Solar",
    "Seeds & Soil",
    "Machinery & Market",
)

private fun loadSavedApps(context: Context, key: String): Map<String, SavedFarmerSchemeApp> {
    val raw = context.getSharedPreferences("farmer_scheme_apps", Context.MODE_PRIVATE)
        .getString(key, null) ?: return emptyMap()
    return runCatching {
        val arr = JSONArray(raw)
        buildMap {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("schemeId")
                if (id.isNotBlank()) {
                    put(
                        id,
                        SavedFarmerSchemeApp(
                            schemeId = id,
                            status = o.optString("status", "Planning"),
                            reference = o.optString("reference"),
                            notes = o.optString("notes"),
                        ),
                    )
                }
            }
        }
    }.getOrDefault(emptyMap())
}

private fun persistSavedApps(context: Context, key: String, map: Map<String, SavedFarmerSchemeApp>) {
    val arr = JSONArray().apply {
        map.values.forEach { a ->
            put(
                JSONObject()
                    .put("schemeId", a.schemeId)
                    .put("status", a.status)
                    .put("reference", a.reference)
                    .put("notes", a.notes),
            )
        }
    }
    context.getSharedPreferences("farmer_scheme_apps", Context.MODE_PRIVATE)
        .edit()
        .putString(key, arr.toString())
        .apply()
}

/**
 * Dedicated full-screen Farmer Schemes Hub (strictly agriculture & farmer welfare schemes,
 * separate from Nursery horticulture infrastructure schemes).
 */
@Composable
fun FarmerSchemesSheet(
    farmerEmail: String,
    uploadedDocKeys: Set<String>,
    onGoToDocuments: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val storeKey = remember(farmerEmail) {
        val clean = farmerEmail.trim().lowercase().replace(Regex("[^a-z0-9]"), "_")
        if (clean.isNotBlank()) "apps_$clean" else "apps_default"
    }

    var savedApps by remember(storeKey) { mutableStateOf(loadSavedApps(context, storeKey)) }
    var tab by rememberSaveable { mutableIntStateOf(0) } // 0 = All, 1 = Ready, 2 = Saved
    var category by rememberSaveable { mutableStateOf("All") }
    var query by rememberSaveable { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var trackingScheme by remember { mutableStateOf<FarmerSchemeDef?>(null) }

    val coreDocs = setOf("patta", "ror_1b", "adangal_1a", "aadhaar", "bank_passbook")
    val coreUploadedCount = coreDocs.count { it in uploadedDocKeys }
    val readyCount = remember(uploadedDocKeys) {
        FARMER_SCHEMES_CATALOG.count { s -> s.requiredDocKeys.all { it in uploadedDocKeys } }
    }

    val filtered = remember(tab, category, query, uploadedDocKeys, savedApps) {
        val q = query.trim().lowercase()
        FARMER_SCHEMES_CATALOG.filter { s ->
            val isReady = s.requiredDocKeys.all { it in uploadedDocKeys }
            val tabMatch = when (tab) {
                1 -> isReady
                2 -> s.id in savedApps
                else -> true
            }
            val catMatch = category == "All" || s.category == category
            val qMatch = q.isEmpty() || "${s.name} ${s.benefit} ${s.category} ${s.region}".lowercase().contains(q)
            tabMatch && catMatch && qMatch
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            // Pinned Header
            Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Surface(color = colors.primaryContainer, shape = CircleShape, modifier = Modifier.size(38.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.AccountBalance, null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                                }
                            }
                            Column {
                                Text("Farmer Schemes", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    text = "$readyCount/${FARMER_SCHEMES_CATALOG.size} ready · $coreUploadedCount/5 docs uploaded",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close")
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Single-line pill segment switch: All | Ready | Saved
                    Surface(
                        color = colors.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(
                                0 to "All (${FARMER_SCHEMES_CATALOG.size})",
                                1 to "Ready ($readyCount)",
                                2 to "Saved (${savedApps.size})",
                            ).forEach { (idx, lbl) ->
                                val selected = tab == idx
                                Surface(
                                    color = if (selected) colors.surface else Color.Transparent,
                                    shadowElevation = if (selected) 1.dp else 0.dp,
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable { tab = idx },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                            color = if (selected) EmeraldPrimary else colors.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Emerald Gradient Readiness Hero Card
                item {
                    Surface(shape = RoundedCornerShape(20.dp), shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDeep)))
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Eligibility Readiness", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
                                    Text(
                                        text = "$readyCount of ${FARMER_SCHEMES_CATALOG.size} schemes ready",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                    )
                                }
                                Surface(
                                    color = if (coreUploadedCount >= 5) Color(0xFF9BF0B4).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(99.dp),
                                ) {
                                    Text(
                                        text = if (coreUploadedCount >= 5) "Verified 5/5" else "$coreUploadedCount/5 Docs",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (coreUploadedCount >= 5) Color(0xFF9BF0B4) else Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { (readyCount.toFloat() / FARMER_SCHEMES_CATALOG.size).coerceIn(0f, 1f) },
                                color = Color(0xFF9BF0B4),
                                trackColor = Color.White.copy(alpha = 0.22f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)),
                            )
                            if (coreUploadedCount < 5) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Upload Patta, 1-B, 1-A, Aadhaar & Bank Passbook to unlock all.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.86f),
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = { onDismiss(); onGoToDocuments() }) {
                                        Text("Upload →", color = Color(0xFF9BF0B4), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Search + Category chips
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = "Search PM-KISAN, crop insurance, KCC, solar…",
                            leadingIcon = Icons.Filled.Search,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FARMER_SCHEME_CATEGORIES.forEach { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat, maxLines = 1, softWrap = false) },
                                )
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Surface(
                            color = colors.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.AccountBalance, null, tint = colors.primary, modifier = Modifier.size(28.dp))
                                Text(
                                    text = when (tab) {
                                        1 -> "No schemes are document-ready yet. Upload your 5 core documents in Profile."
                                        2 -> "No saved applications yet. Tap Save on any scheme to track it."
                                        else -> "No farmer schemes match your search."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { scheme ->
                        val missing = scheme.requiredDocKeys.filter { it !in uploadedDocKeys }
                        val isReady = missing.isEmpty()
                        val expanded = expandedId == scheme.id
                        val saved = savedApps[scheme.id]

                        FarmerSchemeCard(
                            scheme = scheme,
                            uploadedDocKeys = uploadedDocKeys,
                            isReady = isReady,
                            missingCount = missing.size,
                            savedApp = saved,
                            expanded = expanded,
                            onToggleExpand = { expandedId = if (expanded) null else scheme.id },
                            onOpenPortal = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(scheme.portalUrl))) }
                            },
                            onTrack = { trackingScheme = scheme },
                        )
                    }
                }
            }
        }
    }

    trackingScheme?.let { scheme ->
        val existing = savedApps[scheme.id]
        var status by remember(scheme.id) { mutableStateOf(existing?.status ?: "Planning") }
        var ref by remember(scheme.id) { mutableStateOf(existing?.reference.orEmpty()) }
        var notes by remember(scheme.id) { mutableStateOf(existing?.notes.orEmpty()) }

        AlertDialog(
            onDismissRequest = { trackingScheme = null },
            title = { Text("Track ${scheme.name}", maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Application Status", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Planning", "Applied", "Approved").forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                    AppTextField(value = ref, onValueChange = { ref = it }, label = "Application / Token No. (optional)")
                    AppTextField(value = notes, onValueChange = { notes = it }, label = "Notes (office date, helpline, etc.)")
                }
            },
            dismissButton = {
                Row {
                    if (existing != null) {
                        TextButton(
                            onClick = {
                                val next = savedApps.toMutableMap().apply { remove(scheme.id) }
                                savedApps = next
                                persistSavedApps(context, storeKey, next)
                                trackingScheme = null
                            },
                        ) { Text("Remove", color = colors.error) }
                    }
                    TextButton(onClick = { trackingScheme = null }) { Text("Cancel") }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val next = savedApps.toMutableMap().apply {
                            put(scheme.id, SavedFarmerSchemeApp(scheme.id, status, ref.trim(), notes.trim()))
                        }
                        savedApps = next
                        persistSavedApps(context, storeKey, next)
                        trackingScheme = null
                    },
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
        )
    }
}

@Composable
private fun FarmerSchemeCard(
    scheme: FarmerSchemeDef,
    uploadedDocKeys: Set<String>,
    isReady: Boolean,
    missingCount: Int,
    savedApp: SavedFarmerSchemeApp?,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenPortal: () -> Unit,
    onTrack: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, if (isReady) AccentGreen.copy(alpha = 0.45f) else colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top metadata pills
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(color = colors.primaryContainer, shape = RoundedCornerShape(99.dp)) {
                        Text(
                            text = scheme.region,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(99.dp)) {
                        Text(
                            text = scheme.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Surface(
                    color = if (isReady) AccentGreen.copy(alpha = 0.16f) else Sun.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(99.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = if (isReady) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = if (isReady) EmeraldPrimary else Color(0xFF8C5A00),
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = if (isReady) "Ready" else "$missingCount missing",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isReady) EmeraldPrimary else Color(0xFF8C5A00),
                        )
                    }
                }
            }

            // Full-width scheme name
            Text(
                text = scheme.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onSurface,
            )

            // Benefit highlight box
            Surface(
                color = colors.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = scheme.benefit,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
            }

            // Required document pills (green check if uploaded)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                scheme.requiredDocKeys.forEach { docKey ->
                    val have = docKey in uploadedDocKeys
                    val label = DOC_SHORT_LABELS[docKey] ?: docKey
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (have) AccentGreen.copy(alpha = 0.14f) else colors.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, if (have) AccentGreen.copy(alpha = 0.4f) else colors.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (have) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = if (have) AccentGreen else colors.onSurfaceVariant,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(label, style = MaterialTheme.typography.labelSmall, color = if (have) EmeraldPrimary else colors.onSurfaceVariant)
                        }
                    }
                }
            }

            if (savedApp != null) {
                Surface(color = Color(0xFF0284C7).copy(alpha = 0.12f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Tracked: ${savedApp.status}${if (savedApp.reference.isNotBlank()) " · Ref: ${savedApp.reference}" else ""}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF0284C7),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            // Expandable Eligibility & Apply Details
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
                    Text("Eligibility", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                    Text(scheme.eligibility, style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
                    Text("How to Apply", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                    Text(scheme.howToApply, style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
                }
            }

            // Action buttons row
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onTrack,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 42.dp),
                ) {
                    Icon(if (savedApp != null) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (savedApp != null) savedApp.status else "Save", maxLines = 1)
                }
                Button(
                    onClick = onOpenPortal,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                ) {
                    Text("Apply", fontWeight = FontWeight.Bold, maxLines = 1)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = onToggleExpand, modifier = Modifier.size(42.dp)) {
                    Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, "Details")
                }
            }
        }
    }
}
