package com.krishinest_ai.ui.auth

import android.util.Patterns
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.krishinest_ai.R
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.theme.Canvas
import com.krishinest_ai.ui.theme.Emerald50
import com.krishinest_ai.ui.theme.Emerald100
import com.krishinest_ai.ui.theme.Emerald800
import com.krishinest_ai.ui.theme.Emerald900
import com.krishinest_ai.ui.theme.ErrorRed
import com.krishinest_ai.ui.theme.InkSoft

@Composable
fun LoginScreen(
    loading: Boolean = false,
    skeletonLoading: Boolean = false,
    errorMessage: String? = null,
    onLogin: (email: String, password: String) -> Unit,
    onRegister: (name: String, email: String, password: String, role: String) -> Unit,
    onGoogleSignIn: () -> Unit,
    onForgotPassword: () -> Unit,
) {
    var isCreatingAccount by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var selectedRole by rememberSaveable { mutableStateOf("Farmer") }
    var nameError by rememberSaveable { mutableStateOf<String?>(null) }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }
    var passwordError by rememberSaveable { mutableStateOf<String?>(null) }

    fun submit() {
        nameError = if (!isCreatingAccount || name.trim().length >= 2) null else "Enter your name"
        emailError = if (Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            null
        } else {
            "Enter a valid email address"
        }
        passwordError = if (password.length >= 8) null else "Password must be at least 8 characters"
        if (nameError == null && emailError == null && passwordError == null) {
            if (isCreatingAccount) {
                onRegister(name.trim(), email.trim(), password, selectedRole)
            } else {
                onLogin(email.trim(), password)
            }
        }
    }

    if (skeletonLoading) {
        LoginSkeleton()
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Canvas)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(6.dp))
        BrandLogo()
        Text(
            text = stringResource(R.string.login_brand_caption),
            style = MaterialTheme.typography.bodyMedium,
            color = InkSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 22.dp),
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Emerald50, RoundedCornerShape(16.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AuthModeButton(
                        text = stringResource(R.string.sign_in_tab),
                        selected = !isCreatingAccount,
                        onClick = { isCreatingAccount = false },
                        modifier = Modifier.weight(1f),
                    )
                    AuthModeButton(
                        text = stringResource(R.string.create_account_tab),
                        selected = isCreatingAccount,
                        onClick = { isCreatingAccount = true },
                        modifier = Modifier.weight(1f),
                    )
                }

                if (isCreatingAccount) {
                    RegisterForm(
                        name = name,
                        onNameChange = { name = it; nameError = null },
                        nameError = nameError,
                        email = email,
                        onEmailChange = { email = it; emailError = null },
                        emailError = emailError,
                        password = password,
                        onPasswordChange = { password = it; passwordError = null },
                        passwordError = passwordError,
                        selectedRole = selectedRole,
                        onRoleChange = { selectedRole = it },
                        errorMessage = errorMessage,
                        loading = loading,
                        onSubmit = ::submit,
                    )
                } else {
                    SignInForm(
                        email = email,
                        onEmailChange = { email = it; emailError = null },
                        emailError = emailError,
                        password = password,
                        onPasswordChange = { password = it; passwordError = null },
                        passwordError = passwordError,
                        errorMessage = errorMessage,
                        loading = loading,
                        onForgotPassword = onForgotPassword,
                        onSubmit = ::submit,
                        onGoogleSignIn = onGoogleSignIn,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    if (isCreatingAccount) R.string.already_have_account else R.string.new_to_krishinest,
                ),
                color = InkSoft,
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(
                onClick = { isCreatingAccount = !isCreatingAccount },
                modifier = Modifier.height(48.dp),
            ) {
                Text(
                    text = stringResource(
                        if (isCreatingAccount) R.string.sign_in_tab else R.string.create_account,
                    ),
                    color = Emerald800,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        Text(
            text = stringResource(R.string.login_footer),
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 10.dp),
            style = MaterialTheme.typography.labelMedium,
            color = InkSoft,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SignInForm(
    email: String,
    onEmailChange: (String) -> Unit,
    emailError: String?,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordError: String?,
    errorMessage: String?,
    loading: Boolean,
    onForgotPassword: () -> Unit,
    onSubmit: () -> Unit,
    onGoogleSignIn: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = stringResource(R.string.welcome_back),
            style = MaterialTheme.typography.headlineSmall,
            color = Emerald900,
        )
        Text(
            text = stringResource(R.string.login_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = InkSoft,
        )
        AppTextField(
            value = email,
            onValueChange = onEmailChange,
            label = stringResource(R.string.email_label),
            leadingIcon = Icons.Filled.Email,
            keyboardType = KeyboardType.Email,
            error = emailError,
        )
        AppTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.password_label),
            leadingIcon = Icons.Filled.Lock,
            imeAction = ImeAction.Done,
            isPassword = true,
            error = passwordError,
            onDone = onSubmit,
        )
        TextButton(onClick = onForgotPassword, modifier = Modifier.align(Alignment.End)) {
            Text(
                text = stringResource(R.string.forgot_password),
                color = Emerald800,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        if (errorMessage != null) {
            Surface(color = ErrorRed.copy(alpha = 0.08f), shape = RoundedCornerShape(12.dp)) {
                Text(
                    text = errorMessage,
                    color = ErrorRed,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
            }
        }
        PrimaryButton(
            text = stringResource(R.string.sign_in_button),
            onClick = onSubmit,
            loading = loading,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = Emerald100)
            Text(
                text = stringResource(R.string.or_continue_with),
                style = MaterialTheme.typography.labelMedium,
                color = InkSoft,
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = Emerald100)
        }
        OutlinedButton(
            onClick = onGoogleSignIn,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Emerald100),
        ) {
            Text("G", color = Color(0xFF4285F4), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.google_sign_in),
                color = Emerald900,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun BrandLogo() {
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                settings.javaScriptEnabled = false
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                loadDataWithBaseURL(
                    "file:///android_asset/",
                    "<html><head><meta name='viewport' content='width=device-width, initial-scale=1'></head>" +
                        "<body style='margin:0;background:transparent;overflow:hidden'>" +
                        "<img alt='KrishiNest AI' src='Logo.svg' style='display:block;width:100%;height:auto'/>" +
                        "</body></html>",
                    "text/html",
                    "UTF-8",
                    null,
                )
            }
        },
        modifier = Modifier.width(176.dp).height(54.dp),
    )
}

@Composable
private fun AuthModeButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Emerald800 else Color.Transparent,
            contentColor = if (selected) Color.White else Emerald800,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}
