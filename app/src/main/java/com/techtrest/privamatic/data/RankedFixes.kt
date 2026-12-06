package com.techtrest.privamatic.data

import com.techtrest.privamatic.data.model.ManualCheckState
import com.techtrest.privamatic.data.model.ManualCheckType
import com.techtrest.privamatic.data.model.PrivacyIssue
import com.techtrest.privamatic.data.model.QuickWin
import com.techtrest.privamatic.data.model.QuickWinType

/** One thing the user can do for points: an Action (Quick Win) or a due manual review. */
sealed interface RankedFix {
    val points: Int

    data class Action(val quickWin: QuickWin) : RankedFix {
        override val points: Int get() = quickWin.impact
    }

    data class Review(val state: ManualCheckState, override val points: Int) : RankedFix
}

object RankedFixes {

    /** How many fixes the Dashboard's Biggest wins card shows (spec 4.10). */
    const val BIGGEST_WINS = 3

    /**
     * Every fix for points, biggest first (spec 4.10, Oliver's call 14): the active (not
     * dismissed) Actions at their gain, plus each due manual review at its value. Reviews
     * count [ManualCheckType.pointValue], straight from the enum. The Advertising ID review
     * scores through the Advertising ID check instead, so it counts that check's deduction,
     * and only when the Advertising ID Action isn't in the list already: both are one fix.
     * Ties keep Actions before reviews (sortedByDescending is stable).
     */
    fun rankedFixes(
        activeQuickWins: List<QuickWin>,
        manualCheckStates: List<ManualCheckState>,
        adIdIssue: PrivacyIssue?
    ): List<RankedFix> {
        val adIdActionShown = activeQuickWins.any { it.type == QuickWinType.DISABLE_ADVERTISING_ID }
        val adIdPoints = adIdIssue?.takeIf { !it.isSecure && !it.isUnknown }?.pointDeduction ?: 0
        val reviews = manualCheckStates
            .filter { it.isOverdue }
            .mapNotNull { state ->
                val points = when (state.type) {
                    ManualCheckType.ADVERTISING_ID_CHECK -> if (adIdActionShown) 0 else adIdPoints
                    else -> state.type.pointValue
                }
                if (points > 0) RankedFix.Review(state, points) else null
            }
        val actions = activeQuickWins.filter { it.impact > 0 }.map { RankedFix.Action(it) }
        return (actions + reviews).sortedByDescending { it.points }
    }

    /** The Dashboard's Actions tile: how many fixes [rankedFixes] lists. */
    fun actionsCount(
        activeQuickWins: List<QuickWin>,
        manualCheckStates: List<ManualCheckState>,
        adIdIssue: PrivacyIssue?
    ): Int = rankedFixes(activeQuickWins, manualCheckStates, adIdIssue).size

    fun biggestWins(ranked: List<RankedFix>): List<RankedFix> = ranked.take(BIGGEST_WINS)
}
