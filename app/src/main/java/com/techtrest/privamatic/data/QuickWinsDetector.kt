package com.techtrest.privamatic.data

import android.content.Context
import com.techtrest.privamatic.data.model.ActionType
import com.techtrest.privamatic.data.model.PrivacyCheck
import com.techtrest.privamatic.data.model.PrivacyIssue
import com.techtrest.privamatic.data.model.PrivacyScore
import com.techtrest.privamatic.data.model.QuickWin
import com.techtrest.privamatic.data.model.QuickWinType

/**
 * Detects available quick wins based on the current privacy score and manual check states.
 * Only returns quick wins for improvements that are NOT already completed.
 */
object QuickWinsDetector {

    /**
     * Installed app checks eligible for Quick Wins: have a package name,
     * use OPEN_APP_SETTINGS action, and have a non-zero point deduction.
     */
    private val installedAppChecks = PrivacyCheck.entries.filter {
        it.actionType == ActionType.OPEN_APP_SETTINGS && it.pointDeduction > 0
    }

    /**
     * Every fix the user can make in Settings for what [privacyScore] deducts, highest gain
     * first. Pass the trust-adjusted score and the [trusted] set it was adjusted with: gains
     * are the issues' deductions, so trusted apps count for nothing and an Action that would
     * gain nothing is left out. Ties keep the order below (security first). Never an Action
     * for Play Services or an app that came with the phone (v1.6 hard rule).
     */
    fun detectQuickWins(
        privacyScore: PrivacyScore,
        context: Context,
        trusted: Set<String> = emptySet()
    ): List<QuickWin> {
        val quickWins = mutableListOf<QuickWin>()
        val developerOptions = checkDeveloperOptions(privacyScore)

        // System security
        checkScreenLock(privacyScore)?.let { quickWins.add(it) }
        checkBiometrics(privacyScore)?.let { quickWins.add(it) }
        if (developerOptions == null) checkUsbDebugging(privacyScore)?.let { quickWins.add(it) }

        // System service revocations (high impact)
        checkNotificationListeners(privacyScore)?.let { quickWins.add(it) }
        checkAccessibilityServices(privacyScore)?.let { quickWins.add(it) }
        checkDeviceAdmins(privacyScore)?.let { quickWins.add(it) }
        checkBackgroundLocation(privacyScore, trusted)?.let { quickWins.add(it) }

        // Settings toggles
        checkVpn(privacyScore)?.let { quickWins.add(it) }
        checkWifiScanning(privacyScore)?.let { quickWins.add(it) }
        checkAdvertisingId(privacyScore)?.let { quickWins.add(it) }
        checkPrivateDns(privacyScore)?.let { quickWins.add(it) }
        developerOptions?.let { quickWins.add(it) }

        // Default app replacements
        checkDefaultBrowser(privacyScore)?.let { quickWins.add(it) }
        checkDefaultKeyboard(privacyScore)?.let { quickWins.add(it) }
        checkDefaultSms(privacyScore)?.let { quickWins.add(it) }
        checkDefaultEmail(privacyScore)?.let { quickWins.add(it) }
        checkDefaultLauncher(privacyScore)?.let { quickWins.add(it) }

        // Installed app uninstalls
        quickWins.addAll(checkInstalledApps(privacyScore, context))

        // sortedByDescending is stable: ties keep the order above
        return quickWins.filter { it.impact > 0 }.sortedByDescending { it.impact }
    }

    /** The failing, known issue for [check], or null. */
    private fun failing(privacyScore: PrivacyScore, check: PrivacyCheck): PrivacyIssue? =
        privacyScore.issues.find { it.check == check && !it.isSecure && !it.isUnknown }

    private fun passes(privacyScore: PrivacyScore, check: PrivacyCheck): Boolean =
        privacyScore.issues.any { it.check == check && it.isSecure && !it.isUnknown }

    // ===== SYSTEM SECURITY =====

    private fun checkScreenLock(privacyScore: PrivacyScore): QuickWin? =
        failing(privacyScore, PrivacyCheck.SCREEN_LOCK)?.let {
            QuickWin(type = QuickWinType.SET_SCREEN_LOCK, relatedIssue = it)
        }

    /**
     * Only once a screen lock is set (Oliver's call 1): the enrol flow would force a lock too,
     * and Screen lock first keeps the PIN-only choice honest.
     */
    private fun checkBiometrics(privacyScore: PrivacyScore): QuickWin? {
        if (!passes(privacyScore, PrivacyCheck.SCREEN_LOCK)) return null
        return failing(privacyScore, PrivacyCheck.BIOMETRIC_AUTH)?.let {
            QuickWin(type = QuickWinType.SET_UP_BIOMETRICS, relatedIssue = it)
        }
    }

    /** Only when Developer options has no Action of its own; that one includes these points. */
    private fun checkUsbDebugging(privacyScore: PrivacyScore): QuickWin? =
        failing(privacyScore, PrivacyCheck.USB_DEBUGGING)?.let {
            QuickWin(type = QuickWinType.TURN_OFF_USB_DEBUGGING, relatedIssue = it)
        }

    // ===== SYSTEM SERVICE REVOCATIONS =====

    private fun checkNotificationListeners(privacyScore: PrivacyScore): QuickWin? {
        val issue = privacyScore.issues.find { it.check == PrivacyCheck.NOTIFICATION_LISTENER }
        return if (issue != null && !issue.isSecure) {
            QuickWin(
                type = QuickWinType.REVOKE_NOTIFICATION_LISTENERS,
                relatedIssue = issue
            )
        } else null
    }

    private fun checkAccessibilityServices(privacyScore: PrivacyScore): QuickWin? {
        val issue = privacyScore.issues.find { it.check == PrivacyCheck.ACCESSIBILITY_SERVICE }
        return if (issue != null && !issue.isSecure) {
            QuickWin(
                type = QuickWinType.REVOKE_ACCESSIBILITY_SERVICES,
                relatedIssue = issue
            )
        } else null
    }

    private fun checkDeviceAdmins(privacyScore: PrivacyScore): QuickWin? {
        val issue = privacyScore.issues.find { it.check == PrivacyCheck.DEVICE_ADMIN }
        return if (issue != null && !issue.isSecure) {
            QuickWin(
                type = QuickWinType.REVOKE_DEVICE_ADMINS,
                relatedIssue = issue
            )
        } else null
    }

    private fun checkBackgroundLocation(privacyScore: PrivacyScore, trusted: Set<String>): QuickWin? =
        failing(privacyScore, PrivacyCheck.BACKGROUND_LOCATION_APPS)?.let {
            QuickWin(
                type = QuickWinType.REVIEW_BACKGROUND_LOCATION,
                relatedIssue = it,
                // The apps its gain counts: trusted ones cost nothing, so they aren't named
                appCount = it.flaggedPackages.count { pkg -> pkg !in trusted }
            )
        }

    // ===== SETTINGS TOGGLES =====

    /**
     * While a VPN is active the scorer passes Private DNS (NetworkSecurityChecker), so turning
     * one on also clears Private DNS's current deduction (Oliver's call 4). Private DNS keeps
     * its own Action at its own points.
     */
    private fun checkVpn(privacyScore: PrivacyScore): QuickWin? =
        failing(privacyScore, PrivacyCheck.VPN_CONNECTION)?.let {
            QuickWin(
                type = QuickWinType.TURN_ON_VPN,
                relatedIssue = it,
                alsoFixes = listOfNotNull(failing(privacyScore, PrivacyCheck.PRIVATE_DNS))
            )
        }

    private fun checkWifiScanning(privacyScore: PrivacyScore): QuickWin? {
        val issue = privacyScore.issues.find { it.check == PrivacyCheck.WIFI_SCANNING }
        return if (issue != null && !issue.isSecure) {
            QuickWin(
                type = QuickWinType.DISABLE_WIFI_SCANNING,
                relatedIssue = issue
            )
        } else null
    }

    private fun checkAdvertisingId(privacyScore: PrivacyScore): QuickWin? {
        val issue = privacyScore.issues.find { it.check == PrivacyCheck.ADVERTISING_ID }
        return if (issue != null && !issue.isSecure) {
            QuickWin(
                type = QuickWinType.DISABLE_ADVERTISING_ID,
                relatedIssue = issue
            )
        } else null
    }

    /** Automatic (partial) asks for a provider; off or no provider asks to turn it on (spec 4.3). */
    private fun checkPrivateDns(privacyScore: PrivacyScore): QuickWin? {
        val issue = privacyScore.issues.find { it.check == PrivacyCheck.PRIVATE_DNS }
        return if (issue != null && !issue.isSecure) {
            QuickWin(
                type = if (issue.isPartial) QuickWinType.SET_PRIVATE_DNS_PROVIDER else QuickWinType.ENABLE_PRIVATE_DNS,
                relatedIssue = issue
            )
        } else null
    }

    /**
     * Turning Developer options off also turns USB debugging off, so the win includes USB
     * debugging's points while it is currently on (an unknown result costs nothing, so it
     * adds nothing).
     * No win while Developer options are unknown: on Android 17 the setting is redacted, so
     * turning them off can't be confirmed and the promised +1 would never reach the score.
     */
    internal fun checkDeveloperOptions(privacyScore: PrivacyScore): QuickWin? {
        val issue = privacyScore.issues.find { it.check == PrivacyCheck.DEVELOPER_OPTIONS }
        return if (issue != null && !issue.isSecure && !issue.isUnknown) {
            val usbDebugging = privacyScore.issues.find {
                it.check == PrivacyCheck.USB_DEBUGGING && !it.isSecure && !it.isUnknown
            }
            QuickWin(
                type = QuickWinType.DISABLE_DEVELOPER_OPTIONS,
                relatedIssue = issue,
                alsoFixes = listOfNotNull(usbDebugging)
            )
        } else null
    }

    // ===== DEFAULT APP REPLACEMENTS =====

    private fun checkDefaultBrowser(privacyScore: PrivacyScore): QuickWin? {
        val issue = privacyScore.issues.find { it.check == PrivacyCheck.DEFAULT_BROWSER }
        return if (issue != null && !issue.isSecure) {
            QuickWin(
                type = QuickWinType.REPLACE_BROWSER,
                relatedIssue = issue,
                currentAppName = issue.appName
            )
        } else null
    }

    private fun checkDefaultKeyboard(privacyScore: PrivacyScore): QuickWin? {
        val issue = privacyScore.issues.find { it.check == PrivacyCheck.DEFAULT_KEYBOARD }
        return if (issue != null && !issue.isSecure) {
            QuickWin(
                type = QuickWinType.REPLACE_KEYBOARD,
                relatedIssue = issue,
                currentAppName = issue.appName
            )
        } else null
    }

    private fun checkDefaultSms(privacyScore: PrivacyScore): QuickWin? {
        val issue = privacyScore.issues.find { it.check == PrivacyCheck.DEFAULT_SMS }
        return if (issue != null && !issue.isSecure) {
            QuickWin(
                type = QuickWinType.REPLACE_DEFAULT_SMS,
                relatedIssue = issue,
                currentAppName = issue.appName
            )
        } else null
    }

    private fun checkDefaultEmail(privacyScore: PrivacyScore): QuickWin? {
        val issue = privacyScore.issues.find { it.check == PrivacyCheck.DEFAULT_EMAIL }
        return if (issue != null && !issue.isSecure) {
            QuickWin(
                type = QuickWinType.REPLACE_DEFAULT_EMAIL,
                relatedIssue = issue,
                currentAppName = issue.appName
            )
        } else null
    }

    private fun checkDefaultLauncher(privacyScore: PrivacyScore): QuickWin? {
        val issue = privacyScore.issues.find { it.check == PrivacyCheck.DEFAULT_LAUNCHER }
        return if (issue != null && !issue.isSecure) {
            QuickWin(
                type = QuickWinType.REPLACE_DEFAULT_LAUNCHER,
                relatedIssue = issue,
                currentAppName = issue.appName
            )
        } else null
    }

    // ===== INSTALLED APP UNINSTALLS =====

    private fun checkInstalledApps(privacyScore: PrivacyScore, context: Context): List<QuickWin> {
        return installedAppChecks.mapNotNull { check ->
            val issue = privacyScore.issues.find { it.check == check }
            if (issue != null && !issue.isSecure && !issue.isSystemApp) {
                QuickWin(
                    type = QuickWinType.UNINSTALL_APP,
                    relatedIssue = issue,
                    currentAppName = context.getString(check.displayName)
                )
            } else null
        }
    }
}
