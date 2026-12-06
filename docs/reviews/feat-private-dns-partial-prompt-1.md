Review docs/reviews/<branch>.diff at the Privamatic repo root (offline Android
privacy auditing app, Kotlin/Compose, master..feat/private-dns-partial: Private DNS on Automatic or unset
now costs 3 of its 6 pts, with its own Quick Win "Set a Private DNS provider";
both Private DNS Quick Wins open network settings at the Private DNS row). You can't run git, Gradle or tests in this workspace. Read only the
files this diff touches, and only the functions around the changed lines —
don't explore the rest of the repo. Skip strings.xml, fastlane metadata, tests
and screenshots unless they are the point of the run. If you need more than
~10 files, stop and say which and why.

Don't fix anything. List findings ranked by severity (High / Medium / Low)
with file:line, a concrete failure scenario, and your confidence.

Context: first review. Risky run (scoring). The S8 (Samsung, Android 9) shows an
unset private_dns_mode as Off in its own settings; the app scores unset as
Automatic (−3) by design (spec call 16), so don't report that alone.

Added to this round before it ran (Oliver, 6 Dec): when private_dns_mode is
unset, the checker reads private_dns_default_mode and uses it if the phone
sets one; only when both are unset is it Automatic (−3). An explicit mode
always wins. On the S8 both read null, so its result is unchanged.
Also added (Oliver, 6 Dec): when both keys are unset, the score stays
Automatic (−3, no manufacturer rule) but the row reads "Not set on this
phone. Android's default is Automatic; some phones show this as Off."
(status_private_dns_unset); every other case keeps its text.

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
8. The score only changes where the spec says: only Private DNS on Automatic
   or unset moves (−6 → −3); a provider still passes, Off and a hostname
   mode without a provider still cost 6, an active VPN still passes it, and
   no other check's points change.
9. Every gain shown equals what the scan deducted: the Private DNS Quick Win
   shows +3 for Automatic and +6 for Off, the VPN Quick Win's "includes
   Private DNS" adds exactly the Private DNS deduction, and the fixed
   snackbar reports the same number.
10. Judged by the setting, not the network: no new permission, no network
    probe, no new system API beyond Settings.Global reads (the one new key,
    private_dns_default_mode, is read the same way and only when the mode
    is unset).
11. Default-mode fallback: an unset mode with default "off" costs 6 like
    off, with default "opportunistic" costs 3; a set mode ignores the
    default; a default outside the AOSP values is unknown at 0, like an
    unknown mode; the VPN rule still passes all of them.
12. The not-set text appears only when both keys are unset; the points and
    the Quick Win for that case are unchanged (−3, +3).
