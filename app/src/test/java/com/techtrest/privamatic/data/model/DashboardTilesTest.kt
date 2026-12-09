package com.techtrest.privamatic.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The two Dashboard tiles that replace Tracking and Security (Oliver's mock-up, 6 Dec). */
class DashboardTilesTest {

    private fun failing(check: PrivacyCheck) = PrivacyIssue(check, isSecure = false, currentStatus = "")
    private fun passing(check: PrivacyCheck) = PrivacyIssue(check, isSecure = true, currentStatus = "")

    @Test
    fun `Checks counts tracking and security issues together`() {
        val score = PrivacyScore(
            score = 50, maxScore = 100,
            issues = listOf(
                failing(PrivacyCheck.SCREEN_LOCK),     // security
                failing(PrivacyCheck.USB_DEBUGGING),   // security
                failing(PrivacyCheck.VPN_CONNECTION),  // tracking
                failing(PrivacyCheck.FACEBOOK_APP),    // tracking
                failing(PrivacyCheck.CHATGPT_APP),     // informational: neither
                passing(PrivacyCheck.DEVICE_ENCRYPTION),
                PrivacyIssue(PrivacyCheck.PRIVATE_DNS, isSecure = false, currentStatus = "", isUnknown = true)
            )
        )
        assertEquals(score.getTrackingIssuesCount() + score.getSecurityIssuesCount(), score.getChecksIssuesCount())
        assertEquals(4, score.getChecksIssuesCount())
    }

    @Test
    fun `Checks is 0 without issues`() =
        assertEquals(0, PrivacyScore(score = 100, maxScore = 100, issues = emptyList()).getChecksIssuesCount())

    private fun app(name: String, trackers: Int) = AppSdkFindings(
        packageName = "com.example.$name", appName = name,
        trackers = List(trackers) { TrackerSdk("Tracker $it", listOf(TrackerCategory.ANALYTICS)) }
    )

    @Test
    fun `Trackers has no count before the first tracker scan`() =
        assertNull((null as SdkScanResult?).appsWithTrackersCount())

    @Test
    fun `Trackers counts the apps with trackers, not the trackers`() = assertEquals(
        2, SdkScanResult(timestamp = 1L, findings = listOf(app("a", 3), app("b", 1))).appsWithTrackersCount()
    )

    @Test
    fun `Trackers is 0 after a scan that found none`() =
        assertEquals(0, SdkScanResult(timestamp = 1L, findings = emptyList()).appsWithTrackersCount())
}
