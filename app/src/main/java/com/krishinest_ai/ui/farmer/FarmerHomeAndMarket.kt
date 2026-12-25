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
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import com.krishinest_ai.backend.FarmerBackendService.DemoPaymentAttempt
import com.krishinest_ai.backend.FarmerBackendService.DemoPaymentAuthResult
import com.krishinest_ai.backend.FarmerBackendService.FarmerListingItem
import com.krishinest_ai.backend.FarmerBackendService.PublicNurseryItem
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.ui.components.AppTextField
import org.json.JSONObject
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
    FarmerHomePremiumDashboard(
        state = state,
        isDark = isDark,
        onToggleTheme = onToggleTheme,
        onRefresh = onRefresh,
        onNavigateTab = onNavigateTab,
        onOpenPassportVerify = onOpenPassportVerify,
        onOpenPlantScan = onOpenPlantScan,
        onOpenSchemes = onOpenSchemes,
        onOpenRagChat = onOpenRagChat,
    )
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
        onOrderCreated: ((MarketplaceOrder) -> Unit)?,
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
    onStartDemoPayment: suspend (orderId: String, method: String, instrument: JSONObject) -> ApiResult<DemoPaymentAttempt> = { _, _, _ -> ApiResult.Error("Unavailable") },
    onAuthorizeDemoPayment: suspend (String, String, String, String, String, String) -> ApiResult<DemoPaymentAuthResult> = { _, _, _, _, _, _ -> ApiResult.Error("Unavailable") },
    onSwitchToPayAtNursery: suspend (orderId: String) -> ApiResult<Unit> = { ApiResult.Error("Unavailable") },
    onDownloadReceipt: suspend (orderId: String) -> ApiResult<ByteArray> = { ApiResult.Error("Unavailable") },
    onViewRequests: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var segment by rememberSaveable { mutableIntStateOf(0) } // 0=Seedlings, 1=Nurseries, 2=Wishlist
    var search by rememberSaveable { mutableStateOf("") }
    var verifiedOnly by rememberSaveable { mutableStateOf(false) }
    var deliveryOnly by rememberSaveable { mutableStateOf(false) }
    var categoryFilter by rememberSaveable { mutableStateOf("All") }
    var sortMode by rememberSaveable { mutableStateOf("recommended") } // recommended | price_asc | stock_desc | rating_desc

    var checkoutListing by remember { mutableStateOf<FarmerListingItem?>(null) }
    var paymentOrderAfterCheckout by remember { mutableStateOf<MarketplaceOrder?>(null) }
    var placedNurseryOrder by remember { mutableStateOf<MarketplaceOrder?>(null) }
    var requestNursery by remember { mutableStateOf<PublicNurseryItem?>(null) }
    var publicStorefrontNursery by remember { mutableStateOf<PublicNurseryItem?>(null) }
    var wishCrop by remember { mutableStateOf("") }
    var wishVariety by remember { mutableStateOf("") }

    val availableCategories = remember(state.listings, state.nurseries) {
        (state.listings.flatMap { it.categories } + state.nurseries.flatMap { it.categories })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    val filteredListings = remember(state.listings, search, verifiedOnly, deliveryOnly, categoryFilter, sortMode) {
        val term = search.trim().lowercase()
        val base = state.listings.filter { l ->
            (!verifiedOnly || l.verified) &&
                (!deliveryOnly || l.deliveryAvailable) &&
                (categoryFilter == "All" || l.categories.any { it.equals(categoryFilter, ignoreCase = true) }) &&
                (term.isEmpty() || "${l.crop} ${l.variety} ${l.nurseryName} ${l.nurseryLocation} ${l.district} ${l.state}".lowercase().contains(term))
        }
        when (sortMode) {
            "price_asc" -> base.sortedBy { it.pricePerPlant }
            "stock_desc" -> base.sortedByDescending { it.plantCount }
            "rating_desc" -> base.sortedByDescending { it.rating }
            else -> base
        }
    }
    val filteredNurseries = remember(state.nurseries, search, verifiedOnly, deliveryOnly, categoryFilter, sortMode) {
        val term = search.trim().lowercase()
        val base = state.nurseries.filter { n ->
            (!verifiedOnly || n.verified) &&
                (!deliveryOnly || n.deliveryAvailable) &&
                (categoryFilter == "All" || n.categories.any { it.equals(categoryFilter, ignoreCase = true) }) &&
                (term.isEmpty() || "${n.nurseryName} ${n.location} ${n.district} ${n.specialties} ${n.listedCrops.joinToString(" ")}".lowercase().contains(term))
        }
        when (sortMode) {
            "stock_desc" -> base.sortedByDescending { it.listedPlantCount }
            "rating_desc" -> base.sortedByDescending { it.rating }
            else -> base.sortedBy { it.nurseryName.lowercase() }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.fm_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh marketplace", tint = colors.primary)
                    }
                }
                PrimaryTabRow(selectedTabIndex = segment) {
                    Tab(selected = segment == 0, onClick = { segment = 0 }, text = { Text(stringResource(R.string.fm_tab_seedlings, filteredListings.size), maxLines = 1) })
                    Tab(selected = segment == 1, onClick = { segment = 1 }, text = { Text(stringResource(R.string.fm_tab_nurseries, filteredNurseries.size), maxLines = 1) })
                    Tab(selected = segment == 2, onClick = { segment = 2 }, text = { Text(stringResource(R.string.fm_tab_request), maxLines = 1) })
                    Tab(selected = segment == 3, onClick = { segment = 3 }, text = { Text(stringResource(R.string.fm_tab_wishlist, state.wishlist.size), maxLines = 1) })
                }
            }
        }

        PullToRefreshBox(isRefreshing = state.isRefreshing, onRefresh = onRefresh, modifier = Modifier.weight(1f)) {
            if (state.isInitialLoading && state.listings.isEmpty() && state.nurseries.isEmpty()) {
                CardListSkeletonLayout()
            } else if (segment == 2) {
                MarketPlantRequestTab(
                    state = state,
                    nurseries = state.nurseries,
                    onCreatePlantRequest = onCreatePlantRequest,
                    onViewRequests = onViewRequests,
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (segment != 3) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppTextField(
                                    value = search,
                                    onValueChange = { search = it },
                                    label = stringResource(R.string.fm_search_hint),
                                    leadingIcon = Icons.Filled.Search,
                                )
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = verifiedOnly,
                                        onClick = { verifiedOnly = !verifiedOnly },
                                        label = { Text(stringResource(R.string.verified_badge)) },
                                    )
                                    FilterChip(
                                        selected = deliveryOnly,
                                        onClick = { deliveryOnly = !deliveryOnly },
                                        label = { Text(stringResource(R.string.delivery_badge)) },
                                    )
                                    listOf(
                                        "recommended" to stringResource(R.string.fm_sort_best),
                                        "price_asc" to stringResource(R.string.fm_sort_price),
                                        "stock_desc" to stringResource(R.string.fm_sort_stock),
                                        "rating_desc" to stringResource(R.string.fm_sort_rating),
                                    ).forEach { (k, lbl) ->
                                        FilterChip(selected = sortMode == k, onClick = { sortMode = k }, label = { Text(lbl) })
                                    }
                                }
                                if (availableCategories.isNotEmpty()) {
                                    val allCatLabel = stringResource(R.string.fm_filter_all)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        (listOf("All") + availableCategories).forEach { cat ->
                                            FilterChip(
                                                selected = categoryFilter == cat,
                                                onClick = { categoryFilter = cat },
                                                label = { Text(if (cat == "All") allCatLabel else cat.replaceFirstChar(Char::uppercase), maxLines = 1) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    when (segment) {
                        0 -> {
                            if (filteredListings.isEmpty()) {
                                item {
                                    Surface(color = colors.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = if (state.listings.isEmpty()) stringResource(R.string.fm_empty_listings)
                                            else stringResource(R.string.fm_empty_listings_filter),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                            modifier = Modifier.padding(16.dp),
                                        )
                                    }
                                }
                            }
                            items(filteredListings, key = { it.id }) { l ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                                    border = BorderStroke(1.dp, colors.outlineVariant),
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text("${l.crop}${if (l.variety.isNotBlank()) " — ${l.variety}" else ""}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(l.nurseryName, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = EmeraldPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    if (l.verified) Icon(Icons.Filled.Verified, null, tint = AccentGreen, modifier = Modifier.size(14.dp))
                                                }
                                                if (l.nurseryLocation.isNotBlank()) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Icon(Icons.Filled.LocationOn, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(12.dp))
                                                        Text(l.nurseryLocation, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text("₹${l.pricePerPlant}/plant", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = EmeraldPrimary)
                                                l.pricePerTray?.let {
                                                    Text("₹$it/tray", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                                }
                                            }
                                        }
                                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Surface(color = colors.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                                                Text(l.growthStage.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = EmeraldPrimary, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                            }
                                            Text(
                                                text = "${l.plantCount} in stock · Min ${l.minimumPlants}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                            )
                                            if (l.expectedReadyDate.isNotBlank()) {
                                                Text("· Ready ${l.expectedReadyDate}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (l.deliveryAvailable) {
                                                Surface(color = colors.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                                                    Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(Icons.Filled.LocalShipping, null, modifier = Modifier.size(13.dp), tint = EmeraldPrimary)
                                                        Text(
                                                            l.deliveryRadiusKm?.let { "Delivery ${it.toInt()} km" } ?: "Delivery",
                                                            style = MaterialTheme.typography.labelSmall,
                                                        )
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
                                                Text(stringResource(R.string.fm_btn_order), fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            if (filteredNurseries.isEmpty()) {
                                item {
                                    Surface(color = colors.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = if (state.nurseries.isEmpty()) stringResource(R.string.fm_empty_nurseries)
                                            else stringResource(R.string.fm_empty_nurseries_filter),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                            modifier = Modifier.padding(16.dp),
                                        )
                                    }
                                }
                            }
                            items(filteredNurseries, key = { it.publicId }) { n ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                                    border = BorderStroke(1.dp, colors.outlineVariant),
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Surface(color = colors.primaryContainer, shape = CircleShape, modifier = Modifier.size(44.dp)) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(Icons.Filled.Storefront, null, tint = EmeraldPrimary, modifier = Modifier.size(22.dp))
                                                    }
                                                }
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                        Text(
                                                            n.nurseryName,
                                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = colors.onSurface,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f, fill = false),
                                                        )
                                                        if (n.verified) Icon(Icons.Filled.Verified, "Verified", tint = AccentGreen, modifier = Modifier.size(16.dp))
                                                    }
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Icon(Icons.Filled.LocationOn, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(13.dp))
                                                        Text(
                                                            n.location.ifBlank { listOf(n.district, n.state).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "Horticulture Nursery" } },
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = colors.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }
                                            if (n.rating > 0) {
                                                Surface(color = Sun.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                                    Row(Modifier.padding(horizontal = 7.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(Icons.Filled.Star, null, tint = Sun, modifier = Modifier.size(13.dp))
                                                        Text(" ${"%.1f".format(n.rating)}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                                    }
                                                }
                                            }
                                        }

                                        // Nursery stats chips
                                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (n.nurseryType.isNotBlank()) {
                                                Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                                                    Text(n.nurseryType.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                                }
                                            }
                                            n.yearsInOperation?.takeIf { it > 0 }?.let { yrs ->
                                                Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                                                    Text("$yrs yrs exp.", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                                }
                                            }
                                            if (n.listingCount > 0) {
                                                Surface(color = colors.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                                                    Text("${n.listingCount} listings · ${n.listedPlantCount} plants", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = EmeraldPrimary, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                                }
                                            }
                                            if (n.deliveryAvailable) {
                                                Surface(color = AccentGreen.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                                    Text(n.deliveryRadiusKm?.let { "Delivery ${it.toInt()} km" } ?: "Delivery", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = EmeraldPrimary, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                                }
                                            }
                                        }

                                        if (n.listedCrops.isNotEmpty()) {
                                            Text(
                                                "Crops: ${n.listedCrops.take(5).joinToString(", ")}${if (n.listedCrops.size > 5) " +${n.listedCrops.size - 5} more" else ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = EmeraldPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (n.specialties.isNotBlank()) {
                                            Text("Specialties: ${n.specialties}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedButton(
                                                onClick = { publicStorefrontNursery = n },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                            ) {
                                                Text(stringResource(R.string.fm_btn_view_page))
                                            }
                                            Button(
                                                enabled = state.isOnline,
                                                onClick = { requestNursery = n },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                            ) {
                                                Text(stringResource(R.string.fm_btn_custom_request))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            item {
                                Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(stringResource(R.string.fm_wishlist_title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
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
                                            Text("  " + stringResource(R.string.fm_wishlist_btn))
                                        }
                                    }
                                }
                            }
                            if (state.wishlist.isEmpty()) {
                                item {
                                    Surface(color = colors.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(stringResource(R.string.fm_wishlist_empty), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                                    }
                                }
                            }
                            items(state.wishlist, key = { it.id }) { w ->
                                Surface(color = colors.surface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, colors.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text("${w.crop}${if (w.variety.isNotBlank()) " · ${w.variety}" else ""}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            Text(stringResource(R.string.fm_alert_active), style = MaterialTheme.typography.labelSmall, color = AccentGreen)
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
                Text(n.location.ifBlank { listOf(n.district, n.state).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "Verified KrishiNest Partner Nursery" } }, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (n.nurseryType.isNotBlank()) Surface(color = colors.primaryContainer, shape = RoundedCornerShape(8.dp)) { Text(n.nurseryType.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) }
                    n.yearsInOperation?.takeIf { it > 0 }?.let { Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(8.dp)) { Text("$it yrs in operation", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) } }
                    if (n.rating > 0) Surface(color = Sun.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) { Text("★ ${"%.1f".format(n.rating)} (${n.reviewCount})", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) }
                }
                if (n.specialties.isNotBlank()) Text("Specialties: ${n.specialties}", style = MaterialTheme.typography.bodySmall)
                if (n.facilities.isNotBlank()) Text("Facilities: ${n.facilities}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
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
        val initialQty = listing.minimumPlants.coerceAtLeast(1)
        var qty by remember { mutableStateOf(initialQty.toString()) }
        var unit by remember { mutableStateOf("plant") }
        var fulfilment by remember { mutableStateOf("pickup") }
        var address by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var payOption by remember { mutableStateOf("pay_at_nursery") }
        var phone by remember { mutableStateOf(state.phone) }
        var name by remember { mutableStateOf(state.farmerName) }
        var busy by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }

        val qtyInt = qty.toIntOrNull() ?: 0
        val traySize = listing.plantsPerTray?.takeIf { it > 0 } ?: 1
        val totalPlants = if (unit == "tray") qtyInt * traySize else qtyInt
        val unitPrice = if (unit == "tray") (listing.pricePerTray ?: listing.pricePerPlant) else listing.pricePerPlant
        val totalPrice = qtyInt * unitPrice

        ModalBottomSheet(onDismissRequest = { if (!busy) checkoutListing = null }, sheetState = sheetState) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Order ${listing.crop}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                Text("${listing.nurseryName} · ₹${listing.pricePerPlant}/plant · Min ${listing.minimumPlants} · ${listing.plantCount} available", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = unit == "plant", onClick = { unit = "plant"; qty = listing.minimumPlants.toString(); err = null }, label = { Text("By Plant") })
                    if (listing.pricePerTray != null && listing.plantsPerTray != null) {
                        val minTrays = kotlin.math.ceil(listing.minimumPlants.toDouble() / traySize).toInt().coerceAtLeast(1)
                        FilterChip(selected = unit == "tray", onClick = { unit = "tray"; qty = minTrays.toString(); err = null }, label = { Text("By Tray (₹${listing.pricePerTray})") })
                    }
                }
                AppTextField(value = qty, onValueChange = { qty = it.filter(Char::isDigit); err = null }, label = "Quantity ($unit)", keyboardType = KeyboardType.Number)
                Surface(color = colors.primaryContainer.copy(alpha = 0.65f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("$totalPlants plants total", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        Text("₹${"%.2f".format(totalPrice)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = EmeraldPrimary)
                    }
                }
                AppTextField(value = name, onValueChange = { name = it; err = null }, label = "Your name")
                AppTextField(value = phone, onValueChange = { phone = it; err = null }, label = "Phone number", keyboardType = KeyboardType.Phone)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = fulfilment == "pickup", onClick = { fulfilment = "pickup"; err = null }, label = { Text("Pickup at nursery") })
                    if (listing.deliveryAvailable) {
                        FilterChip(selected = fulfilment == "delivery", onClick = { fulfilment = "delivery"; err = null }, label = { Text("Delivery") })
                    }
                }
                if (fulfilment == "delivery") {
                    AppTextField(value = address, onValueChange = { address = it; err = null }, label = "Delivery address (required)")
                }
                Surface(color = Sun.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.fm_pay_after_confirm_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF8C5A00),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
                AppTextField(value = notes, onValueChange = { notes = it }, label = "Notes (optional)")
                err?.let {
                    Surface(color = colors.errorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer, modifier = Modifier.padding(10.dp))
                    }
                }
                Button(
                    enabled = !busy && qtyInt > 0 && name.isNotBlank() && phone.filter(Char::isDigit).length >= 6,
                    onClick = {
                        when {
                            totalPlants < listing.minimumPlants -> { err = "Minimum order is ${listing.minimumPlants} plants."; return@Button }
                            totalPlants > listing.plantCount -> { err = "Only ${listing.plantCount} plants currently available."; return@Button }
                            fulfilment == "delivery" && address.isBlank() -> { err = "Enter a delivery address."; return@Button }
                        }
                        busy = true; err = null
                        onPlaceOrder(
                            listing, qtyInt, unit, name, phone,
                            fulfilment, address, notes, "pay_at_nursery", "",
                            { msg -> busy = false; err = msg },
                            { busy = false; checkoutListing = null },
                            { created -> placedNurseryOrder = created },
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Text(
                        if (busy) stringResource(R.string.processing_label) else stringResource(R.string.fm_submit_order_btn, "%.2f".format(totalPrice)),
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    // Order placed confirmation — payment unlocks once nursery confirms
    placedNurseryOrder?.let { ord ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { placedNurseryOrder = null },
            title = { Text(stringResource(R.string.fm_order_sent_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${ord.requestCode} · ${ord.crop} (${ord.plants} plants)", fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                    Text("Total: ₹${"%.2f".format(ord.totalAmount)}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        stringResource(R.string.fm_order_sent_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                Button(onClick = { placedNurseryOrder = null; onViewRequests() }) {
                    Text(stringResource(R.string.fm_btn_view_requests))
                }
            },
        )
    }

    // Full Web-Parity Demo Payment Modal right after Market checkout or "Pay Now"
    paymentOrderAfterCheckout?.let { ord ->
        FarmerDemoPaymentDialog(
            order = ord,
            onStartPayment = onStartDemoPayment,
            onAuthorizePayment = onAuthorizeDemoPayment,
            onSwitchToPayAtNursery = onSwitchToPayAtNursery,
            onDownloadReceipt = onDownloadReceipt,
            onDismiss = { paymentOrderAfterCheckout = null },
            onViewRequests = {
                paymentOrderAfterCheckout = null
                onViewRequests()
            },
        )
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
