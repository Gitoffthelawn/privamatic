package com.techtrest.privamatic.ui.utils

import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import com.techtrest.privamatic.R
import com.techtrest.privamatic.data.UserScan
import com.techtrest.privamatic.data.model.ActionType

/**
 * One step of a settings chain: an intent action, optionally for one package or with a
 * Settings search highlight. Plain data, so the chains are unit-tested without Android.
 * Never carries `EXTRA_PASSWORD_COMPLEXITY`: Settings crashes callers that pass it without
 * REQUEST_PASSWORD_COMPLEXITY (spec section 5).
 */
internal data class SettingsTarget(
    val action: String,
    val packageName: String? = null,
    /** Settings' search-result highlight; an internal, ignored where unsupported. */
    val highlightKey: String? = null,
    /** Launch only if a system app handles it with a priority above 0 (system update). */
    val needsSystemHandler: Boolean = false,
    /** An explicit activity, "package/class", for pages that have no public action. */
    val component: String? = null
)

/**
 * Helper for creating and launching Android settings intents.
 * Each action is a chain, most specific page first; the first page that opens wins.
 */
object IntentHelper {

    /**
     * Set when a fix deep link (Quick Win, check row or manual check) opened Settings;
     * MainScreen rescans once when the app resumes, so the score reflects the fix. In memory
     * only: if the process dies meanwhile, the next launch scans anyway.
     */
    @Volatile
    private var pendingReturn: UserScan.FixReturn? = null

    /** The scan to run on return, once after a fix deep link was launched; clears it. */
    fun consumeRescanOnReturn(): UserScan.FixReturn? {
        val pending = pendingReturn
        pendingReturn = null
        return pending
    }

    /**
     * Launch settings intent for a privacy check action.
     */
    fun launchActionIntent(
        context: Context,
        actionType: ActionType,
        packageName: String? = null,
        onReturn: UserScan.FixReturn? = null
    ) {
        val chain = usableSteps(chainFor(actionType, packageName, Build.VERSION.SDK_INT)) {
            hasSystemHandler(context, it)
        }
        val opened = launchFirst(chain) { context.startActivity(it.toIntent()) }
        when {
            opened == null -> showToast(context, R.string.copy_intent_unavailable)
            else -> {
                if (onReturn != null) pendingReturn = onReturn
                if (showsNearestPageToast(chain, opened)) showToast(context, R.string.copy_intent_nearest_page)
            }
        }
    }

    /**
     * Whether opening step [opened] of [chain] gets the "closest Settings page" toast: only when
     * a more specific page failed and the chain ended on the top-level Settings page. A fallback
     * spec section 5 names (Security, Network, Default apps …) is a normal landing, no toast.
     */
    internal fun showsNearestPageToast(chain: List<SettingsTarget>, opened: Int): Boolean =
        opened > 0 && chain[opened].action == Settings.ACTION_SETTINGS

    /**
     * The steps of [chain] worth trying: a system-update step only with a real system handler,
     * and an explicit component only if it parses, so a typo moves on to the next step instead
     * of launching a bare ACTION_MAIN (review round 1, L5).
     */
    internal fun usableSteps(chain: List<SettingsTarget>, hasSystemHandler: (String) -> Boolean): List<SettingsTarget> =
        chain.filter {
            (!it.needsSystemHandler || hasSystemHandler(it.action)) && (it.component == null || parsesAsComponent(it.component))
        }

    /** Same rule as ComponentName.unflattenFromString: "package/class", both parts present. */
    private fun parsesAsComponent(flat: String): Boolean {
        val sep = flat.indexOf('/')
        return sep > 0 && sep + 1 < flat.length
    }

    /**
     * Tries [chain] in order and returns the index of the step that started, or null if none
     * did. A step that has no activity, or that the system refuses, moves on to the next.
     */
    internal fun <T> launchFirst(chain: List<T>, start: (T) -> Unit): Int? {
        chain.forEachIndexed { index, step ->
            try {
                start(step)
                return index
            } catch (_: ActivityNotFoundException) {
                // next step
            } catch (_: SecurityException) {
                // next step: the page exists but needs a permission this app doesn't hold
            }
        }
        return null
    }

    /** The pages to try for [actionType] on [sdkInt], most specific first; empty if none. */
    internal fun chainFor(actionType: ActionType, packageName: String?, sdkInt: Int): List<SettingsTarget> {
        val settings = SettingsTarget(Settings.ACTION_SETTINGS)
        val security = SettingsTarget(Settings.ACTION_SECURITY_SETTINGS)
        return when (actionType) {
            ActionType.OPEN_APP_SETTINGS -> {
                if (packageName == null) return emptyList()
                listOf(SettingsTarget(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageName = packageName), settings)
            }
            ActionType.NOTIFICATION_LISTENER ->
                listOf(SettingsTarget(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS), settings)
            ActionType.ACCESSIBILITY_SETTINGS ->
                listOf(SettingsTarget(Settings.ACTION_ACCESSIBILITY_SETTINGS), settings)
            ActionType.DEVICE_ADMIN_SETTINGS -> listOf(
                SettingsTarget(Intent.ACTION_MAIN, component = DEVICE_ADMIN_ACTIVITY),
                security,
                settings
            )
            ActionType.DEFAULT_APPS_SETTINGS -> listOf(
                SettingsTarget(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
                SettingsTarget(Settings.ACTION_APPLICATION_SETTINGS)
            )
            ActionType.PRIVACY_SETTINGS -> listOf(SettingsTarget(Settings.ACTION_PRIVACY_SETTINGS), settings)
            ActionType.NETWORK_SETTINGS -> listOf(SettingsTarget(Settings.ACTION_WIRELESS_SETTINGS), settings)
            // No Private DNS action exists: network settings with its row highlighted (spec 5)
            ActionType.PRIVATE_DNS_SETTINGS -> listOf(
                SettingsTarget(Settings.ACTION_WIRELESS_SETTINGS, highlightKey = "private_dns_settings"),
                settings
            )
            ActionType.LOCATION_SETTINGS -> listOf(SettingsTarget(Settings.ACTION_LOCATION_SOURCE_SETTINGS), settings)
            ActionType.SECURITY_SETTINGS -> listOf(security, settings)
            ActionType.APP_MANAGEMENT_SETTINGS -> listOf(
                SettingsTarget(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS),
                SettingsTarget(Settings.ACTION_APPLICATION_SETTINGS)
            )
            ActionType.DEVELOPER_SETTINGS ->
                listOf(SettingsTarget(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS), settings)
            ActionType.SCREEN_LOCK_SETTINGS ->
                listOf(SettingsTarget(DevicePolicyManager.ACTION_SET_NEW_PASSWORD), security, settings)
            ActionType.BIOMETRIC_ENROLL -> listOfNotNull(
                SettingsTarget(Settings.ACTION_BIOMETRIC_ENROLL).takeIf { sdkInt >= Build.VERSION_CODES.R },
                @Suppress("DEPRECATION")
                SettingsTarget(Settings.ACTION_FINGERPRINT_ENROLL)
                    .takeIf { sdkInt in Build.VERSION_CODES.P until Build.VERSION_CODES.R },
                security,
                settings
            )
            ActionType.VPN_SETTINGS -> listOf(
                SettingsTarget(Settings.ACTION_VPN_SETTINGS),
                SettingsTarget(Settings.ACTION_WIRELESS_SETTINGS),
                settings
            )
            ActionType.LOCATION_PERMISSIONS -> listOf(
                SettingsTarget(Settings.ACTION_LOCATION_SOURCE_SETTINGS, highlightKey = "app_level_permissions"),
                settings
            )
            ActionType.SYSTEM_UPDATE -> listOf(
                SettingsTarget(SYSTEM_UPDATE_SETTINGS, needsSystemHandler = true),
                SettingsTarget(Settings.ACTION_DEVICE_INFO_SETTINGS),
                settings
            )
            // Hidden action, no permission; WIFI_SCANNING_SETTINGS would need CHANGE_WIFI_STATE
            ActionType.WIFI_SCANNING_SETTINGS -> listOf(
                SettingsTarget(LOCATION_SCANNING_SETTINGS),
                SettingsTarget(Settings.ACTION_LOCATION_SOURCE_SETTINGS),
                settings
            )
            // Permission manager itself needs a system permission. Below Android 10 the privacy
            // action opens Backup in AOSP, so Android 9 goes straight to Apps.
            // The privacy page stays as the fallback on 13+ too (review round 1, L3).
            ActionType.PRIVACY_CONTROLS -> listOfNotNull(
                SettingsTarget(PRIVACY_CONTROLS).takeIf { sdkInt >= Build.VERSION_CODES.TIRAMISU },
                SettingsTarget(Settings.ACTION_PRIVACY_SETTINGS).takeIf { sdkInt >= Build.VERSION_CODES.Q },
                SettingsTarget(Settings.ACTION_APPLICATION_SETTINGS)
            )
            // No unused-apps page before Android 12. MANAGE_UNUSED_APPS is public but needs
            // GRANT_RUNTIME_PERMISSIONS (refused on the Pixel 8, 6 Dec), so it isn't tried.
            ActionType.UNUSED_APPS -> listOfNotNull(
                SettingsTarget(Intent.ACTION_MAIN, component = APP_DASHBOARD_ACTIVITY, highlightKey = "hibernated_apps")
                    .takeIf { sdkInt >= Build.VERSION_CODES.S },
                SettingsTarget(Settings.ACTION_APPLICATION_SETTINGS)
            )
            // Never ends on a hidden action: the public privacy page (10+), then Settings (review round 1, M2)
            ActionType.AD_ID_SETTINGS -> listOfNotNull(
                SettingsTarget(Intent.ACTION_MAIN, component = ADS_IDENTITY_ACTIVITY),
                SettingsTarget(Intent.ACTION_MAIN, component = ADS_SETTINGS_ACTIVITY),
                SettingsTarget(PRIVACY_ADVANCED_SETTINGS).takeIf { sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE },
                SettingsTarget(Settings.ACTION_PRIVACY_SETTINGS).takeIf { sdkInt >= Build.VERSION_CODES.Q },
                settings
            )
            ActionType.INPUT_METHOD_SETTINGS -> listOf(SettingsTarget(Settings.ACTION_INPUT_METHOD_SETTINGS), settings)
        }
    }

    private fun SettingsTarget.toIntent(): Intent {
        // Read before apply {}: inside it, "component" is the Intent's own property
        val explicit = component?.let { ComponentName.unflattenFromString(it) }
        return Intent(action).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            explicit?.let { setComponent(it) }
            packageName?.let { data = Uri.parse("package:$it") }
            highlightKey?.let { key ->
                putExtra(EXTRA_FRAGMENT_ARG_KEY, key)
                putExtra(EXTRA_SHOW_FRAGMENT_ARGS, Bundle().apply { putString(EXTRA_FRAGMENT_ARG_KEY, key) })
            }
        }
    }

    /** Only a system app with priority > 0 really offers updates; others are placeholders. */
    private fun hasSystemHandler(context: Context, action: String): Boolean = try {
        context.packageManager
            .queryIntentActivities(Intent(action), PackageManager.MATCH_SYSTEM_ONLY)
            .any { it.priority > 0 }
    } catch (_: RuntimeException) {
        false
    }

    private fun showToast(context: Context, message: Int) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    // Hidden in android.provider.Settings; no permission needed
    private const val SYSTEM_UPDATE_SETTINGS = "android.settings.SYSTEM_UPDATE_SETTINGS"
    private const val LOCATION_SCANNING_SETTINGS = "android.settings.LOCATION_SCANNING_SETTINGS"
    private const val PRIVACY_CONTROLS = "android.settings.PRIVACY_CONTROLS"
    private const val PRIVACY_ADVANCED_SETTINGS = "android.settings.PRIVACY_ADVANCED_SETTINGS"

    // Explicit activities for pages without a public action; a missing or unexported one
    // throws, and the chain moves on
    private const val DEVICE_ADMIN_ACTIVITY =
        "com.android.settings/com.android.settings.Settings\$DeviceAdminSettingsActivity"
    private const val APP_DASHBOARD_ACTIVITY =
        "com.android.settings/com.android.settings.Settings\$AppDashboardActivity"
    private const val ADS_IDENTITY_ACTIVITY =
        "com.google.android.gms/com.google.android.gms.adsidentity.settings.AdsIdentitySettingsActivity"
    private const val ADS_SETTINGS_ACTIVITY =
        "com.google.android.gms/com.google.android.gms.adid.settings.AdsSettingsActivity"
    private const val EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key"
    private const val EXTRA_SHOW_FRAGMENT_ARGS = ":settings:show_fragment_args"
}
