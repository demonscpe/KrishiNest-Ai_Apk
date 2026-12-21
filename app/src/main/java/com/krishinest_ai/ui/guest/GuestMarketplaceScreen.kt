package com.krishinest_ai.ui.guest

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import com.krishinest_ai.data.PublicListing
import com.krishinest_ai.data.PublicNursery
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.ErrorBanner
import com.krishinest_ai.ui.components.OfflineBanner
import com.krishinest_ai.ui.components.PrimaryButton

@Composable
fun GuestMarketplaceScreen(
    isOnline: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    listings: List<PublicListing>,
    nurseries: List<PublicNursery>,
    isGuest: Boolean,
    onLoad: (search: String?) -> Unit,
    onBack: () -> Unit,
    onSignInClick: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var search by rememberSaveable { mutableStateOf("") }
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        onLoad(null)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = colors.onBackground,
                )
            }
            Text(
                text = stringResource(R.string.marketplace_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.onBackground,
            )
        }

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            OfflineBanner(visible = !isOnline, modifier = Modifier.padding(bottom = 8.dp))
            AppTextField(
                value = search,
                onValueChange = { search = it },
                label = stringResource(R.string.search_hint),
                leadingIcon = Icons.Filled.Search,
                imeAction = ImeAction.Search,
                onDone = { onLoad(search.takeIf { it.isNotBlank() }) },
            )
        }

        Spacer(Modifier.height(8.dp))
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(stringResource(R.string.tab_seedlings)) },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(stringResource(R.string.tab_nurseries)) },
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                isLoading && listings.isEmpty() && nurseries.isEmpty() -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (errorMessage != null) {
                            item {
                                ErrorBanner(message = errorMessage)
                                Spacer(Modifier.height(8.dp))
                                PrimaryButton(
                                    text = stringResource(R.string.try_again),
                                    onClick = { onLoad(search.takeIf { it.isNotBlank() }) },
                                )
                            }
                        }

                        if (selectedTab == 0) {
                            val filtered = if (search.isBlank()) listings else listings.filter {
                                it.crop.contains(search, ignoreCase = true) ||
                                    it.variety.contains(search, ignoreCase = true) ||
                                    it.nurseryName.contains(search, ignoreCase = true)
                            }
                            if (filtered.isEmpty() && !isLoading) {
                                item {
                                    Text(
                                        text = stringResource(R.string.empty_listings),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            } else {
                                items(filtered, key = { it.id }) { item ->
                                    ListingCard(item)
                                }
                            }
                        } else {
                            val filtered = if (search.isBlank()) nurseries else nurseries.filter {
                                it.name.contains(search, ignoreCase = true) ||
                                    it.location.contains(search, ignoreCase = true)
                            }
                            if (filtered.isEmpty() && !isLoading) {
                                item {
                                    Text(
                                        text = stringResource(R.string.empty_nurseries),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            } else {
                                items(filtered, key = { it.id }) { nursery ->
                                    NurseryCard(nursery)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isGuest) {
            Surface(
                color = colors.surface,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    PrimaryButton(
                        text = stringResource(R.string.guest_cta),
                        onClick = onSignInClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun ListingCard(item: PublicListing) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (item.variety.isNotBlank()) "${item.crop} · ${item.variety}" else item.crop,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.per_plant, formatPrice(item.pricePerPlant)),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                )
            }
            Text(
                text = listOf(item.nurseryName, item.location).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (item.verified) {
                    StatusBadge(text = stringResource(R.string.verified_badge), icon = Icons.Filled.Verified)
                }
                if (item.deliveryAvailable) {
                    StatusBadge(text = stringResource(R.string.delivery_badge), icon = Icons.Filled.LocalShipping)
                }
                Text(
                    text = stringResource(R.string.plants_available, item.plantCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun NurseryCard(nursery: PublicNursery) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = nursery.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (nursery.verified) {
                    StatusBadge(text = stringResource(R.string.verified_badge), icon = Icons.Filled.Verified)
                }
            }
            if (nursery.location.isNotBlank()) {
                Text(
                    text = nursery.location,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            if (nursery.categories.isNotEmpty()) {
                Text(
                    text = nursery.categories.joinToString(" · ") { it.replaceFirstChar(Char::uppercase) },
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primary,
                )
            }
        }
    }
}

@Composable
private fun StatusBadge(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.primaryContainer,
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(14.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, color = colors.onPrimaryContainer)
        }
    }
}

private fun formatPrice(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else "%.2f".format(value)
