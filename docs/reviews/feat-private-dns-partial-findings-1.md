# External Review Findings — `feat/private-dns-partial` (Round 1)

Diff reviewed: `docs/reviews/feat-private-dns-partial.diff` (`master..feat/private-dns-partial`).
Files inspected: the 10 production Kotlin files touched by the diff, scoped to the functions around the changed lines.

---

## High

None.

---

## Medium

### M1. Empty string (`""`) in `private_dns_mode` or `private_dns_default_mode` is misclassified as Unknown (0 pts) instead of unset
- **Location:** `app/src/main/java/com/techtrest/privamatic/data/scanner/checks/NetworkSecurityChecker.kt:69-73`, `123-129`, `146-162`, `170`
- **Details:** `checkPrivateDns()` only reads `private_dns_default_mode` when `privateDnsMode == null` (line 69), and `privateDnsIssueForMode()` only treats `null` as unset (`privateDnsMode == null && defaultMode != null` at line 124; `"opportunistic", null` at line 146). In AOSP (`ConnectivitySettingsUtils.getPrivateDnsMode`), both `private_dns_mode` and `private_dns_default_mode` are checked with `TextUtils.isEmpty(...)`, treating `""` identically to `null` (whereas line 131 already handles empty strings for `private_dns_specifier` via `!hostname.isNullOrEmpty()`).
- **Concrete failure scenario:**
  1. On a device where `private_dns_mode` is `null` and `private_dns_default_mode` is `""` (for example after DeviceConfig/OEM clears or initializes the default to an empty string): line 124 evaluates `defaultMode != null` as `true`, recurses `privateDnsIssueForMode("", hostname)`, and hits `else -> unknownPrivateDns("Unknown mode: ")` at line 170. The check reports **Unknown (0 pts)** with no Private DNS Quick Win, drops the +3 from the VPN Quick Win, and omits `status_private_dns_unset`, instead of scoring Automatic (−3) with `status_private_dns_unset` (violating invariants 8, 9, 11, and 12).
  2. On a device where `private_dns_mode` is `""` and `private_dns_default_mode` is `"off"` (or `null`): line 69 skips reading `private_dns_default_mode`, and line 170 returns **Unknown (0 pts)** instead of applying `private_dns_default_mode` (−6 for `"off"`, or Automatic −3 if unset).
- **Confidence:** High (control flow for `""` is certain; AOSP treats empty strings as unset for both keys).
- **Resolution (6 Dec, Claude Code): proven and fixed.** Proven by three failing tests in `PrivateDnsPartialTest` ("M1 an empty mode counts as unset…", "M1 an empty default mode counts as unset", "M1 the scan reads the default mode when the mode is empty"): `""` gave Unknown at 0. Fixed: `""` is unset for both keys (the scan normalises the mode before deciding whether to read the default; `privateDnsIssueForMode` normalises both). All three pass.

### M2. Unguarded `Settings.Global.getString(..., "private_dns_default_mode")` can fail the whole check and bypass the VPN pass rule
- **Location:** `app/src/main/java/com/techtrest/privamatic/data/scanner/checks/NetworkSecurityChecker.kt:69-74`, `84-86`
- **Details:** The new read of the hidden `Settings.Global` key `"private_dns_default_mode"` at line 70 sits directly inside the outer `try { ... } catch (e: Exception) { unknownPrivateDns(...) }` block without its own `try/catch`. (Per `STATE.md`, the follow-up build adding this read was verified on the Android 9 S8, before Android 12's `@Readable` enforcement, and not re-verified on the Pixel 8.)
- **Concrete failure scenario:** On an Android 12+ device or hardened/OEM ROM where `SettingsProvider` throws `SecurityException` for `"private_dns_default_mode"`, reading `private_dns_mode` succeeds (`null`), then line 70 throws and jumps straight to line 85 (`unknownPrivateDns`). Instead of treating the unreadable optional fallback key as `null` (Automatic −3, or pass when VPN is active), the check reports **Unknown (0 pts)** with no Quick Win and never reaches `privateDnsIssue(..., vpnActive = { isVpnActive() })` — so even with an active VPN, Private DNS reports Unknown instead of passing (violating invariants 8 and 11).
- **Confidence:** Medium (the failure path if `SecurityException` is thrown is certain; standard AOSP Android 12+ annotates `PRIVATE_DNS_DEFAULT_MODE` as `@Readable`, so this mainly affects restricted/OEM ROMs or future platform changes).
- **Resolution (6 Dec, Claude Code): proven and fixed.** Proven by a failing test with a `readGlobal` that throws `SecurityException` for `private_dns_default_mode` ("M2 a default mode that can't be read counts as unset"): the check was Unknown at 0 and skipped the VPN rule. Fixed: that read has its own try; a failure counts as unset, so Automatic −3 and the VPN rule apply. A failing read of `private_dns_mode` itself stays Unknown (guard test "M2 a mode that can't be read is still unknown").

---

## Low

### L1. Hardcoded English `currentStatus` in `privateDnsIssue()` violates Standing Invariant 6
- **Location:** `app/src/main/java/com/techtrest/privamatic/data/scanner/checks/NetworkSecurityChecker.kt:105` (and pre-existing `NetworkSecurityChecker.kt:80`)
- **Details:** This diff extracts the other Private DNS `currentStatus` strings in `privateDnsIssueForMode()` into `strings.xml`, but the VPN-active branch moved into the newly extracted `privateDnsIssue()` at line 105 still hardcodes `currentStatus = "VPN active — DNS handled by VPN"` in Kotlin (and line 80 in `checkPrivateDns()` still hardcodes `"Not available on Android < 9"`).
- **Concrete failure scenario:** When the app is localized into another language and a user has an active VPN while Private DNS is Automatic, unset, or Off, the Private DNS row in Details > Checks displays untranslated English text instead of a localized string resource.
- **Confidence:** High.
- **Resolution (6 Dec, Claude Code): proven and fixed.** Proven by a failing test ("L1 the VPN and old-Android texts come from strings", mocked resources return markers). Fixed: `status_private_dns_vpn` and `status_private_dns_not_available` in `strings.xml`, same English text.

### L2. `PrivacyIssue.pointDeduction` does not enforce `partialDeduction` when `isPartial = true`
- **Location:** `app/src/main/java/com/techtrest/privamatic/data/model/PrivacyIssue.kt:28-31`
- **Details:** `PrivacyIssue` adds `val isPartial: Boolean = false` documented as costing `PrivacyCheck.partialDeduction`, but `pointDeduction` remains `if (isSecure) 0 else (customPointDeduction ?: check.pointDeduction)`. Callers must remember to pass both `isPartial = true` and `customPointDeduction = check.partialDeduction` (`NetworkSecurityChecker.kt:149-150` does so today).
- **Concrete failure scenario:** If any future check or test constructs `PrivacyIssue(check = PrivacyCheck.PRIVATE_DNS, isSecure = false, isPartial = true, currentStatus = ...)` without `customPointDeduction`, `pointDeduction` silently evaluates to `6` instead of `3` while `QuickWinsDetector` selects `SET_PRIVATE_DNS_PROVIDER` and `PrivacyTipSelector` suppresses issue-aware tips, producing mismatched points and copy.
- **Confidence:** High.
- **Resolution (6 Dec, Claude Code): proven and fixed.** Proven by a failing test ("L2 a partial issue costs the check's partial deduction without being told": 6 instead of 3). Fixed: `PrivacyIssue.pointDeduction` uses `check.partialDeduction` for a partial issue when no custom value is given; the checker no longer passes it. `PrivacyCheck` stays the only points table; an explicit `customPointDeduction` (Unknown's 0) still wins.

---

## Invariants Check Summary

1. **Offline:** Holds — no new permissions, dependencies, or network calls.
2. **Backup/D2D exclusions:** Holds — no storage or backup rule changes.
3. **Room:** Holds — no database/schema changes.
4. **Scoring single source of truth:** Holds — `PrivacyCheck.partialDeduction` derives `pointDeduction / 2`; `NetworkSecurityChecker` and `ScoringSystemScreen` read from `PrivacyCheck` (see L2 for minor model coupling).
5. **Detection (`appInfo.enabled`):** N/A — no package detection touched.
6. **All user-facing text in `strings.xml`:** Violated at `NetworkSecurityChecker.kt:105` (L1).
7. **Unsigned release builds:** Holds — no Gradle/signing changes.
8. **Score changes only where spec says:** Holds for `null` and AOSP strings; broken for `""` (M1) and if `private_dns_default_mode` throws `SecurityException` (M2).
9. **Every gain shown equals what the scan deducted:** Holds across `QuickWinsDetector`, `QuickWin.impact`, VPN `alsoFixes`, and `ActionsScreen` (note: `ScanFeedback.kt` was not inspected as it is outside the diff; the fixed-snackbar path is covered by `PrivateDnsPartialTest` for Automatic → provider set).
10. **Judged by setting, not network; `private_dns_default_mode` read only when unset:** Holds for `null`; see M1 for `""` and M2 for `SecurityException` handling.
11. **Default-mode fallback:** Holds for `null`, `"off"`, `"opportunistic"`, `"hostname"`, and unknown non-empty strings, with VPN pass rule applied to all; see M1 (`""`) and M2 (`SecurityException`).
12. **Not-set text only when both keys are unset; points/Quick Win unchanged (−3, +3):** Holds for `null`/`null`; broken if `defaultMode == ""` (M1).

---

## Round summary (6 Dec)

No High. All four findings proven by failing tests and fixed on this branch; no round 2 (Oliver, 6 Dec). Gate: `compileDebugKotlin`, `testDebugUnitTest --rerun` (385 tests, 0 failures), `assembleDebug --rerun-tasks` pass.
