# Privamatic handoff

- Format: 3
- Project: Privamatic
- Run: 21
- Branch: feat/fix-list
- Commit: ddff552
- Time: 2026-11-27T19:01:19+01:00
- Deviations: 3 (the words are in status.json, not in this public file)

## Where we are
v1.6 run 4 (`feat/fix-list`) is built and committed. Actions now list every fix you can make in Settings, ranked by the points the scan really took off after trust, so three notification-listener apps show +15 instead of +5. New Actions: Screen lock, Fingerprint (only once a screen lock is set), USB debugging, VPN (with the agreed copy, no provider named) and Location access. Security patch gets a "Check for updates" button on its row, not an Action. The score itself is unchanged.
Tests were written first: 19 of them failed on the old code, and all 346 pass now. The gate (compile, unit tests, debug build) passes.
The S8 check passed: Screen lock +11 is first, its button opens the phone's lock-type picker without a crash, the VPN copy is as agreed, and no Action points at an app that came with the phone. The S8 is on its home screen with the new debug build, and no setting was changed.
Master has the two device-verify chore merges and waits to be pushed.
Found: Private DNS "Automatic" still counts as secure on the S8; that is run 5's job.
Found: the Chrome and Gmail tiles name preinstalled apps, but they are "Replace …" default-app Actions, which the hard rule allows.

## Blocked on you
- Run the external review of feat/fix-list in Cursor (docs/reviews/feat-fix-list-prompt-1.md and feat-fix-list.diff); save the findings as docs/reviews/feat-fix-list-findings-1.md.
- Tell the session when the Pixel 8 is free for run 4's Pixel 8 check.
- Push master.

## Red flags
None

## Pending decisions
- "Show the combined gain once": the VPN tile shows 7 plus Private DNS's points, and Private DNS keeps its own tile at its own points. Say if Private DNS should be hidden while the VPN tile is shown.

## Next step for chat
Pixel 8 checks still to do for run 4: the Fingerprint tile opens biometric enrolment; with Private DNS off, the VPN tile includes it; the USB debugging tile and the Android 17 unknown rows; Check for updates opens System update (or About phone); Location access opens the location permissions page; the Chrome row shows the new text with no button; trusting listener apps one by one lowers the tile's gain.

## Unapplied ROADMAP UPDATE blocks
None
