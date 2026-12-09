package com.techtrest.privamatic.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState
import com.techtrest.privamatic.BuildConfig
import com.techtrest.privamatic.R
import com.techtrest.privamatic.data.WhatsNew
import com.techtrest.privamatic.data.WhatsNewPreferences
import com.techtrest.privamatic.data.maintenance.MaintenanceManager
import com.techtrest.privamatic.data.maintenance.filterDismissed
import com.techtrest.privamatic.data.model.PrivacyCategory
import com.techtrest.privamatic.data.model.PrivacyScore
import com.techtrest.privamatic.data.model.QuickWin
import com.techtrest.privamatic.data.model.ScoreHistory
import com.techtrest.privamatic.data.model.SdkScanResult
import com.techtrest.privamatic.data.model.appsWithTrackersCount
import com.techtrest.privamatic.data.model.getChecksIssuesCount
import com.techtrest.privamatic.ui.components.DeviceInfoCard
import com.techtrest.privamatic.ui.components.ScoreCard
import com.techtrest.privamatic.ui.components.SummaryCard
import com.techtrest.privamatic.ui.components.WhatsNewCard
import com.techtrest.privamatic.ui.navigation.AppNavigationState
import com.techtrest.privamatic.ui.navigation.DetailsTab
import com.techtrest.privamatic.ui.navigation.NavigationTab

@Composable
fun DashboardScreen(
    privacyScore: PrivacyScore,
    scoreHistory: ScoreHistory?,
    navigationState: AppNavigationState,
    allQuickWins: List<QuickWin>,
    dismissedCheckNames: Set<String>,
    sdkScanResult: SdkScanResult?,
    onRefresh: () -> Unit = {},
    isRefreshing: Boolean = false,
    onNavigateToManualChecks: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val maintenanceManager = remember { MaintenanceManager(context) }

    // Manual checks state
    val checkStates by maintenanceManager.getCheckStates().collectAsState(initial = emptyList())
    val overdueCount = remember(checkStates) { checkStates.count { it.isOverdue } }

    // Quick Wins state — filtered by dismissals so Dashboard count matches Actions tab
    val activeQuickWins = remember(allQuickWins, dismissedCheckNames) {
        allQuickWins.filterDismissed(dismissedCheckNames)
    }

    // Total actionable items (active Quick Wins + overdue Manual Checks)
    val totalActions = remember(activeQuickWins, overdueCount) {
        activeQuickWins.size + overdueCount
    }

    // What's new: once per update, until dismissed
    val whatsNewPrefs = remember { WhatsNewPreferences(context) }
    var showWhatsNew by remember {
        mutableStateOf(
            whatsNewPrefs.shouldShow(
                currentVersionCode = BuildConfig.VERSION_CODE,
                isUpdate = WhatsNewPreferences.isUpdate(context),
                notesIntroducedIn = WhatsNew.NOTES_INTRODUCED_IN
            )
        )
    }

    // Swipe refresh state
    val swipeRefreshState = rememberSwipeRefreshState(isRefreshing = isRefreshing)

    SwipeRefresh(
        state = swipeRefreshState,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp)
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // 1. Score Card
        ScoreCard(privacyScore = privacyScore)

        if (showWhatsNew) {
            WhatsNewCard(
                versionName = BuildConfig.VERSION_NAME,
                items = WhatsNew.items,
                onDismiss = {
                    whatsNewPrefs.markSeen(BuildConfig.VERSION_CODE)
                    showWhatsNew = false
                }
            )
        }

        // 2. Summary Cards (no header)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Checks: surveillance and security issues together (Oliver's mock-up, 6 Dec) - FIRST
            val checksIssuesCount = privacyScore.getChecksIssuesCount()
            val checksSubtitle = if (checksIssuesCount == 0) {
                stringResource(R.string.label_dashboard_checks_zero)
            } else {
                pluralStringResource(R.plurals.plural_issue_count, checksIssuesCount, checksIssuesCount)
            }

            SummaryCard(
                title = stringResource(R.string.label_dashboard_checks),
                subtitle = checksSubtitle,
                icon = Icons.AutoMirrored.Filled.FactCheck,
                onClick = {
                    navigationState.openDetails(DetailsTab.CHECKS)
                },
                modifier = Modifier.weight(1f)
            )

            // Trackers: apps with trackers from the last SDK scan - SECOND
            val trackerApps = sdkScanResult.appsWithTrackersCount()
            val trackersSubtitle = if (trackerApps == null) {
                stringResource(R.string.label_dashboard_trackers_scan)
            } else {
                pluralStringResource(R.plurals.plural_dashboard_tracker_apps, trackerApps, trackerApps)
            }

            SummaryCard(
                title = stringResource(R.string.label_dashboard_trackers),
                subtitle = trackersSubtitle,
                icon = Icons.Default.Radar,
                onClick = {
                    navigationState.openDetails(DetailsTab.SDK)
                },
                modifier = Modifier.weight(1f)
            )

            // Actions (Quick Wins + overdue Manual Checks) - THIRD
            val actionsSubtitle = if (totalActions == 0) {
                stringResource(R.string.label_all_done)
            } else {
                pluralStringResource(R.plurals.plural_action_count, totalActions, totalActions)
            }

            SummaryCard(
                title = stringResource(R.string.label_dashboard_actions),
                subtitle = actionsSubtitle,
                icon = Icons.Default.TipsAndUpdates,
                onClick = {
                    navigationState.selectTab(NavigationTab.ACTIONS)
                },
                modifier = Modifier.weight(1f)
            )
        }

        // 3. Device Info Card
        DeviceInfoCard(scoreHistory = scoreHistory)
        }
    }
}
