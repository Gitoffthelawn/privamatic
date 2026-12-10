# Privamatic handoff

- Format: 3
- Project: Privamatic
- Run: 29
- Branch: chore/v1.5.4-trackers-update
- Commit: dceb2b1
- Time: 2026-12-10T20:11:01+01:00
- Deviations: 1 (the words are in status.json, not in this public file)

## Where we are
The current Exodus tracker list is in the app on chore/v1.5.4-trackers-update. It is not merged, because the Pixel 8 check hasn't been done: the computer may not open the phone right now ("no permissions"). Nothing was installed or changed on the phone.
The new list has the same 432 trackers as the one from June: none added, removed or renamed, and no changed signatures. Only the order of the category labels inside 93 entries differs. So a scan should find the same apps as before.
A new unit test checks that the app can read every entry in the list. It passes on the old and the new list.
Gate: 436 unit tests, 0 failures; the debug build passes. No app code changed, so there is no external review for this run.
Found: 4 trackers (Sizmek, Schibsted, Tealium, AdsWizz) are never detected, because their signature starts with a dot and the scan skips those. It was the same with the old list.

## Blocked on you
Re-plug and unlock the Pixel 8, and accept the USB debugging prompt if it shows. The phone check and the merge follow after that.

## Red flags
None

## Pending decisions
The 1.5.4 release notes text is a draft in the v1.6 spec, section 4.9; it gets agreed in the release run. The notes shouldn't promise new trackers.

## Next step for chat
Pixel 8 check of the tracker list and the local merge, then the v1.5.4 release run

## Unapplied ROADMAP UPDATE blocks
None
