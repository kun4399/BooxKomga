package com.gaoyukun.booxkomga.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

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
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "BOOX Komga",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "Minimal grayscale client for e-ink devices.",
            style = MaterialTheme.typography.bodyMedium
        )

        OutlinedTextField(
            value = baseUrl,
            onValueChange = onBaseUrlChange,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            singleLine = true,
            label = { Text("Server URL") },
            placeholder = { Text("http://192.168.1.8:25600/") }
        )

        OutlinedTextField(
            value = username,
            onValueChange = onUsernameChange,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            singleLine = true,
            label = { Text("Username") }
        )

        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            singleLine = true,
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation()
        )

        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        Button(
            onClick = onLoginClick,
            enabled = !isLoggingIn,
            modifier = Modifier.widthIn(min = 180.dp)
        ) {
            Text(if (isLoggingIn) "Connecting..." else "Connect")
        }
    }
}

