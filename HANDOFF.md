# Privamatic handoff

- Format: 3
- Project: Privamatic
- Run: 30
- Branch: master
- Commit: e2eccba
- Time: 2026-12-10T20:18:48+01:00
- Deviations: 1 (the words are in status.json, not in this public file)

## Where we are
The current Exodus tracker list is in the app and merged into local master, which waits for Oliver's push. It has the same 432 trackers as the list from June: none added, removed or renamed, and no changed signatures. Only the order of the category labels inside 93 entries differs.
A new unit test checks that the app can read every entry, so a broken list update fails before release.
Gate: 436 unit tests, 0 failures; the debug build passes. No app code changed, so there was no external review.
Pixel 8 (the same build as tested, checksums equal): a scan with the old list and one with the new list both show the same 7 apps with the same tracker counts, and the Dashboard's Trackers tile says 7 apps too. The only visible change is the order of some category chips. No crashes; the phone is on its home screen with the new debug build installed and its app data kept.
Found: 4 trackers (Sizmek, Schibsted, Tealium, AdsWizz) are never detected, because their signature starts with a dot and the scan skips those. It was the same with the old list; the fix is planned for after 1.5.4.

## Blocked on you
None

## Red flags
None

## Pending decisions
The 1.5.4 release notes text is a draft in the v1.6 spec, section 4.9; it gets agreed in the release run. The notes shouldn't promise new trackers.

## Next step for chat
The v1.5.4 release run: agree the notes first

## Unapplied ROADMAP UPDATE blocks
None
