# Privamatic handoff

- Format: 3
- Project: Privamatic
- Run: 21
- Branch: feat/fix-list
- Commit: 0a4cd87
- Time: 2026-11-27T19:35:19+01:00
- Deviations: none

## Where we are
v1.6 run 4 (`feat/fix-list`): external review round 1 is resolved. It had no High, 1 Medium and 2 Low findings. Each was first shown to fail in a unit test, then fixed:
- The "closest Settings page" message now appears only when a button had to fall back to the main Settings page.
- The location Action counts the same apps as its points, so trusting one of two apps turns "2 apps, +8" into "1 app, +4".
- Actions now change together with the score when you trust an app while a scan is running.
The gate passes: 351 unit tests, 0 failures, and the debug build. There is no round 2 (your call). No phone was used in this round; the S8 results from the first round still hold. The branch is not merged: the Pixel 8 check comes first.
Master still has the two device-verify chore merges waiting to be pushed.

## Blocked on you
- Tell the session when the Pixel 8 is free for run 4's Pixel 8 check.
- Push master.

## Red flags
None

## Pending decisions
- "Show the combined gain once": the VPN tile shows 7 plus Private DNS's points, and Private DNS keeps its own tile at its own points. The reviewer agreed with this reading. Say if Private DNS should be hidden while the VPN tile is shown.

## Next step for chat
Pixel 8 checks for run 4, then merge `feat/fix-list`:
- the Fingerprint tile opens biometric enrolment;
- with Private DNS off, the VPN tile includes its points;
- the USB debugging tile and the Android 17 unknown rows;
- Check for updates opens System update or About phone;
- Location access opens the location permissions page;
- the Chrome row shows the new text with no button;
- trusting listener apps one by one lowers the tile's gain.

## Unapplied ROADMAP UPDATE blocks
None
