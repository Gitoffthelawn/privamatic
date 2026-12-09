# Privamatic handoff

- Format: 3
- Project: Privamatic
- Run: 28
- Branch: fix/v1.5.4-review-fixes
- Commit: 00e6738
- Time: 2026-12-09T20:32:45+01:00
- Deviations: none

## Where we are
The v1.5.4 review fixes are built on fix/v1.5.4-review-fixes, from Oliver's Pixel 8 review of 6 Dec. The result snackbar now shows only when the score's points changed. Returning from Settings, Check again and Mark as done stay quiet when nothing changed. The user's own rescan can still say "No change", and switching tabs dismisses the snackbar. The Dashboard shows Checks (tracking and security issues together, opens Details › Checks), Trackers (apps with trackers from the last app scan, "Scan apps" before the first scan, opens the SDK tab) and Actions (unchanged). The Tracking tile opened whichever Details tab was open last. That bug was already in v1.5.3 and is now gone.
Gate: 428 unit tests, 0 failures; the debug build passes.
Pixel 8 (the same build as tested, checksums equal): every check passed. Checks 15 = old Tracking 13 + Security 2, Actions 7 unchanged; Trackers matches the SDK tab and survives a restart; no snackbar after Settings or Check again; "+5 pts" after Mark as done; "No change" after the Dashboard rescan; the snackbar goes on a tab switch. No crashes; the phone is on its home screen.
Found: the fingerprint tile could not be checked, because the Pixel 8 has a fingerprint enrolled.
Found: the Pixel 8's debug app data was cleared to see "Scan apps".
Found: the 1.5.4 release notes draft is in the v1.6 spec, section 4.9, for the release run.

## Blocked on you
Run Cursor review round 1 of fix/v1.5.4-review-fixes and save the findings file.

## Red flags
None

## Pending decisions
The defaults built for Oliver's calls are listed in docs/specs/v1.5.4-review-fixes.md. A failed scan still says "Couldn't check". A net-0 "1 fixed, 1 new issue" shows only after the user's own rescan. The top-bar rescan counts as the user's rescan on every tab. Trackers shows "0 apps" after a scan that found none.

## Next step for chat
After the review: the tracker list update, then the 1.5.4 release run, where the notes text gets agreed

## Unapplied ROADMAP UPDATE blocks
None
