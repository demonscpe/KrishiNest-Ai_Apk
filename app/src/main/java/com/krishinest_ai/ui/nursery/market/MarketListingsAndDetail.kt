package com.krishinest_ai.ui.nursery.market

import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.MyListing
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldDeep
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.Sun
import java.text.NumberFormat
import java.util.Locale

private val IndianLocale: Locale = Locale.forLanguageTag("en-IN")

enum class ListingSort(val label: String) {
    NEWEST("Newest"),
    PRICE("Price"),
    MOST_ORDERS("Most orders"),
    RATING("Rating"),
}

@Composable
fun MarketListingsTab(
    state: NurseryHomeState,
    onOpenListingDetail: (MyListing) -> Unit,
    onOpenListingEditor: (MyListing?) -> Unit,
    onOpenQrForListing: (MyListing) -> Unit,
    onTogglePublish: (batchId: String, published: Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var search by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("all") }
    var sort by rememberSaveable { mutableStateOf(ListingSort.NEWEST) }

    val publishedCount = remember(state.listings) { state.listings.count { it.computedStatus == "published" } }
    val hiddenCount = remember(state.listings) { state.listings.count { it.computedStatus == "hidden" } }

    val filtered = remember(state.listings, search, filter, sort) {
        val term = search.trim().lowercase()
        val list = state.listings.filter { l ->
            val fMatch = when (filter) {
                "all" -> true
                else -> l.computedStatus == filter
            }
            val sMatch = term.isEmpty() || "${l.crop} ${l.variety} ${l.space} ${l.section}".lowercase().contains(term)
            fMatch && sMatch
        }
        when (sort) {
            ListingSort.NEWEST -> list.sortedByDescending { it.updatedAt.ifBlank { it.createdAt } }
            ListingSort.PRICE -> list.sortedBy { it.pricePerPlant }
            ListingSort.MOST_ORDERS -> list.sortedByDescending { it.openOrders + it.deliveredOrders }
            ListingSort.RATING -> list.sortedByDescending { it.averageRating ?: 0.0 }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Compact summary strip
            item {
                Surface(
                    color = colors.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${state.listings.size} total · $publishedCount live · $hiddenCount hidden",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldPrimary,
                        )
                        Text(
                            text = sort.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }

            // Search bar (scrolls cleanly with list so cards get full screen height)
            item {
                AppTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = "Search crop, variety, space…",
                    leadingIcon = Icons.Filled.Search,
                    imeAction = ImeAction.Search,
                )
            }

            // Filter & Sort rows
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            "all" to "All",
                            "published" to "Published",
                            "hidden" to "Hidden",
                            "out_of_stock" to "Out of stock",
                            "batch_closed" to "Closed",
                        ).forEach { (k, label) ->
                            FilterChip(
                                selected = filter == k,
                                onClick = { filter = k },
                                label = { Text(label, maxLines = 1) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Sort:", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        ListingSort.entries.forEach { s ->
                            FilterChip(
                                selected = sort == s,
                                onClick = { sort = s },
                                label = { Text(s.label, maxLines = 1) },
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Surface(color = colors.primaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.size(52.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.LocalFlorist, null, tint = colors.primary, modifier = Modifier.size(28.dp))
                                }
                            }
                            Text(
                                text = if (state.listings.isEmpty()) "List a ready batch for farmers to order" else "No matching listings",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            PrimaryButton(text = "+ New listing", onClick = { onOpenListingEditor(null) })
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    PremiumListingCard(
                        listing = item,
                        onClick = { onOpenListingDetail(item) },
                        onEdit = { onOpenListingEditor(item) },
                        onQr = { onOpenQrForListing(item) },
                        onTogglePublish = { pub -> onTogglePublish(item.batchId, pub) },
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { onOpenListingEditor(null) },
            icon = { Icon(Icons.Filled.Add, null) },
            text = { Text("New listing", fontWeight = FontWeight.Bold) },
            containerColor = EmeraldPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 104.dp),
        )
    }
}

@Composable
private fun PremiumListingCard(
    listing: MyListing,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onQr: () -> Unit,
    onTogglePublish: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val nf = NumberFormat.getNumberInstance(IndianLocale)
    val (chipLabel, chipColor) = when (listing.computedStatus) {
        "published" -> "Published" to AccentGreen
        "out_of_stock" -> "Out of stock" to colors.error
        "batch_closed" -> "Batch closed" to Color(0xFF475569)
        else -> "Hidden" to colors.onSurfaceVariant
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top metadata row: Status + Orders + Rating (gives crop title full width below)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(color = chipColor.copy(alpha = 0.16f), shape = RoundedCornerShape(99.dp)) {
                    Text(
                        text = chipLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = chipColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${listing.openOrders + listing.deliveredOrders} orders",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                    if (listing.averageRating != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Filled.Star, null, tint = Sun, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${listing.averageRating} (${listing.reviewCount})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }

            // Crop & Location Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(color = colors.primaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.size(46.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.LocalFlorist, null, tint = colors.primary, modifier = Modifier.size(22.dp))
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${listing.crop}${if (listing.variety.isNotBlank()) " · ${listing.variety}" else ""}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${listOf(listing.space, listing.section).filter { it.isNotBlank() }.joinToString(" / ").ifBlank { "Batch" }} · ${nf.format(listing.plantCount)} in stock",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Pricing Strip
            Surface(
                color = colors.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "₹%.2f / plant".format(listing.pricePerPlant) +
                            (listing.pricePerTray?.let { "  ·  ₹%.2f / tray".format(it) }.orEmpty()),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldPrimary,
                    )
                    Text(
                        text = "Min ${nf.format(listing.minimumPlants)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))

            // Action Footer
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Switch(
                        checked = listing.published,
                        onCheckedChange = onTogglePublish,
                        enabled = listing.batchStatus == "active" && listing.plantCount > 0,
                    )
                    Text(
                        text = if (listing.published) "Live" else "Hidden",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (listing.published) EmeraldPrimary else colors.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onEdit,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) {
                        Icon(Icons.Filled.Edit, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onQr,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) {
                        Icon(Icons.Filled.QrCode2, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("QR", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun ListingDetailScreen(
    listing: MyListing,
    batch: NurseryBatch?,
    orders: List<MarketplaceOrder>,
    nurseryName: String,
    busy: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePublish: (Boolean) -> Unit,
    onOpenQr: () -> Unit,
    onOpenBatchOrders: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val nf = NumberFormat.getNumberInstance(IndianLocale)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    val listingUrl = "https://krishinest.ai/listings/${listing.id}"
    val recentOrders = remember(orders, listing.batchId) {
        orders.filter { it.batchId == listing.batchId }.take(5)
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    Text(
                        text = "${listing.crop} Listing",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row {
                    IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, "Edit listing") }
                    IconButton(onClick = { showDeleteConfirm = true }, enabled = !busy) {
                        Icon(Icons.Filled.Delete, "Delete listing", tint = colors.error)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Emerald Hero Card
            item {
                Surface(shape = RoundedCornerShape(20.dp), shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDeep)))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(color = Color.White.copy(alpha = 0.2f), shape = RoundedCornerShape(99.dp)) {
                                Text(
                                    text = listing.computedStatus.replace("_", " ").replaceFirstChar(Char::uppercase),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            listing.averageRating?.let {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Filled.Star, null, tint = Sun, modifier = Modifier.size(16.dp))
                                    Text("$it (${listing.reviewCount})", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                }
                            }
                        }
                        Text(
                            text = "${listing.crop}${if (listing.variety.isNotBlank()) " · ${listing.variety}" else ""}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Text(
                            text = "₹%.2f / plant · ${nf.format(listing.plantCount)} in stock".format(listing.pricePerPlant),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Pricing & Minimums", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                        Text("Price per plant: ₹%.2f".format(listing.pricePerPlant), style = MaterialTheme.typography.bodyMedium)
                        listing.pricePerTray?.let { Text("Price per tray: ₹%.2f".format(it), style = MaterialTheme.typography.bodyMedium) }
                        Text("Minimum order: ${nf.format(listing.minimumPlants)} plants", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        Text("Farmer contact: ${listing.contact}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Live Batch Stock", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                        Text("Available now: ${nf.format(listing.plantCount)} plants", style = MaterialTheme.typography.bodyMedium)
                        Text("Space: ${listing.space.ifBlank { batch?.shedName ?: "—" }} / ${listing.section.ifBlank { batch?.section ?: "—" }}", style = MaterialTheme.typography.bodySmall)
                        Text("Stage: ${listing.growthStage.ifBlank { batch?.growthStage ?: "—" }} · Ready ${listing.expectedReadyDate ?: "—"}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Orders on this listing (${recentOrders.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            TextButton(onClick = onOpenBatchOrders) { Text("See all") }
                        }
                        if (recentOrders.isEmpty()) {
                            Text("No orders placed on this listing yet.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        } else {
                            recentOrders.forEach { o ->
                                Text("• ${o.requestCode} · ${o.farmerName} · ${o.plants} plants (${o.status})", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Share & Print QR", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "$nurseryName: ${listing.crop} (${listing.variety}) at ₹%.2f/plant — $listingUrl".format(listing.pricePerPlant))
                                    }
                                    runCatching { context.startActivity(Intent.createChooser(share, "Share listing")) }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp))
                                Text(" Share")
                            }
                            OutlinedButton(
                                onClick = { clipboard.setText(AnnotatedString(listingUrl)) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
                                Text(" Copy")
                            }
                            OutlinedButton(
                                onClick = onOpenQr,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Print, null, modifier = Modifier.size(16.dp))
                                Text(" QR")
                            }
                        }
                    }
                }
            }
        }

        Surface(color = colors.surface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(onClick = onEdit, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).heightIn(min = 50.dp)) {
                    Text("Edit listing")
                }
                Button(
                    onClick = { onTogglePublish(!listing.published) },
                    enabled = !busy && (listing.published || (listing.batchStatus == "active" && listing.plantCount > 0)),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                ) {
                    Text(if (listing.published) "Hide listing" else "Publish", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Remove listing?") },
            text = { Text("Removing this listing hides it from farmers. Existing orders are unaffected.") },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false; onDelete() },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text("Remove", fontWeight = FontWeight.Bold) }
            },
        )
    }
}

@Composable
fun ListingEditorScreen(
    existing: MyListing?,
    batches: List<NurseryBatch>,
    defaultContact: String,
    saving: Boolean,
    serverError: String?,
    onClearError: () -> Unit,
    onBack: () -> Unit,
    onSave: (batchId: String, pricePerPlant: Double, pricePerTray: Double?, minPlants: Int, contact: String, published: Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val eligibleBatches = remember(batches, existing) {
        batches.filter { !it.isSample && it.status == "active" && (it.plantCount > 0 || it.id == existing?.batchId) }
    }

    var selectedBatchId by remember(existing?.id) { mutableStateOf(existing?.batchId ?: eligibleBatches.firstOrNull()?.id.orEmpty()) }
    var pricePlantText by remember(existing?.id) { mutableStateOf(existing?.pricePerPlant?.toString() ?: "") }
    var priceTrayText by remember(existing?.id) { mutableStateOf(existing?.pricePerTray?.toString() ?: "") }
    var minPlantsText by remember(existing?.id) { mutableStateOf(existing?.minimumPlants?.toString() ?: "50") }
    var contact by remember(existing?.id) { mutableStateOf(existing?.contact?.ifBlank { defaultContact } ?: defaultContact) }
    var published by remember(existing?.id) { mutableStateOf(existing?.published ?: true) }
    var localError by remember { mutableStateOf<String?>(null) }

    val selectedBatch = eligibleBatches.find { it.id == selectedBatchId }

    BackHandler(enabled = !saving, onBack = onBack)

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, enabled = !saving) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text(if (existing == null) "New Listing" else "Edit Listing", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            }
        }

        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Card 1: Batch
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("1. Batch", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                    if (eligibleBatches.isEmpty()) {
                        Text("No active batches with plants in stock. Add or update a batch first.", color = colors.error, style = MaterialTheme.typography.bodySmall)
                    } else {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            eligibleBatches.forEach { b ->
                                FilterChip(
                                    selected = b.id == selectedBatchId,
                                    onClick = { if (existing == null) { selectedBatchId = b.id; localError = null; onClearError() } },
                                    label = { Text("${b.crop} (${b.plantCount})", maxLines = 1) },
                                )
                            }
                        }
                        selectedBatch?.let {
                            Text("Stock: ${it.plantCount} plants · Stage: ${it.growthStage} · Tray size: ${it.plantsPerTray ?: "not set"}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }

            // Card 2: Pricing (2-column row for plant & tray prices)
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("2. Pricing & minimum order", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppTextField(value = pricePlantText, onValueChange = { pricePlantText = it; localError = null; onClearError() }, label = "₹ / plant", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        AppTextField(value = priceTrayText, onValueChange = { priceTrayText = it; localError = null; onClearError() }, label = "₹ / tray (opt)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    }
                    AppTextField(value = minPlantsText, onValueChange = { minPlantsText = it.filter(Char::isDigit); localError = null; onClearError() }, label = "Minimum plants per order", keyboardType = KeyboardType.Number)
                }
            }

            // Card 3: Contact
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("3. Contact", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                    AppTextField(value = contact, onValueChange = { contact = it; localError = null; onClearError() }, label = "Phone / WhatsApp for farmers")
                }
            }

            // Card 4: Visibility
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("4. Visibility", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                        Text(if (published) "Visible in farmer marketplace" else "Saved as hidden draft", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    Switch(checked = published, onCheckedChange = { published = it })
                }
            }

            val err = localError ?: serverError
            if (!err.isNullOrBlank()) {
                Surface(color = colors.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.ErrorOutline, null, tint = colors.onErrorContainer, modifier = Modifier.size(18.dp))
                        Text(err, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer)
                    }
                }
            }
        }

        Surface(color = colors.surface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Button(
                    onClick = {
                        localError = null
                        onClearError()
                        val b = selectedBatch
                        if (b == null) {
                            localError = "Choose an active batch."
                            return@Button
                        }
                        val pp = pricePlantText.trim().toDoubleOrNull()
                        if (pp == null || pp <= 0.0) {
                            localError = "Enter a valid price per plant (> 0)."
                            return@Button
                        }
                        val decPart = pricePlantText.trim().substringAfter(".", "")
                        if (decPart.length > 2) {
                            localError = "Prices can have at most 2 decimal places."
                            return@Button
                        }
                        val pt = priceTrayText.trim().takeIf { it.isNotBlank() }?.toDoubleOrNull()
                        if (priceTrayText.isNotBlank() && (pt == null || pt <= 0.0)) {
                            localError = "Enter a valid tray price or leave it blank."
                            return@Button
                        }
                        if (pt != null && b.plantsPerTray == null) {
                            localError = "Set plants per tray on this batch before adding a tray price."
                            return@Button
                        }
                        val minP = minPlantsText.toIntOrNull() ?: 0
                        if (minP <= 0 || minP > b.plantCount) {
                            localError = "Minimum plants must be between 1 and ${b.plantCount} in stock."
                            return@Button
                        }
                        if (contact.isBlank()) {
                            localError = "Enter farmer contact details."
                            return@Button
                        }
                        onSave(b.id, pp, pt, minP, contact.trim(), published)
                    },
                    enabled = !saving && eligibleBatches.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    if (saving) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("Saving…", fontWeight = FontWeight.Bold)
                    } else {
                        Text("Save listing", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
