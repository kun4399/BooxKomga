package io.github.booxkomga.feature.auth.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.github.booxkomga.R
import io.github.booxkomga.core.ui.common.InkActionButton
import io.github.booxkomga.core.ui.common.InkStatusText
import io.github.booxkomga.core.ui.common.InkTextField
import io.github.booxkomga.core.ui.theme.InkTokens

@Composable
fun LoginScreen(
    baseUrl: String,
    username: String,
    password: String,
    isLoggingIn: Boolean,
    error: String?,
    onBaseUrlChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLoginClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = InkTokens.scaled(20.dp),
                vertical = InkTokens.scaled(24.dp)
            ),
        verticalArrangement = Arrangement.spacedBy(InkTokens.scaled(16.dp))
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall
        )
        InkStatusText(
            text = stringResource(R.string.login_subtitle),
            modifier = Modifier.widthIn(max = InkTokens.scaled(720.dp))
        )

        Text(
            text = stringResource(R.string.login_server_url_label),
            style = MaterialTheme.typography.titleMedium
        )
        InkTextField(
            value = baseUrl,
            onValueChange = onBaseUrlChange,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = InkTokens.scaled(720.dp)),
            placeholder = stringResource(R.string.login_server_url_placeholder)
        )
        if (baseUrl.trim().startsWith("http://", ignoreCase = true)) {
            InkStatusText(text = stringResource(R.string.security_http_warning))
        }

        Text(
            text = stringResource(R.string.login_username_label),
            style = MaterialTheme.typography.titleMedium
        )
        InkTextField(
            value = username,
            onValueChange = onUsernameChange,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = InkTokens.scaled(720.dp))
        )

        Text(
            text = stringResource(R.string.login_password_label),
            style = MaterialTheme.typography.titleMedium
        )
        InkTextField(
            value = password,
            onValueChange = onPasswordChange,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = InkTokens.scaled(720.dp)),
            visualTransformation = PasswordVisualTransformation()
        )

        if (error != null) {
            InkStatusText(text = error)
        }

        InkActionButton(
            text = if (isLoggingIn) {
                stringResource(R.string.login_connecting)
            } else {
                stringResource(R.string.login_connect)
            },
            onClick = onLoginClick,
            enabled = !isLoggingIn,
            selected = true,
            modifier = Modifier.widthIn(min = InkTokens.scaled(180.dp))
        )
    }
}
