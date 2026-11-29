# Privamatic handoff

- Format: 3
- Project: Privamatic
- Run: 22
- Branch: feat/fix-list
- Commit: 7878203
- Time: 2026-11-29T18:21:25+01:00
- Deviations: 3 (the words are in status.json, not in this public file)

## Where we are
v1.6 run 4 (`feat/fix-list`, the ranked fix list) passed its Pixel 8 checks and is merged into master on this computer. Master is not pushed yet.
On the Pixel 8 (fresh debug build):
- The VPN tile shows +13 while Private DNS is off and says it includes Private DNS (+6); Private DNS keeps its own +6 tile.
- Trusting notification-access apps one at a time lowers the tile: +15, +10, +5, then gone once only trusted apps are left. Google apps can't be trusted, by design.
- Location access shows the right app count and points, and opens the location permissions page.
- The Developer options tile includes USB debugging's points, and its page opens. Nothing was switched off.
- The Chrome row shows the new text, −1 pt, no button.
On the S8, "Check for updates" opens About phone with no "closest page" message. On the Pixel 8 the patch is current, so that button doesn't show there.
Not checked on a phone: the Fingerprint tile's enrolment page. The tile only appears once a screen lock is set, and the Pixel 8 has none. Kept as an open item (your call: merge without it).
Found: with one app, the Location access text reads "…all the time: 1. Set each one…", which looks like step 1 of a list. Noted for a copy batch.
Gate: 351 unit tests, 0 failures; the debug build passes.
Both phones are on their home screens with the new debug build. Every setting changed for the checks is back as it was.

## Blocked on you
None

## Red flags
None

## Pending decisions
- Closed (27 Nov): Private DNS keeps its own tile at its own points next to the VPN tile's combined gain. No change.

## Next step for chat
Start v1.6 run 5 (Private DNS partial).

## Unapplied ROADMAP UPDATE blocks
None
