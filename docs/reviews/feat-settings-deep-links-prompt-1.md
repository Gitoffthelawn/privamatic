Review docs/reviews/<branch>.diff at the Privamatic repo root (offline Android
privacy auditing app, Kotlin/Compose, master..feat/settings-deep-links: every Settings button
now tries the most specific page first, with fallbacks (IntentHelper.chainFor),
and failing rows of eight more checks get a button). You can't run git, Gradle or tests in this workspace. Read only the
files this diff touches, and only the functions around the changed lines —
don't explore the rest of the repo. Skip strings.xml, fastlane metadata, tests
and screenshots unless they are the point of the run. If you need more than
~10 files, stop and say which and why.

Don't fix anything. List findings ranked by severity (High / Medium / Low)
with file:line, a concrete failure scenario, and your confidence.

Context: first review. Not a scoring run: no point value changes. The
chain targets are listed in docs/decisions/v1.6-fix-to-result.md section 5;
hidden Settings actions and explicit components are deliberate, each with a
fallback. Fixed during the run: MANAGE_UNUSED_APPS was refused on the
Pixel 8 (needs a system permission) and is no longer tried.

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
8. Each chain moves on at both ActivityNotFoundException and
   SecurityException, never crashes, and sets the rescan-on-return only when a
   page actually opened; the "closest Settings page" toast shows only when the
   chain ended on the top-level Settings page after a more specific one failed.
9. Buttons only on failing rows: a passing row, a preinstalled app's row, and
   an unknown row of the eight checks that got buttons in this run show none.
10. No score change: no PrivacyCheck point value, deduction or check result
    changes (the Find My Device status text moves to strings.xml only).
11. No intent carries EXTRA_PASSWORD_COMPLEXITY, and no new permission is
    added to the manifest.
