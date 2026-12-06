# External Review — `feat/biggest-wins` (Round 1)

Diff reviewed: `docs/reviews/feat-biggest-wins.diff` (`master..feat/biggest-wins`).

## Standing & Run-Specific Invariants

All standing invariants (1–7) and run-specific invariants (8–10) hold on the diff paths checked, with one Medium state-hoisting/recomposition issue on the Dashboard and three Low findings below.

## High

None.

## Medium

### M1. `DashboardScreen` collects its own `MaintenanceManager.getCheckStates()` from `emptyList()` instead of using `MainScreen`'s hoisted `checkStates`
- **Location**: `app/src/main/java/com/techtrest/privamatic/ui/screens/DashboardScreen.kt:74-89`, `app/src/main/java/com/techtrest/privamatic/ui/screens/MainScreen.kt:393-422`
- **Concrete failure scenario**:
  1. Have 0 active Quick Wins and at least 1 due manual review (or any configuration where a due manual review sits in the top 3 of `rankedFixes`, e.g., 2 Quick Wins + 1 due review, or a +5 review ahead of a +2 Quick Win).
  2. Switch to the **Details** tab (pager page 2). Because `HorizontalPager` uses `beyondViewportPageCount = 1` (`MainScreen.kt:390`), page 0 (`DashboardScreen`) is disposed and its local `collectAsState` state is destroyed, while `MainScreen`'s own `checkStates` (`MainScreen.kt:126`) remains alive and populated.
  3. Tap the **Dashboard** tab (page 2 → page 0). `DashboardScreen` re-enters composition with `checkStates = emptyList()` until DataStore emits asynchronously on the IO dispatcher.
  4. On the initial frame(s), `rankedFixes` omits all due manual reviews: with 0 Quick Wins, `BiggestWinsCard` is absent and the Actions tile displays "All done", then a moment later `BiggestWinsCard` pops in (shifting the Summary Cards and Device Info Card down) and the Actions tile jumps to the real count. With Quick Wins + a top-3 due review, the card briefly renders the wrong row(s) and wrong Actions count before snapping to the real list.
  5. Additionally, because `maintenanceManager.getCheckStates()` at `DashboardScreen.kt:77` is invoked directly during composition without `remember`, every recomposition of `DashboardScreen` (for example `isRefreshing` toggling during pull-to-refresh or rescan) calls `GoogleServicesChecker(context).playServicesState()` synchronously on the main thread (`MaintenanceManager.kt:80`) and builds a new `combine(...)` `Flow` instance that cancels and restarts `collectAsState`.
- **Note**: Line 77 was pre-existing in `DashboardScreen.kt`, but this diff elevates its effect from a single tile subtitle to conditionally rendering `BiggestWinsCard` and its top-3 rows. Hoisting `checkStates` from `MainScreen` into `DashboardScreen` (matching `ActionsScreen` at `MainScreen.kt:425`) removes the duplicate `MaintenanceManager`, prevents the layout shift / wrong-row flash on tab return, and matches `CONVENTIONS.md` (stateless composables).
- **Confidence**: High
- **Resolution (6 Dec, Claude Code): proven (code path + structural test) and fixed.** The failure path holds in the code: `HorizontalPager` keeps one page beyond the viewport, so the Dashboard (page 0) is disposed while Details (page 2) shows, and its own `collectAsState(initial = emptyList())` restarts empty on return. No Compose test runs on the JVM in this project, so the proof is `DashboardCheckStatesTest` (failed before: the Dashboard collected `MaintenanceManager.getCheckStates()` itself and MainScreen didn't hand its states down). Fixed: `DashboardScreen` takes `checkStates` from MainScreen, like `ActionsScreen`; its own `MaintenanceManager` and collection are gone, so the per-recomposition Flow and Play Services lookup go too. The visible result (no wrong card after Dashboard → Details → Dashboard) is checked on the Pixel 8 on the consolidation build; a one-frame flash can't be caught by screenshots.

## Low

### L1. `adIdActionShown` checks `activeQuickWins` before the `impact > 0` filter
- **Location**: `app/src/main/java/com/techtrest/privamatic/data/RankedFixes.kt:38`, `app/src/main/java/com/techtrest/privamatic/data/RankedFixes.kt:49`
- **Concrete failure scenario**:
  Call `RankedFixes.rankedFixes(activeQuickWins, manualCheckStates, adIdIssue)` with a `QuickWin(type = QuickWinType.DISABLE_ADVERTISING_ID, relatedIssue = null)` (so `impact == 0`), an overdue `ManualCheckType.ADVERTISING_ID_CHECK`, and a failing `adIdIssue` (`pointDeduction = 5`). Because `adIdActionShown` inspects `activeQuickWins` on line 38 before line 49 filters `it.impact > 0`, `adIdActionShown` is `true` and suppresses the `ADVERTISING_ID_CHECK` review while line 49 also drops the zero-impact Quick Win—leaving the failing Advertising ID fix missing from the returned list entirely. (Production `QuickWinsDetector.detectQuickWins` already filters `impact > 0`, so this only affects direct callers/tests that rely on line 49's guard.) Computing `actions` first and checking `actions.any { it.quickWin.type == QuickWinType.DISABLE_ADVERTISING_ID }` closes the gap.
- **Confidence**: High
- **Resolution (6 Dec, Claude Code): proven and fixed.** Proven by the reviewer's case as a failing test (`RankedFixesTest` "an Ad ID Action with no gain doesn't hide the due Ad ID review (review L1)": empty list). Fixed: `adIdActionShown` is read from the impact-filtered Actions.

### L2. Non-standard spacing values (`6.dp`, `14.dp`) and 2 dp title misalignment in `BiggestWinsCard`
- **Location**: `app/src/main/java/com/techtrest/privamatic/ui/components/BiggestWinsCard.kt:90`, `app/src/main/java/com/techtrest/privamatic/ui/components/BiggestWinsCard.kt:98`
- **Concrete failure scenario**:
  `CONVENTIONS.md` restricts spacing to Material values (`4dp, 8dp, 12dp, 16dp, 24dp, 32dp — no arbitrary values`). `BiggestWinsCard` uses `top = 6.dp, bottom = 6.dp` on line 90 and `Spacer(Modifier.width(14.dp))` on line 98. In addition, the card header offsets its title by `24.dp` icon + `12.dp` spacer = `36.dp` (`BiggestWinsCard.kt:64-66`), whereas each fix row offsets its title by `20.dp` icon + `14.dp` spacer = `34.dp`, leaving row titles misaligned by `2.dp` relative to the "Biggest wins" heading (`16.dp` would both satisfy the spacing scale and align at `36.dp`).
- **Confidence**: High
- **Resolution (6 Dec, Claude Code): fixed (layout, no test).** Icon-to-title spacer 16.dp, so row titles start at 20 + 16 = 36 dp like the heading (24 + 12). Row padding 6.dp → 4.dp (Material scale; Oliver's call: 4 rather than 8 keeps the card compact on the S8, the 48 dp minimum row height is unchanged). Checked on the phones on the consolidation build.

### L3. `RankedFixes.actionsCount` is unused in production while its KDoc presents it as the Actions tile's source
- **Location**: `app/src/main/java/com/techtrest/privamatic/data/RankedFixes.kt:53-58`
- **Concrete failure scenario**:
  `DashboardScreen.kt:89` computes `val totalActions = rankedFixes.size` directly (good—avoids computing `rankedFixes(...)` twice), so `RankedFixes.actionsCount` is only called from `RankedFixesTest.kt`. Because its KDoc reads `/** The Dashboard's Actions tile: how many fixes [rankedFixes] lists. */`, a future maintainer changing tile-count logic in `actionsCount` would see unit tests pass while the Dashboard tile behaviour remains unchanged.
- **Confidence**: High
- **Resolution (6 Dec, Claude Code): fixed.** `RankedFixes.actionsCount` and its test removed; the tile uses `rankedFixes.size`. (Its Ad ID-counted-once case stays covered by "the Ad ID review isn't counted twice beside the Ad ID Action".)

## Round summary (6 Dec)

No High. All four findings fixed on this branch (M1 and L1 proven by failing tests first; L2 is layout; L3 a removal); no round 2 (Oliver, 6 Dec). Gate: `compileDebugKotlin`, `testDebugUnitTest --rerun` (365 tests, 0 failures), `assembleDebug --rerun-tasks` pass.
