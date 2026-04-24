package com.jumi46.timer

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jumi46.timer.timer.ui.WheelPickerColumn
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WheelPickerKeyboardCommitTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun typedValueIsCommittedWhenKeyboardModeCloses() {
        var value by mutableIntStateOf(59)
        var keyboardActive by mutableStateOf(false)

        composeRule.setContent {
            MaterialTheme {
                WheelPickerColumn(
                    range = 0..59,
                    value = value,
                    onValueChange = { value = it },
                    label = "s",
                    keyboardActive = keyboardActive,
                    onKeyboardToggle = { keyboardActive = it },
                )
            }
        }

        composeRule.runOnIdle { keyboardActive = true }

        val inputNode = composeRule.onNodeWithTag("wheel_input_s")
        inputNode.performTextClearance()
        inputNode.performTextInput("30")

        composeRule.runOnIdle { keyboardActive = false }
        composeRule.waitForIdle()

        composeRule.runOnIdle {
            assertEquals(30, value)
        }
    }
}
