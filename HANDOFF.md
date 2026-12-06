# Privamatic handoff

- Format: 3
- Project: Privamatic
- Run: 24
- Branch: feat/private-dns-partial
- Commit: caa07c3
- Time: 2026-12-06T13:47:20+01:00
- Deviations: 1 (the words are in status.json, not in this public file)

## Where we are
Run 5 (feat/private-dns-partial) is complete for review round 1: Private DNS on Automatic or unset costs 3 of 6; an unset mode uses the phone's default mode when it sets one; when both are unset the row now reads "Not set on this phone. Android's default is Automatic; some phones show this as Off." (Oliver, 6 Dec: no manufacturer rule). 378 unit tests pass; the new text is not yet seen on a phone.
The device-verify rules are merged into master and pushed. Runs 6 (feat/settings-deep-links) and 9 (feat/biggest-wins) also wait for their Cursor round 1. feat/private-dns-partial is checked out for Cursor.
Found: STATE.md is over 150 lines; older runs move to the archive once runs 5, 6 and 9 are merged.

## Blocked on you
- Run external review round 1 of feat/private-dns-partial in Cursor.
- Run external review round 1 of feat/settings-deep-links in Cursor.
- Run external review round 1 of feat/biggest-wins in Cursor.

## Red flags
None

## Pending decisions
None

## Next step for chat
Cursor review round 1 of runs 5, 6 and 9; then fix what holds and merge.

## Unapplied ROADMAP UPDATE blocks
None
