package io.github.booxkomga.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.booxkomga.core.data.UiScaleLevel

@Immutable
internal data class InkTokenValues(
    val dimensionScale: Float,
    val borderScale: Float,
    val minInteractiveSize: Dp,
    val screenHorizontalPadding: Dp,
    val screenVerticalPadding: Dp,
    val sectionSpacing: Dp,
    val rowSpacing: Dp,
    val rowHeight: Dp,
    val cardInnerHorizontalPadding: Dp,
    val cardInnerVerticalPadding: Dp,
    val actionHorizontalPadding: Dp,
    val actionVerticalPadding: Dp,
    val dragThreshold: Dp,
    val selectedBorderWidth: Dp,
    val normalBorderWidth: Dp
)

private val LocalInkTokenValues = staticCompositionLocalOf {
    createInkTokenValues(UiScaleLevel.DEFAULT)
}

internal fun createInkTokenValues(uiScaleLevel: UiScaleLevel): InkTokenValues {
    val dimensionScale = uiScaleLevel.dimensionScale
    val borderScale = uiScaleLevel.borderScale
    return InkTokenValues(
        dimensionScale = dimensionScale,
        borderScale = borderScale,
        minInteractiveSize = (InkTokens.defaultMinInteractiveSize * dimensionScale)
            .coerceAtLeast(InkTokens.defaultMinInteractiveSize),
        screenHorizontalPadding = InkTokens.defaultScreenHorizontalPadding * dimensionScale,
        screenVerticalPadding = InkTokens.defaultScreenVerticalPadding * dimensionScale,
        sectionSpacing = InkTokens.defaultSectionSpacing * dimensionScale,
        rowSpacing = InkTokens.defaultRowSpacing * dimensionScale,
        rowHeight = InkTokens.defaultRowHeight * dimensionScale,
        cardInnerHorizontalPadding = InkTokens.defaultCardInnerHorizontalPadding * dimensionScale,
        cardInnerVerticalPadding = InkTokens.defaultCardInnerVerticalPadding * dimensionScale,
        actionHorizontalPadding = InkTokens.defaultActionHorizontalPadding * dimensionScale,
        actionVerticalPadding = InkTokens.defaultActionVerticalPadding * dimensionScale,
        dragThreshold = InkTokens.defaultDragThreshold * dimensionScale,
        selectedBorderWidth = (InkTokens.defaultSelectedBorderWidth * borderScale)
            .coerceAtLeast(InkTokens.defaultNormalBorderWidth),
        normalBorderWidth = (InkTokens.defaultNormalBorderWidth * borderScale)
            .coerceAtLeast(InkTokens.defaultNormalBorderWidth)
    )
}

@Composable
internal fun ProvideInkTokens(
    uiScaleLevel: UiScaleLevel,
    content: @Composable () -> Unit
) {
    val tokenValues = remember(uiScaleLevel) {
        createInkTokenValues(uiScaleLevel)
    }
    CompositionLocalProvider(
        LocalInkTokenValues provides tokenValues,
        content = content
    )
}

object InkTokens {
    val defaultMinInteractiveSize: Dp = 48.dp
    val defaultScreenHorizontalPadding: Dp = 16.dp
    val defaultScreenVerticalPadding: Dp = 14.dp
    val defaultSectionSpacing: Dp = 10.dp
    val defaultRowSpacing: Dp = 8.dp
    val defaultRowHeight: Dp = 56.dp
    val defaultCardInnerHorizontalPadding: Dp = 12.dp
    val defaultCardInnerVerticalPadding: Dp = 8.dp
    val defaultActionHorizontalPadding: Dp = 12.dp
    val defaultActionVerticalPadding: Dp = 10.dp
    val defaultDragThreshold: Dp = 48.dp
    val defaultSelectedBorderWidth: Dp = 2.dp
    val defaultNormalBorderWidth: Dp = 1.dp

    val screenHorizontalPadding: Dp
        @Composable get() = LocalInkTokenValues.current.screenHorizontalPadding

    val minInteractiveSize: Dp
        @Composable get() = LocalInkTokenValues.current.minInteractiveSize

    val screenVerticalPadding: Dp
        @Composable get() = LocalInkTokenValues.current.screenVerticalPadding

    val sectionSpacing: Dp
        @Composable get() = LocalInkTokenValues.current.sectionSpacing

    val rowSpacing: Dp
        @Composable get() = LocalInkTokenValues.current.rowSpacing

    val rowHeight: Dp
        @Composable get() = LocalInkTokenValues.current.rowHeight

    val cardInnerHorizontalPadding: Dp
        @Composable get() = LocalInkTokenValues.current.cardInnerHorizontalPadding

    val cardInnerVerticalPadding: Dp
        @Composable get() = LocalInkTokenValues.current.cardInnerVerticalPadding

    val actionHorizontalPadding: Dp
        @Composable get() = LocalInkTokenValues.current.actionHorizontalPadding

    val actionVerticalPadding: Dp
        @Composable get() = LocalInkTokenValues.current.actionVerticalPadding

    val dragThreshold: Dp
        @Composable get() = LocalInkTokenValues.current.dragThreshold

    val selectedBorderWidth: Dp
        @Composable get() = LocalInkTokenValues.current.selectedBorderWidth

    val normalBorderWidth: Dp
        @Composable get() = LocalInkTokenValues.current.normalBorderWidth

    val currentDimensionScale: Float
        @Composable get() = LocalInkTokenValues.current.dimensionScale

    val currentBorderScale: Float
        @Composable get() = LocalInkTokenValues.current.borderScale

    @Composable
    fun scaled(value: Dp): Dp {
        return value * currentDimensionScale
    }

    @Composable
    fun scaledBorder(value: Dp): Dp {
        return (value * currentBorderScale).coerceAtLeast(defaultNormalBorderWidth)
    }
}
