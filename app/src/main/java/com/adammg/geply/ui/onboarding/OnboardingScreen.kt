package com.adammg.geply.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adammg.geply.ui.theme.StatusGranted
import com.adammg.geply.ui.theme.StatusMissing
import com.adammg.geply.util.PermissionManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    onOnboardingComplete: () -> Unit
) {
    val context = LocalContext.current
    var currentStep by remember { mutableIntStateOf(1) }
    val totalSteps = 6

    var isFineLocationGranted by remember {
        mutableStateOf(PermissionManager.isPermissionGranted(context, Manifest.permission.ACCESS_FINE_LOCATION))
    }
    var isBackgroundLocationGranted by remember {
        mutableStateOf(PermissionManager.isBackgroundLocationGranted(context))
    }
    var isSmsGranted by remember {
        mutableStateOf(
            PermissionManager.isPermissionGranted(context, Manifest.permission.RECEIVE_SMS) &&
                    PermissionManager.isPermissionGranted(context, Manifest.permission.SEND_SMS)
        )
    }
    var isContactsGranted by remember {
        mutableStateOf(PermissionManager.isPermissionGranted(context, Manifest.permission.READ_CONTACTS))
    }
    var isBatteryExempt by remember {
        mutableStateOf(PermissionManager.isBatteryOptimizationExempt(context))
    }

    val foregroundLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { map ->
        isFineLocationGranted = map[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                map[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    val backgroundLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isBackgroundLocationGranted = granted || PermissionManager.isBackgroundLocationGranted(context)
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { map ->
        isSmsGranted = map[Manifest.permission.RECEIVE_SMS] == true && map[Manifest.permission.SEND_SMS] == true
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isContactsGranted = granted
    }

    fun refreshState() {
        isFineLocationGranted = PermissionManager.isPermissionGranted(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
                PermissionManager.isPermissionGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        isBackgroundLocationGranted = PermissionManager.isBackgroundLocationGranted(context)
        isSmsGranted = PermissionManager.isPermissionGranted(context, Manifest.permission.RECEIVE_SMS) &&
                PermissionManager.isPermissionGranted(context, Manifest.permission.SEND_SMS)
        isContactsGranted = PermissionManager.isPermissionGranted(context, Manifest.permission.READ_CONTACTS)
        isBatteryExempt = PermissionManager.isBatteryOptimizationExempt(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Geply Setup", fontWeight = FontWeight.Bold) },
                actions = {
                    Text(
                        text = "Step $currentStep of $totalSteps",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = 16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentStep > 1) {
                        OutlinedButton(
                            onClick = {
                                refreshState()
                                currentStep--
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Back")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(80.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(totalSteps) { idx ->
                            val active = (idx + 1) == currentStep
                            Box(
                                modifier = Modifier
                                    .size(if (active) 10.dp else 8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                            )
                        }
                    }

                    Button(
                        onClick = {
                            refreshState()
                            if (currentStep < totalSteps) {
                                currentStep++
                            } else {
                                onOnboardingComplete()
                            }
                        }
                    ) {
                        Text(if (currentStep == totalSteps) "Finish" else "Next")
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedContent(
                targetState = currentStep,
                label = "OnboardingStepTransition"
            ) { step ->
                when (step) {
                    1 -> WelcomeStep()
                    2 -> LocationPermissionStep(
                        isFineGranted = isFineLocationGranted,
                        isBackgroundGranted = isBackgroundLocationGranted,
                        onRequestForeground = {
                            foregroundLocationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        onRequestBackground = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                            } else {
                                PermissionManager.openAppSettings(context)
                            }
                        },
                        onOpenSettings = { PermissionManager.openAppSettings(context) }
                    )
                    3 -> SmsPermissionStep(
                        isGranted = isSmsGranted,
                        onRequest = {
                            smsPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.RECEIVE_SMS,
                                    Manifest.permission.SEND_SMS,
                                    Manifest.permission.READ_SMS
                                )
                            )
                        }
                    )
                    4 -> ContactsPermissionStep(
                        isGranted = isContactsGranted,
                        onRequest = {
                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                    )
                    5 -> BatteryOptimizationStep(
                        isExempt = isBatteryExempt,
                        onRequest = {
                            PermissionManager.openBatteryOptimizationSettings(context)
                        }
                    )
                    6 -> CompletionStep(
                        isLocationOk = isFineLocationGranted && isBackgroundLocationGranted,
                        isSmsOk = isSmsGranted,
                        isContactsOk = isContactsGranted,
                        isBatteryOk = isBatteryExempt
                    )
                }
            }
        }
    }
}

@Composable
private fun StepHeader(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(bottom = 24.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WelcomeStep() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        StepHeader(
            icon = Icons.Default.LocationOn,
            title = "Welcome to Geply",
            subtitle = "Your location, one message away."
        )

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Offline SMS Location Sharing",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Geply lets authorized contacts request your current coordinates through simple SMS commands — completely offline, without needing mobile data or Wi-Fi.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))

                FeatureRow(icon = Icons.Default.Security, text = "Only explicitly trusted contacts can request location.")
                FeatureRow(icon = Icons.Default.CellTower, text = "Works over standard cellular SMS anywhere.")
                FeatureRow(icon = Icons.Default.BatteryChargingFull, text = "Includes battery level, altitude, and timestamp.")
            }
        }
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun LocationPermissionStep(
    isFineGranted: Boolean,
    isBackgroundGranted: Boolean,
    onRequestForeground: () -> Unit,
    onRequestBackground: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        StepHeader(
            icon = Icons.Default.MyLocation,
            title = "Location Permissions",
            subtitle = "Geply needs location access to fetch coordinates when authorized requests arrive."
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("1. Foreground Precise Location", fontWeight = FontWeight.Bold)
                        Text("Required for obtaining accurate GPS coordinates.", style = MaterialTheme.typography.bodySmall)
                    }
                    StatusBadge(isGranted = isFineGranted)
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (!isFineGranted) {
                    Button(onClick = onRequestForeground, modifier = Modifier.fillMaxWidth()) {
                        Text("Grant Precise Location")
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("2. Background Location (Always)", fontWeight = FontWeight.Bold)
                        Text("Required to respond to incoming SMS even when the app is closed.", style = MaterialTheme.typography.bodySmall)
                    }
                    StatusBadge(isGranted = isBackgroundGranted)
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (!isBackgroundGranted) {
                    Button(
                        onClick = onRequestBackground,
                        enabled = isFineGranted,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow Background Location")
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                            Text("Open App System Settings")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmsPermissionStep(
    isGranted: Boolean,
    onRequest: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        StepHeader(
            icon = Icons.Default.Sms,
            title = "SMS Permissions",
            subtitle = "Required to process incoming location commands and automatically send SMS replies."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Receive & Send SMS", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    StatusBadge(isGranted = isGranted)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Geply monitors incoming SMS for 'GEPLY' command strings. When verified, it sends a single response SMS back with your location.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                if (!isGranted) {
                    Button(onClick = onRequest, modifier = Modifier.fillMaxWidth()) {
                        Text("Grant SMS Access")
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactsPermissionStep(
    isGranted: Boolean,
    onRequest: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        StepHeader(
            icon = Icons.Default.Contacts,
            title = "Contacts Access",
            subtitle = "Directly inspect your phonebook so you can grant location access to specific trusted contacts."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Read Contacts Permission", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    StatusBadge(isGranted = isGranted)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Geply accesses your contacts directly so you can toggle Trust ON or OFF per contact. Trust preferences are stored safely on your device.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                if (!isGranted) {
                    Button(onClick = onRequest, modifier = Modifier.fillMaxWidth()) {
                        Text("Grant Contacts Access")
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryOptimizationStep(
    isExempt: Boolean,
    onRequest: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        StepHeader(
            icon = Icons.Default.BatterySaver,
            title = "Battery Optimization",
            subtitle = "Prevent Android Doze mode from stopping background location reply services."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Battery Exemption", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    StatusBadge(isGranted = isExempt)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "To guarantee location requests receive immediate replies when your phone is locked or idle, disable battery optimizations for Geply.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                if (!isExempt) {
                    Button(onClick = onRequest, modifier = Modifier.fillMaxWidth()) {
                        Text("Request Battery Exemption")
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletionStep(
    isLocationOk: Boolean,
    isSmsOk: Boolean,
    isContactsOk: Boolean,
    isBatteryOk: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        StepHeader(
            icon = Icons.Default.CheckCircle,
            title = "Setup Complete!",
            subtitle = "Geply is configured and ready to handle offline location requests."
        )

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Permission Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))

                SummaryRow("Location Access", isLocationOk)
                SummaryRow("SMS Capabilities", isSmsOk)
                SummaryRow("Contacts Access", isContactsOk)
                SummaryRow("Battery Unrestricted", isBatteryOk)
            }
        }
    }
}

@Composable
private fun SummaryRow(title: String, isOk: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium)
        StatusBadge(isGranted = isOk)
    }
}

@Composable
fun StatusBadge(isGranted: Boolean, falseLabel: String = "Missing") {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isGranted) StatusGranted.copy(alpha = 0.15f) else StatusMissing.copy(alpha = 0.15f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isGranted) StatusGranted else StatusMissing)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isGranted) "Granted" else falseLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isGranted) StatusGranted else StatusMissing
            )
        }
    }
}
