package com.techtrest.privamatic.data

import android.content.Context
import com.techtrest.privamatic.data.model.PrivacyCheck
import com.techtrest.privamatic.data.model.PrivacyIssue
import com.techtrest.privamatic.data.model.PrivacyScore
import com.techtrest.privamatic.data.model.QuickWin
import com.techtrest.privamatic.data.model.QuickWinType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock

class QuickWinsDetectorTest {

    private fun issue(check: PrivacyCheck, isSecure: Boolean, isUnknown: Boolean = false) =
        PrivacyIssue(check = check, isSecure = isSecure, isUnknown = isUnknown, currentStatus = "")

    private fun score(vararg issues: PrivacyIssue) = PrivacyScore(score = 50, issues = issues.toList())

    @Test
    fun `dev options win includes usb debugging while it is on`() {
        val win = QuickWinsDetector.checkDeveloperOptions(score(
            issue(PrivacyCheck.DEVELOPER_OPTIONS, isSecure = false),
            issue(PrivacyCheck.USB_DEBUGGING, isSecure = false)
        ))!!

        assertEquals(listOf(PrivacyCheck.USB_DEBUGGING), win.alsoFixes.map { it.check })
        assertEquals(
            PrivacyCheck.DEVELOPER_OPTIONS.pointDeduction + PrivacyCheck.USB_DEBUGGING.pointDeduction,
            win.impact
        )
    }

    @Test
    fun `dev options win is its own points when usb debugging is off`() {
        val win = QuickWinsDetector.checkDeveloperOptions(score(
            issue(PrivacyCheck.DEVELOPER_OPTIONS, isSecure = false),
            issue(PrivacyCheck.USB_DEBUGGING, isSecure = true)
        ))!!

        assertTrue(win.alsoFixes.isEmpty())
        assertEquals(PrivacyCheck.DEVELOPER_OPTIONS.pointDeduction, win.impact)
    }

    @Test
    fun `unknown usb debugging adds nothing`() {
        // Unknown results cost 0 points, so clearing them gains nothing either.
        val win = QuickWinsDetector.checkDeveloperOptions(score(
            issue(PrivacyCheck.DEVELOPER_OPTIONS, isSecure = false),
            issue(PrivacyCheck.USB_DEBUGGING, isSecure = true, isUnknown = true)
        ))!!

        assertEquals(PrivacyCheck.DEVELOPER_OPTIONS.pointDeduction, win.impact)
    }

    @Test
    fun `no dev options win when developer options are off`() {
        assertNull(QuickWinsDetector.checkDeveloperOptions(score(
            issue(PrivacyCheck.DEVELOPER_OPTIONS, isSecure = true),
            issue(PrivacyCheck.USB_DEBUGGING, isSecure = false)
        )))
    }

    @Test
    fun `no dev options win while developer options are unknown`() {
        // Android 17 redaction: neither check can be confirmed, so no gain can be promised
        assertNull(QuickWinsDetector.checkDeveloperOptions(score(
            issue(PrivacyCheck.DEVELOPER_OPTIONS, isSecure = false, isUnknown = true),
            issue(PrivacyCheck.USB_DEBUGGING, isSecure = false, isUnknown = true)
        )))
    }

    @Test
    fun `combined gain is what sorting sees`() {
        val devOptions = QuickWinsDetector.checkDeveloperOptions(score(
            issue(PrivacyCheck.DEVELOPER_OPTIONS, isSecure = false),
            issue(PrivacyCheck.USB_DEBUGGING, isSecure = false)
        ))!!
        val browser = QuickWin(QuickWinType.REPLACE_BROWSER, issue(PrivacyCheck.DEFAULT_BROWSER, isSecure = false))

        // 1 + 4 = 5 now outranks the browser's 3; alone, Dev Options (1) would sort last.
        assertEquals(devOptions, listOf(browser, devOptions).sortedByDescending { it.impact }.first())
    }

    @Test
    fun `default app wins take the app name from data, not from the status text`() {
        val browser = PrivacyIssue(
            check = PrivacyCheck.DEFAULT_BROWSER, isSecure = false,
            currentStatus = "Verwendet Chrome", appName = "Chrome"
        )
        val wins = QuickWinsDetector.detectQuickWins(score(browser), mock(Context::class.java))
        assertEquals("Chrome", wins.single { it.type == QuickWinType.REPLACE_BROWSER }.currentAppName)
    }
}
