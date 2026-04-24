package com.jumi46.timer.timer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import androidx.compose.ui.text.input.TextFieldValue

/**
 * A scrollable wheel picker column.
 * Tapping the center (selected) value switches to inline keyboard entry mode;
 * the wheel blurs while editing.
 */
@Composable
fun WheelPickerColumn(
    range: IntRange,
    value: Int,
    onValueChange: (Int) -> Unit,
    label: String = "",
    keyboardActive: Boolean = false,
    onKeyboardToggle: (Boolean) -> Unit = {},
    requestKeyboardFocus: (() -> Unit)? = null,
    isSwitchingColumn: Boolean = false,
    clearSwitchingColumn: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val items = range.toList()
    val cycleSize = items.size
    val visibleCount = 5
    val virtualListSize = cycleSize * 5
    val centerOffset = visibleCount / 2
    val valueIndex = items.indexOf(value).coerceAtLeast(0)
    val base = (virtualListSize / 2) - ((virtualListSize / 2) % cycleSize)
    val initialScrollIndex = (base + valueIndex - centerOffset).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialScrollIndex)

    // Force scroll to correct value on first composition
    var didInitialScroll by remember { mutableStateOf(false) }
    LaunchedEffect(listState, value) {
        if (!didInitialScroll) {
            val idx = items.indexOf(value)
            if (idx >= 0) {
                val currentCenter = listState.firstVisibleItemIndex + centerOffset
                val blockStart = currentCenter - (currentCenter % cycleSize)
                var targetCenter = blockStart + idx
                if (targetCenter < centerOffset) targetCenter += cycleSize
                val targetIndex = (targetCenter - centerOffset).coerceAtLeast(0)
                listState.scrollToItem(targetIndex)
            }
            didInitialScroll = true
        }
    }
    val snapBehavior = rememberSnapFlingBehavior(listState)
    val itemHeightDp = 48.dp
    var syncingScrollToValue by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Update value when scroll settles
    val currentFirstVisible by remember { derivedStateOf { listState.firstVisibleItemIndex } }
    val currentCenterValue by remember(currentFirstVisible, cycleSize) {
        derivedStateOf { items[(currentFirstVisible + centerOffset) % cycleSize] }
    }

    // Always update value when center value changes and is different from current value
    LaunchedEffect(currentCenterValue) {
        if (!keyboardActive && currentCenterValue != value) {
            onValueChange(currentCenterValue)
        }
    }

    // Sync scroll when value changes externally
    LaunchedEffect(value, keyboardActive, syncingScrollToValue) {
        if (!keyboardActive && !syncingScrollToValue) {
            val idx = items.indexOf(value)
            if (idx >= 0) {
                syncingScrollToValue = true
                val currentCenter = listState.firstVisibleItemIndex + centerOffset
                val blockStart = currentCenter - (currentCenter % cycleSize)
                var targetCenter = blockStart + idx
                if (targetCenter < centerOffset) targetCenter += cycleSize
                listState.scrollToItem((targetCenter - centerOffset).coerceAtLeast(0))
                // Keep settle callbacks paused for one frame after programmatic sync.
                withFrameNanos { }
                syncingScrollToValue = false
            }
        }
    }

    var keyboardField by remember(value, keyboardActive) {
        mutableStateOf(TextFieldValue("%02d".format(value), selection = TextRange(0, 2)))
    }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var fieldHadFocus by remember(keyboardActive) { mutableStateOf(false) }
    val thisColumn = label

    fun commitKeyboardValue() {
        val parsed = keyboardField.text.toIntOrNull()
        val committed = (parsed ?: value).coerceIn(range.first, range.last)

        // Block settle callbacks immediately so stale center values cannot win the race.
        syncingScrollToValue = true
        if (committed != value) onValueChange(committed)
        keyboardField = TextFieldValue("%02d".format(committed), selection = TextRange(0, 2))

        val idx = items.indexOf(committed)
        if (idx >= 0) {
            scope.launch {
                val currentCenter = listState.firstVisibleItemIndex + centerOffset
                val blockStart = currentCenter - (currentCenter % cycleSize)
                var targetCenter = blockStart + idx
                if (targetCenter < centerOffset) targetCenter += cycleSize
                listState.scrollToItem((targetCenter - centerOffset).coerceAtLeast(0))
                withFrameNanos { }
                syncingScrollToValue = false
            }
        } else {
            syncingScrollToValue = false
        }
    }

    LaunchedEffect(keyboardActive) {
        if (!keyboardActive) {
            // Apply pending typed value when edit mode is closed.
            commitKeyboardValue()
        }
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (keyboardActive) {
            LaunchedEffect(keyboardActive) {
                // Some devices/IMEs need a short retry loop to open on first transition.
                fieldHadFocus = false
                val openingValue = currentCenterValue
                if (openingValue != value) onValueChange(openingValue)
                keyboardField = TextFieldValue(
                    text = "%02d".format(openingValue),
                    selection = TextRange(0, 2),
                )
                repeat(3) {
                    focusRequester.requestFocus()
                    keyboardController?.show()
                    delay(50)
                }
            }

            OutlinedTextField(
                value = keyboardField,
                onValueChange = { incoming ->
                    val filtered = incoming.text.filter { it.isDigit() }
                    if (filtered.isEmpty()) {
                        keyboardField = incoming.copy(text = "", selection = TextRange(0))
                        return@OutlinedTextField
                    }

                    if (filtered.length <= 3) {
                        val parsed = filtered.toIntOrNull()
                        if (parsed != null && parsed in range) {
                            keyboardField = incoming.copy(
                                text = filtered,
                                selection = TextRange(filtered.length),
                            )
                        }
                    }
                },
                modifier = Modifier
                    .testTag("wheel_input_$label")
                    .focusRequester(focusRequester)
                    .onFocusChanged {
                        if (it.isFocused) {
                            fieldHadFocus = true
                            keyboardController?.show()
                            clearSwitchingColumn?.invoke()
                        } else if (fieldHadFocus) {
                            // Commit typed value on blur, but do NOT close keyboard mode here
                            commitKeyboardValue()
                        }
                    }
                    .width(80.dp)
                    .height(itemHeightDp * visibleCount),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        commitKeyboardValue()
                        onKeyboardToggle(false)
                        focusManager.clearFocus(force = true)
                    }
                ),
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 28.sp,
                    textAlign = TextAlign.Center,
                ),
            )
        } else {
            Box(modifier = Modifier.width(80.dp).height(itemHeightDp * visibleCount)) {
                LazyColumn(
                    state = listState,
                    flingBehavior = snapBehavior,
                    // Virtual list + modulo mapping yields an effectively infinite circular wheel.
                     modifier = Modifier.fillMaxSize().testTag("wheel_list_$label"),
                ) {
                    items(virtualListSize) { idx ->
                        val item = items[idx % cycleSize]
                        val isCentre = idx == currentFirstVisible + centerOffset
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(itemHeightDp)
                                .alpha(if (isCentre) 1f else 0.35f)
                                .then(
                                    if (isCentre)
                                        Modifier.clickable {
                                            val openingValue = currentCenterValue
                                            if (openingValue != value) onValueChange(openingValue)
                                            requestKeyboardFocus?.invoke()
                                            onKeyboardToggle(true)
                                        }
                                     else Modifier
                                 ),
                        ) {
                            Text(
                                text = "%02d".format(item),
                                fontSize = if (isCentre) 30.sp else 20.sp,
                                fontWeight = if (isCentre) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCentre) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                     }
                 }
                // Selection highlight lines around centre item
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .height(itemHeightDp)
                ) {
                    HorizontalDivider(modifier = Modifier.align(Alignment.TopCenter))
                    HorizontalDivider(modifier = Modifier.align(Alignment.BottomCenter))
                }
            }
        }
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
