Review docs/reviews/<branch>.diff at the Privamatic repo root (offline Android
privacy auditing app, Kotlin/Compose, master..feat/biggest-wins: the Dashboard gets a
"Biggest wins" card with the first three fixes of a ranked fix list
(RankedFixes), and the Actions tile counts that same list). You can't run git, Gradle or tests in this workspace. Read only the
files this diff touches, and only the functions around the changed lines —
don't explore the rest of the repo. Skip strings.xml, fastlane metadata, tests
and screenshots unless they are the point of the run. If you need more than
~10 files, stop and say which and why.

Don't fix anything. List findings ranked by severity (High / Medium / Low)
with file:line, a concrete failure scenario, and your confidence.

Context: first review. Not a scoring run: the score is untouched; the card
only reads Quick Wins, manual-check states and the Advertising ID issue.
The Advertising ID review is deliberately counted only when the Advertising
ID check fails and its Quick Win isn't listed (both are one fix).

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
8. Every gain shown equals what the scan deducted: an Action shows its
   Quick Win impact, a due review shows ManualCheckType.pointValue (5), and the
   Advertising ID review shows the Advertising ID check's deduction, never a
   gain the score can't deliver.
9. The card and the Actions tile use one list: the tile count equals
   rankedFixes().size, dismissed Quick Wins and reviews that aren't due are
   left out of both, and the card shows its first three, biggest first, with
   Actions before reviews on a tie.
10. Each row opens what the Actions tab opens for it (Quick Win detail, the
    Ad ID screen for the Advertising ID items, or the manual review), and the
    card is absent when the list is empty.
