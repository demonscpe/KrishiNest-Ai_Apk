package com.krishinest_ai.ui.auth

import android.util.Patterns
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.ErrorBanner
import com.krishinest_ai.ui.components.OfflineBanner
import com.krishinest_ai.ui.components.PasswordStrengthHint
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.components.ThemeToggleButton

@Composable
fun FarmerRegisterScreen(
    loading: Boolean,
    isOnline: Boolean,
    isDark: Boolean,
    errorMessage: String?,
    errorCode: String?,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onSignInInstead: () -> Unit,
    onSubmit: (name: String, phone: String, email: String, password: String) -> Unit,
    onClearError: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var agreedTerms by rememberSaveable { mutableStateOf(false) }

    var nameErr by rememberSaveable { mutableStateOf<String?>(null) }
    var phoneErr by rememberSaveable { mutableStateOf<String?>(null) }
    var emailErr by rememberSaveable { mutableStateOf<String?>(null) }
    var pwdErr by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmErr by rememberSaveable { mutableStateOf<String?>(null) }
    var termsErr by rememberSaveable { mutableStateOf<String?>(null) }

    val nameFocus = remember { FocusRequester() }
    val errName = stringResource(R.string.err_name)
    val errPhone = stringResource(R.string.err_phone)
    val errEmail = stringResource(R.string.err_email)
    val errPwd = stringResource(R.string.err_password_min)
    val errMatch = stringResource(R.string.err_password_match)
    val errTerms = stringResource(R.string.err_terms)
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        runCatching { nameFocus.requestFocus() }
    }

    fun submit() {
        nameErr = if (name.trim().length >= 2) null else errName
        phoneErr = if (phone.isBlank() || phone.trim().length in 5..30) null else errPhone
        emailErr = if (Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) null else errEmail
        pwdErr = if (password.length >= 8) null else errPwd
        confirmErr = if (confirmPassword == password) null else errMatch
        termsErr = if (agreedTerms) null else errTerms
        if (nameErr == null && phoneErr == null && emailErr == null &&
            pwdErr == null && confirmErr == null && termsErr == null
        ) {
            onSubmit(name.trim(), phone.trim(), email.trim(), password)
        }
    }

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
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = colors.onBackground,
                )
            }
            ThemeToggleButton(isDark = isDark, onToggle = onToggleTheme)
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.farmer_reg_title),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.onBackground,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.farmer_reg_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )

        Spacer(Modifier.height(14.dp))
        OfflineBanner(visible = !isOnline, modifier = Modifier.padding(bottom = 10.dp))
        ErrorBanner(message = errorMessage, modifier = Modifier.padding(bottom = 10.dp))
        if (errorCode == "email_already_registered") {
            androidx.compose.material3.TextButton(onClick = onSignInInstead) {
                Text(
                    text = stringResource(R.string.sign_in_instead),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AppTextField(
                value = name,
                onValueChange = { name = it; nameErr = null; onClearError() },
                label = stringResource(R.string.name_label),
                leadingIcon = Icons.Filled.Person,
                error = nameErr,
                modifier = Modifier.focusRequester(nameFocus),
            )
            AppTextField(
                value = phone,
                onValueChange = { phone = it; phoneErr = null; onClearError() },
                label = stringResource(R.string.phone_label),
                leadingIcon = Icons.Filled.Phone,
                keyboardType = KeyboardType.Phone,
                error = phoneErr,
            )
            AppTextField(
                value = email,
                onValueChange = { email = it; emailErr = null; onClearError() },
                label = stringResource(R.string.email_label),
                leadingIcon = Icons.Filled.Email,
                keyboardType = KeyboardType.Email,
                error = emailErr,
            )
            AppTextField(
                value = password,
                onValueChange = { password = it; pwdErr = null; onClearError() },
                label = stringResource(R.string.password_label),
                leadingIcon = Icons.Filled.Lock,
                isPassword = true,
                error = pwdErr,
            )
            PasswordStrengthHint(password = password, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
            AppTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it; confirmErr = null; onClearError() },
                label = stringResource(R.string.confirm_password_label),
                leadingIcon = Icons.Filled.Lock,
                isPassword = true,
                imeAction = ImeAction.Done,
                error = confirmErr,
                onDone = ::submit,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { agreedTerms = !agreedTerms; termsErr = null },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = agreedTerms,
                onCheckedChange = { agreedTerms = it; termsErr = null },
            )
            Text(
                text = stringResource(R.string.agree_terms),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface,
            )
        }
        if (termsErr != null) {
            Text(
                text = termsErr!!,
                style = MaterialTheme.typography.labelSmall,
                color = colors.error,
                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp),
            )
        }

        Spacer(Modifier.height(10.dp))
        PrimaryButton(
            text = stringResource(R.string.create_farmer_button),
            onClick = ::submit,
            loading = loading,
        )
        Spacer(Modifier.height(16.dp))
    }
}
