Review docs/reviews/fix-v1.5.4-review-fixes.diff at the Privamatic repo root (offline Android
privacy auditing app, Kotlin/Compose, master..fix/v1.5.4-review-fixes: from Oliver's Pixel 8 review,
the result snackbar shows only when the score's points changed (except
after the user's own rescan) and goes on a tab switch; the Dashboard's
Tracking and Security tiles become one Checks tile plus a Trackers tile
(apps with trackers from the last SDK scan); the 1.5.4 notes draft)). You can't run git, Gradle or tests in this workspace. Read only the
files this diff touches, and only the functions around the changed lines —
don't explore the rest of the repo. Skip strings.xml, fastlane metadata, tests
and screenshots unless they are the point of the run. If you need more than
~10 files, stop and say which and why.

Don't fix anything. List findings ranked by severity (High / Medium / Low)
with file:line, a concrete failure scenario, and your confidence.

Context: first review. Spec: docs/specs/v1.5.4-review-fixes.md (its Oliver's
calls table lists the defaults built: the scan-failed message still shows;
a net-0 "1 fixed, 1 new issue" shows only after the user's rescan; the
top-bar rescan on any tab counts as the user's rescan). The snackbar texts
themselves (ScanFeedback.between, ScanFeedbackText) are unchanged; only
whether one shows is new. Not a scoring run..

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
8. The Actions tile count is unchanged: active (not dismissed) Quick Wins
   plus due manual reviews, exactly as on master.
9. No result snackbar without a point change, except after the rescan the
   user starts (UserScan.Rescan: top-bar icon or pull to refresh) and the
   scan-failed message. Never "No change" or "Not fixed yet" after a return
   from Settings, Check again or Mark as done. The open Quick Win page still
   updates or closes after every finished scan, shown or not.
10. No change to Room, DataStore or SharedPreferences keys or file names;
    the Trackers tile reads the existing cached SDK result only.
11. Release files untouched: versionCode, versionName, WhatsNew.kt, fastlane.
