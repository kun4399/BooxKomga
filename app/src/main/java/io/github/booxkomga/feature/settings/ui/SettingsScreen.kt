package io.github.booxkomga.feature.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import io.github.booxkomga.R
import io.github.booxkomga.core.data.AppLanguage
import io.github.booxkomga.core.data.SessionStore
import io.github.booxkomga.core.data.UiScaleLevel
import io.github.booxkomga.core.ui.common.InkActionButton
import io.github.booxkomga.core.ui.common.InkStatusText
import io.github.booxkomga.core.ui.common.InkTextField
import io.github.booxkomga.core.ui.common.InkTopBar
import io.github.booxkomga.core.ui.theme.InkTokens

@Composable
fun SettingsScreen(
    primaryBaseUrl: String,
    backupBaseUrl: String,
    username: String,
    password: String,
    language: AppLanguage,
    uiScaleLevel: UiScaleLevel,
    seriesRowsPerPage: Int,
    isSaving: Boolean,
    error: String?,
    success: String?,
    onPrimaryBaseUrlChange: (String) -> Unit,
    onBackupBaseUrlChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onUiScaleLevelChange: (UiScaleLevel) -> Unit,
    onSeriesRowsPerPageChange: (Int) -> Unit,
    onSaveAndReconnect: () -> Unit,
    onLogout: () -> Unit
) {
    var rowsInput by remember(seriesRowsPerPage) { mutableStateOf(seriesRowsPerPage.toString()) }
    val hasInsecureHttpEndpoint = primaryBaseUrl.trim().startsWith("http://", ignoreCase = true) ||
        backupBaseUrl.trim().startsWith("http://", ignoreCase = true)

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
        if (hasInsecureHttpEndpoint) {
            InkStatusText(text = stringResource(R.string.security_http_warning))
        }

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

        Text(
            text = stringResource(R.string.settings_font_size_label),
            style = MaterialTheme.typography.titleMedium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(InkTokens.rowSpacing)
        ) {
            InkActionButton(
                text = stringResource(R.string.font_size_small),
                selected = uiScaleLevel == UiScaleLevel.SMALL,
                onClick = { onUiScaleLevelChange(UiScaleLevel.SMALL) }
            )
            InkActionButton(
                text = stringResource(R.string.font_size_standard),
                selected = uiScaleLevel == UiScaleLevel.STANDARD,
                onClick = { onUiScaleLevelChange(UiScaleLevel.STANDARD) }
            )
            InkActionButton(
                text = stringResource(R.string.font_size_large),
                selected = uiScaleLevel == UiScaleLevel.LARGE,
                onClick = { onUiScaleLevelChange(UiScaleLevel.LARGE) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(InkTokens.rowSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.settings_series_rows_per_page_label),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(
                    R.string.settings_series_rows_per_page_range,
                    SessionStore.MIN_SERIES_ROWS_PER_PAGE,
                    SessionStore.MAX_SERIES_ROWS_PER_PAGE
                ),
                style = MaterialTheme.typography.bodySmall
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(InkTokens.rowSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InkActionButton(
                text = "-",
                onClick = {
                    onSeriesRowsPerPageChange(seriesRowsPerPage - 1)
                    rowsInput = SessionStore.clampSeriesRowsPerPage(seriesRowsPerPage - 1).toString()
                },
                enabled = seriesRowsPerPage > SessionStore.MIN_SERIES_ROWS_PER_PAGE
            )
            InkTextField(
                value = rowsInput,
                onValueChange = { input ->
                    val sanitized = input.filter { it.isDigit() }.take(2)
                    rowsInput = sanitized
                    val parsed = sanitized.toIntOrNull() ?: return@InkTextField
                    when {
                        parsed > SessionStore.MAX_SERIES_ROWS_PER_PAGE -> {
                            onSeriesRowsPerPageChange(SessionStore.MAX_SERIES_ROWS_PER_PAGE)
                            rowsInput = SessionStore.MAX_SERIES_ROWS_PER_PAGE.toString()
                        }

                        parsed >= SessionStore.MIN_SERIES_ROWS_PER_PAGE -> {
                            onSeriesRowsPerPageChange(parsed)
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = InkTokens.minInteractiveSize),
                textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
                placeholder = stringResource(
                    R.string.settings_series_rows_per_page_placeholder,
                    SessionStore.MIN_SERIES_ROWS_PER_PAGE,
                    SessionStore.MAX_SERIES_ROWS_PER_PAGE
                )
            )
            InkActionButton(
                text = "+",
                onClick = {
                    onSeriesRowsPerPageChange(seriesRowsPerPage + 1)
                    rowsInput = SessionStore.clampSeriesRowsPerPage(seriesRowsPerPage + 1).toString()
                },
                enabled = seriesRowsPerPage < SessionStore.MAX_SERIES_ROWS_PER_PAGE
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
