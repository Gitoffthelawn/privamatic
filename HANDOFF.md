# Privamatic handoff

- Format: 3
- Project: Privamatic
- Run: 28
- Branch: fix/v1.5.4-review-fixes
- Commit: b4739c6
- Time: 2026-12-09T20:51:59+01:00
- Deviations: none

## Where we are
The v1.5.4 review fixes are done and merged into master, which waits for Oliver's push. The result snackbar shows only when the score's points changed, plus after the user's own rescan, and it goes away on a tab or Details tab switch. The Dashboard shows Checks, Trackers and Actions; the Tracking tile bug that was in v1.5.3 is gone. Cursor review round 1 found 0 High and 5 Low. All five are fixed, two of them proven first by tests that failed.
Gate: 430 unit tests, 0 failures; the debug build passes.
Pixel 8 (the same build as tested, checksums equal): the Checks tile opens the Checks list; no snackbar after returning from Settings unchanged; the Dashboard rescan says "No change"; the snackbar was gone after a Details tab switch. No crashes; the phone is on its home screen with the debug build installed and its app data kept.
Found: two review fixes are seen only partly on a phone. "Couldn't check" being removed by a later quiet result needs a failed scan. The Details tab switch came close to the snackbar's own timeout.
Found: the fingerprint tile is still not seen on a phone, because the Pixel 8 has a fingerprint enrolled.

## Blocked on you
None

## Red flags
None

## Pending decisions
The 1.5.4 release notes text is a draft in the v1.6 spec, section 4.9; it gets agreed in the release run.

## Next step for chat
v1.5.4 tracker list update (trackers.json from the Exodus list), then the release run

## Unapplied ROADMAP UPDATE blocks
None
