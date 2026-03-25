package io.github.booxkomga.core.ui.common

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.unit.dp
import io.github.booxkomga.core.ui.theme.BooxKomgaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PagedVerticalListTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun swipeUpDown_changesPage_and_resetKeyResetsPage() {
        var resetKey by mutableStateOf("first")
        var clickedTitle by mutableStateOf("")
        val items = (1..9).map { "Item $it" }

        composeRule.setContent {
            BooxKomgaTheme {
                PagedVerticalList(
                    items = items,
                    resetKey = resetKey,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                    config = PageTurnConfig(
                        rowHeightDp = 60.dp,
                        rowSpacingDp = 0.dp,
                        dragThresholdDp = 12.dp
                    ),
                    testTag = "paged_test"
                ) { item ->
                    InkCardRow(
                        modifier = Modifier.fillMaxSize(),
                        onClick = { clickedTitle = item }
                    ) {
                        Text(text = item)
                    }
                }
            }
        }

        composeRule.onNodeWithTag("paged_test_progress").assertIsDisplayed()
        composeRule.onNodeWithText("Item 1").assertIsDisplayed()

        composeRule.onNodeWithText("Item 1").performClick()
        composeRule.runOnIdle {
            assertEquals("Item 1", clickedTitle)
        }

        composeRule.onNodeWithTag("paged_test").performTouchInput { swipeUp() }
        composeRule.onNodeWithText("Item 5").assertIsDisplayed()
        composeRule.onNodeWithText("Item 5").performClick()
        composeRule.runOnIdle {
            assertEquals("Item 5", clickedTitle)
        }

        composeRule.onNodeWithTag("paged_test").performTouchInput { swipeDown() }
        composeRule.onNodeWithText("Item 1").assertIsDisplayed()

        composeRule.runOnIdle {
            resetKey = "second"
        }
        composeRule.onNodeWithText("Item 1").assertIsDisplayed()
    }

    @Test
    fun fixedRowsPerPage_usesConfiguredPageSizeAndShowsSecondPageItems() {
        var listState: PagedListState? = null
        val items = (1..12).map { "Item $it" }

        composeRule.setContent {
            BooxKomgaTheme {
                PagedVerticalList(
                    items = items,
                    resetKey = "fixed_rows",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    config = PageTurnConfig(
                        rowSpacingDp = 0.dp,
                        dragThresholdDp = 12.dp,
                        rowsPerPage = 10,
                        fillRemainingRows = true,
                        listToProgressSpacingDp = 0.dp
                    ),
                    testTag = "paged_fixed_rows",
                    onStateChange = { state -> listState = state }
                ) { item ->
                    InkCardRow(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(text = item)
                    }
                }
            }
        }

        composeRule.onNodeWithTag("paged_fixed_rows_progress").assertIsDisplayed()
        composeRule.onNodeWithText("Item 10").assertIsDisplayed()
        composeRule.onAllNodesWithText("Item 11").assertCountEquals(0)
        composeRule.runOnIdle {
            assertEquals(10, listState?.pageSize)
        }

        composeRule.onNodeWithTag("paged_fixed_rows").performTouchInput { swipeUp() }
        composeRule.onNodeWithText("Item 11").assertIsDisplayed()
        composeRule.onNodeWithText("Item 12").assertIsDisplayed()
    }
}
