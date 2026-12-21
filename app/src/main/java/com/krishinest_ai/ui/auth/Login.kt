package com.krishinest_ai.ui.auth

import android.util.Patterns
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.krishinest_ai.ui.components.KrishiNestLogo
import com.krishinest_ai.ui.components.OfflineBanner
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.components.SecondaryOutlinedButton
import com.krishinest_ai.ui.components.ThemeToggleButton

@Composable
fun LoginScreen(
    loading: Boolean,
    isOnline: Boolean,
    isDark: Boolean,
    errorMessage: String?,
    infoMessage: String?,
    showBiometricButton: Boolean,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onLogin: (email: String, password: String) -> Unit,
    onForgotPassword: (email: String) -> Unit,
    onCreateAccount: () -> Unit,
    onBiometricUnlock: () -> Unit,
    onClearError: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }
    var passwordError by rememberSaveable { mutableStateOf<String?>(null) }
    var showForgotDialog by rememberSaveable { mutableStateOf(false) }

    val emailFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }
    val errEmailMsg = stringResource(R.string.err_email)
    val errPwdMsg = stringResource(R.string.err_required)
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        runCatching { emailFocus.requestFocus() }
    }

    fun submit() {
        emailError = if (Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) null else errEmailMsg
        passwordError = if (password.isNotEmpty()) null else errPwdMsg
        if (emailError == null && passwordError == null) {
            onLogin(email.trim(), password)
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

        Spacer(Modifier.height(10.dp))
        KrishiNestLogo(height = 46.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.welcome_back),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.onBackground,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.login_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
        )

        Spacer(Modifier.height(16.dp))
        OfflineBanner(visible = !isOnline, modifier = Modifier.padding(bottom = 12.dp))

        if (infoMessage != null) {
            Surface(
                color = colors.primaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            ) {
                Text(
                    text = infoMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        ErrorBanner(message = errorMessage, modifier = Modifier.padding(bottom = 12.dp))

        AppTextField(
            value = email,
            onValueChange = { email = it; emailError = null; onClearError() },
            label = stringResource(R.string.email_label),
            leadingIcon = Icons.Filled.Email,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
            error = emailError,
            onNext = { passwordFocus.requestFocus() },
            modifier = Modifier.focusRequester(emailFocus),
        )
        Spacer(Modifier.height(8.dp))
        AppTextField(
            value = password,
            onValueChange = { password = it; passwordError = null; onClearError() },
            label = stringResource(R.string.password_label),
            leadingIcon = Icons.Filled.Lock,
            imeAction = ImeAction.Done,
            isPassword = true,
            error = passwordError,
            onDone = ::submit,
            modifier = Modifier.focusRequester(passwordFocus),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(
                onClick = { showForgotDialog = true },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(R.string.forgot_password),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        PrimaryButton(
            text = stringResource(R.string.login_button),
            onClick = ::submit,
            loading = loading,
        )

        if (showBiometricButton) {
            Spacer(Modifier.height(12.dp))
            SecondaryOutlinedButton(
                text = stringResource(R.string.unlock_biometric),
                onClick = onBiometricUnlock,
                leadingIcon = Icons.Filled.Fingerprint,
            )
        }

        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.new_here),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            TextButton(
                onClick = onCreateAccount,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(R.string.create_account),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                )
            }
        }
    }

    if (showForgotDialog) {
        var resetEmail by rememberSaveable { mutableStateOf(email) }
        var resetError by rememberSaveable { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            shape = RoundedCornerShape(20.dp),
            title = { Text(stringResource(R.string.forgot_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.forgot_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                    AppTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it; resetError = null },
                        label = stringResource(R.string.email_label),
                        leadingIcon = Icons.Filled.Email,
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done,
                        error = resetError,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (!Patterns.EMAIL_ADDRESS.matcher(resetEmail.trim()).matches()) {
                            resetError = errEmailMsg
                        } else {
                            showForgotDialog = false
                            onForgotPassword(resetEmail.trim())
                        }
                    },
                ) {
                    Text(stringResource(R.string.send_link))
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}
