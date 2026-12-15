package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.domain.bst.BstEngine
import com.example.domain.bst.TraversalOrder
import com.example.ui.screens.MapSandboxScreen
import com.example.ui.theme.XazinaLabirintiTheme
import com.example.ui.viewmodel.SandboxUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Xazina Labirinti", appName)
    }

    @Test
    fun `sandbox screen supports insert and traversal interactions`() {
        composeTestRule.setContent {
            XazinaLabirintiTheme {
                var state by remember { mutableStateOf(SandboxUiState()) }
                MapSandboxScreen(
                    state = state,
                    hapticsEnabled = false,
                    isAuthenticated = false,
                    onInputChanged = { text -> state = state.copy(inputText = text) },
                    onInsertClick = {
                        val v = state.inputText.toInt()
                        val res = BstEngine.insert(state.root, v)
                        state = state.copy(
                            root = res.root,
                            layout = BstEngine.computeLayout(res.root),
                            inputText = "",
                            statusMessage = res.steps.last().descriptionUz
                        )
                    },
                    onSearchClick = {
                        val v = state.inputText.toInt()
                        val res = BstEngine.search(state.root, v)
                        state = state.copy(statusMessage = res.steps.last().descriptionUz)
                    },
                    onTraversalClick = { order ->
                        val res = BstEngine.traverse(state.root, order)
                        state = state.copy(
                            activeTraversalOrder = order,
                            visitedSequence = res.visitedOrder,
                            statusMessage = "${order.labelUz} bajarildi"
                        )
                    },
                    onTogglePlayPause = {},
                    onStepForward = {},
                    onStepBackward = {},
                    onIslandTapped = {},
                    onDismissInspector = {},
                    onLoadPreset = {},
                    onRandomTree = {},
                    onAddManyNodes = {},
                    onClearTree = {},
                    onSaveTree = {},
                    onClearSaveFeedback = {},
                    onOpenAiPage = {},
                    onNavigateProfile = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("treasure_map_canvas").assertIsDisplayed()

        // Insert 35
        composeTestRule.onNodeWithTag("node_value_input").performTextInput("35")
        composeTestRule.onNodeWithTag("insert_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("status_message_text").assertTextContains("35", substring = true)

        // Run Inorder traversal
        composeTestRule.onNodeWithTag("inorder_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("traversal_result_strip").assertTextContains("16 → 28 → 35 → 42", substring = true)
    }
}
