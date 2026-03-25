package com.gaoyukun.booxkomga.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.gaoyukun.booxkomga.R
import com.gaoyukun.booxkomga.data.AppLanguage
import com.gaoyukun.booxkomga.ui.common.InkActionButton
import com.gaoyukun.booxkomga.ui.common.InkStatusText
import com.gaoyukun.booxkomga.ui.common.InkTextField
import com.gaoyukun.booxkomga.ui.common.InkTopBar
import com.gaoyukun.booxkomga.ui.theme.InkTokens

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
            .padding(
                horizontal = InkTokens.screenHorizontalPadding,
                vertical = InkTokens.screenVerticalPadding
            ),
        verticalArrangement = Arrangement.spacedBy(InkTokens.sectionSpacing)
    ) {
        InkTopBar(
            title = stringResource(R.string.settings_tab_title),
            actions = {
                InkActionButton(
                    text = stringResource(R.string.action_logout),
                    onClick = onLogout,
                    selected = true
                )
            }
        )

        Text(
            text = stringResource(R.string.settings_primary_server_label),
            style = MaterialTheme.typography.titleMedium
        )
        InkTextField(
            value = primaryBaseUrl,
            onValueChange = onPrimaryBaseUrlChange,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = stringResource(R.string.settings_backup_server_label),
            style = MaterialTheme.typography.titleMedium
        )
        InkTextField(
            value = backupBaseUrl,
            onValueChange = onBackupBaseUrlChange,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = stringResource(R.string.login_username_label),
            style = MaterialTheme.typography.titleMedium
        )
        InkTextField(
            value = username,
            onValueChange = onUsernameChange,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = stringResource(R.string.login_password_label),
            style = MaterialTheme.typography.titleMedium
        )
        InkTextField(
            value = password,
            onValueChange = onPasswordChange,
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation()
        )

        Text(
            text = stringResource(R.string.settings_language_label),
            style = MaterialTheme.typography.titleMedium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(InkTokens.rowSpacing)
        ) {
            InkActionButton(
                text = stringResource(R.string.language_chinese),
                selected = language == AppLanguage.ZH,
                onClick = { onLanguageChange(AppLanguage.ZH) }
            )
            InkActionButton(
                text = stringResource(R.string.language_english),
                selected = language == AppLanguage.EN,
                onClick = { onLanguageChange(AppLanguage.EN) }
            )
        }

        if (error != null) {
            InkStatusText(text = error)
        }
        if (success != null) {
            InkStatusText(text = success)
        }

        InkActionButton(
            text = if (isSaving) {
                stringResource(R.string.settings_saving)
            } else {
                stringResource(R.string.settings_save_action)
            },
            onClick = onSaveAndReconnect,
            enabled = !isSaving,
            selected = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
