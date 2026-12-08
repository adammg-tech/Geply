package com.adammg.geply.data

enum class PermissionCategory {
    LOCATION,
    SMS,
    CONTACTS,
    BATTERY
}

enum class PermissionActionType {
    RUNTIME_PERMISSION,
    BACKGROUND_LOCATION_SETTING,
    BATTERY_OPTIMIZATION_SETTING,
    SYSTEM_SETTINGS
}

data class PermissionItemState(
    val id: String,
    val title: String,
    val permissionKey: String,
    val description: String,
    val category: PermissionCategory,
    val isGranted: Boolean,
    val actionType: PermissionActionType,
    val requiresManualSettings: Boolean = false
)
