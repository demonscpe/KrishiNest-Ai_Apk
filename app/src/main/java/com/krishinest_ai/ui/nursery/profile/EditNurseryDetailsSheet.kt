package com.krishinest_ai.ui.nursery.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.nursery.PlaceSearchAndMapDialog

private val AllowedNurseryCategories = listOf(
    "fruit", "vegetable", "ornamental", "medicinal", "forest", "plantation",
)

/**
 * Full-screen Edit Nursery Details editor opened from Profile block [3] or "Edit profile".
 * Mirrors Backend/app/modules/users/schemas.py (NurseryDetails).
 * Features sticky bottom [Save changes] button with spinner and "Discard changes?" confirmation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditNurseryDetailsDialog(
    initial: FullNurseryProfile,
    saving: Boolean,
    isOnline: Boolean,
    lowDataMode: Boolean = false,
    serverError: String? = null,
    onSearchPlaces: suspend (String) -> ApiResult<List<NurseryBackendService.PlaceSearchResult>> = {
        ApiResult.Success(emptyList())
    },
    onDismiss: () -> Unit,
    onSave: (FullNurseryProfile) -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    var nurseryName by remember { mutableStateOf(initial.nurseryName) }
    var ownerName by remember { mutableStateOf(initial.ownerName) }
    var regNo by remember { mutableStateOf(initial.registrationNumber) }
    var years by remember { mutableStateOf(if (initial.yearsInOperation > 0) initial.yearsInOperation.toString() else "") }
    var nurseryType by remember { mutableStateOf(initial.nurseryType.ifBlank { "both" }) }
    var categories by remember { mutableStateOf(initial.categories.toSet().ifEmpty { setOf("vegetable") }) }
    var specialties by remember { mutableStateOf(initial.specialties) }
    var capacity by remember { mutableStateOf(if (initial.productionCapacity > 0) initial.productionCapacity.toString() else "") }
    var capacityPeriod by remember { mutableStateOf(initial.capacityPeriod.ifBlank { "season" }) }

    var address by remember { mutableStateOf(initial.addressLine) }
    var village by remember { mutableStateOf(initial.villageTown) }
    var mandal by remember { mutableStateOf(initial.mandalTaluk) }
    var district by remember { mutableStateOf(initial.district) }
    var stateName by remember { mutableStateOf(initial.state) }
    var pinCode by remember { mutableStateOf(initial.pinCode) }
    var latText by remember { mutableStateOf(initial.latitude?.toString().orEmpty()) }
    var lngText by remember { mutableStateOf(initial.longitude?.toString().orEmpty()) }

    var phone by remember { mutableStateOf(initial.phoneNumber) }
    var whatsapp by remember { mutableStateOf(initial.whatsappNumber) }
    var hours by remember { mutableStateOf(initial.operatingHours) }

    var deliveryAvailable by remember { mutableStateOf(initial.deliveryAvailable) }
    var deliveryRadius by remember { mutableStateOf(initial.deliveryRadiusKm?.toInt()?.toString().orEmpty()) }
    var facilities by remember { mutableStateOf(initial.facilities) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showMapPicker by remember { mutableStateOf(false) }

    val hasChanges = nurseryName != initial.nurseryName ||
        ownerName != initial.ownerName ||
        regNo != initial.registrationNumber ||
        years != (if (initial.yearsInOperation > 0) initial.yearsInOperation.toString() else "") ||
        capacity != (if (initial.productionCapacity > 0) initial.productionCapacity.toString() else "") ||
        capacityPeriod != initial.capacityPeriod.ifBlank { "season" } ||
        deliveryRadius != initial.deliveryRadiusKm?.toInt()?.toString().orEmpty() ||
        address != initial.addressLine ||
        village != initial.villageTown ||
        mandal != initial.mandalTaluk ||
        district != initial.district ||
        stateName != initial.state ||
        pinCode != initial.pinCode ||
        latText != initial.latitude?.toString().orEmpty() ||
        lngText != initial.longitude?.toString().orEmpty() ||
        phone != initial.phoneNumber ||
        whatsapp != initial.whatsappNumber ||
        hours != initial.operatingHours ||
        deliveryAvailable != initial.deliveryAvailable ||
        facilities != initial.facilities ||
        nurseryType != initial.nurseryType ||
        specialties != initial.specialties ||
        categories != initial.categories.toSet()

    fun attemptClose() {
        if (saving) return
        if (hasChanges) showDiscardDialog = true else onDismiss()
    }

    Dialog(
        onDismissRequest = ::attemptClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            // Top bar
            Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = ::attemptClose, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.onBackground)
                    }
                    Text(
                        text = "Edit nursery details",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onBackground,
                    )
                }
            }

            // Scrollable section cards
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Business section
                EditorSectionCard(title = "Business") {
                    AppTextField(value = nurseryName, onValueChange = { nurseryName = it; validationError = null }, label = "Nursery name")
                    AppTextField(value = ownerName, onValueChange = { ownerName = it }, label = "Owner name")
                    AppTextField(value = regNo, onValueChange = { regNo = it }, label = "Registration number")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppTextField(
                            value = years,
                            onValueChange = { years = it.filter(Char::isDigit) },
                            label = "Years",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        AppTextField(
                            value = capacity,
                            onValueChange = { capacity = it.filter(Char::isDigit) },
                            label = "Capacity",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text("Nursery type", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("retail" to "Retail", "wholesale" to "Wholesale", "both" to "Both").forEach { (key, label) ->
                            FilterChip(selected = nurseryType == key, onClick = { nurseryType = key }, label = { Text(label) })
                        }
                    }
                    Text("Capacity period", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("month" to "Per month", "season" to "Per season").forEach { (key, label) ->
                            FilterChip(selected = capacityPeriod == key, onClick = { capacityPeriod = key }, label = { Text(label) })
                        }
                    }
                    Text("Categories", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AllowedNurseryCategories.forEach { cat ->
                            val selected = cat in categories
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    categories = if (selected && categories.size > 1) categories - cat else categories + cat
                                },
                                label = { Text(cat.replaceFirstChar(Char::uppercase)) },
                            )
                        }
                    }
                    AppTextField(value = specialties, onValueChange = { specialties = it }, label = "Specialties (e.g., Grafted tomato, chilli)")
                }

                // Location section
                EditorSectionCard(title = "Location") {
                    AppTextField(value = address, onValueChange = { address = it }, label = "Address line")
                    AppTextField(value = village, onValueChange = { village = it }, label = "Village / Town")
                    AppTextField(value = mandal, onValueChange = { mandal = it }, label = "Mandal / Taluk")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppTextField(value = district, onValueChange = { district = it }, label = "District", modifier = Modifier.weight(1f))
                        AppTextField(value = stateName, onValueChange = { stateName = it }, label = "State", modifier = Modifier.weight(1f))
                    }
                    AppTextField(
                        value = pinCode,
                        onValueChange = { pinCode = it.filter(Char::isDigit).take(6) },
                        label = "PIN code (6 digits)",
                        keyboardType = KeyboardType.Number,
                    )
                    Text("Map pin (used for live weather & Digital Twin)", style = MaterialTheme.typography.labelLarge)
                    OutlinedButton(
                        onClick = { showMapPicker = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Search town or pin on Satellite map")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppTextField(
                            value = latText,
                            onValueChange = { latText = it },
                            label = "Latitude",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f),
                        )
                        AppTextField(
                            value = lngText,
                            onValueChange = { lngText = it },
                            label = "Longitude",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Contact section
                EditorSectionCard(title = "Contact") {
                    AppTextField(value = phone, onValueChange = { phone = it }, label = "Phone number", keyboardType = KeyboardType.Phone)
                    AppTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = "WhatsApp number (optional)", keyboardType = KeyboardType.Phone)
                    AppTextField(value = hours, onValueChange = { hours = it }, label = "Operating hours (e.g., 6 AM - 6 PM)")
                }

                // Delivery section
                EditorSectionCard(title = "Delivery") {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Delivery available", style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
                        Switch(checked = deliveryAvailable, onCheckedChange = { deliveryAvailable = it })
                    }
                    if (deliveryAvailable) {
                        AppTextField(
                            value = deliveryRadius,
                            onValueChange = { deliveryRadius = it.filter(Char::isDigit) },
                            label = "Delivery radius (km)",
                            keyboardType = KeyboardType.Number,
                        )
                    }
                }

                // Facilities section
                EditorSectionCard(title = "Facilities") {
                    val presetChips = listOf("Polyhouse", "Shade net", "Drip irrigation", "Mist chamber", "Cold storage", "Hardening area")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        presetChips.forEach { chip ->
                            val included = facilities.contains(chip, ignoreCase = true)
                            FilterChip(
                                selected = included,
                                onClick = {
                                    val parts = facilities.split(",").map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
                                    if (included) parts.removeAll { it.equals(chip, ignoreCase = true) } else parts.add(chip)
                                    facilities = parts.joinToString(", ")
                                },
                                label = { Text(chip) },
                            )
                        }
                    }
                    AppTextField(
                        value = facilities,
                        onValueChange = { facilities = it },
                        label = "Facilities (comma-separated)",
                        imeAction = ImeAction.Done,
                    )
                }

                validationError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error)
                }
                Spacer(Modifier.height(8.dp))
            }

            // Sticky bottom Save button
            Surface(color = colors.surface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    val activeError = validationError ?: serverError
                    if (!activeError.isNullOrBlank()) {
                        Text(
                            text = activeError,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    if (!isOnline) {
                        Text(
                            text = "You are offline — reconnect to save changes.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    Button(
                        onClick = {
                            if (nurseryName.trim().length < 2 || ownerName.trim().length < 2) {
                                validationError = "Enter nursery name and owner name (at least 2 chars)."
                                return@Button
                            }
                            if (village.trim().length < 2) {
                                validationError = "Enter village / town name (at least 2 chars)."
                                return@Button
                            }
                            if (district.trim().length < 2) {
                                validationError = "Enter district name (at least 2 chars)."
                                return@Button
                            }
                            val cleanPin = pinCode.trim()
                            if (cleanPin.length != 6 || !cleanPin.all(Char::isDigit)) {
                                validationError = "PIN code must be exactly 6 digits."
                                return@Button
                            }
                            val cleanPhone = phone.trim()
                            if (cleanPhone.length < 5) {
                                validationError = "Enter a valid phone number (at least 5 characters)."
                                return@Button
                            }
                            val cleanWa = whatsapp.trim()
                            if (cleanWa.isNotEmpty() && cleanWa.length < 5) {
                                validationError = "WhatsApp number must be at least 5 characters, or leave blank."
                                return@Button
                            }
                            val lat = latText.trim().toDoubleOrNull()
                            val lng = lngText.trim().toDoubleOrNull()
                            if ((lat == null) != (lng == null)) {
                                validationError = "Enter both latitude and longitude, or leave both blank."
                                return@Button
                            }
                            if (lat != null && (lat !in -90.0..90.0 || lng!! !in -180.0..180.0)) {
                                validationError = "Latitude must be -90..90 and longitude -180..180."
                                return@Button
                            }
                            val radiusVal = if (deliveryAvailable) deliveryRadius.trim().toDoubleOrNull() else null
                            if (deliveryAvailable && deliveryRadius.isNotBlank() && (radiusVal == null || radiusVal <= 0.0)) {
                                validationError = "Delivery radius must be greater than 0 km."
                                return@Button
                            }
                            validationError = null
                            onSave(
                                initial.copy(
                                    nurseryName = nurseryName.trim(),
                                    ownerName = ownerName.trim(),
                                    registrationNumber = regNo.trim().ifBlank { "REG-PENDING" },
                                    yearsInOperation = years.toIntOrNull()?.coerceIn(0, 200) ?: 0,
                                    nurseryType = nurseryType,
                                    categories = categories.toList(),
                                    specialties = specialties.trim().ifBlank { "Seedlings" },
                                    productionCapacity = capacity.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                                    capacityPeriod = capacityPeriod,
                                    addressLine = address.trim().ifBlank { village.trim() },
                                    villageTown = village.trim(),
                                    mandalTaluk = mandal.trim().ifBlank { district.trim() },
                                    district = district.trim(),
                                    state = stateName.trim().ifBlank { "Telangana" },
                                    pinCode = cleanPin,
                                    latitude = lat,
                                    longitude = lng,
                                    phoneNumber = cleanPhone,
                                    whatsappNumber = cleanWa,
                                    operatingHours = hours.trim(),
                                    deliveryAvailable = deliveryAvailable,
                                    deliveryRadiusKm = radiusVal,
                                    facilities = facilities.trim(),
                                ),
                            )
                        },
                        enabled = !saving && isOnline,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) {
                        if (saving) {
                            CircularProgressIndicator(
                                color = colors.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Text("Save changes", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showMapPicker) {
        val seedQuery = listOf(village, district, stateName).filter { it.isNotBlank() }.joinToString(", ")
        PlaceSearchAndMapDialog(
            initialLat = latText.trim().toDoubleOrNull() ?: initial.latitude,
            initialLng = lngText.trim().toDoubleOrNull() ?: initial.longitude,
            initialQuery = seedQuery,
            lowDataMode = lowDataMode,
            onSearchPlaces = onSearchPlaces,
            onConfirm = { lat, lng, place ->
                latText = "%.6f".format(lat)
                lngText = "%.6f".format(lng)
                if (place != null) {
                    if (village.isBlank() && place.city.isNotBlank()) village = place.city
                    if (district.isBlank() && place.district.isNotBlank()) district = place.district
                    if (stateName.isBlank() && place.state.isNotBlank()) stateName = place.state
                }
                showMapPicker = false
            },
            onDismiss = { showMapPicker = false },
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved edits to your nursery details.") },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Keep editing") }
            },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onDismiss() }) { Text("Discard") }
            },
        )
    }
}

@Composable
private fun EditorSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.primary,
            )
            content()
        }
    }
}
