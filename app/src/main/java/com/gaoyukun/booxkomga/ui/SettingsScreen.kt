package com.gaoyukun.booxkomga.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.gaoyukun.booxkomga.R
import com.gaoyukun.booxkomga.data.AppLanguage

@Composable
fun SettingsScreen(
    primaryBaseUrl: String,
    backupBaseUrl: String,
    username: String,
    password: String,
    language: AppLanguage,
    isSaving: Boolean,
    error: String?,
    success: String?,
    onPrimaryBaseUrlChange: (String) -> Unit,
    onBackupBaseUrlChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onSaveAndReconnect: () -> Unit,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_tab_title),
            style = MaterialTheme.typography.headlineSmall
        )

        OutlinedTextField(
            value = primaryBaseUrl,
            onValueChange = onPrimaryBaseUrlChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(stringResource(R.string.settings_primary_server_label)) }
        )

        OutlinedTextField(
            value = backupBaseUrl,
            onValueChange = onBackupBaseUrlChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(stringResource(R.string.settings_backup_server_label)) }
        )

        OutlinedTextField(
            value = username,
            onValueChange = onUsernameChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(stringResource(R.string.login_username_label)) }
        )

        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(stringResource(R.string.login_password_label)) },
            visualTransformation = PasswordVisualTransformation()
        )

        Text(
            text = stringResource(R.string.settings_language_label),
            style = MaterialTheme.typography.titleMedium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LanguageButton(
                text = stringResource(R.string.language_chinese),
                selected = language == AppLanguage.ZH,
                onClick = { onLanguageChange(AppLanguage.ZH) }
            )
            LanguageButton(
                text = stringResource(R.string.language_english),
                selected = language == AppLanguage.EN,
                onClick = { onLanguageChange(AppLanguage.EN) }
            )
        }

        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
        if (success != null) {
            Text(
                text = success,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSaveAndReconnect,
                enabled = !isSaving
            ) {
                Text(
                    text = if (isSaving) {
                        stringResource(R.string.settings_saving)
                    } else {
                        stringResource(R.string.settings_save_action)
                    }
                )
            }
            OutlinedButton(onClick = onLogout) {
                Text(stringResource(R.string.action_logout))
            }
        }
    }
}

@Composable
private fun LanguageButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    if (selected) {
        Button(onClick = onClick) {
            Text(text)
        }
    } else {
        OutlinedButton(onClick = onClick) {
            Text(text)
        }
    }
}
