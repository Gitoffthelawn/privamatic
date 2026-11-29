# Review findings — `feat/fix-list` (round 1)

Reviewed `docs/reviews/feat-fix-list.diff` (`master..feat/fix-list`) against `docs/decisions/v1.6-fix-to-result.md` sections 2, 4.1 and 5, and the functions those changes call. Could not run git, Gradle or tests. No High findings.

---

## Interpretation

Oliver's "show the combined gain once, on the action that causes it" holds as built.

- **VPN.** `QuickWinsDetector.checkVpn` (`QuickWinsDetector.kt:143-149`) adds Private DNS only when that issue is a known failure. `QuickWin.impact` (`QuickWin.kt:278-279`) is the VPN deduction plus that issue's `pointDeduction`, so the combined total (7, or 7+6, or 7+3) is on the VPN tile only. Private DNS stays its own tile at its own deduction (`checkPrivateDns`, `QuickWinsDetector.kt:172-179`). That matches the spec table: the VPN row includes Private DNS's current deduction, and it does not say to hide the Private DNS tile. The two fixes are different pages; the cheaper one stays reachable. `NetworkSecurityChecker.checkPrivateDns` (`NetworkSecurityChecker.kt:70-77`) passes Private DNS whenever a VPN is active, so the included points are points the VPN actually clears. Turning the VPN on does not leave a second copy of the combined total.
- **USB debugging.** `QuickWinsDetector.detectQuickWins` (`QuickWinsDetector.kt:34-39`) adds the USB tile only when `checkDeveloperOptions` returns null. A known Developer options failure includes the known USB failure in `alsoFixes` (`QuickWinsDetector.kt:189-199`) and is the only tile. Android 17 with Developer options unknown and USB confirmed on still shows the USB tile at 4, because an unknown Developer options issue is not an Action. USB off (or unknown) is not added, so the "+4, turn off USB only" line is absent when those points are not in the score.

The 6 points of a failing Private DNS are visible on two tiles (inside the VPN total, and as the Private DNS tile). That is the cheaper fix shown on its own, not the combined total shown twice.

---

## What holds

- **VPN copy.** `quick_win_turn_on_vpn_description` says a VPN hides traffic from the network you're on (public Wi-Fi, mobile provider) and does not hide it from the VPN provider. `quick_win_turn_on_vpn_instructions` says you need a VPN you trust, Privamatic doesn't pick one, and Always-on VPN so it can't silently drop. No provider is named.
- **Invariant 1 (offline).** No permission, network call, or dependency in this diff.
- **Invariant 2 (backup) and 3 (Room).** Backup rules and `PrivacyDatabase` are untouched.
- **Invariant 4 (scoring source).** No point value on `PrivacyCheck` changes. `QuickWin.impact` reads `PrivacyIssue.pointDeduction` of the trust-adjusted issue. Trust math is still `TrustedAppsAdjuster` → `PrivacyCheck.cappedDeductionFor()`; that file is not in the diff. There is no second points table.
- **Invariant 5 (disabled apps).** This diff does not classify packages. Installed-app Actions still require `!issue.isSystemApp`, and that issue is only a failure when the scanner has seen the app enabled.
- **Invariant 6 (strings).** New user-facing copy is in `strings.xml`. The new `timeEstimate` literals are never read.
- **Invariant 7 (unsigned release).** Signing is untouched.
- **Invariant 8 (score unchanged).** `onScanSuccess` still records `recordedScore` and still asks the widget to refresh. Actions are derived afterwards from the adjusted score (`PrivacyViewModel.kt:327-349` and `355-357`). Nothing here writes a deduction, score history, or the widget score.
- **Invariant 9 (gain).** For every Action, `impact` is the related issue's deduction plus `alsoFixes`, and a result of 0 is dropped (`QuickWinsDetector.kt:65`). Three untrusted notification listeners are 15, one trusted is 10 (`cappedDeductionFor(2)` = 10), all trusted is 0 so no Action. Screen lock is 11 and does not swallow the biometrics 2. Biometrics is hidden until screen lock passes, including while screen lock is unknown. No Action for Play Services, encryption, security patch, old target SDK, or `isSystemApp`. The one place the words beside the gain don't follow the untrusted count is Low finding 2.
- **Invariant 10 (hard rule and security patch).** No Quick Win is built for those checks. Security patch's new `actionType` is `SYSTEM_UPDATE` (`PrivacyCheck.kt:89-90`). `IssueItem` shows that as a row button only while the row is not effectively secure (`IssueItem.kt:178-210`). An unknown patch is stored `isSecure = true`, so it gets no button. Ageing patches under six months are secure and get no button either; outdated (5) and critical (10) do.
- **Invariant 11 (chains).** `launchFirst` (`IntentHelper.kt:78-89`) catches `ActivityNotFoundException` and `SecurityException` on every step. `pendingReturn` is set only in the branch where a step started (`IntentHelper.kt:67-68`). `toIntent` never puts `EXTRA_PASSWORD_COMPLEXITY`. New chains match section 5, with general Settings added as a last step: screen lock `SET_NEW_PASSWORD` → security; biometrics `BIOMETRIC_ENROLL` on API 30+ and `FINGERPRINT_ENROLL` on API 28–29, then security; VPN `ACTION_VPN_SETTINGS` → wireless; background location is location settings with highlight key `app_level_permissions`; system update is tried only when `queryIntentActivities(MATCH_SYSTEM_ONLY)` finds a handler with `priority > 0`, else device info. The toast on a middle step is Medium finding 1. Older buttons were wrapped in the same catch; the more specific targets in section 5 (device-admin component, Private DNS highlight, Wi-Fi scanning page, keyboard) are not in this diff.

---

## High

None.

---

## Medium

### 1. A documented fallback is toasted as "the closest page"

- **Location:** `app/src/main/java/com/techtrest/privamatic/ui/utils/IntentHelper.kt:69` (chains at `IntentHelper.kt:120-133` and `139-142`)
- **Invariants violated:** Section 5's fallback is a page the chain is supposed to open. Section 4.7: the "opening general settings" toast stays only for the final fallback. Invariant 11's exception handling and rescan flag are fine; this is the toast around them.
- **Concrete failure scenario:**
  1. User taps **Open VPN settings**. `chainFor(VPN_SETTINGS)` is `ACTION_VPN_SETTINGS`, then `ACTION_WIRELESS_SETTINGS`, then `ACTION_SETTINGS`.
  2. The first start throws `ActivityNotFoundException` or `SecurityException` (the case the chain exists for; section 5's S8 row expects the wireless page).
  3. Wireless settings starts. `launchFirst` returns index 1.
  4. `opened > 0` is true, so the app toasts "Opened the closest Settings page this phone has" (`copy_intent_nearest_page`).
  5. The user is on the fallback section 5 names, with a toast that says this phone couldn't open the real page. The same toast is the one they later get if that page also fails and they land on the top-level Settings app, so the two outcomes read the same.
  The same index check fires for screen lock and biometrics when `SET_NEW_PASSWORD` / enrol fails and Security settings opens (index 1 of 3), and for **Check for updates** when the system-update intent throws and device info opens. A two-step chain only toasts on its last step, which is the one the spec keeps.
- **Confidence:** High for the toast condition. Medium that a stock Pixel takes the middle step; the chains are there because some phones do.

---

## Low

### 2. Background location's sentence counts every flagged app; the gain counts untrusted apps only

- **Location:** `app/src/main/java/com/techtrest/privamatic/data/model/QuickWin.kt:266-268` (gain at `QuickWin.kt:278-279`; trust copy at `TrustedAppsAdjuster.kt:15-19`)
- **Invariants violated:** Invariant 9's number is right. The sentence beside it is not the set of apps that number clears.
- **Concrete failure scenario:**
  1. Two user-installed apps have background location. The scan deducts 8. The Action says "Apps that can see your location all the time: 2" and "+8 pts".
  2. The user trusts one. `adjustIssueForTrust` sets `customPointDeduction` to `cappedDeductionFor(1)` (4) and leaves `flaggedPackages` at both packages.
  3. The Action now says "…all the time: 2" and "+4 pts". The steps say to set each of those apps to "Allow only while using the app".
  4. Changing the trusted app does not move the score. Changing only the untrusted one does, by 4. The page still says both apps are what this fix is about. Notification listeners don't do this: their text has no count, and the gain updates on its own.
- **Confidence:** High.

### 3. During a scan, trusting an app changes Action gains and leaves the score where it was

- **Location:** `app/src/main/java/com/techtrest/privamatic/ui/viewmodel/PrivacyViewModel.kt:145-149` and `260-263`
- **Invariants violated:** Invariant 9 holds once the scan ends. Until then the list and the score describe different trust sets. Spec 4.2 keeps the score guard on `isRefreshing`; the new Actions flow doesn't use it.
- **Concrete failure scenario:**
  1. Three untrusted notification listeners are on screen: score deducted 15, Action "+15 pts". A rescan is in progress (`_isRefreshing` true), so the current screen stays up.
  2. The user trusts one listener. `filteredQuickWins` recomputes from the new trusted set and the tile becomes "+10 pts".
  3. `applyTrustChange` returns immediately because `_isRefreshing` is true, so the score stays at the pre-scan trust set (still 15) until `onScanSuccess`.
  4. For the rest of that scan the Action offers +10 and the score still includes all 15. The finished scan then uses `latestTrusted` for both, so they meet again.
- **Confidence:** High for the two code paths. Medium that someone trusts an app in that window; the refresh is short, and the screen does stay usable through it.

---

## Summary

No High findings. The fix list reads the trust-adjusted deduction, drops a 0 gain, hides USB debugging behind Developer options, keeps Private DNS beside the VPN total, and the new settings chains catch both failures without `EXTRA_PASSWORD_COMPLEXITY`. The VPN sentences say what a VPN hides from whom and name no provider. The one Medium is the fallback toast on a middle page that section 5 already treats as success.

---

## Resolutions (2026-11-27, Claude Code; Oliver's decisions)

- **Medium 1 — fallback toast: proven, fixed.** Test `no toast when a three-step chain opens its named fallback` failed on the old condition (`opened > 0`). Now the toast shows only when the chain ended on the top-level Settings page after a more specific page failed (`IntentHelper.showsNearestPageToast`). Tests: VPN chain step 2 → no toast; first page → no toast; VPN, screen lock and notification access chains ending at top-level Settings → toast.
- **Low 2 — background location count: proven, fixed.** Test `background location counts only untrusted apps, like its gain` failed (`expected:<1> but was:<2>`). The Action's app count now counts the same untrusted apps as its gain ("2 / +8" becomes "1 / +4" after trusting one), and step 3 says "each app you installed and haven't trusted in Privamatic".
- **Low 3 — trust change during a scan: proven, fixed (one place).** Test `trusting an app during a scan changes Actions and score together, when the scan ends` failed (`Actions wait with it expected:<15> but was:<10>`). Actions now derive from the trusted set of the score on screen (`shownTrusted`, now a StateFlow) instead of the stored set, so tiles and score change together when the scan finishes.

Gate after the fixes: `compileDebugKotlin`, `testDebugUnitTest --rerun` 351 tests, 0 failures, `assembleDebug` pass. No round 2 (Oliver: local fixes, no scoring change). Not checked on a phone (Pixel 8 busy; the S8 results of round 0 still hold for these paths).
