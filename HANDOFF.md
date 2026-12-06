# Privamatic handoff

- Format: 3
- Project: Privamatic
- Run: 26
- Branch: chore/v1.6-consolidate
- Commit: f5cd1fa
- Time: 2026-12-06T19:27:17+01:00
- Deviations: 5 (the words are in status.json, not in this public file)

## Where we are
v1.6's three feature runs (Private DNS partial, settings buttons, Biggest wins) are merged into master with their review fixes. The consolidation branch is merged right after this commit. Master is not pushed.
- Every Private DNS button opens the same page: Network & internet with the Private DNS row highlighted. That covers both Private DNS tiles and the Details row button.
- Four unused settings-link types are removed.
- STATE.md keeps only the last three runs; older runs moved to docs/state-archive/2026-11.md and 2026-12.md.
- Your STATE.md conflict resolution in the third merge had dropped one line: the 6 Dec device-verify install tick. It's restored word for word. The other lines it dropped had been archived on purpose.
Gates: each of the three merge results on master and the consolidation branch pass (385, 414, 428 and 426 unit tests, 0 failures; debug build passes).
Phone checks on the consolidation build (the same APK as on both phones, checksums equal):
- Pixel 8: with Private DNS off and on Automatic, both Private DNS tiles and the row button open Network & internet. Private DNS is set back to unset.
- Pixel 8: Camera & Mic opens Privacy controls.
- Pixel 8: the Biggest wins card shows the same rows and tile count after three Dashboard → Details → Dashboard returns.
- Pixel 8: row titles line up with the card heading.
- S8: the Private DNS row shows "Not set on this phone. Android's default is Automatic; some phones show this as Off." on two clean lines, −3.
- S8: the Ad ID button opens Google's Ads page, and the Biggest wins card fits the small screen.
- No crashes. Both phones are on their home screens with nothing left changed.
Not verified on a phone, because neither free phone is in the right state:
- The device-admin row button. No app other than the system is a device admin, so the row passes and has no button. The device-admin page itself opens on the Pixel 8.
- The Pixel 8 Ad ID button. The Ad ID is confirmed there, so the screen offers only "Reset verification". The button passed on the S8.
- A flash shorter than one frame after the tab return can't be caught by screenshots.
These checks are listed in STATE.md's Next.
Found: the main screen asks for the review list again on each redraw (old code, no visible effect). Not changed.

## Blocked on you
None

## Red flags
None

## Pending decisions
None. Your calls taken with the conservative default:
- Biggest wins row padding 4 dp, not 8.
- The consolidation was merged although two buttons couldn't be seen on a phone. Those buttons aren't changed by it and were already on master from your merges.

## Next step for chat
v1.6 release run: agree the What's new and changelog text

## Unapplied ROADMAP UPDATE blocks
None
