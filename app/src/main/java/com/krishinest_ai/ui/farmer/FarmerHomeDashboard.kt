package com.krishinest_ai.ui.farmer

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import com.krishinest_ai.backend.FarmerBackendService.FarmerListingItem
import com.krishinest_ai.backend.FarmerBackendService.PublicNurseryItem
import com.krishinest_ai.ui.components.CardListSkeletonLayout
import com.krishinest_ai.ui.components.ThemeToggleButton
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldDeep
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.ErrorLight
import com.krishinest_ai.ui.theme.Sun
import java.time.LocalTime

private val REQUIRED_CORE_DOC_KEYS = setOf("patta", "ror_1b", "adangal_1a", "aadhaar", "bank_passbook")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmerHomePremiumDashboard(
    state: FarmerUiState,
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onRefresh: () -> Unit,
    onNavigateTab: (FarmerTab) -> Unit,
    onOpenPassportVerify: () -> Unit,
    onOpenPlantScan: () -> Unit,
    onOpenSchemes: () -> Unit,
    onOpenRagChat: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current

    val greetingHour = remember { LocalTime.now().hour }
    val greeting = when {
        greetingHour < 12 -> stringResource(R.string.greeting_morning)
        greetingHour < 17 -> stringResource(R.string.greeting_afternoon)
        else -> stringResource(R.string.greeting_evening)
    }

    val openOrders = remember(state.orders) {
        state.orders.filter { it.status !in setOf("delivered", "cancelled", "rejected") }
    }
    val payReadyOrders = remember(state.orders) {
        state.orders.filter { it.status in setOf("confirmed", "ready") && it.paymentStatus !in setOf("paid", "refunded") }
    }
    val payReadyAmount = remember(payReadyOrders) { payReadyOrders.sumOf { it.totalAmount } }
    val totalUnread = remember(state.orders, state.plantRequests) {
        state.orders.sumOf { it.farmerUnread } + state.plantRequests.sumOf { it.farmerUnread }
    }
    val activeCrops = remember(state.crops) {
        state.crops.filter { it.status in setOf("Planned", "Planted") }
    }
    val avgSurvival = remember(state.crops) {
        val logged = state.crops.mapNotNull { it.survivalPercent }
        if (logged.isEmpty()) null else logged.average()
    }
    val totalAcres = remember(state.fields) {
        state.fields.sumOf { it.areaM2 } / 4046.8564
    }
    val uploadedCoreDocs = remember(state.documents) {
        val keys = state.documents.map { it.docType }.toSet()
        REQUIRED_CORE_DOC_KEYS.count { it in keys }
    }
    val isVerifiedFarmer = uploadedCoreDocs >= REQUIRED_CORE_DOC_KEYS.size
    val fieldMap = remember(state.fields) { state.fields.associateBy { it.id } }
    val plotMap = remember(state.plots) { state.plots.associateBy { it.id } }

    fun openUrl(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        // Fixed Top Header (clean stacked layout so greeting, name & icons never overlap or merge)
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = state.farmerName.ifBlank { stringResource(R.string.farmer_role) },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isVerifiedFarmer) {
                            Icon(Icons.Filled.Verified, stringResource(R.string.farmer_verified_badge), tint = AccentGreen, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        text = if (isVerifiedFarmer) stringResource(R.string.farmer_verified_badge)
                        else stringResource(R.string.fh_kpi_farm_area_sub, state.fields.size, state.plots.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isVerifiedFarmer) EmeraldPrimary else colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (!state.isOnline) {
                        Icon(
                            Icons.Filled.CloudOff,
                            contentDescription = "Offline",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = onRefresh, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = colors.primary, modifier = Modifier.size(22.dp))
                    }
                    ThemeToggleButton(isDark = isDark, onToggle = onToggleTheme)
                }
            }
        }

        PullToRefreshBox(isRefreshing = state.isRefreshing, onRefresh = onRefresh, modifier = Modifier.weight(1f)) {
            if (state.isInitialLoading && state.listings.isEmpty() && state.fields.isEmpty()) {
                CardListSkeletonLayout()
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // [1] HERO WEATHER & SMART FARM PULSE
                    item {
                        val w = state.weather
                        val holdWater = (w?.rainChancePercent ?: 0) >= 50
                        val highHeat = (w?.tempC ?: 28) >= 35
                        val tipLine = when {
                            w == null -> stringResource(R.string.fh_weather_fallback)
                            holdWater -> stringResource(R.string.fh_rain_tip, w.rainChancePercent)
                            highHeat -> stringResource(R.string.fh_heat_tip, w.tempC)
                            else -> w.tip.ifBlank { stringResource(R.string.fh_default_tip) }
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.linearGradient(
                                        if (holdWater) listOf(Color(0xFF0C4A6E), Color(0xFF0284C7))
                                        else listOf(EmeraldDeep, EmeraldPrimary, Color(0xFF1F7A4C)),
                                    ),
                                )
                                .clickable { onNavigateTab(FarmerTab.LANDS) },
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Surface(color = Color.White.copy(alpha = 0.18f), shape = CircleShape, modifier = Modifier.size(44.dp)) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(if (holdWater) Icons.Filled.WaterDrop else Icons.Filled.WbSunny, null, tint = if (holdWater) Color.White else Sun, modifier = Modifier.size(24.dp))
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = if (w != null) "${w.tempC}°C · ${w.rainChancePercent}%" else stringResource(R.string.fh_farm_weather_pulse),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color.White,
                                            )
                                            Text(
                                                text = when {
                                                    holdWater -> stringResource(R.string.fh_hold_irrigation)
                                                    highHeat -> stringResource(R.string.fh_heat_advisory)
                                                    else -> stringResource(R.string.fh_good_farm_day)
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.85f),
                                            )
                                        }
                                    }
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color.White.copy(alpha = 0.85f))
                                }
                                Text(tipLine, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.94f))
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HeroStatPill(stringResource(R.string.fh_acres_pill, "%.2f".format(totalAcres)))
                                    HeroStatPill(stringResource(R.string.fh_active_crops_pill, activeCrops.size))
                                    HeroStatPill(stringResource(R.string.fh_nurseries_pill, state.nurseries.size))
                                    if (avgSurvival != null) HeroStatPill(stringResource(R.string.fh_survival_pill, "%.0f".format(avgSurvival)))
                                }
                            }
                        }
                    }

                    // [2] NEEDS ATTENTION (Pay Now ready / Unread chat / Docs pending)
                    if (payReadyOrders.isNotEmpty() || totalUnread > 0 || !isVerifiedFarmer) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (payReadyOrders.isNotEmpty()) {
                                    AttentionActionBanner(
                                        title = stringResource(R.string.fh_ready_to_pay_title, payReadyOrders.size),
                                        subtitle = stringResource(R.string.fh_ready_to_pay_sub, payReadyAmount.toInt()),
                                        icon = Icons.Filled.Payments,
                                        accent = EmeraldPrimary,
                                        onClick = { onNavigateTab(FarmerTab.REQUESTS) },
                                    )
                                }
                                if (totalUnread > 0) {
                                    AttentionActionBanner(
                                        title = stringResource(R.string.fh_unread_msgs_title, totalUnread),
                                        subtitle = stringResource(R.string.fh_unread_msgs_sub),
                                        icon = Icons.Filled.CheckCircle,
                                        accent = Color(0xFF0284C7),
                                        onClick = { onNavigateTab(FarmerTab.REQUESTS) },
                                    )
                                }
                                if (!isVerifiedFarmer) {
                                    AttentionActionBanner(
                                        title = stringResource(R.string.fh_verify_docs_title, uploadedCoreDocs),
                                        subtitle = stringResource(R.string.fh_verify_docs_sub),
                                        icon = Icons.Filled.WarningAmber,
                                        accent = Color(0xFFB45309),
                                        onClick = { onNavigateTab(FarmerTab.PROFILE) },
                                    )
                                }
                            }
                        }
                    }

                    // [3] 2x2 PREMIUM KPI GRID
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PremiumKpiTile(
                                    label = stringResource(R.string.fh_kpi_farm_area),
                                    value = "${"%.2f".format(totalAcres)} ac",
                                    sub = stringResource(R.string.fh_kpi_farm_area_sub, state.fields.size, state.plots.size),
                                    icon = Icons.Filled.LocationOn,
                                    accent = EmeraldPrimary,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onNavigateTab(FarmerTab.LANDS) },
                                )
                                PremiumKpiTile(
                                    label = stringResource(R.string.fh_kpi_active_crops),
                                    value = activeCrops.size.toString(),
                                    sub = avgSurvival?.let { stringResource(R.string.fh_kpi_survival_sub, "%.0f".format(it)) } ?: stringResource(R.string.fh_kpi_track_survival),
                                    icon = Icons.Filled.Eco,
                                    accent = AccentGreen,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onNavigateTab(FarmerTab.LANDS) },
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PremiumKpiTile(
                                    label = stringResource(R.string.fh_kpi_open_orders),
                                    value = openOrders.size.toString(),
                                    sub = if (payReadyOrders.isNotEmpty()) stringResource(R.string.fh_kpi_ready_to_pay_sub, payReadyOrders.size) else stringResource(R.string.fh_kpi_requests_sub, state.plantRequests.size),
                                    icon = Icons.Filled.ShoppingBag,
                                    accent = Color(0xFF0284C7),
                                    modifier = Modifier.weight(1f),
                                    onClick = { onNavigateTab(FarmerTab.REQUESTS) },
                                )
                                PremiumKpiTile(
                                    label = stringResource(R.string.fh_kpi_market_live),
                                    value = state.listings.size.toString(),
                                    sub = stringResource(R.string.fh_nurseries_pill, state.nurseries.size),
                                    icon = Icons.Filled.Storefront,
                                    accent = Color(0xFFB45309),
                                    modifier = Modifier.weight(1f),
                                    onClick = { onNavigateTab(FarmerTab.MARKET) },
                                )
                            }
                        }
                    }

                    // [4] QUICK ACTIONS STRIP
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.quick_actions), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                HomeActionPill(stringResource(R.string.fh_qa_buy_plants), Icons.Filled.Storefront) { onNavigateTab(FarmerTab.MARKET) }
                                HomeActionPill(stringResource(R.string.fh_qa_request), Icons.Filled.Eco) { onNavigateTab(FarmerTab.MARKET) }
                                HomeActionPill(stringResource(R.string.fh_qa_verify_qr), Icons.Filled.QrCodeScanner, onOpenPassportVerify)
                                HomeActionPill(stringResource(R.string.fh_qa_plant_scan), Icons.Filled.CameraAlt, onOpenPlantScan)
                                HomeActionPill(stringResource(R.string.fh_qa_isro_water), Icons.Filled.WaterDrop) { onNavigateTab(FarmerTab.LANDS) }
                                HomeActionPill(stringResource(R.string.fh_qa_schemes), Icons.Filled.AccountBalance, onOpenSchemes)
                                HomeActionPill(stringResource(R.string.fh_qa_ai_chat), Icons.Filled.AutoAwesome, onOpenRagChat)
                            }
                        }
                    }

                    // [5] MY CROPS & SURVIVAL PULSE
                    item {
                        SectionHeaderRow(stringResource(R.string.fh_sec_crops), stringResource(R.string.fh_act_lands_map)) { onNavigateTab(FarmerTab.LANDS) }
                    }
                    if (activeCrops.isEmpty()) {
                        item {
                            EmptySectionCard(
                                title = stringResource(R.string.fh_empty_crops_title),
                                body = stringResource(R.string.fh_empty_crops_body),
                                cta = stringResource(R.string.fh_open_my_lands),
                                onClick = { onNavigateTab(FarmerTab.LANDS) },
                            )
                        }
                    } else {
                        items(activeCrops.take(3), key = { it.id }) { c ->
                            val fName = fieldMap[c.landId]?.name ?: "Field"
                            val pName = plotMap[c.plotId]?.name ?: "Plot"
                            val surv = c.survivalPercent?.toFloat()
                            val survColor = when {
                                surv == null -> EmeraldPrimary
                                surv >= 80f -> AccentGreen
                                surv >= 50f -> Sun
                                else -> ErrorLight
                            }
                            Card(
                                onClick = { onNavigateTab(FarmerTab.LANDS) },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.surface),
                                border = BorderStroke(1.dp, colors.outlineVariant),
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("${c.crop}${if (c.variety.isNotBlank()) " · ${c.variety}" else ""}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            Text("$fName › $pName · ${c.quantity} ${c.unit}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                        }
                                        Surface(color = colors.primaryContainer, shape = RoundedCornerShape(99.dp)) {
                                            Text(c.stage ?: c.status, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = EmeraldPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                        }
                                    }
                                    if (surv != null) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Survival (${c.aliveCount ?: c.quantity}/${c.quantity})", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                            Text("${"%.0f".format(surv)}%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = survColor)
                                        }
                                        LinearProgressIndicator(
                                            progress = { (surv / 100f).coerceIn(0f, 1f) },
                                            color = survColor,
                                            trackColor = colors.outlineVariant.copy(alpha = 0.45f),
                                            strokeCap = StrokeCap.Round,
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // [6] ISRO BOREWELL, WATER & CROP PLANNING HUB
                    item {
                        SectionHeaderRow(stringResource(R.string.fh_sec_isro), stringResource(R.string.fh_act_open_hub)) { onNavigateTab(FarmerTab.LANDS) }
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MiniServiceTile(
                                    title = stringResource(R.string.fh_tile_bhuvan),
                                    sub = stringResource(R.string.fh_tile_bhuvan_sub),
                                    icon = Icons.Filled.SatelliteAlt,
                                    tint = Color(0xFF0284C7),
                                    modifier = Modifier.weight(1f),
                                    onClick = { openUrl("https://bhuvan-app1.nrsc.gov.in/gwis/") },
                                )
                                MiniServiceTile(
                                    title = stringResource(R.string.fh_tile_ingres),
                                    sub = stringResource(R.string.fh_tile_ingres_sub),
                                    icon = Icons.Filled.Public,
                                    tint = Color(0xFF0369A1),
                                    modifier = Modifier.weight(1f),
                                    onClick = { openUrl("https://ingres.iith.ac.in") },
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MiniServiceTile(
                                    title = stringResource(R.string.fh_tile_vedas),
                                    sub = stringResource(R.string.fh_tile_vedas_sub),
                                    icon = Icons.Filled.WaterDrop,
                                    tint = Color(0xFF0D9488),
                                    modifier = Modifier.weight(1f),
                                    onClick = { openUrl("https://vedas.sac.gov.in") },
                                )
                                MiniServiceTile(
                                    title = stringResource(R.string.fh_tile_planner),
                                    sub = stringResource(R.string.fh_tile_planner_sub),
                                    icon = Icons.Filled.Eco,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onNavigateTab(FarmerTab.LANDS) },
                                )
                            }
                        }
                    }

                    // [7] RECENT ORDERS & CUSTOM REQUESTS
                    item {
                        SectionHeaderRow(stringResource(R.string.fh_sec_recent_orders), stringResource(R.string.see_all)) { onNavigateTab(FarmerTab.REQUESTS) }
                    }
                    if (state.orders.isEmpty()) {
                        item {
                            EmptySectionCard(
                                title = stringResource(R.string.fh_empty_orders_title),
                                body = stringResource(R.string.fh_empty_orders_body),
                                cta = stringResource(R.string.browse_marketplace),
                                onClick = { onNavigateTab(FarmerTab.MARKET) },
                            )
                        }
                    } else {
                        items(state.orders.take(3), key = { it.id }) { o ->
                            val readyToPay = o.status in setOf("confirmed", "ready") && o.paymentStatus !in setOf("paid", "refunded")
                            Card(
                                onClick = { onNavigateTab(FarmerTab.REQUESTS) },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.surface),
                                border = BorderStroke(1.dp, if (readyToPay) EmeraldPrimary.copy(alpha = 0.6f) else colors.outlineVariant),
                            ) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("${o.crop} (${o.plants} plants)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            if (o.farmerUnread > 0) {
                                                Surface(color = ErrorLight, shape = CircleShape) {
                                                    Text("${o.farmerUnread}", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                                                }
                                            }
                                        }
                                        Text(
                                            "${o.requestCode}${if (o.nurseryName.isNotBlank()) " · ${o.nurseryName}" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            if (readyToPay) stringResource(R.string.fh_confirmed_pay_now)
                                            else o.status.replaceFirstChar(Char::uppercase),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (readyToPay) EmeraldPrimary else colors.onSurfaceVariant,
                                        )
                                    }
                                    Text("₹${o.totalAmount.toInt()}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = EmeraldPrimary)
                                }
                            }
                        }
                    }

                    // [8] FRESH FROM VERIFIED NURSERIES (horizontal carousel)
                    if (state.listings.isNotEmpty()) {
                        item {
                            SectionHeaderRow(stringResource(R.string.fh_sec_fresh_seedlings), stringResource(R.string.nav_market)) { onNavigateTab(FarmerTab.MARKET) }
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(state.listings.take(6), key = { it.id }) { item ->
                                    ListingSpotlightCard(item = item, onClick = { onNavigateTab(FarmerTab.MARKET) })
                                }
                            }
                        }
                    }

                    // [9] TOP PARTNER NURSERIES (horizontal carousel with real nursery names)
                    if (state.nurseries.isNotEmpty()) {
                        item {
                            SectionHeaderRow(stringResource(R.string.fh_sec_partner_nurseries), stringResource(R.string.see_all)) { onNavigateTab(FarmerTab.MARKET) }
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(state.nurseries.take(6), key = { it.publicId }) { n ->
                                    NurserySpotlightCard(nursery = n, onClick = { onNavigateTab(FarmerTab.MARKET) })
                                }
                            }
                        }
                    }

                    // [10] SCHEME ELIGIBILITY & DOCUMENTS READINESS
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.surface),
                            border = BorderStroke(1.dp, colors.outlineVariant),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.AccountBalance, null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                                        Text(stringResource(R.string.fh_schemes_docs_title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                    Surface(color = if (isVerifiedFarmer) AccentGreen.copy(alpha = 0.16f) else Sun.copy(alpha = 0.18f), shape = RoundedCornerShape(99.dp)) {
                                        Text(
                                            if (isVerifiedFarmer) stringResource(R.string.verified_badge) else "$uploadedCoreDocs/5 docs",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isVerifiedFarmer) EmeraldPrimary else Color(0xFF8C5A00),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { (uploadedCoreDocs / 5f).coerceIn(0f, 1f) },
                                    color = AccentGreen,
                                    trackColor = colors.outlineVariant.copy(alpha = 0.5f),
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(99.dp)),
                                )
                                Text(
                                    if (isVerifiedFarmer) stringResource(R.string.fh_schemes_verified_desc)
                                    else stringResource(R.string.fh_schemes_pending_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(onClick = { onNavigateTab(FarmerTab.PROFILE) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                                        Text(if (isVerifiedFarmer) stringResource(R.string.fh_btn_my_docs) else stringResource(R.string.fh_btn_upload_docs))
                                    }
                                    Button(onClick = onOpenSchemes, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                                        Text(stringResource(R.string.fh_btn_view_schemes))
                                    }
                                }
                            }
                        }
                    }

                    // [11] WISHLIST ALERTS STRIP
                    if (state.wishlist.isNotEmpty()) {
                        item {
                            Surface(
                                onClick = { onNavigateTab(FarmerTab.MARKET) },
                                shape = RoundedCornerShape(14.dp),
                                color = colors.primaryContainer.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, colors.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Filled.Bookmark, null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(stringResource(R.string.fh_wishlist_active, state.wishlist.size), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                                        Text(state.wishlist.take(3).joinToString(", ") { it.crop }, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = EmeraldPrimary)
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
private fun HeroStatPill(text: String) {
    Surface(color = Color.White.copy(alpha = 0.18f), shape = RoundedCornerShape(99.dp)) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun AttentionActionBanner(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = accent)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = accent)
        }
    }
}

@Composable
private fun PremiumKpiTile(
    label: String,
    value: String,
    sub: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = modifier,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, maxLines = 1)
                Surface(color = accent.copy(alpha = 0.14f), shape = CircleShape, modifier = Modifier.size(28.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, null, tint = accent, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = colors.onSurface, maxLines = 1)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun HomeActionPill(label: String, icon: ImageVector, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            onClick = onClick,
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = CircleShape,
            modifier = Modifier.size(54.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = EmeraldPrimary, modifier = Modifier.size(24.dp))
            }
        }
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun SectionHeaderRow(title: String, actionLabel: String, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        TextButton(onClick = onAction) { Text(actionLabel) }
    }
}

@Composable
private fun MiniServiceTile(
    title: String,
    sub: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = modifier,
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(color = tint.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp), modifier = Modifier.size(36.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sub, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun EmptySectionCard(title: String, body: String, cta: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surfaceVariant.copy(alpha = 0.55f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(body, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            Button(onClick = onClick, shape = RoundedCornerShape(12.dp)) { Text(cta) }
        }
    }
}

@Composable
private fun ListingSpotlightCard(item: FarmerListingItem, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.width(210.dp),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(item.crop, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text("₹${item.pricePerPlant}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = EmeraldPrimary)
            }
            if (item.variety.isNotBlank()) Text(item.variety, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.nurseryName, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = EmeraldPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (item.verified) Icon(Icons.Filled.Verified, null, tint = AccentGreen, modifier = Modifier.size(13.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${item.plantCount} left", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                if (item.deliveryAvailable) {
                    Icon(Icons.Filled.LocalShipping, null, tint = EmeraldPrimary, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

@Composable
private fun NurserySpotlightCard(nursery: PublicNurseryItem, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.width(210.dp),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(color = colors.primaryContainer, shape = CircleShape, modifier = Modifier.size(30.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Storefront, null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                    }
                }
                Text(nursery.nurseryName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (nursery.verified) Icon(Icons.Filled.Verified, null, tint = AccentGreen, modifier = Modifier.size(14.dp))
            }
            Text(
                nursery.location.ifBlank { listOf(nursery.district, nursery.state).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "Partner Nursery" } },
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (nursery.rating > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Star, null, tint = Sun, modifier = Modifier.size(13.dp))
                        Text(" ${"%.1f".format(nursery.rating)}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
                if (nursery.listingCount > 0) {
                    Text("${nursery.listingCount} listings", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                }
            }
        }
    }
}
