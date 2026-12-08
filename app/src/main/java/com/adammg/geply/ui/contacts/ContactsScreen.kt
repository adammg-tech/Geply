package com.adammg.geply.ui.contacts

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adammg.geply.data.DeviceContact
import com.adammg.geply.data.GeplyRepository
import com.adammg.geply.security.ContactAuthManager
import com.adammg.geply.util.PermissionManager

enum class ContactFilter {
    ALL,
    TRUSTED,
    UNTRUSTED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(
    repository: GeplyRepository
) {
    val context = LocalContext.current
    var isContactsPermissionGranted by remember {
        mutableStateOf(PermissionManager.isPermissionGranted(context, Manifest.permission.READ_CONTACTS))
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isContactsPermissionGranted = granted
        if (granted) {
            repository.refreshContacts()
        }
    }

    LaunchedEffect(isContactsPermissionGranted) {
        if (isContactsPermissionGranted) {
            repository.refreshContacts()
        }
    }

    val contacts by repository.contacts.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(ContactFilter.ALL) }
    var selectedContactForDetails by remember { mutableStateOf<DeviceContact?>(null) }

    val filteredContacts = remember(contacts, searchQuery, selectedFilter) {
        contacts.filter { contact ->
            val matchesFilter = when (selectedFilter) {
                ContactFilter.ALL -> true
                ContactFilter.TRUSTED -> contact.isTrusted
                ContactFilter.UNTRUSTED -> !contact.isTrusted
            }
            val matchesQuery = searchQuery.isBlank() ||
                    contact.displayName.contains(searchQuery, ignoreCase = true) ||
                    contact.phoneNumbers.any { it.contains(searchQuery) }

            matchesFilter && matchesQuery
        }
    }

    val trustedCount = contacts.count { it.isTrusted }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Address Book Contacts", fontWeight = FontWeight.Bold)
                        Text(
                            text = if (isContactsPermissionGranted) "$trustedCount Trusted of ${contacts.size} Contacts" else "Permission Required",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (isContactsPermissionGranted) {
                        IconButton(onClick = { repository.refreshContacts() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh Contacts")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            if (!isContactsPermissionGranted) {
                // Permission Denied View
                PermissionDeniedBanner(
                    onRequestPermission = {
                        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    },
                    onOpenSettings = {
                        PermissionManager.openAppSettings(context)
                    }
                )
            } else {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search by name or phone number...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Filter Chips Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == ContactFilter.ALL,
                        onClick = { selectedFilter = ContactFilter.ALL },
                        label = { Text("All (${contacts.size})") }
                    )
                    FilterChip(
                        selected = selectedFilter == ContactFilter.TRUSTED,
                        onClick = { selectedFilter = ContactFilter.TRUSTED },
                        label = { Text("Trusted ($trustedCount)") }
                    )
                    FilterChip(
                        selected = selectedFilter == ContactFilter.UNTRUSTED,
                        onClick = { selectedFilter = ContactFilter.UNTRUSTED },
                        label = { Text("Untrusted (${contacts.size - trustedCount})") }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Contacts List
                if (filteredContacts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (searchQuery.isNotBlank()) "No contacts match '$searchQuery'" else "No contacts found.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(filteredContacts, key = { it.lookupKey }) { contact ->
                            ContactItemCard(
                                contact = contact,
                                onTrustToggled = { isTrusted ->
                                    repository.toggleContactTrust(contact.lookupKey, isTrusted)
                                },
                                onClickDetails = {
                                    selectedContactForDetails = contact
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Contact Details Dialog
    selectedContactForDetails?.let { contact ->
        ContactDetailsDialog(
            contact = contact,
            onDismiss = { selectedContactForDetails = null },
            onUpdatePermissions = { allowFresh, allowLastKnown ->
                repository.updateContactPermissions(contact.lookupKey, allowFresh, allowLastKnown)
                selectedContactForDetails = null
            }
        )
    }
}

@Composable
private fun ContactItemCard(
    contact: DeviceContact,
    onTrustToggled: (Boolean) -> Unit,
    onClickDetails: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClickDetails() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (contact.isTrusted)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            else
                MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar Circle
            Surface(
                shape = CircleShape,
                color = if (contact.isTrusted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = contact.displayName.take(1).uppercase(),
                        fontWeight = FontWeight.Bold,
                        color = if (contact.isTrusted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Contact Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = contact.phoneNumbers.firstOrNull() ?: "No Phone",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (contact.phoneNumbers.size > 1) {
                    Text(
                        text = "+${contact.phoneNumbers.size - 1} additional number(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // ON / OFF Trust Switch
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Switch(
                    checked = contact.isTrusted,
                    onCheckedChange = onTrustToggled
                )
                Text(
                    text = if (contact.isTrusted) "TRUSTED" else "UNTRUSTED",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (contact.isTrusted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PermissionDeniedBanner(
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Contacts,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Contacts Access Required",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Geply requires direct READ_CONTACTS permission to display your address book contacts and let you select whom to authorize as a trusted requester.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onRequestPermission,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Allow Contacts Access")
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onOpenSettings,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open App System Settings")
            }
        }
    }
}

@Composable
private fun ContactDetailsDialog(
    contact: DeviceContact,
    onDismiss: () -> Unit,
    onUpdatePermissions: (allowFresh: Boolean, allowLastKnown: Boolean) -> Unit
) {
    var allowFresh by remember { mutableStateOf(contact.allowFreshLocation) }
    var allowLastKnown by remember { mutableStateOf(contact.allowLastKnownLocation) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(contact.displayName, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Phone numbers:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                contact.phoneNumbers.forEach { num ->
                    Text("• $num", style = MaterialTheme.typography.bodySmall)
                }

                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Trusted contacts use the Master SMS Password configured in Settings to request location.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))

                Text("Granular Request Permissions:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allow Fresh GPS Location", style = MaterialTheme.typography.bodyMedium)
                    Checkbox(checked = allowFresh, onCheckedChange = { allowFresh = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allow Last Known Location", style = MaterialTheme.typography.bodyMedium)
                    Checkbox(checked = allowLastKnown, onCheckedChange = { allowLastKnown = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onUpdatePermissions(allowFresh, allowLastKnown) }) {
                Text("Save Preferences")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
