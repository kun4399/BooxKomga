package io.github.booxkomga.core.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.booxkomga.R
import io.github.booxkomga.core.ui.theme.InkTokens

@Composable
fun InkTopBar(
    title: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(InkTokens.rowSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f)
        )
        actions()
    }
}

@Composable
fun InkActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true
) {
    val borderWidth = if (selected) InkTokens.selectedBorderWidth else InkTokens.normalBorderWidth
    val borderColor = when {
        !enabled -> MaterialTheme.colorScheme.outline
        selected -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.outline
    }
    val sizedModifier = modifier.sizeIn(
        minWidth = InkTokens.minInteractiveSize,
        minHeight = InkTokens.minInteractiveSize
    )

    Surface(
        modifier = if (enabled) sizedModifier.inklessClickable(onClick) else sizedModifier,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(borderWidth, borderColor),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.padding(
                horizontal = InkTokens.actionHorizontalPadding,
                vertical = InkTokens.actionVerticalPadding
            ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun InkBooleanToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trueText: String = stringResource(R.string.toggle_on),
    falseText: String = stringResource(R.string.toggle_off)
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(InkTokens.rowSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        InkActionButton(
            text = falseText,
            onClick = {
                if (checked) {
                    onCheckedChange(false)
                }
            },
            selected = !checked,
            enabled = enabled
        )
        InkActionButton(
            text = trueText,
            onClick = {
                if (!checked) {
                    onCheckedChange(true)
                }
            },
            selected = checked,
            enabled = enabled
        )
    }
}

@Composable
fun InkCardRow(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderWidth = if (selected) InkTokens.selectedBorderWidth else InkTokens.normalBorderWidth
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.outline
    }
    val clickableModifier = if (onClick != null) {
        modifier.inklessClickable(onClick)
    } else {
        modifier
    }

    Surface(
        modifier = clickableModifier.fillMaxWidth(),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = InkTokens.cardInnerHorizontalPadding,
                    vertical = InkTokens.cardInnerVerticalPadding
                ),
            verticalArrangement = Arrangement.spacedBy(InkTokens.scaled(4.dp)),
            content = content
        )
    }
}

@Composable
fun InkLinearListRow(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    drawTopDivider: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val clickableModifier = if (onClick != null) {
        modifier.inklessClickable(onClick)
    } else {
        modifier
    }
    val dividerColor = MaterialTheme.colorScheme.outline
    val dividerWidthPx = with(LocalDensity.current) { InkTokens.normalBorderWidth.toPx() }

    Row(
        modifier = clickableModifier
            .fillMaxSize()
            .drawBehind {
                val stroke = Stroke(width = dividerWidthPx)
                if (drawTopDivider) {
                    drawLine(
                        color = dividerColor,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = stroke.width
                    )
                }
                drawLine(
                    color = dividerColor,
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = stroke.width
                )
            }
            .padding(horizontal = InkTokens.cardInnerHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(InkTokens.scaled(8.dp)),
        content = content
    )
}

@Composable
fun InkStatusText(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = modifier
    )
}

@Composable
fun InkPageIndicator(
    currentPage: Int,
    totalPages: Int,
    modifier: Modifier = Modifier,
    showHint: Boolean = true
) {
    if (totalPages <= 0) return

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(InkTokens.scaled(2.dp))
    ) {
        Text(
            text = stringResource(
                R.string.page_indicator,
                currentPage.coerceAtLeast(1),
                totalPages.coerceAtLeast(1)
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (showHint) {
            Text(
                text = stringResource(R.string.page_turn_hint_vertical),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun InkTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    enabled: Boolean = true,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    Surface(
        modifier = modifier,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(InkTokens.normalBorderWidth, MaterialTheme.colorScheme.outline),
        color = MaterialTheme.colorScheme.surface
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = InkTokens.scaled(10.dp),
                    vertical = InkTokens.scaled(8.dp)
                ),
            singleLine = singleLine,
            enabled = enabled,
            textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
            visualTransformation = visualTransformation,
            decorationBox = { innerTextField ->
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = textStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                innerTextField()
            }
        )
    }
}
