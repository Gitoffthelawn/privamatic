package com.techtrest.privamatic.ui.utils

import android.provider.Settings
import com.techtrest.privamatic.R
import com.techtrest.privamatic.data.model.ActionType
import com.techtrest.privamatic.data.model.ManualCheckType
import com.techtrest.privamatic.data.model.PrivacyCheck
import com.techtrest.privamatic.data.model.PrivacyIssue
import com.techtrest.privamatic.data.model.QuickWinType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * v1.6 run 6 (spec docs/decisions/v1.6-fix-to-result.md, 4.7 and section 5): every settings
 * button opens the most specific page first and falls back in order; failing rows get buttons.
 */
class DeepLinksTest {

    private fun actions(type: ActionType, sdk: Int) = IntentHelper.chainFor(type, null, sdk).map { it.action }

    private fun chain(type: ActionType, sdk: Int) = IntentHelper.chainFor(type, null, sdk)

    // ===== Section 5 chains =====

    @Test
    fun `Wi-Fi scanning opens the scanning page, then Location`() {
        for (sdk in listOf(28, 35, 37)) assertEquals(
            listOf("android.settings.LOCATION_SCANNING_SETTINGS", Settings.ACTION_LOCATION_SOURCE_SETTINGS, Settings.ACTION_SETTINGS),
            actions(ActionType.WIFI_SCANNING_SETTINGS, sdk)
        )
    }

    @Test
    fun `Wi-Fi scanning never uses the page that needs CHANGE_WIFI_STATE`() {
        assertTrue(actions(ActionType.WIFI_SCANNING_SETTINGS, 37).none { it == "android.settings.WIFI_SCANNING_SETTINGS" })
    }

    @Test
    fun `Camera and mic review opens Privacy controls on 13+, then the privacy page (review L3)`() {
        for (sdk in listOf(33, 35, 37)) assertEquals(
            listOf("android.settings.PRIVACY_CONTROLS", Settings.ACTION_PRIVACY_SETTINGS, Settings.ACTION_APPLICATION_SETTINGS),
            actions(ActionType.PRIVACY_CONTROLS, sdk)
        )
    }

    @Test
    fun `Camera and mic review starts at the privacy page on 10 to 12`() {
        for (sdk in listOf(29, 31, 32)) assertEquals(
            listOf(Settings.ACTION_PRIVACY_SETTINGS, Settings.ACTION_APPLICATION_SETTINGS),
            actions(ActionType.PRIVACY_CONTROLS, sdk)
        )
    }

    @Test
    fun `Camera and mic review skips the privacy page on 9, where it opens Backup`() {
        assertEquals(listOf(Settings.ACTION_APPLICATION_SETTINGS), actions(ActionType.PRIVACY_CONTROLS, 28))
    }

    @Test
    fun `Unused apps on 12+ opens Apps with the row highlighted, then the app list`() {
        // MANAGE_UNUSED_APPS needs GRANT_RUNTIME_PERMISSIONS: refused on the Pixel 8 (6 Dec), so not tried
        val c = chain(ActionType.UNUSED_APPS, 31)
        assertEquals("com.android.settings/com.android.settings.Settings\$AppDashboardActivity", c[0].component)
        assertEquals("hibernated_apps", c[0].highlightKey)
        assertEquals(Settings.ACTION_APPLICATION_SETTINGS, c.last().action)
        assertEquals(2, c.size)
        assertTrue(c.none { it.action == "android.intent.action.MANAGE_UNUSED_APPS" })
    }

    @Test
    fun `Unused apps below 12 opens the app list`() {
        assertEquals(listOf(Settings.ACTION_APPLICATION_SETTINGS), actions(ActionType.UNUSED_APPS, 28))
    }

    @Test
    fun `Advertising ID tries the two Play services pages, then the version's privacy page`() {
        fun components(sdk: Int) = chain(ActionType.AD_ID_SETTINGS, sdk).mapNotNull { it.component }
        val gms = listOf(
            "com.google.android.gms/com.google.android.gms.adsidentity.settings.AdsIdentitySettingsActivity",
            "com.google.android.gms/com.google.android.gms.adid.settings.AdsSettingsActivity"
        )
        for (sdk in listOf(28, 30, 34)) assertEquals(gms, components(sdk))
        // Review round 1, M2: public pages after the hidden one, and Settings on every version
        assertEquals(
            listOf("android.settings.PRIVACY_ADVANCED_SETTINGS", Settings.ACTION_PRIVACY_SETTINGS, Settings.ACTION_SETTINGS),
            actions(ActionType.AD_ID_SETTINGS, 34).drop(2)
        )
        assertEquals(listOf(Settings.ACTION_PRIVACY_SETTINGS, Settings.ACTION_SETTINGS), actions(ActionType.AD_ID_SETTINGS, 30).drop(2))
        assertEquals(listOf(Settings.ACTION_SETTINGS), actions(ActionType.AD_ID_SETTINGS, 28).drop(2))
    }

    private val hiddenActions = setOf(
        "android.settings.SYSTEM_UPDATE_SETTINGS",
        "android.settings.LOCATION_SCANNING_SETTINGS",
        "android.settings.PRIVACY_CONTROLS",
        "android.settings.PRIVACY_ADVANCED_SETTINGS"
    )

    @Test
    fun `no chain ends on a hidden action or an explicit component (review M2)`() {
        for (type in ActionType.values()) for (sdk in 28..37) {
            val last = IntentHelper.chainFor(type, "com.example", sdk).last()
            assertFalse("$type on $sdk ends on ${last.action}", last.action in hiddenActions)
            assertNull("$type on $sdk ends on a component", last.component)
        }
    }

    @Test
    fun `a component that doesn't parse is skipped, never launched as a bare main intent (review L5)`() {
        val broken = SettingsTarget(android.content.Intent.ACTION_MAIN, component = "com.android.settings.NoSlash")
        val trailing = SettingsTarget(android.content.Intent.ACTION_MAIN, component = "com.android.settings/")
        val settings = SettingsTarget(Settings.ACTION_SETTINGS)
        assertEquals(listOf(settings), IntentHelper.usableSteps(listOf(broken, trailing, settings)) { true })
    }

    @Test
    fun `every component in the chains parses`() {
        for (type in ActionType.values()) for (sdk in 28..37) {
            val c = IntentHelper.chainFor(type, "com.example", sdk)
            assertEquals("$type on $sdk", c, IntentHelper.usableSteps(c) { true })
        }
    }

    @Test
    fun `keyboard opens on-screen keyboard settings, then Settings (call 15)`() {
        assertEquals(
            listOf(Settings.ACTION_INPUT_METHOD_SETTINGS, Settings.ACTION_SETTINGS),
            actions(ActionType.INPUT_METHOD_SETTINGS, 35)
        )
    }

    @Test
    fun `device admin opens the device admin list, then Security, then Settings`() {
        val c = chain(ActionType.DEVICE_ADMIN_SETTINGS, 35)
        assertEquals("com.android.settings/com.android.settings.Settings\$DeviceAdminSettingsActivity", c[0].component)
        assertEquals(listOf(Settings.ACTION_SECURITY_SETTINGS, Settings.ACTION_SETTINGS), c.drop(1).map { it.action })
    }

    @Test
    fun `every Private DNS entry point opens the one highlighted chain (consolidation)`() {
        // Both Quick Wins and the check row (off and Automatic). The VPN Action's "includes
        // Private DNS" line is text only: it has no button of its own.
        val entryPoints = listOf(
            QuickWinType.ENABLE_PRIVATE_DNS.actionType,
            QuickWinType.SET_PRIVATE_DNS_PROVIDER.actionType,
            PrivacyIssue(PrivacyCheck.PRIVATE_DNS, isSecure = false, currentStatus = "").rowActionType,
            PrivacyIssue(PrivacyCheck.PRIVATE_DNS, isSecure = false, currentStatus = "", isPartial = true).rowActionType
        )
        assertEquals(listOf(ActionType.PRIVATE_DNS_SETTINGS), entryPoints.distinct())
        for (sdk in 28..37) {
            val c = chain(ActionType.PRIVATE_DNS_SETTINGS, sdk)
            assertEquals(listOf(Settings.ACTION_WIRELESS_SETTINGS, Settings.ACTION_SETTINGS), c.map { it.action })
            assertEquals(listOf("private_dns_settings", null), c.map { it.highlightKey })
        }
    }

    @Test
    fun `every link type has a caller (review L4)`() {
        val used = QuickWinType.entries.mapNotNull { it.actionType } +
            PrivacyCheck.entries.mapNotNull { it.actionType } +
            ManualCheckType.entries.map { it.settingsActionType } +
            ActionType.AD_ID_SETTINGS // the Ad ID screen's own button
        assertEquals(emptySet<ActionType>(), ActionType.entries.toSet() - used.toSet())
    }

    @Test
    fun `an explicit component never gets the nearest-page toast`() {
        val c = chain(ActionType.DEVICE_ADMIN_SETTINGS, 35)
        assertFalse(IntentHelper.showsNearestPageToast(c, 0))
        assertFalse(IntentHelper.showsNearestPageToast(c, 1))
    }

    // ===== Quick Wins and manual reviews use the chains =====

    @Test
    fun `keyboard and Wi-Fi scanning Quick Wins open their own pages`() {
        assertEquals(ActionType.INPUT_METHOD_SETTINGS, QuickWinType.REPLACE_KEYBOARD.actionType)
        assertEquals(ActionType.WIFI_SCANNING_SETTINGS, QuickWinType.DISABLE_WIFI_SCANNING.actionType)
        assertEquals(ActionType.AD_ID_SETTINGS, QuickWinType.DISABLE_ADVERTISING_ID.actionType)
    }

    @Test
    fun `manual reviews open their specific pages`() {
        assertEquals(ActionType.LOCATION_PERMISSIONS, ManualCheckType.LOCATION_ALWAYS_ON.settingsActionType)
        assertEquals(ActionType.PRIVACY_CONTROLS, ManualCheckType.CAMERA_MIC_ACCESS.settingsActionType)
        assertEquals(ActionType.UNUSED_APPS, ManualCheckType.UNUSED_APPS.settingsActionType)
        assertEquals(ActionType.AD_ID_SETTINGS, ManualCheckType.ADVERTISING_ID_CHECK.settingsActionType)
    }

    // ===== Row buttons (4.7) =====

    private val rowButtons = mapOf(
        PrivacyCheck.SCREEN_LOCK to ActionType.SCREEN_LOCK_SETTINGS,
        PrivacyCheck.BIOMETRIC_AUTH to ActionType.BIOMETRIC_ENROLL,
        PrivacyCheck.USB_DEBUGGING to ActionType.DEVELOPER_SETTINGS,
        PrivacyCheck.DEVELOPER_OPTIONS to ActionType.DEVELOPER_SETTINGS,
        PrivacyCheck.VPN_CONNECTION to ActionType.VPN_SETTINGS,
        PrivacyCheck.PRIVATE_DNS to ActionType.PRIVATE_DNS_SETTINGS,
        PrivacyCheck.WIFI_SCANNING to ActionType.WIFI_SCANNING_SETTINGS,
        PrivacyCheck.FIND_MY_DEVICE to ActionType.SECURITY_SETTINGS,
        PrivacyCheck.SECURITY_PATCH to ActionType.SYSTEM_UPDATE,
        PrivacyCheck.BACKGROUND_LOCATION_APPS to ActionType.LOCATION_PERMISSIONS,
        PrivacyCheck.DEFAULT_KEYBOARD to ActionType.INPUT_METHOD_SETTINGS
    )

    private fun failing(check: PrivacyCheck) = PrivacyIssue(check, isSecure = false, currentStatus = "")

    @Test
    fun `failing rows get their button and a label`() {
        for ((check, action) in rowButtons) {
            assertEquals(check.name, action, failing(check).rowActionType)
            assertNotNull(check.name, check.actionLabel)
        }
    }

    @Test
    fun `passing rows get no button, also Biometrics with its passing note`() {
        for (check in rowButtons.keys) {
            assertNull(check.name, PrivacyIssue(check, isSecure = true, currentStatus = "").rowActionType)
        }
    }

    @Test
    fun `unknown rows of the new buttons keep none until run 10`() {
        val newButtons = rowButtons.keys - setOf(
            PrivacyCheck.SECURITY_PATCH, PrivacyCheck.BACKGROUND_LOCATION_APPS, PrivacyCheck.DEFAULT_KEYBOARD
        )
        for (check in newButtons) {
            val unknown = PrivacyIssue(check, isSecure = false, isUnknown = true, customPointDeduction = 0, currentStatus = "")
            assertNull(check.name, unknown.rowActionType)
        }
    }

    @Test
    fun `an unknown row that had a button before keeps it`() {
        val unknown = PrivacyIssue(
            PrivacyCheck.NOTIFICATION_LISTENER, isSecure = false, isUnknown = true, customPointDeduction = 0, currentStatus = ""
        )
        assertEquals(ActionType.NOTIFICATION_LISTENER, unknown.rowActionType)
    }

    // ===== Copy (4.7 and the STATE copy item) =====

    private val strings: Map<String, String> by lazy {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/values/strings.xml")).documentElement
        val nodes = root.getElementsByTagName("string")
        (0 until nodes.length).map { nodes.item(it) as Element }.associate { it.getAttribute("name") to it.textContent }
    }

    private fun text(name: String) = requireNotNull(strings[name]) { "missing string $name" }

    @Test
    fun `screen lock advice says search, not a path that differs by phone`() {
        val s = text("privacy_check_screen_lock_recommendation")
        assertFalse(s, "Settings > Security" in s)
        assertTrue(s, "In Settings, search for Screen lock" in s)
    }

    @Test
    fun `no recommendation of a row with a button names a menu path`() {
        val names = listOf(
            "privacy_check_screen_lock_recommendation", "privacy_check_biometric_auth_recommendation",
            "privacy_check_usb_debugging_recommendation", "privacy_check_developer_options_recommendation",
            "privacy_check_private_dns_recommendation", "privacy_check_wifi_scanning_recommendation",
            "privacy_check_find_my_device_recommendation", "privacy_check_background_location_apps_recommendation",
            "privacy_check_security_patch_recommendation", "privacy_check_device_admin_recommendation",
            "privacy_check_notification_listener_recommendation"
        )
        for (n in names) assertFalse("$n: ${text(n)}", "Settings >" in text(n))
    }

    @Test
    fun `Permission manager step says how to find it`() {
        assertEquals("Open Permission manager (in Settings, search for it)", text("copy_manual_step_nav_privacy_permissions"))
    }

    @Test
    fun `Location review warns about apps that came with the phone`() {
        assertTrue(text("copy_manual_location_step_5").contains("For apps that came with your phone, Android may warn that basic features stop working."))
    }

    @Test
    fun `Find My Device unknown status is plain`() {
        assertEquals("Can\\'t be read on Android 14 and later. Check it in Settings.", text("status_find_my_device_unknown"))
    }

    @Test
    fun `Location access count sits on its own line, not like step 1 of a list`() {
        val s = text("fmt_quick_win_review_background_location_description")
        assertTrue(s, s.startsWith("Apps that can see your location all the time: %d\\n"))
    }

    @Test
    fun `keyboard Quick Win steps use its button`() {
        val s = text("quick_win_replace_keyboard_instructions")
        assertTrue(s, "Open keyboard settings" in s)
        assertEquals("Open keyboard settings", text("quick_win_replace_keyboard_action"))
        assertTrue(R.string.quick_win_replace_keyboard_action != 0)
    }
}
