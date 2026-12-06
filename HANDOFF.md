# Privamatic handoff

- Format: 3
- Project: Privamatic
- Run: 25
- Branch: feat/biggest-wins
- Commit: 1078406
- Time: 2026-12-06T18:58:56+01:00
- Deviations: 3 (the words are in status.json, not in this public file)

## Where we are
Cursor's round 1 findings (no High) are fixed on all three v1.6 branches, each with its findings file and a resolution line per finding (no round 2, Oliver's decision):
- feat/private-dns-partial: an empty Private DNS setting counts as unset; an unreadable default mode counts as unset, so −3 and the VPN rule still apply; two status texts moved into strings.xml; a partial result costs half the points by itself.
- feat/settings-deep-links: Enable Private DNS opens the highlighted Private DNS page; the Advertising ID button always ends on a public page (privacy page, then Settings); Camera & Mic keeps the privacy page as a fallback on Android 13+; a malformed page name is skipped.
- feat/biggest-wins: the Dashboard uses the main screen's review list, so returning from Details can't show a wrong card; an Ad ID fix with no gain no longer hides the Ad ID review; card spacing on the Material scale with row titles aligned to the heading; an unused helper removed.
Your three merges into master will go through without conflicts: both branches wrote HANDOFF.md, so the two earlier branches are already merged into feat/biggest-wins with that conflict resolved. The combined code passes all 428 unit tests and builds.
Nothing new was checked on a phone in this part. The phone check runs on the consolidation build after your merges.
Found: the main screen asks for the review list again on each redraw (old code, harmless, no visible effect). Not changed.

## Blocked on you
- In your terminal, in the Privamatic folder, run:
  git switch master
  git merge --no-ff feat/private-dns-partial
  git merge --no-ff feat/settings-deep-links
  git merge --no-ff feat/biggest-wins
  Stay on master, then tell the session "merged".

## Red flags
None

## Pending decisions
None. Oliver's calls taken with the conservative default: Biggest wins row padding 4 dp (not 8), to keep the card compact on the S8.

## Next step for chat
None: after "merged" the session builds the consolidation branch, phone-checks it on the Pixel 8 and S8, and merges it.

## Unapplied ROADMAP UPDATE blocks
None
