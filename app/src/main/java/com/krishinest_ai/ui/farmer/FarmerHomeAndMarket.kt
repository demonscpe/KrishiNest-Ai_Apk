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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.backend.FarmerBackendService.FarmerListingItem
import com.krishinest_ai.backend.FarmerBackendService.PublicNurseryItem
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.CardListSkeletonLayout
import com.krishinest_ai.ui.components.ThemeToggleButton
import com.krishinest_ai.ui.nursery.tools.WhatsAppShareHelper
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldDeep
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.ErrorLight
import com.krishinest_ai.ui.theme.Sun

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmerHomeScreen(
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
    val openOrders = state.orders.filter { it.status !in setOf("delivered", "cancelled", "rejected") }
    val activeCrops = state.crops.filter { it.status in setOf("Planned", "Planted") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("KrishiNest AI · Farmer", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = "Welcome back, ${state.farmerName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!state.isOnline) {
                        Icon(Icons.Filled.CloudOff, contentDescription = "Offline", tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                    ThemeToggleButton(isDark = isDark, onToggle = onToggleTheme)
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f),
        ) {
            if (state.isInitialLoading && state.listings.isEmpty() && state.fields.isEmpty()) {
                CardListSkeletonLayout()
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Weather Strip
                    state.weather?.let { w ->
                        item {
                            Surface(
                                color = colors.primaryContainer,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(Icons.Filled.WbSunny, null, tint = Sun, modifier = Modifier.size(28.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("${w.tempC}°C · Rain ${w.rainChancePercent}%", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(w.tip, style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer)
                                    }
                                }
                            }
                        }
                    }

                    // 2x2 KPIs
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FarmerKpiCard("Mapped fields", state.fields.size.toString(), Icons.Filled.LocationOn, Modifier.weight(1f)) {
                                    onNavigateTab(FarmerTab.LANDS)
                                }
                                FarmerKpiCard("Active crops", activeCrops.size.toString(), Icons.Filled.Eco, Modifier.weight(1f)) {
                                    onNavigateTab(FarmerTab.LANDS)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FarmerKpiCard("Open orders", openOrders.size.toString(), Icons.Filled.ShoppingBag, Modifier.weight(1f)) {
                                    onNavigateTab(FarmerTab.REQUESTS)
                                }
                                FarmerKpiCard("Seedlings live", state.listings.size.toString(), Icons.Filled.Storefront, Modifier.weight(1f)) {
                                    onNavigateTab(FarmerTab.MARKET)
                                }
                            }
                        }
                    }

                    // Quick actions
                    item {
                        Text("Quick actions", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FarmerQuickPill("Buy seedlings", Icons.Filled.Storefront) { onNavigateTab(FarmerTab.MARKET) }
                            FarmerQuickPill("Verify QR", Icons.Filled.QrCodeScanner, onClick = onOpenPassportVerify)
                            FarmerQuickPill("Plant Scan", Icons.Filled.CameraAlt, onClick = onOpenPlantScan)
                            FarmerQuickPill("Schemes", Icons.Filled.AccountBalance, onClick = onOpenSchemes)
                            FarmerQuickPill("AI RAG", Icons.Filled.AutoAwesome, onClick = onOpenRagChat)
                        }
                    }

                    // Latest Orders preview
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Recent seedling orders", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            TextButton(onClick = { onNavigateTab(FarmerTab.REQUESTS) }) { Text("See all") }
                        }
                    }
                    if (state.orders.isEmpty()) {
                        item {
                            Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("No seedling orders yet", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("Browse verified nurseries to order healthy traceable seedlings.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                    Button(onClick = { onNavigateTab(FarmerTab.MARKET) }, shape = RoundedCornerShape(12.dp)) {
                                        Text("Browse Market")
                                    }
                                }
                            }
                        }
                    } else {
                        items(state.orders.take(3), key = { it.id }) { o ->
                            Card(
                                onClick = { onNavigateTab(FarmerTab.REQUESTS) },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.surface),
                                border = BorderStroke(1.dp, colors.outlineVariant),
                            ) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${o.crop} (${o.plants} plants)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text("${o.requestCode} · ${o.status.replaceFirstChar(Char::uppercase)}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                    }
                                    Text("₹${o.totalAmount.toInt()}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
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
private fun FarmerKpiCard(
    label: String,
    value: String,
    icon: ImageVector,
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
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, maxLines = 1)
                Icon(icon, null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
            }
            Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = colors.onSurface)
        }
    }
}

@Composable
private fun FarmerQuickPill(label: String, icon: ImageVector, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            onClick = onClick,
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = CircleShape,
            modifier = Modifier.size(54.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
            }
        }
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmerMarketTab(
    state: FarmerUiState,
    onRefresh: () -> Unit,
    onPlaceOrder: (
        listing: FarmerListingItem,
        qty: Int,
        unit: String,
        name: String,
        phone: String,
        fulfilment: String,
        address: String,
        notes: String,
        paymentOption: String,
        upiId: String,
        onError: (String) -> Unit,
        onDone: (String) -> Unit,
    ) -> Unit,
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
    onAddWishlist: (crop: String, variety: String) -> Unit,
    onDeleteWishlist: (id: String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var segment by rememberSaveable { mutableIntStateOf(0) } // 0=Seedlings, 1=Nurseries, 2=Wishlist
    var search by rememberSaveable { mutableStateOf("") }
    var verifiedOnly by rememberSaveable { mutableStateOf(false) }
    var deliveryOnly by rememberSaveable { mutableStateOf(false) }
    var sortMode by rememberSaveable { mutableStateOf("recommended") } // recommended | price_asc | stock_desc | rating_desc

    var checkoutListing by remember { mutableStateOf<FarmerListingItem?>(null) }
    var requestNursery by remember { mutableStateOf<PublicNurseryItem?>(null) }
    var publicStorefrontNursery by remember { mutableStateOf<PublicNurseryItem?>(null) }
    var wishCrop by remember { mutableStateOf("") }
    var wishVariety by remember { mutableStateOf("") }

    val filteredListings = remember(state.listings, search, verifiedOnly, deliveryOnly, sortMode) {
        val term = search.trim().lowercase()
        val base = state.listings.filter { l ->
            (!verifiedOnly || l.verified) &&
                (!deliveryOnly || l.deliveryAvailable) &&
                (term.isEmpty() || "${l.crop} ${l.variety} ${l.nurseryName} ${l.nurseryLocation}".lowercase().contains(term))
        }
        when (sortMode) {
            "price_asc" -> base.sortedBy { it.pricePerPlant }
            "stock_desc" -> base.sortedByDescending { it.plantCount }
            "rating_desc" -> base.sortedByDescending { it.rating }
            else -> base
        }
    }
    val filteredNurseries = remember(state.nurseries, search, verifiedOnly) {
        val term = search.trim().lowercase()
        state.nurseries.filter { n ->
            (!verifiedOnly || n.verified) &&
                (term.isEmpty() || "${n.nurseryName} ${n.location} ${n.specialties}".lowercase().contains(term))
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.statusBarsPadding()) {
                Text(
                    text = "Marketplace",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
                PrimaryTabRow(selectedTabIndex = segment) {
                    Tab(selected = segment == 0, onClick = { segment = 0 }, text = { Text("Seedlings (${filteredListings.size})") })
                    Tab(selected = segment == 1, onClick = { segment = 1 }, text = { Text("Nurseries (${filteredNurseries.size})") })
                    Tab(selected = segment == 2, onClick = { segment = 2 }, text = { Text("Wishlist (${state.wishlist.size})") })
                }
            }
        }

        PullToRefreshBox(isRefreshing = state.isRefreshing, onRefresh = onRefresh, modifier = Modifier.weight(1f)) {
            if (state.isInitialLoading && state.listings.isEmpty() && state.nurseries.isEmpty()) {
                CardListSkeletonLayout()
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (segment != 2) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppTextField(
                                    value = search,
                                    onValueChange = { search = it },
                                    label = "Search crop, variety, or nursery…",
                                    leadingIcon = Icons.Filled.Search,
                                )
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = verifiedOnly,
                                        onClick = { verifiedOnly = !verifiedOnly },
                                        label = { Text("Verified") },
                                    )
                                    FilterChip(
                                        selected = deliveryOnly,
                                        onClick = { deliveryOnly = !deliveryOnly },
                                        label = { Text("Delivery") },
                                    )
                                    listOf(
                                        "recommended" to "Best match",
                                        "price_asc" to "Price ↑",
                                        "stock_desc" to "Stock ↓",
                                        "rating_desc" to "Top rated",
                                    ).forEach { (k, lbl) ->
                                        FilterChip(selected = sortMode == k, onClick = { sortMode = k }, label = { Text(lbl) })
                                    }
                                }
                            }
                        }
                    }

                    when (segment) {
                        0 -> {
                            items(filteredListings, key = { it.id }) { l ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                                    border = BorderStroke(1.dp, colors.outlineVariant),
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text("${l.crop}${if (l.variety.isNotBlank()) " — ${l.variety}" else ""}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(l.nurseryName, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                                    if (l.verified) Icon(Icons.Filled.Verified, null, tint = AccentGreen, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                            Text("₹${l.pricePerPlant}/plant", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                                        }
                                        Text(
                                            text = "${l.plantCount} available · Min ${l.minimumPlants} plants${l.pricePerTray?.let { " · ₹$it/tray" }.orEmpty()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (l.deliveryAvailable) {
                                                Surface(color = colors.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                                                    Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(Icons.Filled.LocalShipping, null, modifier = Modifier.size(13.dp), tint = EmeraldPrimary)
                                                        Text("Delivery", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }
                                            if (l.rating > 0) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Icon(Icons.Filled.Star, null, tint = Sun, modifier = Modifier.size(14.dp))
                                                    Text("${"%.1f".format(l.rating)} (${l.reviewCount})", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            Spacer(Modifier.weight(1f))
                                            Button(
                                                enabled = state.isOnline && l.plantCount >= l.minimumPlants,
                                                onClick = { checkoutListing = l },
                                                shape = RoundedCornerShape(12.dp),
                                            ) {
                                                Text("Order")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            items(filteredNurseries, key = { it.publicId }) { n ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                                    border = BorderStroke(1.dp, colors.outlineVariant),
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(n.nurseryName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    if (n.verified) Icon(Icons.Filled.Verified, null, tint = AccentGreen, modifier = Modifier.size(16.dp))
                                                }
                                                Text(n.location.ifBlank { "Horticulture Nursery" }, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                            }
                                            if (n.rating > 0) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Filled.Star, null, tint = Sun, modifier = Modifier.size(16.dp))
                                                    Text(" ${"%.1f".format(n.rating)}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                                }
                                            }
                                        }
                                        if (n.specialties.isNotBlank()) {
                                            Text("Specialties: ${n.specialties}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedButton(
                                                onClick = { publicStorefrontNursery = n },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                            ) {
                                                Text("View Page")
                                            }
                                            Button(
                                                enabled = state.isOnline,
                                                onClick = { requestNursery = n },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                            ) {
                                                Text("Custom Request")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            item {
                                Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Restock Wishlist Alerts", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            AppTextField(value = wishCrop, onValueChange = { wishCrop = it }, label = "Crop (e.g., Tomato)", modifier = Modifier.weight(1f))
                                            AppTextField(value = wishVariety, onValueChange = { wishVariety = it }, label = "Variety", modifier = Modifier.weight(1f))
                                        }
                                        Button(
                                            enabled = state.isOnline && wishCrop.isNotBlank(),
                                            onClick = {
                                                onAddWishlist(wishCrop, wishVariety)
                                                wishCrop = ""; wishVariety = ""
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(Icons.Filled.BookmarkAdd, null, modifier = Modifier.size(18.dp))
                                            Text("  Notify me when listed")
                                        }
                                    }
                                }
                            }
                            items(state.wishlist, key = { it.id }) { w ->
                                Surface(color = colors.surface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, colors.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text("${w.crop}${if (w.variety.isNotBlank()) " · ${w.variety}" else ""}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            Text("Alert active", style = MaterialTheme.typography.labelSmall, color = AccentGreen)
                                        }
                                        IconButton(onClick = { onDeleteWishlist(w.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorLight)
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

    publicStorefrontNursery?.let { n ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val nurseryListings = remember(state.listings, n.publicId, n.nurseryName) {
            state.listings.filter { it.nurseryPublicId == n.publicId || it.nurseryName.equals(n.nurseryName, ignoreCase = true) }
        }
        ModalBottomSheet(onDismissRequest = { publicStorefrontNursery = null }, sheetState = sheetState) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(n.nurseryName, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    if (n.verified) Icon(Icons.Filled.Verified, null, tint = AccentGreen)
                }
                Text(n.location.ifBlank { "Verified KrishiNest Partner Nursery" }, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                if (n.specialties.isNotBlank()) Text("Specialties: ${n.specialties}", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            WhatsAppShareHelper.shareText(
                                context,
                                WhatsAppShareHelper.buildNurseryShareMessage(n.nurseryName, n.publicId, n.verified),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Share, null, Modifier.size(16.dp))
                        Text("  WhatsApp")
                    }
                    Button(
                        enabled = state.isOnline,
                        onClick = {
                            val target = n
                            publicStorefrontNursery = null
                            requestNursery = target
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Pre-Request Crop") }
                }
                HorizontalDivider()
                Text("Available Seedlings (${nurseryListings.size})", fontWeight = FontWeight.Bold)
                if (nurseryListings.isEmpty()) {
                    Text("No active public listings right now. Send a custom crop pre-request!", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                } else {
                    nurseryListings.forEach { item ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${item.crop} ${item.variety}".trim(), fontWeight = FontWeight.SemiBold)
                                Text("₹${item.pricePerPlant}/plant · ${item.plantCount} in stock", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                            TextButton(onClick = { publicStorefrontNursery = null; checkoutListing = item }) { Text("Order") }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    checkoutListing?.let { listing ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var qty by remember { mutableStateOf(listing.minimumPlants.toString()) }
        var unit by remember { mutableStateOf("plant") }
        var fulfilment by remember { mutableStateOf("pickup") }
        var address by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var payOption by remember { mutableStateOf("pay_at_nursery") }
        var upiId by remember { mutableStateOf("farmer@upi") }
        var phone by remember { mutableStateOf(state.phone) }
        var name by remember { mutableStateOf(state.farmerName) }
        var busy by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(onDismissRequest = { if (!busy) checkoutListing = null }, sheetState = sheetState) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Order ${listing.crop}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                Text("${listing.nurseryName} · ₹${listing.pricePerPlant}/plant · Min ${listing.minimumPlants}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = unit == "plant", onClick = { unit = "plant" }, label = { Text("By Plant") })
                    if (listing.pricePerTray != null) {
                        FilterChip(selected = unit == "tray", onClick = { unit = "tray" }, label = { Text("By Tray (₹${listing.pricePerTray})") })
                    }
                }
                AppTextField(value = qty, onValueChange = { qty = it.filter(Char::isDigit) }, label = "Quantity ($unit)", keyboardType = KeyboardType.Number)
                AppTextField(value = name, onValueChange = { name = it }, label = "Your name")
                AppTextField(value = phone, onValueChange = { phone = it }, label = "Phone number", keyboardType = KeyboardType.Phone)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = fulfilment == "pickup", onClick = { fulfilment = "pickup" }, label = { Text("Pickup at nursery") })
                    if (listing.deliveryAvailable) {
                        FilterChip(selected = fulfilment == "delivery", onClick = { fulfilment = "delivery" }, label = { Text("Delivery") })
                    }
                }
                if (fulfilment == "delivery") {
                    AppTextField(value = address, onValueChange = { address = it }, label = "Delivery address")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = payOption == "pay_at_nursery", onClick = { payOption = "pay_at_nursery" }, label = { Text("Pay at nursery") })
                    FilterChip(selected = payOption == "online", onClick = { payOption = "online" }, label = { Text("Pay online (Demo UPI)") })
                }
                if (payOption == "online") {
                    AppTextField(value = upiId, onValueChange = { upiId = it }, label = "UPI ID (e.g., farmer@upi)")
                }
                AppTextField(value = notes, onValueChange = { notes = it }, label = "Notes (optional)")
                err?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error) }
                Button(
                    enabled = !busy && (qty.toIntOrNull() ?: 0) > 0 && phone.isNotBlank(),
                    onClick = {
                        busy = true; err = null
                        onPlaceOrder(
                            listing, qty.toIntOrNull() ?: listing.minimumPlants, unit, name, phone,
                            fulfilment, address, notes, payOption, upiId,
                            { msg -> busy = false; err = msg },
                            { busy = false; checkoutListing = null },
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Text(if (busy) "Submitting order…" else "Confirm Order", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    requestNursery?.let { nursery ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var crop by remember { mutableStateOf("") }
        var variety by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf("500") }
        var days by remember { mutableStateOf("30") }
        var notes by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(onDismissRequest = { if (!busy) requestNursery = null }, sheetState = sheetState) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Custom Plant Request", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                Text("To: ${nursery.nurseryName}", style = MaterialTheme.typography.bodySmall, color = colors.primary)
                AppTextField(value = crop, onValueChange = { crop = it }, label = "Crop name (e.g., Marigold)")
                AppTextField(value = variety, onValueChange = { variety = it }, label = "Variety (optional)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = qty, onValueChange = { qty = it.filter(Char::isDigit) }, label = "Plants needed", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                    AppTextField(value = days, onValueChange = { days = it.filter(Char::isDigit) }, label = "Within days", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                }
                AppTextField(value = notes, onValueChange = { notes = it }, label = "Notes / delivery instructions")
                err?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error) }
                Button(
                    enabled = !busy && crop.isNotBlank() && (qty.toIntOrNull() ?: 0) > 0,
                    onClick = {
                        busy = true; err = null
                        onCreatePlantRequest(
                            nursery.publicId, crop, variety, qty.toIntOrNull() ?: 500, days.toIntOrNull() ?: 30,
                            state.farmerName, notes,
                            { msg -> busy = false; err = msg },
                            { busy = false; requestNursery = null },
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Text(if (busy) "Sending…" else "Submit Request", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}
