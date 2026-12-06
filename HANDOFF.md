# Privamatic handoff

- Format: 3
- Project: Privamatic
- Run: 23
- Branch: feat/biggest-wins
- Commit: 94e45c7
- Time: 2026-12-06T13:08:57+01:00
- Deviations: 3 (the words are in status.json, not in this public file)

## Where we are

Long unattended run of 6 Dec, all four steps done.
- Step 0: the 29 Nov repo rules (fresh build before every phone check, checksum of the installed app, no screenshots of device-info screens, procedure for agent and hook files) are in CLAUDE.md and merged into master. master is one merge ahead of origin and waits to be pushed. The new device-verify rules wait as scripts/device-verify.md.proposed.
- Step 1, feat/private-dns-partial (v1.6 run 5): Private DNS on Automatic or unset now costs 3 of its 6 points, with its own Quick Win "Set a Private DNS provider". 372 unit tests pass. Pixel 8 and S8 checks passed, including "Private DNS fixed · +3 pts".
- Step 2, feat/settings-deep-links (v1.6 run 6): every Settings button opens the most specific page, with fallbacks, and eight more checks get a button on failing rows. 376 unit tests pass. Pixel 8 and S8 checks passed. One fix round: the Unused apps page that the system refuses was dropped.
- Step 3, feat/biggest-wins (v1.6 run 9): the Dashboard shows a "Biggest wins" card with the top three fixes, and the Actions tile counts the same list. 363 unit tests pass. Pixel 8 and S8 checks passed.
- Each feature branch has its review files in docs/reviews and is not merged. The three branches merge cleanly with each other. feat/biggest-wins is checked out.
- Not verified on a phone: the Private DNS, Find Hub and background-location buttons and the Location count line, because those checks pass on both phones; Settings row highlights.
- Both phones are as found: the debug build is installed and no setting is changed.

## Blocked on you

- Run the external review of feat/private-dns-partial in Cursor.
- Run the external review of feat/settings-deep-links in Cursor.
- Run the external review of feat/biggest-wins in Cursor.
- Copy scripts/device-verify.md.proposed over .claude/agents/device-verify.md.
- Push master (step 0's merge).

## Red flags

None

## Pending decisions

- Samsung shows an unset Private DNS as Off, while the app scores it as Automatic (−3) per call 16. Should Samsung phones count unset as Off (−6)?
- On the S8, "Check for updates" opens About phone, although Play's System update page exists there. Its handler isn't marked as a real updater. Trust it anyway?
- Oliver's call built: a due Advertising ID review counts only when the Ad ID check fails and its Quick Win isn't listed, so the card never shows a gain the score can't give.
- The Advertising ID row on the Checks tab has no button; it points to Actions. Add one in a later run?

## Next step for chat

Oliver runs the three Cursor reviews and saves each findings file. The next session proves or rejects each finding, fixes, and merges each branch whose round has no High. Then comes the v1.6 release run.

## Unapplied ROADMAP UPDATE blocks

None
