package com.krishinest_ai.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.theme.Emerald50
import com.krishinest_ai.ui.theme.Emerald100
import com.krishinest_ai.ui.theme.Emerald800
import com.krishinest_ai.ui.theme.Emerald900
import com.krishinest_ai.ui.theme.ErrorRed
import com.krishinest_ai.ui.theme.InkSoft

@Composable
fun RegisterForm(
    name: String,
    onNameChange: (String) -> Unit,
    nameError: String?,
    email: String,
    onEmailChange: (String) -> Unit,
    emailError: String?,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordError: String?,
    selectedRole: String,
    onRoleChange: (String) -> Unit,
    errorMessage: String?,
    loading: Boolean,
    onSubmit: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = stringResource(R.string.create_account_title),
            style = MaterialTheme.typography.headlineSmall,
            color = Emerald900,
        )
        Text(
            text = stringResource(R.string.create_account_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = InkSoft,
        )
        AppTextField(
            value = name,
            onValueChange = onNameChange,
            label = stringResource(R.string.name_label),
            leadingIcon = Icons.Filled.Person,
            error = nameError,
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
        Text(
            text = stringResource(R.string.choose_role),
            style = MaterialTheme.typography.titleSmall,
            color = Emerald900,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RoleCard(
                title = stringResource(R.string.farmer_role),
                description = stringResource(R.string.farmer_role_hint),
                icon = Icons.Filled.Person,
                selected = selectedRole == "Farmer",
                onClick = { onRoleChange("Farmer") },
                modifier = Modifier.weight(1f),
            )
            RoleCard(
                title = stringResource(R.string.nursery_role),
                description = stringResource(R.string.nursery_role_hint),
                icon = Icons.Filled.Store,
                selected = selectedRole == "Nursery",
                onClick = { onRoleChange("Nursery") },
                modifier = Modifier.weight(1f),
            )
        }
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
        PrimaryButton(
            text = stringResource(R.string.create_account_button),
            onClick = onSubmit,
            loading = loading,
        )
    }
}

@Composable
private fun RoleCard(
    title: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (selected) Emerald800 else Emerald100),
        colors = CardDefaults.cardColors(containerColor = if (selected) Emerald50 else Color.White),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Emerald800,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Emerald900,
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = InkSoft,
            )
        }
    }
}
