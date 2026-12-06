# Privamatic handoff

- Format: 3
- Project: Privamatic
- Run: 27
- Branch: chore/remove-biggest-wins
- Commit: bd1061b
- Time: 2026-12-06T19:51:47+01:00
- Deviations: 1 (the words are in status.json, not in this public file)

## Where we are
The Biggest wins card is removed before the v1.6 release (Oliver, 6 Dec). The Dashboard is back exactly as it was before run 9: the same score card, three tiles and Device Information, and the Actions tile again counts Quick Wins plus due reviews. Runs 5, 6 and the consolidation stay. The spec marks run 9 removed; the v1.6 What's new draft never mentioned the card.
Gate: 412 unit tests, 0 failures; the debug build passes.
Pixel 8 (the same build as tested, checksums equal): the Dashboard shows the same sections in the same order as the pre-run-9 screenshot, with no Biggest wins card or All actions button. The Actions tile shows 9 = 8 Quick Wins + 1 due review. No crashes; the phone is on its home screen.
Found: the Device Information card shows "Privacy Change ↓3 pts". That row is from 1.5.3 and appears only when the score changed; the older screenshot was taken on a day without a change.
Merged into master; master waits to be pushed.

## Blocked on you
None

## Red flags
None

## Pending decisions
None

## Next step for chat
v1.6 release run: agree the What's new and changelog text

## Unapplied ROADMAP UPDATE blocks
None
