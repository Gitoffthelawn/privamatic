Review docs/reviews/feat-fix-list.diff at the Privamatic repo root (offline Android
privacy auditing app, Kotlin/Compose, master..feat/fix-list: v1.6 run 4, Actions →
Quick Wins become the complete fix list ranked by what the scan actually deducted
(trust-adjusted), new Actions Screen lock / Biometrics / USB debugging / VPN /
Background location, and every Settings button tries a chain of pages that moves on
at ActivityNotFoundException and SecurityException). You can't run git, Gradle or
tests in this workspace. Read only the files this diff touches, and only the
functions around the changed lines — don't explore the rest of the repo. Skip
strings.xml, fastlane metadata, tests and screenshots unless they are the point of
the run. If you need more than ~10 files, stop and say which and why.

Spec: docs/decisions/v1.6-fix-to-result.md, sections 2, 4.1 and 5 (read only those).
Two strings are the point of the run: quick_win_turn_on_vpn_description and
quick_win_turn_on_vpn_instructions (VPN copy agreed with Oliver: says what a VPN
hides from whom, names no provider).

Don't fix anything. List findings ranked by severity (High / Medium / Low)
with file:line, a concrete failure scenario, and your confidence.

Context: first review. Risky code: the scoring source of truth (Actions read
PrivacyIssue.pointDeduction of the trust-adjusted score). No scanner, score
calculator or TrustedAppsAdjuster file changed. Interpretation to judge: Oliver's
"show the combined gain once, on the action that causes it" is built as: the VPN
tile shows 7 + Private DNS's deduction, and Private DNS keeps its own tile at its
own points (a separate, cheaper fix); the USB debugging tile is hidden while a
Developer options tile (which includes it) is shown.

Standing invariants — check that each holds on every path this diff touches:
1. Offline: no INTERNET permission, no network calls, no new dependency that
   can reach the network.
2. User data never leaves the device: score history (Room), the trusted list
   and settings are excluded from cloud backup and device transfer, in both
   data_extraction_rules.xml (Android 12+) and the legacy backup rules.
3. Room: every schema change bumps the version and ships a migration; no
   destructive fallback; existing score history survives an upgrade.
4. Scoring: the PrivacyCheck enum is the single source of truth for
   deductions; trust math goes through PrivacyCheck.cappedDeductionFor();
   no score logic elsewhere.
5. Detection: a disabled app still returns ApplicationInfo — check
   appInfo.enabled before treating a package as active.
6. All user-facing text comes from strings.xml.
7. Release builds stay unsigned (signingConfig = null) for F-Droid.

Run-specific invariants:
8. The score never changes, only what Actions show: no path in this diff alters
   a deduction, the score, score history or the widget's score.
9. Every Action's gain equals what the scan deducted (trust-adjusted) for what it
   clears: its own issue plus alsoFixes, and nothing it doesn't clear. Three
   untrusted notification listener apps show +15; with one trusted, +10; all
   trusted, no Action. An Action that would gain 0 is not shown.
10. No Action for Google Play Services or any app that came with the phone
    (isSystemApp), and no Action for device encryption, security patch or old
    target SDK (security patch gets a row button only).
11. IntentHelper: every step of every chain is caught on ActivityNotFoundException
    and SecurityException; the rescan-on-return flag is set only when a page
    opened; EXTRA_PASSWORD_COMPLEXITY is never passed.
