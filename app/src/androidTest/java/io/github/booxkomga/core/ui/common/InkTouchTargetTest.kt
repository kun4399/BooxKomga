package io.github.booxkomga.core.ui.common

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.booxkomga.app.LibraryContentMode
import io.github.booxkomga.core.data.LibraryItem
import io.github.booxkomga.core.data.UiScaleLevel
import io.github.booxkomga.core.ui.theme.BooxKomgaTheme
import io.github.booxkomga.feature.library.ui.LibraryScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class InkTouchTargetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun inkActionButton_meetsMinimumTouchTargetAcrossScales() {
        var uiScaleLevel by mutableStateOf(UiScaleLevel.SMALL)

        composeRule.setContent {
            BooxKomgaTheme(uiScaleLevel = uiScaleLevel) {
                InkActionButton(
                    text = "+",
                    onClick = {},
                    modifier = Modifier.testTag("scale_button")
                )
            }
        }

        composeRule.onNodeWithTag("scale_button")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        val smallBounds = composeRule.onNodeWithTag("scale_button").fetchSemanticsNode().size

        composeRule.runOnIdle {
            uiScaleLevel = UiScaleLevel.STANDARD
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scale_button")
            .assertWidthIsAtLeast(51.dp)
            .assertHeightIsAtLeast(51.dp)
        val standardBounds = composeRule.onNodeWithTag("scale_button").fetchSemanticsNode().size

        composeRule.runOnIdle {
            uiScaleLevel = UiScaleLevel.LARGE
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scale_button")
            .assertWidthIsAtLeast(56.dp)
            .assertHeightIsAtLeast(56.dp)
        val largeBounds = composeRule.onNodeWithTag("scale_button").fetchSemanticsNode().size

        assertTrue(standardBounds.width > smallBounds.width)
        assertTrue(standardBounds.height > smallBounds.height)
        assertTrue(largeBounds.width > standardBounds.width)
        assertTrue(largeBounds.height > standardBounds.height)
    }

    @Test
    fun libraryContentModeButton_meetsMinimumTouchTargetAtSmallScale() {
        composeRule.setContent {
            BooxKomgaTheme(uiScaleLevel = UiScaleLevel.SMALL) {
                LibraryScreen(
                    libraries = listOf(LibraryItem(id = "lib", name = "Library")),
                    selectedLibraryId = "lib",
                    contentMode = LibraryContentMode.ALL_SERIES,
                    series = emptyList(),
                    books = emptyList(),
                    seriesRowsPerPage = 10,
                    isLoadingLibraries = false,
                    isLoadingContent = false,
                    error = null,
                    onSelectLibrary = {},
                    onSelectMode = {},
                    onOpenSeries = {},
                    onOpenBook = {},
                    onRefresh = {},
                    onLogout = {}
                )
            }
        }

        composeRule.onNodeWithTag("library_mode_all_series_button")
            .assertHeightIsAtLeast(48.dp)
    }
}
