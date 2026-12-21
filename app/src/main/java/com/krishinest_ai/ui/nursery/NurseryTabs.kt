package com.krishinest_ai.ui.nursery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.MyListing
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.data.UserProfile
import com.krishinest_ai.ui.components.LanguagePickerButton
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.components.SecondaryOutlinedButton
import com.krishinest_ai.ui.components.ThemeToggleButton
import com.krishinest_ai.ui.session.BiometricHelper
import com.krishinest_ai.ui.theme.AccentGreen

@Composable
fun NurseryBatchesTab(
    state: NurseryHomeState,
    onAddBatch: () -> Unit,
    onOpenTool: (String) -> Unit,
) {
    var selectedStage by rememberSaveable { mutableStateOf("all") }
    var selectedShedId by rememberSaveable { mutableStateOf("all") }
    val colors = MaterialTheme.colorScheme

    val filtered = state.batches.filter { b ->
        (selectedStage == "all" || b.growthStage == selectedStage) &&
            (selectedShedId == "all" || b.shedId == selectedShedId)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Batches & Spaces",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            )

            // Stage filter chips
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("all" to "All", "sown" to "Sown", "germination" to "Germination", "seedling" to "Seedling", "ready" to "Ready")
                    .forEach { (key, label) ->
                        FilterChip(
                            selected = selectedStage == key,
                            onClick = { selectedStage = key },
                            label = { Text(label) },
                        )
                    }
            }

            if (state.sheds.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedShedId == "all",
                        onClick = { selectedShedId = "all" },
                        label = { Text("All spaces") },
                    )
                    state.sheds.forEach { shed ->
                        FilterChip(
                            selected = selectedShedId == shed.id,
                            onClick = { selectedShedId = shed.id },
                            label = { Text(shed.name) },
                        )
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (filtered.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("No batches yet. Create your first batch", style = MaterialTheme.typography.titleSmall)
                                PrimaryButton(text = "＋ Create batch", onClick = onAddBatch)
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { batch ->
                        BatchDetailCard(batch = batch, onQrClick = { onOpenTool("Tray QR & Passport (${batch.crop})") })
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddBatch,
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 104.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add batch")
        }
    }
}

@Composable
private fun BatchDetailCard(batch: NurseryBatch, onQrClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${batch.crop}${if (batch.variety.isNotBlank()) " · ${batch.variety}" else ""}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
                Surface(
                    color = if (batch.growthStage == "ready") AccentGreen.copy(alpha = 0.2f) else colors.primaryContainer,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = batch.growthStage.replaceFirstChar(Char::uppercase),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = listOf(batch.batchName, batch.shedName, batch.section).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${batch.plantCount} plants${batch.expectedReadyDate?.let { " · Ready $it" }.orEmpty()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primary,
                )
                OutlinedButton(
                    onClick = onQrClick,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(36.dp),
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("QR / Passport", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun NurseryOrdersTab(
    state: NurseryHomeState,
    initialTab: Int,
    navCounter: Int = 0,
    onAccept: (String) -> Unit,
    onDecline: (String) -> Unit,
    onMarkReady: (String) -> Unit,
    onCompleteHandover: (String) -> Unit,
    showHeader: Boolean = true,
) {
    var tabIndex by rememberSaveable(initialTab, navCounter) { mutableIntStateOf(initialTab) }
    val colors = MaterialTheme.colorScheme
    val tabs = listOf("New", "Confirmed", "Ready", "Completed")

    val filtered = state.allOrders.filter { o ->
        when (tabIndex) {
            0 -> o.status == "requested"
            1 -> o.status == "confirmed"
            2 -> o.status == "ready"
            else -> o.status in setOf("delivered", "cancelled", "rejected")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .then(if (showHeader) Modifier.statusBarsPadding() else Modifier),
    ) {
        if (showHeader) {
            Text(
                text = "Orders",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }
        PrimaryTabRow(selectedTabIndex = tabIndex) {
            tabs.forEachIndexed { idx, label ->
                Tab(selected = tabIndex == idx, onClick = { tabIndex = idx }, text = { Text(label) })
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (filtered.isEmpty()) {
                item {
                    Text(
                        text = "No ${tabs[tabIndex].lowercase()} orders right now.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                items(filtered, key = { it.id }) { order ->
                    NurseryOrderCard(
                        order = order,
                        onAccept = { onAccept(order.id) },
                        onDecline = { onDecline(order.id) },
                        onMarkReady = { onMarkReady(order.id) },
                        onCompleteHandover = { onCompleteHandover(order.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NurseryOrderCard(
    order: MarketplaceOrder,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onMarkReady: () -> Unit,
    onCompleteHandover: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(order.requestCode, style = MaterialTheme.typography.labelLarge, color = colors.primary)
                Text("₹${order.totalAmount.toInt()}", style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            }
            Text("${order.farmerName} · ${order.phone}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
            Text(
                "${order.crop}${if (order.variety.isNotBlank()) " (${order.variety})" else ""} · ${order.quantity} ${order.unit} · ${order.fulfilment}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            when (order.status) {
                "requested" -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onAccept,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) { Text("Accept") }
                    OutlinedButton(
                        onClick = onDecline,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) { Text("Decline", color = colors.error) }
                }
                "confirmed" -> PrimaryButton(text = "Mark ready", onClick = onMarkReady)
                "ready" -> Button(
                    onClick = onCompleteHandover,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Cash collected & complete handover")
                }
            }
        }
    }
}

@Composable
fun NurseryListingsTab(
    state: NurseryHomeState,
    onTogglePublish: (batchId: String, published: Boolean) -> Unit,
    showHeader: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .then(if (showHeader) Modifier.statusBarsPadding() else Modifier),
    ) {
        if (showHeader) {
            Text(
                text = "Marketplace Listings",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.listings.isEmpty()) {
                item {
                    Text(
                        text = "No listings yet. Publish an active batch from the web or batch screen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                items(state.listings, key = { it.id }) { listing ->
                    ListingToggleCard(listing, onTogglePublish)
                }
            }
        }
    }
}

@Composable
private fun ListingToggleCard(
    listing: MyListing,
    onTogglePublish: (String, Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${listing.crop}${if (listing.variety.isNotBlank()) " · ${listing.variety}" else ""}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
                Text(
                    text = "₹${listing.pricePerPlant}/plant · ${listing.plantCount} in stock",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    text = when {
                        listing.plantCount <= 0 -> "Out of stock"
                        listing.published -> "Published"
                        else -> "Hidden"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (listing.published && listing.plantCount > 0) AccentGreen else colors.onSurfaceVariant,
                )
            }
            Switch(
                checked = listing.published,
                enabled = listing.plantCount > 0 || listing.published,
                onCheckedChange = { onTogglePublish(listing.batchId, it) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NurseryProfileTab(
    state: NurseryHomeState,
    profile: UserProfile?,
    email: String?,
    currentLanguage: String,
    isDark: Boolean,
    biometricEnabled: Boolean,
    onSelectLanguage: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onOpenTool: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val biometricAvailable = remember(context) { BiometricHelper.canAuthenticate(context) }

    val tools = listOf(
        "Seeds" to Icons.Filled.Inventory2,
        "AI Quality" to Icons.Filled.AutoAwesome,
        "AI Growth" to Icons.AutoMirrored.Filled.TrendingUp,
        "QR Scan" to Icons.Filled.QrCodeScanner,
        "Plant Scan" to Icons.Filled.DocumentScanner,
        "Assistant" to Icons.Filled.Mic,
        "Weather" to Icons.Filled.WbSunny,
        "Schemes" to Icons.Filled.Gavel,
        "Settings" to Icons.Filled.Settings,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Nursery Profile",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.onBackground,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LanguagePickerButton(currentLanguage = currentLanguage, onSelectLanguage = onSelectLanguage)
                ThemeToggleButton(isDark = isDark, onToggle = onToggleTheme)
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(color = colors.primary, shape = CircleShape, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Filled.LocalFlorist, null, tint = colors.onPrimary, modifier = Modifier.padding(14.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = state.nurseryName.ifBlank { profile?.nurseryName ?: "My Nursery" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.onPrimaryContainer,
                        )
                        if (state.verified) {
                            Icon(Icons.Filled.Verified, null, tint = AccentGreen, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = profile?.email ?: email.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                    Text(
                        text = if (state.verified) "Verified Nursery" else "Verification: ${state.verificationStatus}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onPrimaryContainer,
                    )
                }
            }
        }

        Text("Tools & Modules", style = MaterialTheme.typography.titleMedium, color = colors.onBackground)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 3,
            modifier = Modifier.fillMaxWidth(),
        ) {
            tools.forEach { (label, icon) ->
                Surface(
                    onClick = { onOpenTool(label) },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.weight(1f).heightIn(min = 76.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurface)
                    }
                }
            }
        }

        if (biometricAvailable) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = colors.primary)
                    Text("Biometric unlock", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(checked = biometricEnabled, onCheckedChange = onToggleBiometric)
                }
            }
        }

        SecondaryOutlinedButton(
            text = "Sign out",
            onClick = onSignOut,
            leadingIcon = Icons.AutoMirrored.Filled.Logout,
        )
    }
}
