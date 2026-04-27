@file:Suppress("UNUSED_EXPRESSION")

package com.jumi46.timer.timer.ui

import androidx.compose.foundation.background
import androidx.core.net.toUri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jumi46.timer.notification.NotificationHelper
import com.jumi46.timer.timer.model.TimerItem
import com.jumi46.timer.timer.model.TimerState

@Composable
fun TimerCard(
    timer: TimerItem,
    adjustStepSeconds: Int,
    onAdjust: (add: Boolean) -> Unit,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onMetadataEdit: (label: String, link: String, linkText: String) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
) {
    // Tick every second
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1_000)
            tick = System.currentTimeMillis()
        }
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val settingsStore = remember { com.jumi46.timer.data.prefs.SettingsDataStore(context) }
    var replaceLocalhost by remember { mutableStateOf(false) }
    var localhostReplacement by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        settingsStore.settings.collect { s ->
            replaceLocalhost = s.replaceLocalhostInLinks
            localhostReplacement = s.localhostReplacement
        }
    }
    fun openLink(link: String) {
        var url = link
        if (replaceLocalhost && localhostReplacement.isNotBlank()) {
            url = url.replace("localhost", localhostReplacement, ignoreCase = true)
        }
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, url.toUri())
        context.startActivity(intent)
    }
    // Use tick for all time calculations so progress and display update live
    val remainingMs = when {
        timer.state == TimerState.PAUSED && timer.pausedRemainingMs != null -> timer.pausedRemainingMs
        else -> (timer.targetTimeMs - tick).coerceAtLeast(0L)
    }
    val displayTime = NotificationHelper.formatRemaining(remainingMs)
    val progress = if (timer.originalDurationMs > 0)
        1f - (remainingMs.toFloat() / timer.originalDurationMs.toFloat())
    else 1f

    var showMetaEditor by remember { mutableStateOf(false) }

    val cardColor = when (timer.state) {
        TimerState.RINGING  -> MaterialTheme.colorScheme.errorContainer
        TimerState.RUNNING  -> MaterialTheme.colorScheme.surfaceVariant
        TimerState.PAUSED   -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        TimerState.FINISHED -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cardColor),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {

            // Label row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = timer.label.ifBlank { "Timer" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )

                Row {
                    // Link button if timer has a link
                    if (timer.link.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                if (timer.isRinging) {
                                    // Send broadcast to LinkAndDismissReceiver
                                    val intent = android.content.Intent(context, com.jumi46.timer.alarm.LinkAndDismissReceiver::class.java).apply {
                                        action = "com.jumi46.timer.ACTION_LINK_AND_DISMISS"
                                        putExtra("timer_id", timer.id)
                                        var url = timer.link
                                        if (replaceLocalhost && localhostReplacement.isNotBlank()) {
                                            url = url.replace("localhost", localhostReplacement, ignoreCase = true)
                                        }
                                        putExtra("link", url)
                                    }
                                    context.sendBroadcast(intent)
                                } else {
                                    openLink(timer.link)
                                }
                            }
                        ) {
                            Text(timer.linkText.ifBlank { "Open link" })
                        }
                    }
                    if (timer.editable) {
                        TextButton(onClick = { showMetaEditor = true }) { Text("Edit") }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = displayTime,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (timer.isRinging) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )

                // Countdown
                val progressValue = progress.coerceIn(0f, 1f)
                val barHeight = 6.dp
                val barShape: Shape = RoundedCornerShape(percent = 50)
                // Background bar for full timer range (distinct from card)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.95f)
                        .height(barHeight)
                        .clip(barShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f))
                ) {
                    if (progressValue > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progressValue)
                                .clip(barShape)
                                .background(
                                    if (timer.isRinging) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary
                                )
                        )
                    }
                }
            }

            // +/- controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (timer.editable) {
                    OutlinedButton(onClick = { onAdjust(false) }) {
                        Icon(Icons.Default.Remove, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("${adjustStepSeconds}s")
                    }
                }
                if (timer.isRinging) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                        )
                    ) { Text("Dismiss") }
                } else if (timer.state == TimerState.RUNNING && timer.editable) {
                    IconButton(onClick = onPause) {
                        Icon(Icons.Default.Pause, contentDescription = "Pause")
                    }
                } else if (timer.state == TimerState.PAUSED && timer.editable) {
                    IconButton(onClick = onResume) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Resume")
                    }
                }
                if (timer.editable) {
                    OutlinedButton(onClick = { onAdjust(true) }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("${adjustStepSeconds}s")
                    }
                }
            }
        }
    }

    if (showMetaEditor) {
        MetadataEditorDialog(
            initialLabel = timer.label,
            initialLink = timer.link,
            initialLinkText = timer.linkText,
            onConfirm = { lbl, lnk, lnkTxt ->
                onMetadataEdit(lbl, lnk, lnkTxt)
                showMetaEditor = false
            },
            onDismiss = { showMetaEditor = false },
        )
    }
}

@Composable
private fun MetadataEditorDialog(
    initialLabel: String,
    initialLink: String,
    initialLinkText: String,
    onConfirm: (String, String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var label    by remember { mutableStateOf(initialLabel) }
    var link     by remember { mutableStateOf(initialLink) }
    var linkText by remember { mutableStateOf(initialLinkText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Timer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    label = { Text("Link URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = linkText,
                    onValueChange = { linkText = it },
                    label = { Text("Link button text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(label, link, linkText) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
