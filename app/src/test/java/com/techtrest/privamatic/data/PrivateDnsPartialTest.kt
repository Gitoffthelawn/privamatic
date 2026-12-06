package com.techtrest.privamatic.data

import android.content.Context
import android.provider.Settings
import com.techtrest.privamatic.R
import com.techtrest.privamatic.data.model.ActionType
import com.techtrest.privamatic.data.model.PrivacyCheck
import com.techtrest.privamatic.data.model.PrivacyIssue
import com.techtrest.privamatic.data.model.PrivacyScore
import com.techtrest.privamatic.data.model.QuickWin
import com.techtrest.privamatic.data.model.QuickWinType
import com.techtrest.privamatic.data.model.getTrackingIssuesCount
import com.techtrest.privamatic.data.scanner.PrivacyScoreCalculator
import com.techtrest.privamatic.data.scanner.checks.NetworkSecurityChecker
import com.techtrest.privamatic.ui.utils.IntentHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

/**
 * v1.6 run 5 (spec docs/decisions/v1.6-fix-to-result.md, 4.3): Private DNS on Automatic or
 * unset costs half the check's points (3 of 6), judged by the setting, never by the network.
 */
class PrivateDnsPartialTest {

    private companion object {
        const val PROVIDER_SET = "Provider set: dns.quad9.net"
        const val NO_PROVIDER = "Hostname mode with no provider"
        const val AUTOMATIC = "Automatic: encrypted only on networks that support it"
        const val UNSET = "Not set on this phone. Android's default is Automatic; some phones show this as Off."
        const val OFF = "Off"
        const val UNKNOWN = "Cannot detect — verify Private DNS in Settings"
        const val VPN = "res:status_private_dns_vpn"
        const val NOT_AVAILABLE = "res:status_private_dns_not_available"
    }

    private fun context(): Context = mock(Context::class.java).also {
        `when`(it.getString(R.string.fmt_status_private_dns_provider_set, "dns.quad9.net")).thenReturn(PROVIDER_SET)
        `when`(it.getString(R.string.status_private_dns_no_provider)).thenReturn(NO_PROVIDER)
        `when`(it.getString(R.string.status_private_dns_automatic)).thenReturn(AUTOMATIC)
        `when`(it.getString(R.string.status_private_dns_off)).thenReturn(OFF)
        `when`(it.getString(R.string.status_private_dns_unset)).thenReturn(UNSET)
        `when`(it.getString(R.string.status_private_dns_unknown)).thenReturn(UNKNOWN)
        `when`(it.getString(R.string.status_private_dns_vpn)).thenReturn(VPN)
        `when`(it.getString(R.string.status_private_dns_not_available)).thenReturn(NOT_AVAILABLE)
    }

    private val checker = NetworkSecurityChecker(context())

    private fun mode(mode: String?, host: String? = null) = checker.privateDnsIssueForMode(mode, host)

    // ===== The table in spec 4.3 =====

    @Test
    fun `a provider set passes and names it`() {
        val issue = mode("hostname", "dns.quad9.net")
        assertTrue(issue.isSecure)
        assertFalse(issue.isPartial)
        assertEquals(0, issue.pointDeduction)
        assertEquals(PROVIDER_SET, issue.currentStatus)
    }

    @Test
    fun `hostname mode with no provider fails at 6`() {
        for (host in listOf("", null)) {
            val issue = mode("hostname", host)
            assertFalse(issue.isSecure)
            assertFalse(issue.isPartial)
            assertFalse(issue.isUnknown)
            assertEquals(6, issue.pointDeduction)
            assertEquals(NO_PROVIDER, issue.currentStatus)
        }
    }

    @Test
    fun `Automatic is partial at 3`() {
        val issue = mode("opportunistic")
        assertFalse("a partial result is not secure", issue.isSecure)
        assertTrue(issue.isPartial)
        assertFalse(issue.isUnknown)
        assertEquals(3, issue.pointDeduction)
        assertEquals(AUTOMATIC, issue.currentStatus)
    }

    @Test
    fun `unset is Android's default, Automatic, so partial at 3 (call 16)`() {
        val issue = mode(null)
        assertFalse(issue.isSecure)
        assertTrue(issue.isPartial)
        assertEquals(3, issue.pointDeduction)
        assertEquals("says the phone doesn't state its mode (Oliver, 6 Dec)", UNSET, issue.currentStatus)
    }

    @Test
    fun `off fails at 6`() {
        val issue = mode("off")
        assertFalse(issue.isSecure)
        assertFalse(issue.isPartial)
        assertEquals(6, issue.pointDeduction)
        assertEquals(OFF, issue.currentStatus)
    }

    @Test
    fun `any other mode stays unknown at 0`() {
        val issue = mode("vendor_mode")
        assertTrue(issue.isUnknown)
        assertFalse(issue.isPartial)
        assertEquals(0, issue.pointDeduction)
    }

    // ===== Unset mode: the phone's default mode first (Oliver, 6 Dec) =====

    private fun unsetWithDefault(defaultMode: String?) =
        checker.privateDnsIssueForMode(null, null, defaultMode = defaultMode)

    @Test
    fun `unset with default off fails at 6 like off`() {
        val issue = unsetWithDefault("off")
        assertFalse(issue.isSecure)
        assertFalse(issue.isPartial)
        assertFalse(issue.isUnknown)
        assertEquals(6, issue.pointDeduction)
        assertEquals(OFF, issue.currentStatus)
        assertTrue(issue.technicalDetails!!.contains("private_dns_default_mode: off"))
    }

    @Test
    fun `unset with default opportunistic is partial at 3`() {
        val issue = unsetWithDefault("opportunistic")
        assertTrue(issue.isPartial)
        assertEquals(3, issue.pointDeduction)
        assertEquals(AUTOMATIC, issue.currentStatus)
    }

    @Test
    fun `both unset stays Automatic at 3`() {
        val issue = unsetWithDefault(null)
        assertTrue(issue.isPartial)
        assertEquals(3, issue.pointDeduction)
        assertEquals(UNSET, issue.currentStatus)
    }

    @Test
    fun `only both unset gets the not-set text`() {
        val others = listOf(
            mode("opportunistic"), mode("off"), mode("hostname", "dns.quad9.net"), mode("hostname", ""),
            unsetWithDefault("opportunistic"), unsetWithDefault("off")
        )
        for (issue in others) assertFalse(issue.technicalDetails, issue.currentStatus == UNSET)
        assertEquals(AUTOMATIC, unsetWithDefault("opportunistic").currentStatus)
        assertEquals(OFF, unsetWithDefault("off").currentStatus)
    }

    @Test
    fun `an explicit mode ignores the default`() {
        assertEquals(3, checker.privateDnsIssueForMode("opportunistic", null, defaultMode = "off").pointDeduction)
        assertEquals(6, checker.privateDnsIssueForMode("off", null, defaultMode = "opportunistic").pointDeduction)
        assertTrue(checker.privateDnsIssueForMode("hostname", "dns.quad9.net", defaultMode = "off").isSecure)
        assertEquals(6, checker.privateDnsIssueForMode("hostname", "", defaultMode = "opportunistic").pointDeduction)
    }

    @Test
    fun `the VPN rule also covers unset with default off`() {
        assertTrue(checker.privateDnsIssue(null, null, defaultMode = "off", vpnActive = { true }).isSecure)
        assertEquals(6, checker.privateDnsIssue(null, null, defaultMode = "off", vpnActive = { false }).pointDeduction)
    }

    @Test
    fun `the partial value is derived from the enum, not typed again`() {
        assertEquals(PrivacyCheck.PRIVATE_DNS.pointDeduction / 2, PrivacyCheck.PRIVATE_DNS.partialDeduction)
        assertEquals(3, PrivacyCheck.PRIVATE_DNS.partialDeduction)
    }

    // ===== VPN rule (call 4) =====

    @Test
    fun `an active VPN passes Automatic, unset, off and no provider`() {
        for ((m, h) in listOf("opportunistic" to null, null to null, "off" to null, "hostname" to "")) {
            val issue = checker.privateDnsIssue(m, h, vpnActive = { true })
            assertTrue("$m/$h with a VPN", issue.isSecure)
            assertEquals(0, issue.pointDeduction)
        }
    }

    @Test
    fun `without a VPN Automatic stays partial`() {
        val issue = checker.privateDnsIssue("opportunistic", null, vpnActive = { false })
        assertTrue(issue.isPartial)
        assertEquals(3, issue.pointDeduction)
    }

    @Test
    fun `a provider set doesn't ask about the VPN`() {
        val issue = checker.privateDnsIssue("hostname", "dns.quad9.net", vpnActive = { error("not asked") })
        assertTrue(issue.isSecure)
    }

    // ===== Score, Breakdown, counts =====

    private fun score(vararg issues: PrivacyIssue): PrivacyScore =
        PrivacyScoreCalculator.calculateScore(issues.toList(), 15)

    @Test
    fun `a partial Private DNS costs 3 in the total and in Breakdown`() {
        val s = score(mode("opportunistic"))
        assertEquals(97, s.score)
        assertEquals(3, s.totalDeductions)
        // BreakdownContent lists issues with pointDeduction > 0 at that value
        assertEquals(listOf(3), s.issues.filter { it.pointDeduction > 0 }.map { it.pointDeduction })
        assertEquals("counted under issues", 1, s.getTrackingIssuesCount())
    }

    @Test
    fun `trust doesn't touch a partial Private DNS`() {
        val adjusted = TrustedAppsAdjuster.computeAdjustedScore(score(mode("opportunistic")), setOf("com.example"))
        assertEquals(3, adjusted.totalDeductions)
    }

    // ===== Quick Win =====

    private val qwContext: Context = mock(Context::class.java)

    private fun wins(vararg issues: PrivacyIssue): List<QuickWin> =
        QuickWinsDetector.detectQuickWins(score(*issues), qwContext)

    private fun List<QuickWin>.of(type: QuickWinType): QuickWin? = singleOrNull { it.type == type }

    private fun vpnOff() = PrivacyIssue(PrivacyCheck.VPN_CONNECTION, isSecure = false, currentStatus = "")

    @Test
    fun `Automatic offers Set a Private DNS provider at +3`() {
        val w = wins(mode("opportunistic"))
        assertEquals(3, w.of(QuickWinType.SET_PRIVATE_DNS_PROVIDER)!!.impact)
        assertNull(w.of(QuickWinType.ENABLE_PRIVATE_DNS))
    }

    @Test
    fun `off offers Enable Private DNS at +6`() {
        val w = wins(mode("off"))
        assertEquals(6, w.of(QuickWinType.ENABLE_PRIVATE_DNS)!!.impact)
        assertNull(w.of(QuickWinType.SET_PRIVATE_DNS_PROVIDER))
    }

    @Test
    fun `a provider set offers no Private DNS Action`() {
        val w = wins(mode("hostname", "dns.quad9.net"))
        assertNull(w.of(QuickWinType.ENABLE_PRIVATE_DNS))
        assertNull(w.of(QuickWinType.SET_PRIVATE_DNS_PROVIDER))
    }

    @Test
    fun `the VPN Action includes the partial 3`() {
        val vpn = wins(vpnOff(), mode("opportunistic")).of(QuickWinType.TURN_ON_VPN)!!
        assertEquals(10, vpn.impact)
        assertEquals(listOf(3), vpn.alsoFixes.map { it.pointDeduction })
    }

    @Test
    fun `both Private DNS Actions open the Private DNS page`() {
        assertEquals(ActionType.PRIVATE_DNS_SETTINGS, QuickWinType.ENABLE_PRIVATE_DNS.actionType)
        assertEquals(ActionType.PRIVATE_DNS_SETTINGS, QuickWinType.SET_PRIVATE_DNS_PROVIDER.actionType)
    }

    @Test
    fun `the Private DNS page is network settings with its row highlighted, then Settings`() {
        for (sdk in listOf(28, 35, 37)) {
            val chain = IntentHelper.chainFor(ActionType.PRIVATE_DNS_SETTINGS, null, sdk)
            assertEquals(listOf(Settings.ACTION_WIRELESS_SETTINGS, Settings.ACTION_SETTINGS), chain.map { it.action })
            assertEquals("private_dns_settings", chain.first().highlightKey)
        }
    }

    // ===== Tips =====

    private fun tipIds(issue: PrivacyIssue) = PrivacyTipSelector.eligibleTips(score(issue)).map { it.id }

    @Test
    fun `the unencrypted-lookups tip doesn't show for Automatic`() {
        val ids = tipIds(mode("opportunistic"))
        assertFalse("lookups are not all unencrypted on Automatic", "no_private_dns" in ids)
        assertFalse("not a reinforcing case either", "private_dns_good" in ids)
    }

    @Test
    fun `the unencrypted-lookups tip still shows when Private DNS is off`() {
        assertTrue("no_private_dns" in tipIds(mode("off")))
    }

    // ===== Result snackbar =====

    @Test
    fun `setting a provider from Automatic reads as Private DNS fixed, +3`() {
        val outcome = ScanFeedback.between(
            score(mode("opportunistic")),
            score(mode("hostname", "dns.quad9.net")),
            UserScan.FixReturn(PrivacyCheck.PRIVATE_DNS)
        )
        assertEquals(ScanOutcome.CheckFixed(PrivacyCheck.PRIVATE_DNS, 3, 100), outcome)
    }

    // ===== External review round 1 (6 Dec) =====

    /** Settings.Global as a map; a key mapped to an exception throws when read. */
    private fun scan(values: Map<String, Any?>, vpn: Boolean = false, sdk: Int = 28) =
        checker.checkPrivateDns(sdk, readGlobal = { key ->
            when (val v = values[key]) {
                is Exception -> throw v
                else -> v as String?
            }
        }, vpnActive = { vpn })

    @Test
    fun `M1 an empty mode counts as unset, like AOSP's isEmpty`() {
        val issue = mode("")
        assertFalse(issue.isUnknown)
        assertTrue(issue.isPartial)
        assertEquals(3, issue.pointDeduction)
        assertEquals(UNSET, issue.currentStatus)
        assertEquals(6, checker.privateDnsIssueForMode("", null, defaultMode = "off").pointDeduction)
    }

    @Test
    fun `M1 an empty default mode counts as unset`() {
        for (mode in listOf(null, "")) {
            val issue = checker.privateDnsIssueForMode(mode, null, defaultMode = "")
            assertFalse("$mode/empty default", issue.isUnknown)
            assertTrue(issue.isPartial)
            assertEquals(3, issue.pointDeduction)
            assertEquals(UNSET, issue.currentStatus)
        }
    }

    @Test
    fun `M1 the scan reads the default mode when the mode is empty`() {
        val issue = scan(mapOf("private_dns_mode" to "", "private_dns_default_mode" to "off"))
        assertEquals(OFF, issue.currentStatus)
        assertEquals(6, issue.pointDeduction)
        assertEquals(UNSET, scan(mapOf("private_dns_mode" to "", "private_dns_default_mode" to "")).currentStatus)
    }

    @Test
    fun `M2 a default mode that can't be read counts as unset`() {
        val values = mapOf("private_dns_mode" to null, "private_dns_default_mode" to SecurityException("not readable"))
        val issue = scan(values)
        assertFalse(issue.isUnknown)
        assertTrue(issue.isPartial)
        assertEquals(3, issue.pointDeduction)
        assertEquals(UNSET, issue.currentStatus)
        assertTrue("the VPN rule still applies", scan(values, vpn = true).isSecure)
    }

    @Test
    fun `M2 a mode that can't be read is still unknown`() {
        val issue = scan(mapOf("private_dns_mode" to SecurityException("not readable")))
        assertTrue(issue.isUnknown)
        assertEquals(0, issue.pointDeduction)
    }

    @Test
    fun `L1 the VPN and old-Android texts come from strings`() {
        assertEquals(VPN, checker.privateDnsIssue("off", null, vpnActive = { true }).currentStatus)
        assertEquals(NOT_AVAILABLE, scan(emptyMap(), sdk = 27).currentStatus)
    }

    @Test
    fun `L2 a partial issue costs the check's partial deduction without being told`() {
        val issue = PrivacyIssue(PrivacyCheck.PRIVATE_DNS, isSecure = false, currentStatus = "", isPartial = true)
        assertEquals(PrivacyCheck.PRIVATE_DNS.partialDeduction, issue.pointDeduction)
        val unknown = PrivacyIssue(
            PrivacyCheck.PRIVATE_DNS, isSecure = false, currentStatus = "", isPartial = true, customPointDeduction = 0
        )
        assertEquals("an explicit deduction still wins", 0, unknown.pointDeduction)
        assertEquals(0, issue.copy(isSecure = true).pointDeduction)
    }
}
