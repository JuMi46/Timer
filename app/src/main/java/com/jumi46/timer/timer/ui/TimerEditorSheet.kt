package com.jumi46.timer.timer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jumi46.timer.settings.SettingsViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.saveable.rememberSaveable

/**
 * Full-screen bottom sheet for creating a new timer.
 * Three wheel columns (H / M / S) with keyboard-toggle per column.
 * When any keyboard mode is active, the other wheels are visually dimmed.
 * Below the wheels: label, link, linkText fields.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerEditorSheet(
    initialHours: Int = 0,
    initialMinutes: Int = 5,
    initialSeconds: Int = 0,
    onConfirm: (hours: Int, minutes: Int, seconds: Int, label: String, link: String, linkText: String) -> Unit,
    onDismiss: () -> Unit,
    settingsViewModel: SettingsViewModel = viewModel(),
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()

    var hours   by rememberSaveable { mutableStateOf(initialHours) }
    var minutes by rememberSaveable { mutableStateOf(initialMinutes) }
    var seconds by rememberSaveable { mutableStateOf(initialSeconds) }
    var label   by remember { mutableStateOf("") }
    var link    by remember { mutableStateOf("") }
    var linkText by remember(settings.linkButtonText) { mutableStateOf(settings.linkButtonText) }

    // Only one column can be in keyboard mode at a time
    var keyboardColumn by remember { mutableStateOf<String?>(null) } // "h" | "m" | "s" | null
    var isSwitchingColumn by remember { mutableStateOf(false) }

    // Helper to request keyboard focus for a column
    fun requestKeyboardFocus(column: String) {
        isSwitchingColumn = true
        keyboardColumn = column
    }

    fun clearSwitchingColumn() {
        isSwitchingColumn = false
    }
    val focusManager = LocalFocusManager.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    if (keyboardColumn != null) {
                        focusManager.clearFocus(force = true)
                        keyboardColumn = null
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text("New Timer", style = MaterialTheme.typography.titleLarge)

            // Wheel row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                val otherAlpha = if (keyboardColumn != null) 0.3f else 1f

                Box(modifier = Modifier.alpha(if (keyboardColumn == "h") 1f else otherAlpha)) {
                    WheelPickerColumn(
                        range = 0..24,
                        value = hours,
                        onValueChange = {
                            println("[DEBUG] hours changed to $it")
                            hours = it
                        },
                        label = "h",
                        keyboardActive = keyboardColumn == "h",
                        onKeyboardToggle = { keyboardColumn = if (it) "h" else null },
                        requestKeyboardFocus = { requestKeyboardFocus("h") },
                        isSwitchingColumn = isSwitchingColumn,
                        clearSwitchingColumn = ::clearSwitchingColumn,
                    )
                }

                Text(":", style = MaterialTheme.typography.headlineMedium)

                Box(modifier = Modifier.alpha(if (keyboardColumn == "m") 1f else otherAlpha)) {
                    WheelPickerColumn(
                        range = 0..59,
                        value = minutes,
                        onValueChange = {
                            println("[DEBUG] minutes changed to $it")
                            minutes = it
                        },
                        label = "m",
                        keyboardActive = keyboardColumn == "m",
                        onKeyboardToggle = { keyboardColumn = if (it) "m" else null },
                        requestKeyboardFocus = { requestKeyboardFocus("m") },
                        isSwitchingColumn = isSwitchingColumn,
                        clearSwitchingColumn = ::clearSwitchingColumn,
                    )
                }

                Text(":", style = MaterialTheme.typography.headlineMedium)

                Box(modifier = Modifier.alpha(if (keyboardColumn == "s") 1f else otherAlpha)) {
                    WheelPickerColumn(
                        range = 0..59,
                        value = seconds,
                        onValueChange = {
                            println("[DEBUG] seconds changed to $it")
                            seconds = it
                        },
                        label = "s",
                        keyboardActive = keyboardColumn == "s",
                        onKeyboardToggle = { keyboardColumn = if (it) "s" else null },
                        requestKeyboardFocus = { requestKeyboardFocus("s") },
                        isSwitchingColumn = isSwitchingColumn,
                        clearSwitchingColumn = ::clearSwitchingColumn,
                    )
                }
            }

            HorizontalDivider()

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Label (optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )

            OutlinedTextField(
                value = link,
                onValueChange = { link = it },
                label = { Text("Link URL (optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )

            OutlinedTextField(
                value = linkText,
                onValueChange = { linkText = it },
                label = { Text("Link button text") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onConfirm(hours, minutes, seconds, label, link, linkText)
                        // Do not call onDismiss() here; let parent handle sheet dismissal after timer creation
                    },
                    modifier = Modifier.weight(1f),
                    enabled = hours + minutes + seconds > 0,
                ) {
                    Text("Start")
                }
            }
        }
    }
}
