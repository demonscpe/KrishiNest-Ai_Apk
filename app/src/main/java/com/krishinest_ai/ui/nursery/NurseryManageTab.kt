package com.krishinest_ai.ui.nursery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.ui.nursery.schemes.HorticultureSchemeCatalog
import com.krishinest_ai.ui.nursery.schemes.SchemeEvaluationResult
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldDeep
import com.krishinest_ai.ui.theme.EmeraldPrimary
import java.text.NumberFormat
import java.util.Locale

private val IndianLocale: Locale = Locale.forLanguageTag("en-IN")

private data class NurseryToolTile(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
)

/**
 * Nursery Tools Hub (tab 4 of [Home | Batches | Market | Nursery | Profile]):
 * Top snapshot card + 6 organized tool groups replacing Profile's old Tools list.
 */
@Composable
fun NurseryManageTab(
    state: NurseryHomeState,
    schemeEvaluation: SchemeEvaluationResult?,
    onOpenAlerts: () -> Unit,
    onAddSpace: () -> Unit,
    onAddBatch: () -> Unit,
    onAddSeed: () -> Unit,
    onOpenSeeds: () -> Unit,
    onOpenBatches: () -> Unit,
    onOpenTrays: () -> Unit = onOpenBatches,
    onOpenSchemes: () -> Unit,
    onOpenTool: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val nf = NumberFormat.getNumberInstance(IndianLocale)

    val realSheds = state.sheds.filter { !it.isSample }
    val totalCap = realSheds.sumOf { it.capacity }.coerceAtLeast(1)
    val totalOcc = realSheds.sumOf { it.occupied }
    val occPct = ((totalOcc.toFloat() / totalCap) * 100).toInt().coerceIn(0, 100)
    val openIssues = state.issues.count { it.status == "open" }
    val lowSeeds = state.seeds.count { it.isLowStock || it.quantity <= 0.0 }
    val matchedSchemes = schemeEvaluation?.eligibleSchemes?.count { it.eligible }
    val weatherSub = state.weather?.let { "${it.tempC}°C · Rain ${it.rainChancePercent}%" } ?: "Check forecast"

    val groups: List<Pair<String, List<NurseryToolTile>>> = listOf(
        "Stock and inventory" to listOf(
            NurseryToolTile("Stock update", "Stock update", "Adjust plant counts", Icons.Filled.EditNote),
            NurseryToolTile("Seeds", "Seeds (${state.seeds.size})", if (lowSeeds > 0) "$lowSeeds low stock" else "Lots & expiry", Icons.Filled.Inventory2),
            NurseryToolTile("Seed catalog & CSV", "Seed CSV & Grade", "ICAR catalog & 100-row CSV", Icons.Filled.Inventory2),
            NurseryToolTile("Tray management", "Tray management", "Trays & labels", Icons.Filled.GridView),
            NurseryToolTile("Soil & Media", "Soil & Media", "Cocopeat, pH & EC", Icons.Filled.Science),
        ),
        "Growing and quality" to listOf(
            NurseryToolTile("Batch management", "Batch management", "${state.activeBatchesCount} active", Icons.Filled.Grass),
            NurseryToolTile("Plant quality", "Plant quality", "AI tray grading", Icons.Filled.AutoAwesome),
            NurseryToolTile("Growth predictions", "Growth forecast", "Ready-date AI", Icons.AutoMirrored.Filled.TrendingUp),
            NurseryToolTile("Plant scan", "Plant scan", "Leaf & pest AI", Icons.Filled.DocumentScanner),
            NurseryToolTile("Smart field AI", "Offline Leaf & OCR", "On-device AI & tray count", Icons.Filled.AutoAwesome),
            NurseryToolTile("Tray fertigation", "Tray fertigation", "ICAR soluble NPK & PDF", Icons.Filled.WaterDrop),
            NurseryToolTile("Horticulture crops", "Crop suitability", "Soil/Media crop match", Icons.Filled.Grass),
            NurseryToolTile("Photo journal", "Photo journal", "Dated batch compare", Icons.Filled.AddAPhoto),
        ),
        "QR and traceability" to listOf(
            NurseryToolTile("QR Center", "QR generator", "Nursery & listings", Icons.Filled.QrCode2),
            NurseryToolTile("Print labels", "Print labels", "PDF tray sheets", Icons.Filled.Print),
            NurseryToolTile("Plant passports", "Plant passports", "Traceability chain", Icons.Filled.VerifiedUser),
            NurseryToolTile("Scan QR", "Scan QR", "Verify tray/batch", Icons.Filled.QrCodeScanner),
        ),
        "Infrastructure" to listOf(
            NurseryToolTile("Digital twin", "Digital twin", "${realSheds.size} spaces ($occPct%)", Icons.Filled.ViewInAr),
            NurseryToolTile("Irrigation", "Irrigation", "Drip line schedules", Icons.Filled.WaterDrop),
            NurseryToolTile("Irrigation optimizer", "Optimizer (Phase 2)", "Rule-based weather", Icons.Filled.AutoAwesome),
        ),
        "Insights and help" to listOf(
            NurseryToolTile("Voice Assistant", "AI assistant", "Ask or draft action", Icons.Filled.Mic),
            NurseryToolTile("Demand forecast", "Demand forecast", "Seasonal crop trends", Icons.AutoMirrored.Filled.TrendingUp),
            NurseryToolTile("Reports and exports", "Reports (CSV)", "Batches, seeds, orders", Icons.Filled.Assessment),
        ),
        "Operations" to listOf(
            NurseryToolTile("Daily checklist", "Daily checklist", "Watering & reminders", Icons.Filled.Checklist),
            NurseryToolTile("Spray & fertigation log", "Spray & fert log", "Doses & batch sprays", Icons.Filled.Science),
            NurseryToolTile("Batch cost & profit", "Cost & profit", "Per-plant margin", Icons.Filled.Calculate),
            NurseryToolTile("Manual orders", "Manual orders", "Walk-in sales", Icons.Filled.Receipt),
            NurseryToolTile("Issues & Tasks", "Issues log", "$openIssues open", Icons.Filled.BugReport),
            NurseryToolTile("Weather", "Weather", weatherSub, Icons.Filled.WbSunny),
            NurseryToolTile("Schemes", "Schemes (${HorticultureSchemeCatalog.schemes.size})", matchedSchemes?.let { "$it eligible" } ?: "Subsidies & grants", Icons.Filled.AccountBalance),
        ),
    )

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        // Fixed Top Bar
        Surface(color = colors.background, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Nursery", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                    Box(Modifier.size(9.dp).background(if (state.isOnline) AccentGreen else colors.outline, CircleShape))
                }
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onOpenAlerts),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Notifications, "Notifications")
                    if (state.unreadAlertsCount > 0) {
                        Surface(
                            color = colors.error,
                            shape = CircleShape,
                            modifier = Modifier.align(Alignment.TopEnd).offset(x = (-5).dp, y = 7.dp).widthIn(min = 18.dp).height(18.dp),
                        ) {
                            Box(Modifier.padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (state.unreadAlertsCount > 99) "99+" else state.unreadAlertsCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.onError,
                                )
                            }
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Snapshot Card
            item {
                Surface(shape = RoundedCornerShape(20.dp), shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDeep))).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Nursery Operations Snapshot", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
                        Text("${nf.format(state.plantsInStock)} plants in stock", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        Text(
                            "${realSheds.size} spaces ($occPct% full)  ·  $lowSeeds low-stock seeds  ·  $openIssues open issues",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            QuickAddChip("+ Space", onAddSpace)
                            QuickAddChip("+ Batch", onAddBatch)
                            QuickAddChip("+ Seed", onAddSeed)
                        }
                    }
                }
            }

            // 6 Tool Groups
            groups.forEach { (groupTitle, tiles) ->
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(groupTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.onBackground)
                        tiles.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { tile ->
                                    ToolTileCard(
                                        tile = tile,
                                        onClick = {
                                            when (tile.id) {
                                                "Seeds" -> onOpenSeeds()
                                                "Batch management" -> onOpenBatches()
                                                "Tray management" -> onOpenTrays()
                                                "Schemes" -> onOpenSchemes()
                                                else -> onOpenTool(tile.id)
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAddChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.White.copy(alpha = 0.16f),
        shape = RoundedCornerShape(12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
    }
}

@Composable
private fun ToolTileCard(tile: NurseryToolTile, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.heightIn(min = 92.dp),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(color = colors.primaryContainer, shape = CircleShape, modifier = Modifier.size(36.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(tile.icon, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(tile.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(tile.subtitle, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
