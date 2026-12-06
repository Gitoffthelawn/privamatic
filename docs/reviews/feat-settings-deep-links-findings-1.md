# External Review — `feat/settings-deep-links` (Round 1)

Reviewed `docs/reviews/feat-settings-deep-links.diff` (`master..feat/settings-deep-links`) and the touched source files (`ActionType.kt`, `ManualCheck.kt`, `PrivacyCheck.kt`, `PrivacyIssue.kt`, `QuickWin.kt`, `GoogleServicesChecker.kt`, `AdIdVerificationScreen.kt`, `ManualCheckDetailScreen.kt`, `IntentHelper.kt`, plus `IssueItem.kt` for row-button rendering and `docs/decisions/v1.6-fix-to-result.md` for chain targets).

## High

None.

## Medium

### 1. `QuickWinType.ENABLE_PRIVATE_DNS` still uses `ActionType.NETWORK_SETTINGS` instead of `ActionType.PRIVATE_DNS_SETTINGS`
- **Location:** `app/src/main/java/com/techtrest/privamatic/data/model/QuickWin.kt:152`
- **Issue:** This diff introduces `ActionType.PRIVATE_DNS_SETTINGS` (`ACTION_WIRELESS_SETTINGS` with `highlightKey = "private_dns_settings"`, `IntentHelper.kt:128-131`) and wires `PrivacyCheck.PRIVATE_DNS` to it (`PrivacyCheck.kt:123`), while migrating `DISABLE_WIFI_SCANNING`, `DISABLE_ADVERTISING_ID`, and `REPLACE_KEYBOARD` in `QuickWin.kt`. However, `QuickWinType.ENABLE_PRIVATE_DNS` was missed and still uses `ActionType.NETWORK_SETTINGS` (no highlight key), making it the only remaining caller of `ActionType.NETWORK_SETTINGS` in `app/src/main`. `DeepLinksTest.kt:770-774` also omits `ENABLE_PRIVATE_DNS`.
- **Concrete failure scenario:** A user with Private DNS disabled opens Actions → "Enable Private DNS" and taps its Settings button. `QuickWinDetailScreen` launches `ActionType.NETWORK_SETTINGS`, which opens `ACTION_WIRELESS_SETTINGS` without the `:settings:fragment_args_key = "private_dns_settings"` highlight extras, unlike the Checks row button for `PRIVATE_DNS`.
- **Confidence:** High.
- **Resolution (6 Dec, Claude Code): proven and fixed.** Proven by a failing test (`DeepLinksTest` "Enable Private DNS opens the highlighted Private DNS page like its row (review M1)"). Fixed: `QuickWinType.ENABLE_PRIVATE_DNS` uses `ActionType.PRIVATE_DNS_SETTINGS`. The consolidation branch makes this one chain for every Private DNS entry point; phone check there.

### 2. `ActionType.AD_ID_SETTINGS` terminates on a hidden action on Android 14+ (and lacks `ACTION_SETTINGS` fallback on Android 10+)
- **Location:** `app/src/main/java/com/techtrest/privamatic/ui/utils/IntentHelper.kt:185-193`
- **Issue:** On Android 14+ (`sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE`), `AD_ID_SETTINGS` ends at `android.settings.PRIVACY_ADVANCED_SETTINGS` — a hidden (`@hide`) AOSP action — with no fallback to public `Settings.ACTION_PRIVACY_SETTINGS` or `Settings.ACTION_SETTINGS`. On Android 10–13 (`sdkInt >= Build.VERSION_CODES.Q`), it ends at `Settings.ACTION_PRIVACY_SETTINGS` with no fallback to `Settings.ACTION_SETTINGS` (unlike `ActionType.PRIVACY_SETTINGS` at `IntentHelper.kt:125`). Before this diff, the Quick Win and Manual Check fell back to `[ACTION_PRIVACY_SETTINGS, ACTION_SETTINGS]`, and `AdIdVerificationScreen` fell back to public `ACTION_PRIVACY_SETTINGS`.
- **Concrete failure scenario:** On an Android 14+ OEM or custom ROM that does not register/export the hidden `android.settings.PRIVACY_ADVANCED_SETTINGS` action, if Google Play Services stops exporting the two internal Ads activities (the exact risk cited in `AdIdVerificationScreen.kt:417-422`) or is disabled/absent, all three steps fail with `ActivityNotFoundException` or `SecurityException`. `launchFirst` returns `null`, no Settings page opens at all, and the user sees `copy_intent_unavailable` instead of landing on Privacy settings or top-level Settings (with `copy_intent_nearest_page`).
- **Confidence:** High.
- **Resolution (6 Dec, Claude Code): proven and fixed.** Proven by two failing tests (the Ad ID chain test, and "no chain ends on a hidden action or an explicit component (review M2)", which checks every `ActionType` on API 28–37). Fixed: Ad ID chain is the two Play services pages, then `PRIVACY_ADVANCED_SETTINGS` (14+), `ACTION_PRIVACY_SETTINGS` (10+) and `ACTION_SETTINGS` on every version. Spec section 5's table updated.

## Low

### 3. `ActionType.PRIVACY_CONTROLS` skips `ACTION_PRIVACY_SETTINGS` on Android 13+ if the hidden action fails
- **Location:** `app/src/main/java/com/techtrest/privamatic/ui/utils/IntentHelper.kt:172-177`
- **Issue:** `Settings.ACTION_PRIVACY_SETTINGS` is gated to `sdkInt in Build.VERSION_CODES.Q until Build.VERSION_CODES.TIRAMISU`. On Android 13+, `PRIVACY_CONTROLS` is tried first anyway, so restricting `ACTION_PRIVACY_SETTINGS` to API 29–32 only affects devices where the hidden `android.settings.PRIVACY_CONTROLS` action fails. (Note: this matches the table in `docs/decisions/v1.6-fix-to-result.md` section 5 and `DeepLinksTest.kt:688-693`.)
- **Concrete failure scenario:** On an Android 13+ OEM device whose Settings app does not handle the hidden `android.settings.PRIVACY_CONTROLS` action, tapping Open Settings in the Camera & Mic manual check skips Privacy settings and lands on the generic Apps list (`ACTION_APPLICATION_SETTINGS`).
- **Confidence:** High.
- **Resolution (6 Dec, Claude Code): proven and fixed.** Proven by a failing test ("Camera and mic review opens Privacy controls on 13+, then the privacy page (review L3)"). Fixed: `ACTION_PRIVACY_SETTINGS` is the fallback on 10+ (after Privacy controls on 13+); spec section 5's table updated.

### 4. Superseded `ActionType` values remain unused in the enum
- **Location:** `app/src/main/java/com/techtrest/privamatic/data/model/ActionType.kt:13-17`, `app/src/main/java/com/techtrest/privamatic/ui/utils/IntentHelper.kt:125-137`
- **Issue:** `PRIVACY_SETTINGS`, `LOCATION_SETTINGS`, and `APP_MANAGEMENT_SETTINGS` now have no callers in `app/src/main` (and `NETWORK_SETTINGS` will have none once Finding 1 is fixed).
- **Concrete failure scenario:** Maintenance drift — leaving older generic `ActionType` entries alongside the newer specific ones makes it easy for future callers to pick the less specific/unhighlighted chain by mistake (as happened in Finding 1).
- **Confidence:** High.
- **Resolution (6 Dec, Claude Code): accepted, deferred to the consolidation branch** (`chore/v1.6-consolidate`, Oliver's plan of 6 Dec): unused `ActionType` values and their `IntentHelper` branches are removed there, after all three v1.6 branches are merged.

### 5. `SettingsTarget.toIntent()` silently drops a malformed `component` string and launches bare `Intent.ACTION_MAIN`
- **Location:** `app/src/main/java/com/techtrest/privamatic/ui/utils/IntentHelper.kt:198-204`
- **Issue:** `ComponentName.unflattenFromString(it)` returns `null` if a component string lacks `/`, in which case `explicit?.let { setComponent(it) }` skips setting the component and returns a bare implicit `Intent(Intent.ACTION_MAIN)`. All four current constants contain `/` and parse cleanly, so this does not trigger today.
- **Concrete failure scenario:** A future typo in an explicit `component` constant (missing `/`) would launch an arbitrary `ACTION_MAIN` chooser/activity instead of failing fast or falling through to the next target in the chain.
- **Confidence:** High.
- **Resolution (6 Dec, Claude Code): proven and fixed.** Proven by a failing test ("a component that doesn't parse is skipped, never launched as a bare main intent (review L5)"). Fixed: `IntentHelper.usableSteps` drops a step whose component doesn't parse (same rule as `ComponentName.unflattenFromString`), so the chain moves to the next page. A guard test checks every component in the chains parses.

### 6. `DEVICE_ADMIN_SETTINGS` chain change is not recorded under phone-verified or unverified checks in `STATE.md`
- **Location:** `STATE.md:123-126`
- **Issue:** `ActionType.DEVICE_ADMIN_SETTINGS` gained a new first step (`DEVICE_ADMIN_ACTIVITY` explicit component, `IntentHelper.kt:116-120`), which does not appear in the Pixel 8 / S8 verified list (`STATE.md:123`) nor in the "Not verified on a phone" list (`STATE.md:125`).
- **Concrete failure scenario:** Tracking gap only — `DEVICE_ADMIN_ACTIVITY` could be assumed verified on device when it was not exercised during run 6 (runtime impact is cushioned because `ACTION_SECURITY_SETTINGS` and `ACTION_SETTINGS` follow as fallbacks).
- **Confidence:** High.
- **Resolution (6 Dec, Claude Code): accepted.** The device-admin row button (first step `DeviceAdminSettingsActivity`) is added to the Pixel 8 phone check on the consolidation build; its result goes into STATE.md.

## Invariant Check Summary

1. **Offline:** Holds — no manifest, network, or dependency changes.
2. **Backup / transfer exclusions:** Holds — no backup rules or storage changes.
3. **Room:** Holds — no database or schema changes.
4. **Scoring:** Holds — no `PrivacyCheck` point value, deduction, or trust math changes.
5. **Detection (`appInfo.enabled`):** Holds — `GoogleServicesChecker.kt:138` unchanged; only `currentStatus` moved to `strings.xml`.
6. **User-facing text in `strings.xml`:** Holds — all new labels and the moved Find My Device status string use `strings.xml`.
7. **Unsigned release builds:** Holds — no Gradle changes.
8. **Fallback chains, rescan-on-return, and nearest-page toast:** `launchFirst` catches both `ActivityNotFoundException` and `SecurityException`, `pendingReturn` is set only when `opened != null && onReturn != null`, and `showsNearestPageToast` fires only when `opened > 0 && chain[opened].action == Settings.ACTION_SETTINGS`. Caveat: see Finding 2 (`AD_ID_SETTINGS` has no `ACTION_PRIVACY_SETTINGS` / `ACTION_SETTINGS` fallback after hidden `PRIVACY_ADVANCED_SETTINGS` on API 34+).
9. **Buttons only on failing rows:** Holds — `PrivacyIssue.rowActionType` (`PrivacyIssue.kt:49-67`) returns `null` for `isPreinstalledApp`, `isSecure` (including passing `BIOMETRIC_AUTH`), and `isUnknown` on all eight newly-buttoned checks (`FAILING_ONLY_BUTTONS`); `IssueItem.kt:151,200` reads `issue.rowActionType`.
10. **No score change:** Holds — only `actionType`, `actionLabel`, and the Find My Device unknown status string changed.
11. **No `EXTRA_PASSWORD_COMPLEXITY` and no new permissions:** Holds — neither appears in the diff.

## Round summary (6 Dec)

No High. M1, M2, L3 and L5 proven by failing tests and fixed on this branch; L4 deferred to the consolidation branch and L6 to its phone check (Oliver, 6 Dec); no round 2. Gate: `compileDebugKotlin`, `testDebugUnitTest --rerun` (380 tests, 0 failures), `assembleDebug --rerun-tasks` pass.
