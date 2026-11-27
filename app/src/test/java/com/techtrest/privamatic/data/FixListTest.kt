package com.techtrest.privamatic.data

import android.content.Context
import com.techtrest.privamatic.data.model.PrivacyCheck
import com.techtrest.privamatic.data.model.PrivacyIssue
import com.techtrest.privamatic.data.model.PrivacyScore
import com.techtrest.privamatic.data.model.QuickWin
import com.techtrest.privamatic.data.model.QuickWinType
import com.techtrest.privamatic.data.scanner.PrivacyScoreCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * v1.6 run 4 (spec docs/decisions/v1.6-fix-to-result.md, 4.1): Actions are every fixable
 * deduction, ranked by what the scan deducted (trust-adjusted), with combined gains only where
 * the scorer guarantees them, and never an Action for an app that came with the phone.
 */
class FixListTest {

    private val context: Context = mock(Context::class.java)

    private fun fail(check: PrivacyCheck, points: Int? = null, vararg packages: String) = PrivacyIssue(
        check = check, isSecure = false, currentStatus = "",
        customPointDeduction = points, flaggedPackages = packages.toList()
    )

    private fun pass(check: PrivacyCheck) = PrivacyIssue(check = check, isSecure = true, currentStatus = "")

    private fun unknown(check: PrivacyCheck) = PrivacyIssue(
        check = check, isSecure = false, isUnknown = true, currentStatus = "", customPointDeduction = 0
    )

    private fun score(vararg issues: PrivacyIssue): PrivacyScore =
        PrivacyScoreCalculator.calculateScore(issues.toList(), 15)

    private fun wins(vararg issues: PrivacyIssue): List<QuickWin> =
        QuickWinsDetector.detectQuickWins(score(*issues), context)

    private fun List<QuickWin>.of(type: QuickWinType): QuickWin? = singleOrNull { it.type == type }

    // ===== Gain = what the scan deducted, trust-adjusted =====

    @Test
    fun `three untrusted notification listeners show +15, not +5`() {
        val raw = score(fail(PrivacyCheck.NOTIFICATION_LISTENER, 15, "a", "b", "c"))
        val adjusted = TrustedAppsAdjuster.computeAdjustedScore(raw, emptySet())
        val win = QuickWinsDetector.detectQuickWins(adjusted, context)
            .of(QuickWinType.REVOKE_NOTIFICATION_LISTENERS)!!
        assertEquals(15, win.impact)
    }

    @Test
    fun `one of three listeners trusted shows +10`() {
        val raw = score(fail(PrivacyCheck.NOTIFICATION_LISTENER, 15, "a", "b", "c"))
        val adjusted = TrustedAppsAdjuster.computeAdjustedScore(raw, setOf("a"))
        val win = QuickWinsDetector.detectQuickWins(adjusted, context)
            .of(QuickWinType.REVOKE_NOTIFICATION_LISTENERS)!!
        assertEquals(10, win.impact)
    }

    @Test
    fun `every listener trusted shows no Action`() {
        val raw = score(fail(PrivacyCheck.NOTIFICATION_LISTENER, 15, "a", "b", "c"))
        val adjusted = TrustedAppsAdjuster.computeAdjustedScore(raw, setOf("a", "b", "c"))
        assertNull(QuickWinsDetector.detectQuickWins(adjusted, context).of(QuickWinType.REVOKE_NOTIFICATION_LISTENERS))
    }

    @Test
    fun `accessibility, device admin and background location gains come from the issue`() {
        val w = wins(
            fail(PrivacyCheck.ACCESSIBILITY_SERVICE, 10, "a", "b"),
            fail(PrivacyCheck.DEVICE_ADMIN, 6, "c", "d"),
            fail(PrivacyCheck.BACKGROUND_LOCATION_APPS, 12, "e", "f", "g")
        )
        assertEquals(10, w.of(QuickWinType.REVOKE_ACCESSIBILITY_SERVICES)!!.impact)
        assertEquals(6, w.of(QuickWinType.REVOKE_DEVICE_ADMINS)!!.impact)
        assertEquals(12, w.of(QuickWinType.REVIEW_BACKGROUND_LOCATION)!!.impact)
    }

    @Test
    fun `every Action's gain is what the scan deducted for what it clears`() {
        val issues = listOf(
            fail(PrivacyCheck.SCREEN_LOCK),
            fail(PrivacyCheck.NOTIFICATION_LISTENER, 15, "a", "b", "c"),
            fail(PrivacyCheck.VPN_CONNECTION),
            fail(PrivacyCheck.PRIVATE_DNS, 3),
            fail(PrivacyCheck.DEVELOPER_OPTIONS),
            fail(PrivacyCheck.USB_DEBUGGING),
            fail(PrivacyCheck.DEFAULT_BROWSER),
            fail(PrivacyCheck.FACEBOOK_APP, 1, "com.facebook.katana")
        )
        for (win in wins(*issues.toTypedArray())) {
            val cleared = listOfNotNull(win.relatedIssue) + win.alsoFixes
            assertEquals(win.type.name, cleared.sumOf { it.pointDeduction }, win.impact)
            assertTrue(win.type.name, cleared.all { it in issues })
        }
    }

    @Test
    fun `an Action that gains nothing is not shown`() {
        // An unknown result costs 0 points, so clearing it would show +0
        val w = wins(unknown(PrivacyCheck.SCREEN_LOCK), unknown(PrivacyCheck.VPN_CONNECTION))
        assertTrue(w.toString(), w.isEmpty())
    }

    // ===== New Actions =====

    @Test
    fun `screen lock Action shows its deduction when there is no lock`() {
        assertEquals(11, wins(fail(PrivacyCheck.SCREEN_LOCK)).of(QuickWinType.SET_SCREEN_LOCK)!!.impact)
        assertNull(wins(pass(PrivacyCheck.SCREEN_LOCK)).of(QuickWinType.SET_SCREEN_LOCK))
    }

    @Test
    fun `no Biometrics Action while there is no screen lock`() {
        val w = wins(fail(PrivacyCheck.SCREEN_LOCK), fail(PrivacyCheck.BIOMETRIC_AUTH))
        assertNull(w.of(QuickWinType.SET_UP_BIOMETRICS))
        assertTrue(w.of(QuickWinType.SET_SCREEN_LOCK) != null)
    }

    @Test
    fun `no Biometrics Action while the screen lock is unknown`() {
        assertNull(wins(unknown(PrivacyCheck.SCREEN_LOCK), fail(PrivacyCheck.BIOMETRIC_AUTH)).of(QuickWinType.SET_UP_BIOMETRICS))
    }

    @Test
    fun `Biometrics Action once the screen lock passes`() {
        val win = wins(pass(PrivacyCheck.SCREEN_LOCK), fail(PrivacyCheck.BIOMETRIC_AUTH)).of(QuickWinType.SET_UP_BIOMETRICS)!!
        assertEquals(2, win.impact)
    }

    @Test
    fun `USB debugging Action only when Developer options has no Action`() {
        val alone = wins(pass(PrivacyCheck.DEVELOPER_OPTIONS), fail(PrivacyCheck.USB_DEBUGGING))
        assertEquals(4, alone.of(QuickWinType.TURN_OFF_USB_DEBUGGING)!!.impact)

        val withDevOptions = wins(fail(PrivacyCheck.DEVELOPER_OPTIONS), fail(PrivacyCheck.USB_DEBUGGING))
        assertNull(withDevOptions.of(QuickWinType.TURN_OFF_USB_DEBUGGING))
        assertEquals(5, withDevOptions.of(QuickWinType.DISABLE_DEVELOPER_OPTIONS)!!.impact)

        // Android 17: Developer options unknown, USB debugging confirmed on by USB_STATE
        val devUnknown = wins(unknown(PrivacyCheck.DEVELOPER_OPTIONS), fail(PrivacyCheck.USB_DEBUGGING))
        assertEquals(4, devUnknown.of(QuickWinType.TURN_OFF_USB_DEBUGGING)!!.impact)
    }

    @Test
    fun `VPN Action includes Private DNS's full deduction, shown once on the VPN`() {
        val w = wins(fail(PrivacyCheck.VPN_CONNECTION), fail(PrivacyCheck.PRIVATE_DNS))
        val vpn = w.of(QuickWinType.TURN_ON_VPN)!!
        assertEquals(7 + 6, vpn.impact)
        assertEquals(listOf(PrivacyCheck.PRIVATE_DNS), vpn.alsoFixes.map { it.check })
        // Private DNS keeps its own Action at its own points; nothing else carries the 13
        assertEquals(6, w.of(QuickWinType.ENABLE_PRIVATE_DNS)!!.impact)
    }

    @Test
    fun `VPN Action includes Private DNS's partial deduction`() {
        val vpn = wins(fail(PrivacyCheck.VPN_CONNECTION), fail(PrivacyCheck.PRIVATE_DNS, 3)).of(QuickWinType.TURN_ON_VPN)!!
        assertEquals(7 + 3, vpn.impact)
    }

    @Test
    fun `VPN Action is its own points while Private DNS passes`() {
        val vpn = wins(fail(PrivacyCheck.VPN_CONNECTION), pass(PrivacyCheck.PRIVATE_DNS)).of(QuickWinType.TURN_ON_VPN)!!
        assertEquals(7, vpn.impact)
        assertTrue(vpn.alsoFixes.isEmpty())
    }

    // ===== Ranking =====

    @Test
    fun `Actions sort by gain, highest first`() {
        val w = wins(
            fail(PrivacyCheck.DEFAULT_BROWSER),
            fail(PrivacyCheck.SCREEN_LOCK),
            fail(PrivacyCheck.NOTIFICATION_LISTENER, 15, "a", "b", "c"),
            fail(PrivacyCheck.VPN_CONNECTION),
            pass(PrivacyCheck.PRIVATE_DNS)
        )
        assertEquals(
            listOf(
                QuickWinType.REVOKE_NOTIFICATION_LISTENERS,
                QuickWinType.SET_SCREEN_LOCK,
                QuickWinType.TURN_ON_VPN,
                QuickWinType.REPLACE_BROWSER
            ),
            w.map { it.type }
        )
    }

    @Test
    fun `ties keep the fixed order, security first`() {
        val w = wins(
            fail(PrivacyCheck.DEFAULT_KEYBOARD),
            fail(PrivacyCheck.BACKGROUND_LOCATION_APPS, 4, "a"),
            fail(PrivacyCheck.DEFAULT_BROWSER),
            pass(PrivacyCheck.DEVELOPER_OPTIONS),
            fail(PrivacyCheck.USB_DEBUGGING)
        )
        assertEquals(
            listOf(
                QuickWinType.TURN_OFF_USB_DEBUGGING, // 4, security
                QuickWinType.REVIEW_BACKGROUND_LOCATION, // 4
                QuickWinType.REPLACE_BROWSER, // 3, before the keyboard as today
                QuickWinType.REPLACE_KEYBOARD // 3
            ),
            w.map { it.type }
        )
    }

    // ===== Hard rule: nothing for Play Services or apps that came with the phone =====

    @Test
    fun `no Action for Play Services, encryption, security patch or old target SDK`() {
        val w = wins(
            fail(PrivacyCheck.GOOGLE_PLAY_SERVICES),
            fail(PrivacyCheck.DEVICE_ENCRYPTION),
            fail(PrivacyCheck.SECURITY_PATCH),
            fail(PrivacyCheck.OLD_TARGET_SDK, 3, "x", "y", "z")
        )
        assertTrue(w.toString(), w.isEmpty())
    }

    @Test
    fun `no Action for any app that came with the phone`() {
        val preinstalled = PrivacyCheck.entries.filter { it.packageName != null && it.pointDeduction > 0 }
        assertTrue(preinstalled.isNotEmpty())
        val issues = preinstalled.map {
            PrivacyIssue(
                check = it, isSecure = false, currentStatus = "", isSystemApp = true,
                flaggedPackages = listOf(it.packageName!!)
            )
        }
        val w = QuickWinsDetector.detectQuickWins(score(*issues.toTypedArray()), context)
        assertTrue(w.toString(), w.isEmpty())
    }

    @Test
    fun `a user-installed app keeps its uninstall Action`() {
        val facebook = PrivacyIssue(
            check = PrivacyCheck.FACEBOOK_APP, isSecure = false, currentStatus = "",
            isSystemApp = false, flaggedPackages = listOf("com.facebook.katana")
        )
        val win = wins(facebook).single()
        assertEquals(QuickWinType.UNINSTALL_APP, win.type)
        assertFalse(win.relatedIssue!!.isSystemApp)
    }

    // Review round 1, L2: the location Action names the same apps its gain counts

    @Test
    fun `background location counts only untrusted apps, like its gain`() {
        val raw = score(fail(PrivacyCheck.BACKGROUND_LOCATION_APPS, 8, "a", "b"))
        val before = QuickWinsDetector.detectQuickWins(raw, context, emptySet())
            .of(QuickWinType.REVIEW_BACKGROUND_LOCATION)!!
        assertEquals(2, before.appCount)
        assertEquals(8, before.impact)

        val trusted = setOf("a")
        val after = QuickWinsDetector.detectQuickWins(
            TrustedAppsAdjuster.computeAdjustedScore(raw, trusted), context, trusted
        ).of(QuickWinType.REVIEW_BACKGROUND_LOCATION)!!
        assertEquals(1, after.appCount)
        assertEquals(4, after.impact)
    }
}
