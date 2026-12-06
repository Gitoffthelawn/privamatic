package com.techtrest.privamatic.data.scanner.checks

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import com.techtrest.privamatic.R
import com.techtrest.privamatic.data.model.PrivacyCheck
import com.techtrest.privamatic.data.model.PrivacyIssue

class NetworkSecurityChecker(private val context: Context) {

    fun checkVpnConnection(): PrivacyIssue {
        return try {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return unknownVpn("Connectivity service not available on this device")
            val hasVpn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val network = connectivityManager.activeNetwork
                val capabilities = connectivityManager.getNetworkCapabilities(network)
                capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
            } else {
                false
            }

            PrivacyIssue(
                check = PrivacyCheck.VPN_CONNECTION,
                isSecure = hasVpn,
                currentStatus = if (hasVpn) "Active" else "Not active",
                technicalDetails = if (hasVpn)
                    "Checked using NetworkCapabilities.TRANSPORT_VPN"
                else
                    "Checked using NetworkCapabilities.TRANSPORT_VPN\nTip: consider enabling Always-On VPN in Settings → Network → VPN"
            )
        } catch (e: Exception) {
            unknownVpn("Error: ${e.message}")
        }
    }

    /**
     * Undetermined results cost 0 points and display as unknown, but stay isSecure = false
     * so the related quick win and tips still appear.
     */
    private fun unknownVpn(details: String) = PrivacyIssue(
        check = PrivacyCheck.VPN_CONNECTION,
        isSecure = false,
        isUnknown = true,
        customPointDeduction = 0,
        currentStatus = context.getString(R.string.status_vpn_unknown),
        technicalDetails = details
    )

    fun checkPrivateDns(): PrivacyIssue = checkPrivateDns(Build.VERSION.SDK_INT)

    /**
     * [sdkInt] is a parameter so tests can take the Android 9+ path (SDK_INT is 0 in unit tests);
     * [readGlobal] and [vpnActive] let tests stand in for Settings.Global and the network.
     */
    internal fun checkPrivateDns(
        sdkInt: Int,
        readGlobal: (String) -> String? = { Settings.Global.getString(context.contentResolver, it) },
        vpnActive: () -> Boolean = { isVpnActive() }
    ): PrivacyIssue {
        return try {
            if (sdkInt >= Build.VERSION_CODES.P) {
                // "" is unset too, as in AOSP's TextUtils.isEmpty (review round 1, M1)
                val privateDnsMode = readGlobal("private_dns_mode")?.ifEmpty { null }
                val hostname = readGlobal("private_dns_specifier")
                // Read only when the mode is unset (Oliver, 6 Dec). A hidden key: if it can't be
                // read, it counts as unset, so the VPN rule and Automatic still apply (M2)
                val defaultMode = if (privateDnsMode == null) {
                    try {
                        readGlobal("private_dns_default_mode")
                    } catch (_: Exception) {
                        null
                    }
                } else {
                    null
                }
                privateDnsIssue(privateDnsMode, hostname, defaultMode, vpnActive = vpnActive)
            } else {
                // Private DNS not available before Android 9
                PrivacyIssue(
                    check = PrivacyCheck.PRIVATE_DNS,
                    isSecure = true, // Don't penalize older devices
                    currentStatus = context.getString(R.string.status_private_dns_not_available),
                    technicalDetails = "Private DNS requires Android 9 (API 28) or higher"
                )
            }
        } catch (e: Exception) {
            unknownPrivateDns("Error: ${e.message}")
        }
    }

    /**
     * The Private DNS result for the setting, with the VPN rule on top (Oliver's call 4): an
     * active VPN tunnels DNS through its encrypted connection, so a failing or partial setting
     * passes while one is up. [vpnActive] is asked only when the setting doesn't pass.
     */
    internal fun privateDnsIssue(
        privateDnsMode: String?,
        hostname: String?,
        defaultMode: String? = null,
        vpnActive: () -> Boolean
    ): PrivacyIssue {
        val rawIssue = privateDnsIssueForMode(privateDnsMode, hostname, defaultMode)
        return if (!rawIssue.isSecure && vpnActive()) {
            PrivacyIssue(
                check = PrivacyCheck.PRIVATE_DNS,
                isSecure = true,
                currentStatus = context.getString(R.string.status_private_dns_vpn),
                technicalDetails = "Private DNS is not configured, but an active VPN handles DNS routing"
            )
        } else {
            rawIssue
        }
    }

    /**
     * Maps the private_dns_mode setting to a result (spec 4.3, Oliver 23 Nov). AOSP defines only
     * "off", "opportunistic" and "hostname"; unset means Android's default, Automatic (call 16).
     * Automatic costs half the points: it encrypts only on networks that support it and silently
     * falls back otherwise. Judged by the setting only, never by the current network.
     *
     * An unset mode first takes the phone's own default, private_dns_default_mode, when it sets
     * one (Oliver, 6 Dec), so the result matches what the phone's settings show; only when both
     * are unset is it Automatic.
     */
    internal fun privateDnsIssueForMode(privateDnsMode: String?, hostname: String?, defaultMode: String? = null): PrivacyIssue {
        // An empty value is unset, as in AOSP's TextUtils.isEmpty (review round 1, M1)
        val mode = privateDnsMode?.ifEmpty { null }
        val default = defaultMode?.ifEmpty { null }
        if (mode == null && default != null) {
            val issue = privateDnsIssueForMode(default, hostname)
            return issue.copy(
                technicalDetails = "private_dns_mode not set; private_dns_default_mode: $default (${issue.technicalDetails})"
            )
        }
        return when (mode) {
            "hostname" -> if (!hostname.isNullOrEmpty()) {
                PrivacyIssue(
                    check = PrivacyCheck.PRIVATE_DNS,
                    isSecure = true,
                    currentStatus = context.getString(R.string.fmt_status_private_dns_provider_set, hostname),
                    technicalDetails = "Hostname: $hostname"
                )
            } else {
                PrivacyIssue(
                    check = PrivacyCheck.PRIVATE_DNS,
                    isSecure = false,
                    currentStatus = context.getString(R.string.status_private_dns_no_provider),
                    technicalDetails = "Hostname mode is active but no hostname is provided"
                )
            }
            "opportunistic", null -> PrivacyIssue(
                check = PrivacyCheck.PRIVATE_DNS,
                isSecure = false,
                isPartial = true,
                // Both keys unset: the phone doesn't state its mode, and some (Samsung) show Off
                currentStatus = if (mode == null) {
                    context.getString(R.string.status_private_dns_unset)
                } else {
                    context.getString(R.string.status_private_dns_automatic)
                },
                technicalDetails = if (mode == null) {
                    "private_dns_mode not set: Android's default, Automatic (opportunistic)"
                } else {
                    "private_dns_mode: opportunistic"
                }
            )
            "off" -> PrivacyIssue(
                check = PrivacyCheck.PRIVATE_DNS,
                isSecure = false,
                currentStatus = context.getString(R.string.status_private_dns_off),
                technicalDetails = "Disabled"
            )
            // A value outside the AOSP set: the real mode can't be read, so it is unknown
            else -> unknownPrivateDns("Unknown mode: $mode")
        }
    }

    /** Same unknown rule as [unknownVpn]: 0 points, unknown display, quick win kept. */
    private fun unknownPrivateDns(details: String) = PrivacyIssue(
        check = PrivacyCheck.PRIVATE_DNS,
        isSecure = false,
        isUnknown = true,
        customPointDeduction = 0,
        currentStatus = context.getString(R.string.status_private_dns_unknown),
        technicalDetails = details
    )

    private fun isVpnActive(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val capabilities = cm.getNetworkCapabilities(cm.activeNetwork)
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Check if advertising ID has been manually verified as deleted.
     * Reads a persisted boolean from SharedPreferences written by AdIdVerificationScreen.
     * Auto-passes when Play Services is absent, disabled or replaced by microG — there is no
     * Google-served Advertising ID to delete.
     *
     * Deliberate exception to the unknown rule (unknown = 0 points): the Ad ID state can't
     * be read without declaring Google's AD_ID permission (apps targeting Android 13+ that
     * lack it only get zeros back), so the app never detects it. The -5 until the user
     * confirms is an intentional nudge towards the quick win, and the confirmation is
     * user-reported. The status says "not verified", never that the Ad ID was found active.
     */
    fun checkAdvertisingId(): PrivacyIssue {
        // Only real, enabled Play Services serves a Google Advertising ID. Absent, disabled
        // and microG are read through GoogleServicesChecker so both checks agree.
        val playServices = GoogleServicesChecker(context).playServicesState()
        if (!playServices.servesAdvertisingId) {
            val status = when (playServices) {
                PlayServicesState.MICROG -> R.string.status_ad_id_not_applicable_microg
                PlayServicesState.DISABLED -> R.string.status_ad_id_not_applicable_disabled
                else -> R.string.status_ad_id_not_applicable
            }
            return PrivacyIssue(
                check = PrivacyCheck.ADVERTISING_ID,
                isSecure = true,
                currentStatus = context.getString(status)
            )
        }

        val prefs = context.getSharedPreferences(AD_ID_PREFS_NAME, Context.MODE_PRIVATE)
        val isVerified = prefs.getBoolean(KEY_AD_ID_VERIFIED, false)
        return if (isVerified) {
            PrivacyIssue(
                check = PrivacyCheck.ADVERTISING_ID,
                isSecure = true,
                currentStatus = "Disabled (self-reported)"
            )
        } else {
            PrivacyIssue(
                check = PrivacyCheck.ADVERTISING_ID,
                isSecure = false,
                currentStatus = context.getString(R.string.status_ad_id_not_verified)
            )
        }
    }

    companion object {
        internal const val AD_ID_PREFS_NAME = "ad_id_prefs"
        internal const val KEY_AD_ID_VERIFIED = "ad_id_verified"
        internal const val KEY_AD_ID_TIMESTAMP = "ad_id_verified_timestamp"
    }
}
