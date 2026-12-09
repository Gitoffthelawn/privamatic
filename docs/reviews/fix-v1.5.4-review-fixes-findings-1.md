# External Review Findings — `fix/v1.5.4-review-fixes` (Round 1)

Diff reviewed: `docs/reviews/fix-v1.5.4-review-fixes.diff` (`master..fix/v1.5.4-review-fixes`).  
Files inspected: the 6 touched production source files (`ScanFeedback.kt`, `PrivacyScore.kt`, `SdkScanResult.kt`, `AppNavigationState.kt`, `DashboardScreen.kt`, `MainScreen.kt`), `docs/specs/v1.5.4-review-fixes.md`, and `CONVENTIONS.md`.

**Summary:** 0 High, 0 Medium, 5 Low.

---

## High

None.

---

## Medium

None.

---

## Low

### L1. Silent scan completion leaves an existing snackbar on screen
- **Location:** `app/src/main/java/com/techtrest/privamatic/ui/screens/MainScreen.kt:207-210`
- **Failure scenario:** Suppose a scan fails while the user is on `QuickWinDetailScreen`, showing `"Couldn't check [Try again]"` (`SnackbarDuration.Long`, 10 s). Instead of tapping the snackbar's `"Try again"` action, the user taps the screen's `"Check again"` button (or returns from Settings), and this newer scan succeeds with no point change. `showResult` returns at line 210 before reaching `snackbarJob?.cancel()` (line 242), so the stale `"Couldn't check"` error snackbar stays visible even though a newer scan has just succeeded. The same applies if any earlier result snackbar is still up when a subsequent silent scan finishes.
- **Confidence:** High.

### L2. `AppNavigationState.openDetails(DetailsTab.CHECKS)` does not clear `isBreakdownRequested`
- **Location:** `app/src/main/java/com/techtrest/privamatic/ui/navigation/AppNavigationState.kt:50-53`
- **Failure scenario:** `selectDetailsTab(DetailsTab.CHECKS)` only clears `isBreakdownRequested` when `tab != DetailsTab.CHECKS`, and `selectTab(NavigationTab.DETAILS)` only clears it when `tab != NavigationTab.DETAILS`. If the user is on Dashboard, taps a Loss snackbar's `"Details"` action (`openBreakdown()`, setting `isBreakdownRequested = true` and starting the pager animation from page 0 to page 2), and taps the `"Checks"` tile before page 0 finishes leaving the screen, `openDetails(DetailsTab.CHECKS)` leaves `isBreakdownRequested == true` and opens Breakdown instead of Checks. Note that `AppNavigationStateTest.kt:499` asserts `assertFalse("not the Breakdown", state.isBreakdownRequested)` after `openDetails(DetailsTab.CHECKS)`, which only passes because the test starts with `isBreakdownRequested == false` rather than calling `openBreakdown()` first.
- **Confidence:** High.

### L3. Switching sub-tabs inside Details (`Checks` / `Trusted` / `SDKs`) does not dismiss a showing snackbar
- **Location:** `app/src/main/java/com/techtrest/privamatic/ui/screens/MainScreen.kt:260-265`
- **Failure scenario:** The user is on Details › Checks, taps the top-bar rescan icon (showing `"No change · Score N"` or a `Long` Loss snackbar), and then switches to the `Trusted` or `SDK` tab inside `DetailsScreen`. Because the `LaunchedEffect` observes only `navigationState.selectedTab` (bottom navigation) and not `navigationState.selectedDetailsTab`, the snackbar remains visible across Details sub-tab switches. (If bottom-tab-only dismissal is intentional per `STATE.md`'s wording, this is a deliberate scope choice rather than a bug.)
- **Confidence:** High.

### L4. `ScanFeedback.merge()` can suppress `"No change"` for a user-initiated pull-to-refresh overlapping a non-`Rescan` scan
- **Location:** `app/src/main/java/com/techtrest/privamatic/data/ScanFeedback.kt:147-166` (with `MainScreen.kt:415`)
- **Failure scenario:** A non-`Rescan` user scan is in flight (for example, `UserScan.FixReturn` on resume from Settings, or `UserScan.ManualDone` followed by a quick switch to Dashboard). Because `isPullRefresh` is `false` for non-pull scans, Dashboard's `SwipeRefresh` is not in its refreshing state (`isRefreshing = isRefreshing && isPullRefresh`), allowing the user to pull to refresh (`UserScan.Rescan`). `ScanFeedback.merge()` treats `trigger == UserScan.Rescan` as lower priority and retains the existing `pending.trigger`. Before this change that only changed the message text; now `isShown()` gates visibility on `trigger == UserScan.Rescan`, so if the merged scan finishes with 0 point change, no `"No change"` snackbar is shown despite the user's explicit pull-to-refresh.
- **Confidence:** High (very narrow timing window in practice).

### L5. Unreachable `ScanOutcome.NotFixedYet` snackbar action branch in `MainScreen`
- **Location:** `app/src/main/java/com/techtrest/privamatic/ui/screens/MainScreen.kt:222-224`
- **Failure scenario:** `ScanFeedback.between()` produces `ScanOutcome.NotFixedYet` only for `UserScan.FixReturn` and `UserScan.CheckAgain` (`ScanFeedback.kt:133-138`), never for `UserScan.Rescan`. Consequently `ScanFeedback.isShown(outcome, trigger)` always returns `false` for `NotFixedYet`, and `MainScreen.kt:210` returns before lines 222–224 can ever run. No runtime impact, but dead code that suggests `NotFixedYet` snackbars are still reachable.
- **Confidence:** High.

---

## Invariants check

- **1–7 (Standing):** All hold on every touched path (offline, no backup/transfer changes, no Room changes, no scoring logic changes, no detection changes, all new UI copy in `strings.xml`, release signing untouched).
- **8 (Actions tile count unchanged):** Holds — `DashboardScreen.kt` active Quick Wins + overdue manual reviews calculation and tile are untouched.
- **9 (Snackbar rule):** Holds — `ScanFeedback.isShown` allows only point-changing outcomes, `UserScan.Rescan`, and `ScanEvent.Failed`; `showQuickWinDetail` updates before the early return in `MainScreen.kt:208-210`. (See L1, L4, L5 for minor edge cases/cleanup.)
- **10 (No storage key/file changes; Trackers reads cached SDK result):** Holds — `DashboardScreen` receives existing `sdkScanResults` from `MainScreen` and calls `appsWithTrackersCount()`.
- **11 (Release files untouched):** Holds — `versionCode`, `versionName`, `WhatsNew.kt`, and `fastlane/` are not in the diff.

---

## Resolution (Claude Code, 9 Dec)

All five accepted and fixed on `fix/v1.5.4-review-fixes`. Gate after the fixes: `compileDebugKotlin` pass, `testDebugUnitTest --rerun` 430 tests, 0 failures.

- **L1 — fixed.** `MainScreen.showResult`: a finished scan whose result isn't shown now cancels the running snackbar job, which removes an older snackbar (e.g. a stale "Couldn't check"). The decision to show is `ScanFeedback.isShown`, already unit-tested; the dismissal itself is Compose UI state (`SnackbarHostState`), which this project has no JVM test harness for, so no failing test is possible. Not reproduced on the phone: it needs a failed scan, which can't be caused on demand on the Pixel 8 without changing the app.
- **L2 — fixed.** Proven first: new test `the Checks tile drops a pending Breakdown request (review L2)` (`openBreakdown()`, then `openDetails(CHECKS)`) failed before. `openDetails` now clears `isBreakdownRequested`. The older tile test keeps its "SDK tab was open last" case.
- **L3 — fixed.** The dismiss collector in `MainScreen` now watches `selectedTab to selectedDetailsTab`, so a Details sub-tab switch dismisses the snackbar like a bottom-tab switch. Compose-only, so no failing unit test; shown on the Pixel 8 re-check (see STATE.md, 9 Dec).
- **L4 — fixed.** Proven first: new test `a user rescan that cancels a running scan still says no change (review L4)` (pending `FixReturn`, merged with `Rescan`, no change) failed before. `PendingUserScan` and `ScanEvent.Finished` carry `userRescan`; `merge` keeps the more telling trigger for the text but sets `userRescan = true`; `isShown(outcome, userRescan)`. The existing merge test now expects `userRescan = true`.
- **L5 — fixed.** The unreachable `NotFixedYet` → Check again snackbar action is removed. `label_check_again` stays: the Quick Win page's Check again button uses it.
