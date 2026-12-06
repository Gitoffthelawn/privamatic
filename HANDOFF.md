# Privamatic handoff

- Format: 3
- Project: Privamatic
- Run: 24
- Branch: feat/private-dns-partial
- Commit: 2bb7902
- Time: 2026-12-06T13:35:46+01:00
- Deviations: 2 (the words are in status.json, not in this public file)

## Where we are
The device-verify agent file Oliver copied is committed on chore/install-device-verify-rules-dec (off master, proposal deleted, STATE item ticked), waiting for Oliver to merge and push.
Run 5 (feat/private-dns-partial) now also reads the phone's default Private DNS mode when the mode is unset: default Off costs 6, default Automatic 3, both unset stays Automatic (3). 377 unit tests pass; build checked on the S8 by checksum.
On the S8 both settings are unset, so the app still shows Automatic (−3) while Samsung's own page shows Off. The review files for round 1 include the change. feat/private-dns-partial is checked out for Cursor.
Found: STATE.md is at 163 lines; older runs move to the archive once runs 5, 6 and 9 are merged (moving them now would collide between the branches).

## Blocked on you
- Install the agent file on master: merge chore/install-device-verify-rules-dec and push (commands in the report).
- Run external review round 1 of feat/private-dns-partial in Cursor.
- Run external review round 1 of feat/settings-deep-links in Cursor.
- Run external review round 1 of feat/biggest-wins in Cursor.

## Red flags
None

## Pending decisions
Samsung S8: both Private DNS settings are unset, Samsung shows Off, the app scores Automatic (−3). Keep that, or add a Samsung-only rule (unset counts as Off on Samsung phones)?

## Next step for chat
Decide the Samsung unset case; then Cursor reviews round 1 of runs 5, 6 and 9, and merges.

## Unapplied ROADMAP UPDATE blocks
None
