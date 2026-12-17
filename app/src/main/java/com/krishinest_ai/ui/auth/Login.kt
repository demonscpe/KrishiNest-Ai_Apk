package com.krishinest_ai.ui.auth

import android.util.Patterns
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.GrowLoader
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.theme.Canvas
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
    onForgotPassword: () -> Unit,
    onRegister: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }
    var passwordError by rememberSaveable { mutableStateOf<String?>(null) }

    fun submit() {
        emailError = if (Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            null
        } else {
            "Enter a valid email address"
        }
        passwordError = if (password.length >= 8) {
            null
        } else {
            "Password must be at least 8 characters"
        }
        if (emailError == null && passwordError == null) onLogin(email.trim(), password)
    }

    if (skeletonLoading) {
        LoginSkeleton()
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Canvas)
                .imePadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(294.dp)
                    .background(
                        brush = Brush.linearGradient(listOf(Emerald900, Emerald800, Color(0xFF176B43))),
                        shape = RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp),
                    )
                    .statusBarsPadding(),
                contentAlignment = Alignment.BottomStart,
            ) {
                Column(
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GrowLoader(size = 44.dp)
                        Column(modifier = Modifier.padding(start = 12.dp)) {
                            Text(
                                text = stringResource(R.string.brand_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                            )
                            Text(
                                text = stringResource(R.string.login_brand_caption),
                                style = MaterialTheme.typography.labelMedium,
                                color = Emerald100,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.welcome_back),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.login_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Emerald100,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.sign_in_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.sign_in_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSoft,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        AppTextField(
                            value = email,
                            onValueChange = { email = it; emailError = null },
                            label = stringResource(R.string.email_label),
                            leadingIcon = Icons.Filled.Email,
                            keyboardType = KeyboardType.Email,
                            error = emailError,
                        )
                        AppTextField(
                            value = password,
                            onValueChange = { password = it; passwordError = null },
                            label = stringResource(R.string.password_label),
                            leadingIcon = Icons.Filled.Lock,
                            imeAction = ImeAction.Done,
                            isPassword = true,
                            error = passwordError,
                            onDone = ::submit,
                        )
                        if (errorMessage != null) {
                            Surface(
                                color = ErrorRed.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(
                                    text = errorMessage,
                                    color = ErrorRed,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                )
                            }
                        }
                        TextButton(
                            onClick = onForgotPassword,
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text(
                                text = stringResource(R.string.forgot_password),
                                color = Emerald800,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        PrimaryButton(
                            text = stringResource(R.string.sign_in_button),
                            onClick = ::submit,
                            loading = loading,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.new_to_krishinest),
                        color = InkSoft,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = onRegister) {
                        Text(
                            text = stringResource(R.string.create_account),
                            color = Emerald800,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.login_footer),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSoft,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
