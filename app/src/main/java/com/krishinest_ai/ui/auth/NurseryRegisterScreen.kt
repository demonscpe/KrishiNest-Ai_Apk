package com.krishinest_ai.ui.auth

import android.util.Patterns
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import com.krishinest_ai.data.NurseryDetailsPayload
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.ErrorBanner
import com.krishinest_ai.ui.components.OfflineBanner
import com.krishinest_ai.ui.components.PasswordStrengthHint
import com.krishinest_ai.ui.components.PrimaryButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NurseryRegisterScreen(
    loading: Boolean,
    isOnline: Boolean,
    errorMessage: String?,
    errorCode: String?,
    onBack: () -> Unit,
    onSignInInstead: () -> Unit,
    onSubmit: (
        accountName: String,
        email: String,
        password: String,
        details: NurseryDetailsPayload,
    ) -> Unit,
    onClearError: () -> Unit,
) {
    var step by rememberSaveable { mutableIntStateOf(1) }

    // Step 1: Account
    var accountName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

    // Step 2: Business
    var nurseryName by rememberSaveable { mutableStateOf("") }
    var ownerName by rememberSaveable { mutableStateOf("") }
    var regNumber by rememberSaveable { mutableStateOf("") }
    var yearsStr by rememberSaveable { mutableStateOf("") }
    var nurseryType by rememberSaveable { mutableStateOf("retail") }
    val selectedCategories = remember { mutableStateListOf("vegetable") }
    var specialties by rememberSaveable { mutableStateOf("") }
    var capacityStr by rememberSaveable { mutableStateOf("") }
    var capacityPeriod by rememberSaveable { mutableStateOf("month") }

    // Step 3: Location & Delivery
    var address by rememberSaveable { mutableStateOf("") }
    var village by rememberSaveable { mutableStateOf("") }
    var mandal by rememberSaveable { mutableStateOf("") }
    var district by rememberSaveable { mutableStateOf("") }
    var state by rememberSaveable { mutableStateOf("") }
    var pinCode by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var deliveryAvailable by rememberSaveable { mutableStateOf(false) }
    var deliveryRadiusStr by rememberSaveable { mutableStateOf("") }

    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    val firstFocus = remember { FocusRequester() }
    val errName = stringResource(R.string.err_name)
    val errEmail = stringResource(R.string.err_email)
    val errPwd = stringResource(R.string.err_password_min)
    val errMatch = stringResource(R.string.err_password_match)
    val errRequired = stringResource(R.string.err_required)
    val errNumber = stringResource(R.string.err_number)
    val errCategories = stringResource(R.string.err_categories)
    val errPin = stringResource(R.string.err_pin)
    val errPhone = stringResource(R.string.err_phone)
    val errRadius = stringResource(R.string.err_delivery_radius)

    val colors = MaterialTheme.colorScheme
    val progress by animateFloatAsState(step / 3f, label = "nurseryProgress")

    LaunchedEffect(step) {
        if (step == 1) runCatching { firstFocus.requestFocus() }
        if (step == 2 && ownerName.isBlank()) ownerName = accountName
    }

    fun validateAndAdvance() {
        validationError = null
        onClearError()
        when (step) {
            1 -> {
                if (accountName.trim().length < 2) {
                    validationError = errName
                } else if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
                    validationError = errEmail
                } else if (password.length < 8) {
                    validationError = errPwd
                } else if (confirmPassword != password) {
                    validationError = errMatch
                } else {
                    step = 2
                }
            }
            2 -> {
                val years = yearsStr.trim().toIntOrNull()
                val capacity = capacityStr.trim().toIntOrNull()
                when {
                    nurseryName.trim().length < 2 -> validationError = errRequired
                    ownerName.trim().length < 2 -> validationError = errRequired
                    regNumber.trim().length < 2 -> validationError = errRequired
                    years == null || years !in 0..200 -> validationError = errNumber
                    selectedCategories.isEmpty() -> validationError = errCategories
                    specialties.trim().length < 2 -> validationError = errRequired
                    capacity == null || capacity < 0 -> validationError = errNumber
                    else -> step = 3
                }
            }
            3 -> {
                val radius = deliveryRadiusStr.trim().toDoubleOrNull()
                when {
                    address.trim().length < 2 -> validationError = errRequired
                    village.trim().length < 2 -> validationError = errRequired
                    mandal.trim().length < 2 -> validationError = errRequired
                    district.trim().length < 2 -> validationError = errRequired
                    state.trim().length < 2 -> validationError = errRequired
                    !pinCode.trim().matches(Regex("^\\d{6}$")) -> validationError = errPin
                    phone.trim().length < 5 -> validationError = errPhone
                    deliveryAvailable && (radius == null || radius <= 0.0 || radius > 10000.0) ->
                        validationError = errRadius
                    else -> {
                        onSubmit(
                            accountName.trim(),
                            email.trim(),
                            password,
                            NurseryDetailsPayload(
                                nurseryName = nurseryName.trim(),
                                ownerName = ownerName.trim(),
                                registrationNumber = regNumber.trim(),
                                yearsInOperation = yearsStr.trim().toInt(),
                                addressLine = address.trim(),
                                villageTown = village.trim(),
                                mandalTaluk = mandal.trim(),
                                district = district.trim(),
                                state = state.trim(),
                                pinCode = pinCode.trim(),
                                phoneNumber = phone.trim(),
                                nurseryType = nurseryType,
                                categories = selectedCategories.toList(),
                                specialties = specialties.trim(),
                                productionCapacity = capacityStr.trim().toInt(),
                                capacityPeriod = capacityPeriod,
                                deliveryAvailable = deliveryAvailable,
                                deliveryRadiusKm = if (deliveryAvailable) radius else null,
                            ),
                        )
                    }
                }
            }
        }
    }

    val categories = listOf(
        "fruit" to R.string.cat_fruit,
        "vegetable" to R.string.cat_vegetable,
        "ornamental" to R.string.cat_ornamental,
        "medicinal" to R.string.cat_medicinal,
        "forest" to R.string.cat_forest,
        "plantation" to R.string.cat_plantation,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = { if (step > 1) { step--; validationError = null } else onBack() },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = colors.onBackground,
                )
            }
            Text(
                text = stringResource(R.string.step_of, step),
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
            )
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(6.dp)),
            color = colors.primary,
            trackColor = colors.outlineVariant,
        )

        Spacer(Modifier.height(16.dp))
        OfflineBanner(visible = !isOnline, modifier = Modifier.padding(bottom = 10.dp))
        ErrorBanner(
            message = validationError ?: errorMessage,
            modifier = Modifier.padding(bottom = 10.dp),
        )
        if (errorCode == "email_already_registered" && validationError == null) {
            androidx.compose.material3.TextButton(onClick = onSignInInstead) {
                Text(
                    text = stringResource(R.string.sign_in_instead),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                )
            }
        }

        AnimatedContent(targetState = step, label = "nurseryStep") { currentStep ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (currentStep) {
                    1 -> {
                        Text(
                            text = stringResource(R.string.nursery_step1_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.nursery_step1_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        AppTextField(
                            value = accountName,
                            onValueChange = { accountName = it },
                            label = stringResource(R.string.name_label),
                            leadingIcon = Icons.Filled.Person,
                            modifier = Modifier.focusRequester(firstFocus),
                        )
                        AppTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = stringResource(R.string.email_label),
                            leadingIcon = Icons.Filled.Email,
                            keyboardType = KeyboardType.Email,
                        )
                        AppTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = stringResource(R.string.password_label),
                            leadingIcon = Icons.Filled.Lock,
                            isPassword = true,
                        )
                        PasswordStrengthHint(password = password)
                        AppTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = stringResource(R.string.confirm_password_label),
                            leadingIcon = Icons.Filled.Lock,
                            isPassword = true,
                            imeAction = ImeAction.Done,
                            onDone = ::validateAndAdvance,
                        )
                    }

                    2 -> {
                        Text(
                            text = stringResource(R.string.nursery_step2_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.nursery_step2_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        AppTextField(
                            value = nurseryName,
                            onValueChange = { nurseryName = it },
                            label = stringResource(R.string.nursery_name_label),
                            leadingIcon = Icons.Filled.Business,
                        )
                        AppTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it },
                            label = stringResource(R.string.owner_name_label),
                            leadingIcon = Icons.Filled.Person,
                        )
                        AppTextField(
                            value = regNumber,
                            onValueChange = { regNumber = it },
                            label = stringResource(R.string.reg_number_label),
                            leadingIcon = Icons.Filled.Badge,
                        )
                        AppTextField(
                            value = yearsStr,
                            onValueChange = { yearsStr = it.filter(Char::isDigit) },
                            label = stringResource(R.string.years_label),
                            keyboardType = KeyboardType.Number,
                        )

                        Text(
                            text = stringResource(R.string.nursery_type_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onBackground,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "retail" to R.string.type_retail,
                                "wholesale" to R.string.type_wholesale,
                                "both" to R.string.type_both,
                            ).forEach { (key, labelRes) ->
                                val selected = nurseryType == key
                                FilterChip(
                                    selected = selected,
                                    onClick = { nurseryType = key },
                                    label = { Text(stringResource(labelRes)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.primaryContainer,
                                        selectedLabelColor = colors.onPrimaryContainer,
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.categories_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onBackground,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            categories.forEach { (key, labelRes) ->
                                val selected = key in selectedCategories
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (selected) selectedCategories.remove(key)
                                        else selectedCategories.add(key)
                                    },
                                    label = { Text(stringResource(labelRes)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.primaryContainer,
                                        selectedLabelColor = colors.onPrimaryContainer,
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }

                        AppTextField(
                            value = specialties,
                            onValueChange = { specialties = it },
                            label = stringResource(R.string.specialties_label),
                        )
                        AppTextField(
                            value = capacityStr,
                            onValueChange = { capacityStr = it.filter(Char::isDigit) },
                            label = stringResource(R.string.capacity_label),
                            keyboardType = KeyboardType.Number,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "month" to R.string.period_month,
                                "season" to R.string.period_season,
                            ).forEach { (key, labelRes) ->
                                FilterChip(
                                    selected = capacityPeriod == key,
                                    onClick = { capacityPeriod = key },
                                    label = { Text(stringResource(labelRes)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.primaryContainer,
                                        selectedLabelColor = colors.onPrimaryContainer,
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }

                    3 -> {
                        Text(
                            text = stringResource(R.string.nursery_step3_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.nursery_step3_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        AppTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = stringResource(R.string.address_label),
                            leadingIcon = Icons.Filled.LocationOn,
                        )
                        AppTextField(
                            value = village,
                            onValueChange = { village = it },
                            label = stringResource(R.string.village_label),
                        )
                        AppTextField(
                            value = mandal,
                            onValueChange = { mandal = it },
                            label = stringResource(R.string.mandal_label),
                        )
                        AppTextField(
                            value = district,
                            onValueChange = { district = it },
                            label = stringResource(R.string.district_label),
                        )
                        AppTextField(
                            value = state,
                            onValueChange = { state = it },
                            label = stringResource(R.string.state_label),
                        )
                        AppTextField(
                            value = pinCode,
                            onValueChange = { pinCode = it.filter(Char::isDigit).take(6) },
                            label = stringResource(R.string.pin_label),
                            keyboardType = KeyboardType.Number,
                        )
                        AppTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = stringResource(R.string.phone_label),
                            leadingIcon = Icons.Filled.Phone,
                            keyboardType = KeyboardType.Phone,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.delivery_available_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onBackground,
                            )
                            Switch(
                                checked = deliveryAvailable,
                                onCheckedChange = {
                                    deliveryAvailable = it
                                    if (!it) deliveryRadiusStr = ""
                                },
                            )
                        }
                        if (deliveryAvailable) {
                            AppTextField(
                                value = deliveryRadiusStr,
                                onValueChange = { deliveryRadiusStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = stringResource(R.string.delivery_radius_label),
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done,
                                onDone = ::validateAndAdvance,
                            )
                        }
                        Surface(
                            color = colors.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.nursery_photos_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onPrimaryContainer,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = stringResource(
                if (step < 3) R.string.next else R.string.create_nursery_button,
            ),
            onClick = ::validateAndAdvance,
            loading = loading,
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun NurserySubmittedScreen(onContinue: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            color = colors.primaryContainer,
            shape = CircleShape,
            modifier = Modifier.size(96.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.padding(20.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.nursery_success_title),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.nursery_success_body),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(36.dp))
        PrimaryButton(
            text = stringResource(R.string.go_to_dashboard),
            onClick = onContinue,
        )
    }
}
