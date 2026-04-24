package com.jumi46.timer.timer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jumi46.timer.timer.TimerViewModel
import androidx.compose.runtime.saveable.rememberSaveable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onOpenSettings: () -> Unit,
    viewModel: TimerViewModel = viewModel(),
) {
    val timers by viewModel.timers.collectAsStateWithLifecycle()
    val adjustStepSeconds by viewModel.adjustStepSeconds.collectAsStateWithLifecycle()
    val lastHours by viewModel.lastTimerHours.collectAsStateWithLifecycle()
    val lastMinutes by viewModel.lastTimerMinutes.collectAsStateWithLifecycle()
    val lastSeconds by viewModel.lastTimerSeconds.collectAsStateWithLifecycle()
    var showEditor by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Timer") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showEditor = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add timer")
            }
        },
    ) { padding ->
        if (timers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No timers running.\nTap + to add one.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(timers, key = { it.id }) { timer ->
                    TimerCard(
                        timer = timer,
                        adjustStepSeconds = adjustStepSeconds,
                        onAdjust = { add -> viewModel.adjustTimer(timer.id, add) },
                        onDismiss = { viewModel.dismissTimer(timer.id) },
                        onDelete = { viewModel.deleteTimer(timer.id) },
                        onMetadataEdit = { lbl, lnk, lnkTxt ->
                            viewModel.updateMetadata(timer.id, lbl, lnk, lnkTxt)
                        },
                        onPause = { viewModel.pauseTimer(timer.id) },
                        onResume = { viewModel.resumeTimer(timer.id) },
                    )
                }
            }
        }
    }

    if (showEditor) {
        TimerEditorSheet(
            initialHours = lastHours,
            initialMinutes = lastMinutes,
            initialSeconds = lastSeconds,
            onConfirm = { h, m, s, lbl, lnk, lnkTxt ->
                viewModel.addTimer(h, m, s, lbl, lnk, lnkTxt)
                viewModel.saveLastTimerValues(h, m, s)
                showEditor = false // Dismiss after timer is created
            },
            onDismiss = { showEditor = false },
        )
    }
}
