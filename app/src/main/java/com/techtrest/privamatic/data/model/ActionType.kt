package com.techtrest.privamatic.data.model

/**
 * Types of actions that can be taken to resolve a privacy issue.
 * Each type maps to a specific Android settings intent.
 */
enum class ActionType {
    OPEN_APP_SETTINGS,
    NOTIFICATION_LISTENER,
    ACCESSIBILITY_SETTINGS,
    DEVICE_ADMIN_SETTINGS,
    DEFAULT_APPS_SETTINGS,
    SECURITY_SETTINGS,
    DEVELOPER_SETTINGS,
    WIFI_SCANNING_SETTINGS,
    PRIVACY_CONTROLS,
    UNUSED_APPS,
    AD_ID_SETTINGS,
    INPUT_METHOD_SETTINGS,
    SCREEN_LOCK_SETTINGS,
    BIOMETRIC_ENROLL,
    VPN_SETTINGS,
    LOCATION_PERMISSIONS,
    SYSTEM_UPDATE,
    PRIVATE_DNS_SETTINGS
}
