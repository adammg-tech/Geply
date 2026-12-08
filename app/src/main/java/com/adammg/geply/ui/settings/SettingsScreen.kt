package com.adammg.geply.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.adammg.geply.data.GeplyRepository
import com.adammg.geply.engine.RingManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    repository: GeplyRepository,
    onNavigateToPermissions: () -> Unit,
    onResetOnboarding: () -> Unit
) {
    val settings by repository.appSettings.collectAsState()
    var showResetDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showClearLocationsDialog by remember { mutableStateOf(false) }
    var ringStoppedMessage by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("App Settings", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Dedicated Permissions Section Highlight Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToPermissions() },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "Permissions & Access",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "Manage location, SMS, contacts & battery status",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // General Category
            SettingsSectionHeader("General")
            SettingsCard {
                SettingsSwitchRow(
                    title = "Master Auto-Reply Switch",
                    subtitle = if (settings.autoReplyEnabled) "Automatic location replies enabled" else "Automatic location replies disabled",
                    icon = Icons.Default.PowerSettingsNew,
                    checked = settings.autoReplyEnabled,
                    onCheckedChange = { repository.toggleAutoReply(it) }
                )
                HorizontalDivider()
                SettingsClickableRow(
                    title = "Master SMS Command Password",
                    subtitle = "Current: ${settings.masterPassword} (Tap to change)",
                    icon = Icons.Default.VpnKey,
                    onClick = { showPasswordDialog = true }
                )
                HorizontalDivider()
                SettingsClickableRow(
                    title = "Appearance Theme",
                    subtitle = "Current mode: ${settings.darkThemeMode}",
                    icon = Icons.Default.Palette,
                    onClick = { showThemeDialog = true }
                )
            }

            // Location & History Category
            SettingsSectionHeader("Location & History")
            SettingsCard {
                SettingsSwitchRow(
                    title = "Location History Recording",
                    subtitle = if (settings.locationHistoryEnabled) "Recording successful LOCATE fixes" else "Location history paused",
                    icon = Icons.Default.Map,
                    checked = settings.locationHistoryEnabled,
                    onCheckedChange = {
                        val updated = settings.copy(locationHistoryEnabled = it)
                        repository.updateSettings(updated)
                    }
                )
                HorizontalDivider()
                SettingsClickableRow(
                    title = "Clear Location History",
                    subtitle = "Permanently remove all stored map pins",
                    icon = Icons.Default.DeleteSweep,
                    onClick = { showClearLocationsDialog = true }
                )
            }

            // Ring Alerts Category
            SettingsSectionHeader("Remote Ring Alerts")
            SettingsCard {
                SettingsSwitchRow(
                    title = "Allow Remote RING Commands",
                    subtitle = if (settings.remoteRingEnabled) "Remote ring alerts permitted" else "Remote ring alerts disabled locally",
                    icon = Icons.Default.NotificationsActive,
                    checked = settings.remoteRingEnabled,
                    onCheckedChange = { repository.toggleRemoteRing(it) }
                )
                HorizontalDivider()
                SettingsClickableRow(
                    title = "Stop Active Ring Alert",
                    subtitle = "Immediately silence any ongoing ring alarm",
                    icon = Icons.AutoMirrored.Filled.VolumeOff,
                    onClick = {
                        RingManager.stopRingAlert()
                        ringStoppedMessage = true
                    }
                )
            }
            if (ringStoppedMessage) {
                Text(
                    text = "Active ring alert stopped successfully.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            // SMS & Commands Category
            SettingsSectionHeader("SMS Engine & Commands")
            SettingsCard {
                SettingsClickableRow(
                    title = "Supported SMS Commands",
                    subtitle = "LOCATE, LASTLOC, STATUS, PING, HELP, BATTERY, COORDS, VERSION, WIFI, BLUETOOTH, RING",
                    icon = Icons.Default.Sms,
                    onClick = {}
                )
            }

            // About Category
            SettingsSectionHeader("About & Diagnostics")
            SettingsCard {
                SettingsClickableRow(
                    title = "App Information",
                    subtitle = "Geply v1.0.0 (Package: com.adammg.geply)",
                    icon = Icons.Default.Info,
                    onClick = {}
                )
                HorizontalDivider()
                SettingsClickableRow(
                    title = "Reset Onboarding Wizard",
                    subtitle = "Re-test setup flow and permission prompts",
                    icon = Icons.Default.RestartAlt,
                    onClick = { showResetDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Select Theme", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    listOf("SYSTEM", "LIGHT", "DARK").forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val updated = settings.copy(darkThemeMode = mode)
                                    repository.updateSettings(updated)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.darkThemeMode == mode,
                                onClick = {
                                    val updated = settings.copy(darkThemeMode = mode)
                                    repository.updateSettings(updated)
                                    showThemeDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(mode, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showClearLocationsDialog) {
        AlertDialog(
            onDismissRequest = { showClearLocationsDialog = false },
            title = { Text("Clear Location History?", fontWeight = FontWeight.Bold) },
            text = { Text("This will permanently remove all stored location history records from Geply.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearLocationsDialog = false
                        repository.clearStoredLocations()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearLocationsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showPasswordDialog) {
        MasterPasswordDialog(
            currentPassword = settings.masterPassword,
            onDismiss = { showPasswordDialog = false },
            onSave = { newPwd ->
                val updated = settings.copy(masterPassword = newPwd)
                repository.updateSettings(updated)
                showPasswordDialog = false
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Onboarding?", fontWeight = FontWeight.Bold) },
            text = { Text("This will return Geply to the first-launch setup wizard.") },
            confirmButton = {
                Button(onClick = {
                    showResetDialog = false
                    onResetOnboarding()
                }) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MasterPasswordDialog(
    currentPassword: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var passwordInput by remember { mutableStateOf(currentPassword) }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Master SMS Password", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Enter master password for SMS commands. Must be 4 to 16 characters (letters, numbers, or symbols).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = {
                        passwordInput = it
                        errorText = when {
                            it.length < 4 -> "Password must be at least 4 characters"
                            it.length > 16 -> "Password cannot exceed 16 characters"
                            else -> null
                        }
                    },
                    label = { Text("Master Password") },
                    singleLine = true,
                    isError = errorText != null,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle visibility"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                errorText?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (passwordInput.length in 4..16) {
                        onSave(passwordInput)
                    }
                },
                enabled = errorText == null && passwordInput.length in 4..16
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        content = content
    )
}

@Composable
private fun SettingsClickableRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InfoRowContent(title, subtitle, icon, checked, onCheckedChange)
    }
}

@Composable
private fun InfoRowContent(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
