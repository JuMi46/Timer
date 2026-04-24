package com.jumi46.timer.settings.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jumi46.timer.settings.SettingsViewModel
import com.jumi46.timer.webhook.IntentReceiver

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val fcmToken by viewModel.fcmToken.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var replaceLocalhostChecked by remember(settings.replaceLocalhostInLinks) { mutableStateOf(settings.replaceLocalhostInLinks) }
    var localhostReplacementText by remember(settings.localhostReplacement) { mutableStateOf(settings.localhostReplacement) }

    val ringtoneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            viewModel.update { it.copy(ringtoneUri = uri?.toString() ?: "") }
    }

    var showSecret by remember { mutableStateOf(false) }
    var secretField by remember(settings.sharedSecret) { mutableStateOf(settings.sharedSecret) }
    var autoStopText by remember(settings.autoStopMinutes) { mutableStateOf(settings.autoStopMinutes.toString()) }
    var stepText by remember(settings.adjustStepSeconds) { mutableStateOf(settings.adjustStepSeconds.toString()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ── Alarm sound ───────────────────────────────────────────────
            SectionHeader("Alarm Sound")
            OutlinedButton(
                onClick = {
                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                        if (settings.ringtoneUri.isNotBlank()) {
                            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(settings.ringtoneUri))
                        }
                    }
                    ringtoneLauncher.launch(intent)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (settings.ringtoneUri.isBlank()) "Default alarm ringtone" else "Custom ringtone selected")
            }

            SettingSwitch(
                label = "Vibration",
                checked = settings.vibrationEnabled,
                onCheckedChange = { viewModel.update { s -> s.copy(vibrationEnabled = it) } },
            )

            SettingSwitch(
                label = "Gradually increase volume",
                checked = settings.gradualVolumeEnabled,
                onCheckedChange = { viewModel.update { s -> s.copy(gradualVolumeEnabled = it) } },
            )

            // ── Timer behaviour ───────────────────────────────────────────
            SectionHeader("Timer Behaviour")

            OutlinedTextField(
                value = autoStopText,
                onValueChange = { txt ->
                    autoStopText = txt
                    txt.toIntOrNull()?.let { v ->
                        if (v in 1..120) viewModel.update { s -> s.copy(autoStopMinutes = v) }
                    }
                },
                label = { Text("Auto-stop ringing after (minutes)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )


            OutlinedTextField(
                value = stepText,
                onValueChange = { txt ->
                    stepText = txt
                    txt.toIntOrNull()?.let { v ->
                        if (v in 1..3600) viewModel.update { s -> s.copy(adjustStepSeconds = v) }
                    }
                },
                label = { Text("+/- timer step (seconds)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )

            var linkButtonTextField by remember(settings.linkButtonText) { mutableStateOf(settings.linkButtonText) }
            OutlinedTextField(
                value = linkButtonTextField,
                onValueChange = { txt ->
                    linkButtonTextField = txt
                    viewModel.update { s -> s.copy(linkButtonText = txt) }
                },
                label = { Text("Link button text (default)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            // ── Link Handling ───────────────────────────────────────────────
            SectionHeader("Link Handling")
            SettingSwitch(
                label = "Replace localhost in links",
                checked = replaceLocalhostChecked,
                onCheckedChange = {
                    replaceLocalhostChecked = it
                    viewModel.update { s -> s.copy(replaceLocalhostInLinks = it) }
                },
            )
            if (replaceLocalhostChecked) {
                OutlinedTextField(
                    value = localhostReplacementText,
                    onValueChange = { txt ->
                        localhostReplacementText = txt
                        viewModel.update { s -> s.copy(localhostReplacement = txt) }
                    },
                    label = { Text("Replacement for 'localhost'") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }

            // ── Intent ───────────────────────────────────────────────
            SectionHeader("Intent")
            SettingSwitch(
                label = "Allow Intent communication",
                description = "Enables receiving webhook payload via action ${IntentReceiver.ACTION_WEBHOOK}.",
                checked = settings.intentEnabled,
                onCheckedChange = { viewModel.update { s -> s.copy(intentEnabled = it) } },
            )
            if (settings.intentEnabled) {
                CopyableField(
                    label = "Action",
                    value = IntentReceiver.ACTION_WEBHOOK,
                    context = context
                )
                CopyableField(label = "Package", value = context.packageName, context = context)
                CopyableField(
                    label = "Receiver class",
                    value = IntentReceiver::class.java.name,
                    context = context
                )
            }

            // ── FCM ───────────────────────────────────────────────
            SectionHeader("FCM")
            SettingSwitch(
                label = "Allow FCM communication",
                checked = settings.fcmEnabled,
                onCheckedChange = { viewModel.update { s -> s.copy(fcmEnabled = it) } },
            )
            if (settings.fcmEnabled) {
                if (fcmToken != null) {
                    CopyableField(label = "FCM Device Token", value = fcmToken!!, context = context)
                    CopyableField(
                        label = "FCM Send URL",
                        value = "https://fcm.googleapis.com/fcm/send",
                        context = context,
                    )
                    Text(
                        text = "Send a data message to this token using your server-side Firebase Admin SDK or the FCM HTTP v1 API when FCM communication is enabled. " +
                                "Include the fields: action, timerId, length, completeTimeInMs, message, link, linkText, signature, timestamp, nonce.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        "Firebase not configured. Add google-services.json to app/ and rebuild.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            // ── Security ──────────────────────────────────────────────────
            SectionHeader("Security")

            SettingSwitch(
                label = "Verify webhook signature",
                description = "Turn off during initial setup to accept webhooks without signing.",
                checked = settings.signatureEnabled,
                onCheckedChange = { viewModel.update { s -> s.copy(signatureEnabled = it) } },
            )
            if (settings.signatureEnabled) {
                OutlinedTextField(
                    value = secretField,
                    onValueChange = { secretField = it },
                    label = { Text("Shared secret") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(onClick = { showSecret = !showSecret }) {
                            Text(if (showSecret) "Hide" else "Show")
                        }
                    },
                )
                if (secretField != settings.sharedSecret) {
                    Button(
                        onClick = { viewModel.update { s -> s.copy(sharedSecret = secretField) } },
                        modifier = Modifier.align(Alignment.End),
                    ) { Text("Save secret") }
                }

                OutlinedTextField(
                    value = settings.replayWindowMinutes.toString(),
                    onValueChange = { txt ->
                        txt.toIntOrNull()?.let { v ->
                            if (v in 1..60) viewModel.update { s -> s.copy(replayWindowMinutes = v) }
                        }
                    },
                    label = { Text("Replay window (minutes)") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    enabled = settings.signatureEnabled,
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp),
    )
    HorizontalDivider()
}

@Composable
private fun SettingSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    description: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun CopyableField(label: String, value: String, context: Context) {
    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        trailingIcon = {
            IconButton(onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText(label, value))
            }) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy")
            }
        },
    )
}



