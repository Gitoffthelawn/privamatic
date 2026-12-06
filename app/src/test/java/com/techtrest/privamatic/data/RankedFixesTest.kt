package com.techtrest.privamatic.data

import android.content.Context
import com.techtrest.privamatic.data.maintenance.filterDismissed
import com.techtrest.privamatic.data.model.ManualCheckState
import com.techtrest.privamatic.data.model.ManualCheckType
import com.techtrest.privamatic.data.model.PrivacyCheck
import com.techtrest.privamatic.data.model.PrivacyIssue
import com.techtrest.privamatic.data.model.QuickWin
import com.techtrest.privamatic.data.model.QuickWinType
import com.techtrest.privamatic.data.scanner.PrivacyScoreCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * v1.6 run 9 (spec docs/decisions/v1.6-fix-to-result.md, 4.10): the ranked fix list behind the
 * Dashboard's Biggest wins card and its Actions tile count. Active Actions plus due manual
 * reviews at 5 pts, by points; ties: Actions before reviews. Biggest wins = first 3.
 */
class RankedFixesTest {

    private val context: Context = mock(Context::class.java)

    private fun fail(check: PrivacyCheck, points: Int? = null) =
        PrivacyIssue(check, isSecure = false, currentStatus = "", customPointDeduction = points)

    private fun pass(check: PrivacyCheck) = PrivacyIssue(check, isSecure = true, currentStatus = "")

    /** The ranked Actions the detector produces for these issues, gains from the scan. */
    private fun actions(vararg issues: PrivacyIssue): List<QuickWin> =
        QuickWinsDetector.detectQuickWins(PrivacyScoreCalculator.calculateScore(issues.toList(), 15), context)

    private fun review(type: ManualCheckType, due: Boolean) = ManualCheckState(
        type = type,
        lastCompletedTimestamp = if (due) 0L else 1L,
        daysRemaining = if (due) 0 else 30,
        fillPercentage = if (due) 1f else 0.5f,
        isOverdue = due
    )

    private val allReviewsDone = ManualCheckType.entries.map { review(it, due = false) }

    private fun ranked(
        quickWins: List<QuickWin>,
        reviews: List<ManualCheckState> = allReviewsDone,
        adId: PrivacyIssue? = pass(PrivacyCheck.ADVERTISING_ID)
    ) = RankedFixes.rankedFixes(quickWins, reviews, adId)

    private fun List<RankedFix>.describe(): List<String> = map {
        when (it) {
            is RankedFix.Action -> "${it.quickWin.type.name}+${it.points}"
            is RankedFix.Review -> "${it.state.type.name}+${it.points}"
        }
    }

    @Test
    fun `Actions come by points, highest first`() {
        val list = ranked(actions(fail(PrivacyCheck.WIFI_SCANNING), fail(PrivacyCheck.SCREEN_LOCK), fail(PrivacyCheck.VPN_CONNECTION)))
        assertEquals(listOf("SET_SCREEN_LOCK+11", "TURN_ON_VPN+7", "DISABLE_WIFI_SCANNING+2"), list.describe())
    }

    @Test
    fun `due reviews count 5 pts and slot in by points`() {
        val reviews = listOf(
            review(ManualCheckType.LOCATION_ALWAYS_ON, due = true),
            review(ManualCheckType.CAMERA_MIC_ACCESS, due = false),
            review(ManualCheckType.UNUSED_APPS, due = true)
        )
        val list = ranked(actions(fail(PrivacyCheck.SCREEN_LOCK), fail(PrivacyCheck.WIFI_SCANNING)), reviews)
        assertEquals(
            listOf("SET_SCREEN_LOCK+11", "LOCATION_ALWAYS_ON+5", "UNUSED_APPS+5", "DISABLE_WIFI_SCANNING+2"),
            list.describe()
        )
        assertEquals(ManualCheckType.LOCATION_ALWAYS_ON.pointValue, list[1].points)
    }

    @Test
    fun `on a tie Actions come before reviews`() {
        // Three notification listeners at 5 each would be 15; one listener is 5, same as a review
        val list = ranked(
            actions(fail(PrivacyCheck.NOTIFICATION_LISTENER, 5)),
            listOf(review(ManualCheckType.CAMERA_MIC_ACCESS, due = true))
        )
        assertEquals(listOf("REVOKE_NOTIFICATION_LISTENERS+5", "CAMERA_MIC_ACCESS+5"), list.describe())
    }

    @Test
    fun `a review that isn't due isn't a fix`() {
        assertTrue(ranked(emptyList(), allReviewsDone).isEmpty())
    }

    @Test
    fun `dismissed Actions are left out`() {
        val all = actions(fail(PrivacyCheck.SCREEN_LOCK), fail(PrivacyCheck.VPN_CONNECTION))
        val active = all.filterDismissed(setOf(PrivacyCheck.SCREEN_LOCK.name))
        assertEquals(listOf("TURN_ON_VPN+7"), ranked(active).describe())
    }

    @Test
    fun `the Ad ID review isn't counted twice beside the Ad ID Action`() {
        val adId = fail(PrivacyCheck.ADVERTISING_ID)
        val list = ranked(
            actions(adId),
            listOf(review(ManualCheckType.ADVERTISING_ID_CHECK, due = true)),
            adId
        )
        assertEquals(listOf("DISABLE_ADVERTISING_ID+5"), list.describe())
    }

    @Test
    fun `without its Action the due Ad ID review counts what the Ad ID check deducts`() {
        val adId = fail(PrivacyCheck.ADVERTISING_ID)
        val list = ranked(emptyList(), listOf(review(ManualCheckType.ADVERTISING_ID_CHECK, due = true)), adId)
        assertEquals(listOf("ADVERTISING_ID_CHECK+5"), list.describe())
    }

    @Test
    fun `the Ad ID review is worth nothing while the Ad ID check passes`() {
        val list = ranked(emptyList(), listOf(review(ManualCheckType.ADVERTISING_ID_CHECK, due = true)), pass(PrivacyCheck.ADVERTISING_ID))
        assertTrue(list.isEmpty())
    }

    @Test
    fun `Biggest wins are the first three`() {
        val list = ranked(
            actions(
                fail(PrivacyCheck.SCREEN_LOCK), fail(PrivacyCheck.VPN_CONNECTION),
                fail(PrivacyCheck.PRIVATE_DNS), fail(PrivacyCheck.WIFI_SCANNING)
            )
        )
        assertEquals(4, list.size)
        assertEquals(list.take(3), RankedFixes.biggestWins(list))
    }

    @Test
    fun `fewer than three, or none`() {
        val one = ranked(actions(fail(PrivacyCheck.WIFI_SCANNING)))
        assertEquals(1, RankedFixes.biggestWins(one).size)
        assertTrue(RankedFixes.biggestWins(ranked(emptyList())).isEmpty())
    }

    @Test
    fun `the Actions tile counts the same list`() {
        val reviews = listOf(review(ManualCheckType.UNUSED_APPS, due = true), review(ManualCheckType.ADVERTISING_ID_CHECK, due = true))
        val adId = fail(PrivacyCheck.ADVERTISING_ID)
        val quickWins = actions(fail(PrivacyCheck.SCREEN_LOCK), adId)
        // Ad ID Action and its review are one fix: 2 Actions + 1 review
        assertEquals(3, RankedFixes.actionsCount(quickWins, reviews, adId))
        assertEquals(ranked(quickWins, reviews, adId).size, RankedFixes.actionsCount(quickWins, reviews, adId))
    }

    @Test
    fun `points are never typed, an Action's points are its gain`() {
        val list = ranked(actions(fail(PrivacyCheck.NOTIFICATION_LISTENER, 15)))
        assertEquals(15, list.single().points)
    }
}
