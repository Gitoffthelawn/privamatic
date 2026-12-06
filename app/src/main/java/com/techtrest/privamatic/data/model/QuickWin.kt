package com.techtrest.privamatic.data.model

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.AdUnits
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sms
import androidx.compose.ui.graphics.vector.ImageVector
import com.techtrest.privamatic.R

enum class QuickWinType(
    @StringRes val title: Int,
    @StringRes val description: Int,
    val timeEstimate: String,
    val icon: ImageVector,
    @StringRes val instructions: Int,
    val actionType: ActionType? = null,
    @StringRes val actionLabel: Int? = null,
    /** How a check in [QuickWin.alsoFixes] is named on the detail page: name, then its points. */
    @StringRes val alsoFixesText: Int = R.string.fmt_quick_win_also_fixes,
    /** A cheaper fix for the check in [QuickWin.alsoFixes], formatted with its points; null for none. */
    @StringRes val alsoFixesAlternative: Int? = null
) {
    // ===== SYSTEM SECURITY =====

    SET_SCREEN_LOCK(
        title = R.string.quick_win_set_screen_lock_title,
        description = R.string.quick_win_set_screen_lock_description,
        timeEstimate = "1 minute",
        icon = Icons.Default.Lock,
        actionType = ActionType.SCREEN_LOCK_SETTINGS,
        actionLabel = R.string.quick_win_set_screen_lock_action,
        instructions = R.string.quick_win_set_screen_lock_instructions
    ),

    SET_UP_BIOMETRICS(
        title = R.string.quick_win_set_up_biometrics_title,
        description = R.string.quick_win_set_up_biometrics_description,
        timeEstimate = "1 minute",
        icon = Icons.Default.Fingerprint,
        actionType = ActionType.BIOMETRIC_ENROLL,
        actionLabel = R.string.quick_win_set_up_biometrics_action,
        instructions = R.string.quick_win_set_up_biometrics_instructions
    ),

    TURN_OFF_USB_DEBUGGING(
        title = R.string.quick_win_turn_off_usb_debugging_title,
        description = R.string.quick_win_turn_off_usb_debugging_description,
        timeEstimate = "30 seconds",
        icon = Icons.Default.Usb,
        actionType = ActionType.DEVELOPER_SETTINGS,
        actionLabel = R.string.quick_win_turn_off_usb_debugging_action,
        instructions = R.string.quick_win_turn_off_usb_debugging_instructions
    ),

    // ===== SYSTEM SERVICE REVOCATIONS =====

    REVOKE_NOTIFICATION_LISTENERS(
        title = R.string.quick_win_revoke_notification_listeners_title,
        description = R.string.quick_win_revoke_notification_listeners_description,
        timeEstimate = "1 minute",
        icon = Icons.Default.NotificationsOff,
        actionType = ActionType.NOTIFICATION_LISTENER,
        actionLabel = R.string.quick_win_revoke_notification_listeners_action,
        instructions = R.string.quick_win_revoke_notification_listeners_instructions
    ),

    REVOKE_ACCESSIBILITY_SERVICES(
        title = R.string.quick_win_revoke_accessibility_services_title,
        description = R.string.quick_win_revoke_accessibility_services_description,
        timeEstimate = "1 minute",
        icon = Icons.Default.Accessibility,
        actionType = ActionType.ACCESSIBILITY_SETTINGS,
        actionLabel = R.string.quick_win_revoke_accessibility_services_action,
        instructions = R.string.quick_win_revoke_accessibility_services_instructions
    ),

    REVOKE_DEVICE_ADMINS(
        title = R.string.quick_win_revoke_device_admins_title,
        description = R.string.quick_win_revoke_device_admins_description,
        timeEstimate = "1 minute",
        icon = Icons.Default.Security,
        actionType = ActionType.DEVICE_ADMIN_SETTINGS,
        actionLabel = R.string.quick_win_revoke_device_admins_action,
        instructions = R.string.quick_win_revoke_device_admins_instructions
    ),

    REVIEW_BACKGROUND_LOCATION(
        title = R.string.quick_win_review_background_location_title,
        description = R.string.fmt_quick_win_review_background_location_description,
        timeEstimate = "2 minutes",
        icon = Icons.Default.MyLocation,
        actionType = ActionType.LOCATION_PERMISSIONS,
        actionLabel = R.string.quick_win_review_background_location_action,
        instructions = R.string.quick_win_review_background_location_instructions
    ),

    // ===== SETTINGS TOGGLES =====

    TURN_ON_VPN(
        title = R.string.quick_win_turn_on_vpn_title,
        description = R.string.quick_win_turn_on_vpn_description,
        timeEstimate = "2 minutes",
        icon = Icons.Default.VpnLock,
        actionType = ActionType.VPN_SETTINGS,
        actionLabel = R.string.quick_win_turn_on_vpn_action,
        instructions = R.string.quick_win_turn_on_vpn_instructions,
        alsoFixesText = R.string.fmt_quick_win_also_fixes_vpn
    ),

    DISABLE_WIFI_SCANNING(
        title = R.string.quick_win_disable_wifi_scanning_title,
        description = R.string.quick_win_disable_wifi_scanning_description,
        timeEstimate = "30 seconds",
        icon = Icons.Default.LocationOff,
        actionType = ActionType.WIFI_SCANNING_SETTINGS,
        actionLabel = R.string.quick_win_disable_wifi_scanning_action,
        instructions = R.string.quick_win_disable_wifi_scanning_instructions
    ),

    DISABLE_ADVERTISING_ID(
        title = R.string.quick_win_disable_advertising_id_title,
        description = R.string.quick_win_disable_advertising_id_description,
        timeEstimate = "30 seconds",
        icon = Icons.Default.AdUnits,
        actionType = ActionType.AD_ID_SETTINGS,
        actionLabel = R.string.quick_win_disable_advertising_id_action,
        instructions = R.string.quick_win_disable_advertising_id_instructions
    ),

    ENABLE_PRIVATE_DNS(
        title = R.string.quick_win_enable_private_dns_title,
        description = R.string.quick_win_enable_private_dns_description,
        timeEstimate = "1 minute",
        icon = Icons.Default.Language,
        actionType = ActionType.PRIVATE_DNS_SETTINGS,
        actionLabel = R.string.quick_win_enable_private_dns_action,
        instructions = R.string.quick_win_enable_private_dns_instructions
    ),

    /** Private DNS on Automatic: half its points (spec 4.3). */
    SET_PRIVATE_DNS_PROVIDER(
        title = R.string.quick_win_set_private_dns_provider_title,
        description = R.string.quick_win_set_private_dns_provider_description,
        timeEstimate = "1 minute",
        icon = Icons.Default.Language,
        actionType = ActionType.PRIVATE_DNS_SETTINGS,
        actionLabel = R.string.quick_win_set_private_dns_provider_action,
        instructions = R.string.quick_win_set_private_dns_provider_instructions
    ),

    DISABLE_DEVELOPER_OPTIONS(
        title = R.string.quick_win_disable_developer_options_title,
        description = R.string.quick_win_disable_developer_options_description,
        timeEstimate = "30 seconds",
        icon = Icons.Default.Code,
        actionType = ActionType.DEVELOPER_SETTINGS,
        actionLabel = R.string.quick_win_disable_developer_options_action,
        instructions = R.string.quick_win_disable_developer_options_instructions,
        alsoFixesAlternative = R.string.fmt_quick_win_usb_debugging_only
    ),

    // ===== DEFAULT APP REPLACEMENTS =====

    REPLACE_BROWSER(
        title = R.string.quick_win_replace_browser_title,
        description = R.string.quick_win_replace_browser_description,
        timeEstimate = "2 minutes",
        icon = Icons.Default.Explore,
        actionType = ActionType.DEFAULT_APPS_SETTINGS,
        actionLabel = R.string.quick_win_replace_browser_action,
        instructions = R.string.quick_win_replace_browser_instructions
    ),

    REPLACE_KEYBOARD(
        title = R.string.quick_win_replace_keyboard_title,
        description = R.string.quick_win_replace_keyboard_description,
        timeEstimate = "2 minutes",
        icon = Icons.Default.Keyboard,
        actionType = ActionType.INPUT_METHOD_SETTINGS,
        actionLabel = R.string.quick_win_replace_keyboard_action,
        instructions = R.string.quick_win_replace_keyboard_instructions
    ),

    REPLACE_DEFAULT_SMS(
        title = R.string.quick_win_replace_default_sms_title,
        description = R.string.quick_win_replace_default_sms_description,
        timeEstimate = "2 minutes",
        icon = Icons.Default.Sms,
        actionType = ActionType.DEFAULT_APPS_SETTINGS,
        actionLabel = R.string.quick_win_replace_default_sms_action,
        instructions = R.string.quick_win_replace_default_sms_instructions
    ),

    REPLACE_DEFAULT_EMAIL(
        title = R.string.quick_win_replace_default_email_title,
        description = R.string.quick_win_replace_default_email_description,
        timeEstimate = "2 minutes",
        icon = Icons.Default.Email,
        actionType = ActionType.DEFAULT_APPS_SETTINGS,
        actionLabel = R.string.quick_win_replace_default_email_action,
        instructions = R.string.quick_win_replace_default_email_instructions
    ),

    REPLACE_DEFAULT_LAUNCHER(
        title = R.string.quick_win_replace_default_launcher_title,
        description = R.string.quick_win_replace_default_launcher_description,
        timeEstimate = "2 minutes",
        icon = Icons.Default.Home,
        actionType = ActionType.DEFAULT_APPS_SETTINGS,
        actionLabel = R.string.quick_win_replace_default_launcher_action,
        instructions = R.string.quick_win_replace_default_launcher_instructions
    ),

    // ===== APP UNINSTALLS =====

    UNINSTALL_APP(
        title = R.string.quick_win_uninstall_app_title,
        description = R.string.quick_win_uninstall_app_description,
        timeEstimate = "30 seconds",
        icon = Icons.Default.Delete,
        actionType = ActionType.OPEN_APP_SETTINGS,
        actionLabel = R.string.quick_win_uninstall_app_action,
        instructions = R.string.quick_win_uninstall_app_instructions
    )
}

data class QuickWin(
    val type: QuickWinType,
    /** The scan's issue this fix clears; its deduction is the gain (see [impact]). */
    val relatedIssue: PrivacyIssue?,
    val currentAppName: String? = null,
    /**
     * Other currently failing checks this one fix also clears (turning off Developer options
     * also turns off USB debugging). Their points count towards [impact].
     */
    val alsoFixes: List<PrivacyIssue> = emptyList(),
    /** How many apps this fix is about, where its text names a count (background location). */
    val appCount: Int? = null
) {
    val relatedCheck: PrivacyCheck?
        get() = relatedIssue?.check

    /**
     * Get dynamic title based on current app name
     * e.g., "Replace SwiftKey" instead of generic "Replace Keyboard"
     * e.g., "Uninstall Chrome" instead of generic "Uninstall App"
     */
    fun displayTitle(context: Context): String = when {
        currentAppName != null -> when (type) {
            QuickWinType.UNINSTALL_APP -> context.getString(R.string.fmt_uninstall_app, currentAppName)
            QuickWinType.REPLACE_BROWSER,
            QuickWinType.REPLACE_KEYBOARD,
            QuickWinType.REPLACE_DEFAULT_SMS,
            QuickWinType.REPLACE_DEFAULT_EMAIL,
            QuickWinType.REPLACE_DEFAULT_LAUNCHER -> context.getString(R.string.fmt_replace_app, currentAppName)
            else -> context.getString(type.title)
        }
        else -> context.getString(type.title)
    }

    /** The "What this does" text; background location names how many apps it is about. */
    fun displayDescription(context: Context): String = when (type) {
        QuickWinType.REVIEW_BACKGROUND_LOCATION ->
            context.getString(type.description, appCount ?: 0)
        else -> context.getString(type.description)
    }

    /**
     * Points gained by this fix: what the scan deducted for [relatedIssue] plus [alsoFixes].
     * Detection reads the trust-adjusted score, so a check that costs per app counts only
     * untrusted apps (three notification listeners: +15). PrivacyCheck stays the only source
     * of the values; nothing here repeats them.
     */
    val impact: Int
        get() = (relatedIssue?.pointDeduction ?: 0) + alsoFixes.sumOf { it.pointDeduction }
}
