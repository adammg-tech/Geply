package com.adammg.geply.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.adammg.geply.data.GeplyRepository
import com.adammg.geply.ui.activity.ActivityScreen
import com.adammg.geply.ui.contacts.ContactsScreen
import com.adammg.geply.ui.home.HomeScreen
import com.adammg.geply.ui.map.MapScreen
import com.adammg.geply.ui.messages.MessagesScreen
import com.adammg.geply.ui.settings.PermissionsScreen
import com.adammg.geply.ui.settings.SettingsScreen

enum class GeplyDestination(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    CONTACTS("contacts", "Contacts", Icons.Filled.Contacts, Icons.Outlined.Contacts),
    MAP("map", "Map", Icons.Filled.Map, Icons.Outlined.Map),
    ACTIVITY("activity", "Activity", Icons.Filled.History, Icons.Outlined.History),
    MESSAGES("messages", "Messages", Icons.Filled.Sms, Icons.Outlined.Sms),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun GeplyMainScaffold(
    repository: GeplyRepository,
    onResetOnboarding: () -> Unit
) {
    var currentDestination by remember { mutableStateOf(GeplyDestination.HOME) }
    var currentSubRoute by remember { mutableStateOf<String?>(null) } // e.g. "permissions"

    Scaffold(
        bottomBar = {
            if (currentSubRoute == null) {
                NavigationBar {
                    GeplyDestination.entries.forEach { destination ->
                        val selected = currentDestination == destination
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                currentDestination = destination
                                currentSubRoute = null
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                    contentDescription = destination.title
                                )
                            },
                            label = {
                                Text(
                                    text = destination.title,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Surface(modifier = Modifier.padding(innerPadding)) {
            if (currentSubRoute == "permissions") {
                PermissionsScreen(
                    onBack = { currentSubRoute = null }
                )
            } else {
                AnimatedContent(
                    targetState = currentDestination,
                    label = "DestinationSwitch"
                ) { destination ->
                    when (destination) {
                        GeplyDestination.HOME -> HomeScreen(
                            repository = repository,
                            onNavigateToPermissions = {
                                currentDestination = GeplyDestination.SETTINGS
                                currentSubRoute = "permissions"
                            },
                            onNavigateToContacts = { currentDestination = GeplyDestination.CONTACTS },
                            onNavigateToActivity = { currentDestination = GeplyDestination.ACTIVITY },
                            onNavigateToMap = { currentDestination = GeplyDestination.MAP }
                        )
                        GeplyDestination.CONTACTS -> ContactsScreen(
                            repository = repository
                        )
                        GeplyDestination.MAP -> MapScreen(
                            repository = repository
                        )
                        GeplyDestination.ACTIVITY -> ActivityScreen(
                            repository = repository
                        )
                        GeplyDestination.MESSAGES -> MessagesScreen(
                            repository = repository
                        )
                        GeplyDestination.SETTINGS -> SettingsScreen(
                            repository = repository,
                            onNavigateToPermissions = { currentSubRoute = "permissions" },
                            onResetOnboarding = onResetOnboarding
                        )
                    }
                }
            }
        }
    }
}
