# Privamatic handoff

- Format: 3
- Project: Privamatic
- Run: 30
- Branch: master
- Commit: 7662220
- Time: 2026-12-10T20:32:26+01:00
- Deviations: none

## Where we are
v1.5.4 (versionCode 12) is ready and merged into local master. It waits for Oliver's push and tag.
The What's new card shows the five lines Oliver agreed, and the F-Droid changelog is in place (457 bytes). External review was skipped, because only version numbers and texts changed.
Gate: 436 unit tests, 0 failures; the debug build and the release build pass, and the release build says 1.5.4 (12).
Pixel 8 (the same debug build as tested, checksums equal, installed as an update with the app data kept): the card shows once, Got it removes it, and it stays gone after another start. The result message goes away when you switch a Details tab; this is now proven against a control run. No crashes; the phone is on its home screen with the 1.5.4 debug build installed.
Found: two things are still not seen on a phone. "Couldn't check" being removed by a later quiet result needs a failed scan. The fingerprint tile needs a phone with a screen lock and no fingerprint.

## Blocked on you
Tag v1.5.4 on master and push master and the tag. Until the tag is pushed, F-Droid doesn't pick up the release.

## Red flags
None

## Pending decisions
None

## Next step for chat
After the tag: watch for v1.5.4 on F-Droid, then plan v1.6.1 "explaining"

## Unapplied ROADMAP UPDATE blocks
None
