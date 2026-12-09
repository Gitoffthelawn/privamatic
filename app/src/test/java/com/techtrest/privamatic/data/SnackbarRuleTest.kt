package com.techtrest.privamatic.data

import com.techtrest.privamatic.data.model.ManualCheckType
import com.techtrest.privamatic.data.model.PrivacyCheck
import com.techtrest.privamatic.data.model.PrivacyIssue
import com.techtrest.privamatic.data.model.PrivacyScore
import com.techtrest.privamatic.data.scanner.PrivacyScoreCalculator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Oliver's review, 6 Dec: a result snackbar only when the score's points changed. */
class SnackbarRuleTest {

    private val wifi = PrivacyCheck.WIFI_SCANNING
    private val dns = PrivacyCheck.PRIVATE_DNS
    private val usb = PrivacyCheck.USB_DEBUGGING

    private fun fail(check: PrivacyCheck, points: Int) =
        PrivacyIssue(check, isSecure = false, currentStatus = "", customPointDeduction = points)

    private fun pass(check: PrivacyCheck) = PrivacyIssue(check, isSecure = true, currentStatus = "")

    private fun score(vararg issues: PrivacyIssue, manual: Int = 15): PrivacyScore =
        PrivacyScoreCalculator.calculateScore(issues.toList(), manual)

    private val failing = score(fail(wifi, 2), fail(dns, 6))
    private val fixed = score(pass(wifi), fail(dns, 6))
    private val worse = score(fail(wifi, 2), fail(dns, 6), fail(usb, 2))
    private val mixed = score(pass(wifi), fail(dns, 6), fail(usb, 2))

    private val allTriggers = listOf(
        UserScan.FixReturn(wifi),
        UserScan.FixReturn(null),
        UserScan.CheckAgain(wifi),
        UserScan.Rescan,
        UserScan.ManualDone(ManualCheckType.LOCATION_ALWAYS_ON),
        UserScan.AdIdConfirmed,
        UserScan.AdIdReset
    )

    private fun shown(before: PrivacyScore, after: PrivacyScore, trigger: UserScan) =
        ScanFeedback.isShown(ScanFeedback.between(before, after, trigger), trigger == UserScan.Rescan)

    @Test
    fun `a gain is shown whatever started the scan`() = allTriggers.forEach {
        assertTrue("$it", shown(failing, fixed, it))
    }

    @Test
    fun `a loss is shown whatever started the scan`() = allTriggers.forEach {
        assertTrue("$it", shown(failing, worse, it))
    }

    @Test
    fun `no change back from Settings is not shown`() {
        assertFalse("not fixed yet", shown(failing, failing, UserScan.FixReturn(wifi)))
        assertFalse("manual review's settings", shown(failing, failing, UserScan.FixReturn(null)))
    }

    @Test
    fun `no change after Check again is not shown`() =
        assertFalse(shown(failing, failing, UserScan.CheckAgain(wifi)))

    @Test
    fun `Mark as done on a review that wasn't due is not shown`() =
        assertFalse(shown(failing, failing, UserScan.ManualDone(ManualCheckType.CAMERA_MIC_ACCESS)))

    @Test
    fun `Mark as done on a due review is shown with its points`() =
        assertTrue(shown(score(manual = 10), score(manual = 15), UserScan.ManualDone(ManualCheckType.UNUSED_APPS)))

    @Test
    fun `no change after an Ad ID confirm or reset is not shown`() {
        assertFalse(shown(failing, failing, UserScan.AdIdConfirmed))
        assertFalse(shown(failing, failing, UserScan.AdIdReset))
    }

    @Test
    fun `the rescan the user starts may say no change`() =
        assertTrue(shown(failing, failing, UserScan.Rescan))

    @Test
    fun `changes that cancel out are shown only after the user's rescan`() {
        assertTrue(shown(failing, mixed, UserScan.Rescan))
        listOf(UserScan.FixReturn(wifi), UserScan.CheckAgain(wifi), UserScan.ManualDone(ManualCheckType.UNUSED_APPS))
            .forEach { assertFalse("$it", shown(failing, mixed, it)) }
    }

    @Test
    fun `a user rescan that cancels a running scan still says no change (review L4)`() {
        val pending = ScanFeedback.merge(PendingUserScan(failing, UserScan.FixReturn(wifi)), UserScan.Rescan, failing)!!
        val outcome = ScanFeedback.between(pending.before, failing, pending.trigger)
        assertTrue(ScanFeedback.isShown(outcome, pending.userRescan))
    }
}
