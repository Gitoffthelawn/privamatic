# Privamatic — STATE

Task list and evidence log. The rules for keeping it are in CLAUDE.md. Keep this file under about 150 lines.
Older runs move to `docs/state-archive/YYYY-MM.md`.

## Current

Released version is v1.5.2 (versionCode 10), tagged on `2a95fa3`; live on F-Droid (Oliver, 2026-11-07).
v1.5.3 (versionCode 11) is pushed and tagged `v1.5.3` on `00e9d4d` (Oliver, 2026-11-23); not yet confirmed live on F-Droid.
The Pixel 8 and the S8 run the run 4 debug build (versionCode 11, `b958e9e7…`, 29 Nov). The Pixel 8 has no screen lock.
The Claude Code workflow files are merged into `master` with `--no-ff` and pushed. They are:
- CLAUDE.md and STATE.md;
- the narrowed `.claude/settings.local.json` (untracked; the allow list, plus the Pixel 9 adb deny rules since 2026-11-05);
- the inventory.

CONVENTIONS.md is the single rulebook: `.cursorrules` now points to it, and the duplicate docs are deleted.
The guard hook is merged into local `master` and passed its live smoke test (see Next).
`master` now also has a spec template, a `device-verify` subagent and an external-review step (CLAUDE.md), all merged from `fix/backup-exclusions`.
`device-verify` is registered only in sessions started after it was committed. Until then, a general-purpose agent reads its file.
`.claude/settings.local.json` is untracked since `c837e59`, so a `git pull` on the Framework laptop, or a switch to any
pre-`c837e59` branch, overwrites or deletes it. Back it up first. The guard hook now denies such switches.
Device serials are only in the gitignored `.claude/devices.local`, one per machine; tracked files use role names. Old commits keep the numbers (accepted).
Claude Code runs Bash in a sandbox since 2026-11-10 (2026-11-10 run). Builds are offline from the sandbox Gradle home: after a new dependency, Oliver builds once outside and re-seeds it.
Inside the sandbox `.claude/hooks`, `.claude/agents`, `.claude/skills`, the settings files, `.git/hooks` and `.git/config` are read-only, so a checkout or merge that changes them is Oliver's.

## Next

- [ ] [L] v1.6 "the loop" (spec `docs/decisions/v1.6-fix-to-result.md`, sections 6–7): runs 1, 2+3 as one branch, 4, 5, 6, 9, release; about 12.25 evenings. Run 1 is merged. Run 2+3 `feat/rescan-in-place` is built and through its Pixel 8 gate (24 Nov); review round 1 (2 High, 2 Medium, 4 Low) is fixed (one Low rejected) and re-checked on the Pixel 8 (25 Nov). External review round 2 (no High, 1 Medium, 2 Low) is resolved and the branch is merged into local `master` (26 Nov, not pushed); run 4 `feat/fix-list` is through its S8 gate, review round 1 (fixed, 27 Nov) and its Pixel 8 checks, and merged into `master` (29 Nov, pushed by 6 Dec). Runs 5, 6 and 9 are built, phone-checked, through Cursor round 1 (no High, fixed 6 Dec evening) and merged into `master` (6 Dec, Oliver), followed by `chore/v1.6-consolidate` (one Private DNS chain, unused link types out; phone-checked, merged 6 Dec). `master` waits for Oliver's push. Next: the release run (What's new with the Private DNS line, spec 4.9).
- [ ] [S] Run 4: Fingerprint tile opens biometric enrolment, not verified on a phone. The tile shows only once a screen lock is set (call 1); the Pixel 8 has none and the S8 has no Biometrics check (Android 9). Check it once a phone with a screen lock and no fingerprint is free (Oliver, 29 Nov: merge without it).
- [x] [S] (built 6 Dec on `feat/settings-deep-links`, not seen on a phone) Copy: with one app, the Location access detail reads "…all the time: 1. Set each one to…", which looks like step 1 of a list (spec 4.1 wording, seen on the Pixel 8 29 Nov). For a copy batch, e.g. "Apps that can see your location all the time: %d" on its own line.
- [ ] [S] Settings buttons not yet seen on a phone (runs 6 and consolidation, 6 Dec): Find Hub, background-location and S8 Biometrics row buttons (those checks pass or are unknown on both phones); the device-admin row button (no non-system admin; the page itself opens on the Pixel 8); the Pixel 8 Ad ID button (Ad ID confirmed there; passed on the S8); the one-app Location count line. Check when a phone is in that state.
- [ ] [S] Tab tap while the pager still moves to another tab: it can stay stuck between two pages (seen 25 Nov with slow animations; same lines on `master`).
  Also covers run 2+3 review round 2 M1 (swipe recovery in the drag→fling gap) and L2 (`isSettled` ignores `isScrollInProgress`): one pager-navigation run (Oliver, 26 Nov).
- [ ] [S] TalkBack pass over the scan result snackbar and the Quick Win page closing in the same frame: not verified on a phone (run 2+3, rounds 1–2); do it at a later release check.
- [ ] [L] v1.6.1 "explaining": runs 7, 8, 10, 11, release; about 8 evenings. Run 10 waits for Oliver's call 8 (AI-app rows), still open; decide it before run 10.
- [ ] [S] LG G2 as a third test phone: waits for HQ's shared guard engine.
- [ ] [S] Live check of the serials-from-file hook: a Pixel 9 `pm clear` is denied (still open; so far proven only by feeding JSON to the hook, 2026-11-05).
  - [x] Pixel 8 half: 8 literal Pixel 8 adb commands ran without a prompt or refusal, no new `hook.log` line (2026-11-17 device-verify gate).
- [ ] [S] Investigate `BootReceiver` running when no boot explains it. Pixel 8 (Android 15+): on cold starts right after a force-stop it ran too (2 alarm arms, 2 scans), a later cold start didn't. S8: it ran twice in two processes after a reboot, and only the second armed the widget alarm. Alarm count stayed correct in both.
  2026-11-18, Pixel 8: the system log shows a real `BOOT_COMPLETED` delivered on the first start after a force-stop (Android 15+ behaviour), 335 ms after the start's own arm.
  2026-11-22: its harm is fixed (`fix/boot-receiver-rearm`: it re-arms only a missing widget alarm and refreshes only then). Still open only why Android keeps sending it after a force-stop; low priority.
- [ ] [S] First-run screen (S8): a widget tap or app start doesn't scan while the app is on that screen; once past it, both do. Check whether that is wanted. Path not changed by the widget hardening.
- [ ] [S] `device-verify`: read the crash buffer before any `logcat -c` (it also clears crash on the Pixel 8) and before a reboot; the main log buffer can rotate within 60 s on the Pixel 8, so read boot lines sooner.
- [ ] [S] Optional device check of review Medium: on a later evening after 22:00, before any scan that day (no app start; with a widget placed its boot scan records first, so this needs no widget), reboot: `dumpsys alarm` shows the snapshot alarm due within minutes, not tomorrow 22:00; after it fires, History has a point for that day and the alarm is at tomorrow 22:00.
- [ ] [S] `PackageReplacedReceiver` says an update clears the app's alarms; AOSP keeps them on a replace. Fix the comment.
  - [x] Settled 2026-11-21 (Pixel 8): after `install -r` both alarms were still there, unchanged. The comment is wrong.
- [x] [S] (decided 2026-11-21, kept as is) Trusting or untrusting an app recomputes the score without a scan, so today's history point keeps the old score until the next scan (the widget's follow-up scan records it when a widget is placed).
  - [x] Oliver decided (21 Nov): keep it so, today's point stays until the next scan.
- [ ] [M] Widget opacity on Android 8–11 does nothing (review round 1 M1, rejected for this release by Oliver). `setImageAlpha` acts on
  the ImageView's image, but the card is its background (also on `master`). Card draws opaque, so readable. Confirmed on the S8 (2026-11-07: 76 and 100 draw identically), so it can be fixed and verified there; no API 30 emulator needed.
- [ ] [M] Legacy-rules and real-D2D check (optional): same bmgr cycle on an API 30 emulator, plus one phone-to-phone transfer.
- [ ] [S] device-verify can't restore a named wallpaper: the picker has no recents list. Reapplying the lock screen's photo to Home works
  while the lock screen still has it.

## Blocked on me

  See HANDOFF.md: HQ's command keeps this list there.

## Red flags

  See HANDOFF.md: HQ's command keeps this list there.

Done items moved from Next on 2026-10-25: `docs/state-archive/2026-10.md`; on 2026-12-06: `docs/state-archive/2026-11.md` and `docs/state-archive/2026-12.md`.

## Guard hook

`.claude/hooks/guard.sh` is a PreToolUse hook, registered in the tracked `.claude/settings.json` for `Bash` and for `Edit|Write|MultiEdit|NotebookEdit`.
It is the real guard. The allow and deny lists are a convenience.
- **Silent by default.** It outputs a decision only for the patterns below; anything else (heredocs, long scripts) gets none.
- **It sees through:** `&&`, `||`, `;`, `|`, subshells, `$(...)` and backticks, `bash -c` / `sh -c` / `eval`, quotes, env prefixes,
  `command`/`env`/`exec`/`nohup`/`timeout`/`xargs`, absolute paths, `git -C`/`-c`, git aliases, `find -exec`, heredoc lines and `adb shell "..."` strings.
- **Deny:**
  - git: `push` (any form), tag create or delete, `clean -f`, and `reset --hard` / `commit` / `merge --continue` / `cherry-pick` / `revert` / `am` while `master` is checked out;
  - a switch or checkout to anything without `c837e59` (resolved locally, then as `origin/<x>`), and `--orphan`;
  - gh writes, `ssh`/`scp`/`rsync`/`sftp`, `sudo`/`su`;
  - adb without `-s`, except `devices [-l]`, `start-server`, `kill-server`, `version`;
  - every adb call or Gradle task that targets a device, if `.claude/devices.local` is missing, the Pixel 8 or Pixel 9 serial is empty or invalid, or any two serials are the same;
  - on the Pixel 9, a variable serial or an unknown serial: data/package/settings changes (`pm`, `cmd`, `rm`, `run-as`, `settings`, `input`, `am` writes, `push`, `uninstall`, install without `--user 0`, `logcat -c`, device-side redirects);
  - Gradle `install*`/`uninstall*`/`connected*` without `ANDROID_SERIAL=<test serial or legacy serial>`;
    the last assignment counts, and `env -i`/`-u` (also after `export`) forget it; env options it can't read safely (e.g. `-vu NAME`) are denied (`env-options-unparsed`, 2026-11-22);
  - keystore reads, `keytool`, and printing `*PASSWORD*`/`*KEY*`/`*SECRET*`/`*TOKEN*` variables or the whole environment.
- **Allow silently:** Pixel 9 `exec-out screencap -p > *.png`, `shell getprop [prop]`, `shell dumpsys package <debug>`,
  `shell pidof <debug>`, `logcat --pid=…`, optionally piped into `grep`/`head`/`tail`/`wc`. This applies only when every part of the command is on that list; otherwise ask.
- **Ask:**
  - any other Pixel 9 or unknown-serial command;
  - `git branch -D`, or a switch target it can't resolve;
  - unknown `gh` subcommands;
  - Bash writes to `.claude/settings*.json`, `.claude/hooks/**` or `.claude/devices.local` (swapping its values would free the Pixel 9);
  - Edit/Write on those paths, or on Gradle files whose new text contains `signingConfig`.
- **Fail closed:** missing `jq`, bad JSON or a script error exit 2, which blocks. The hook command ends in `|| exit 2`, so a missing `guard.sh` blocks too.
- **Log:** every deny and ask goes to `.claude/hook.log` (git-ignored) as timestamp, decision, rule id and the first 200 characters of the command.
- **Test:** `bash scripts/test-hook.sh` prints one line per case and exits non-zero on any failure. It needs no device and uses fake serials from a temp file (`GUARD_DEVICES_FILE`, test only).
- **Serials:** read from `.claude/devices.local`, parsed and never sourced. `LEGACY_TEST_SERIAL` (Samsung S8) is free like the Pixel 8; if it is missing, empty or invalid, only the S8 counts as unknown. The Pixel 9 adb deny rules moved from `settings.json` to the gitignored `settings.local.json` as a second layer, so each machine needs its own copy.
- **Hook contract** (code.claude.com/docs/en/hooks, via Context7, 2026-10-20):
  - **Input:** JSON on stdin with `tool_name`, `tool_input` (`command`, `file_path`, …) and `cwd`.
  - **Output:** `hookSpecificOutput.permissionDecision` is `allow`, `deny`, `ask` or `defer`, with a `permissionDecisionReason`. Precedence is deny > defer > ask > allow.
    Settings deny and ask rules still apply over a hook `allow`.
  - **Exit codes:** JSON is read only on exit 0. Exit 2 blocks, and its stderr goes to Claude. Any other exit code is a non-blocking error, and the call goes ahead; hence the trap and `|| exit 2`.
  - **Loading:** settings files are watched, so hook edits normally apply mid-session. `/hooks` is a read-only browser.
    Hooks run only after the workspace trust dialog is accepted. To be sure, start a new session after changing them.
  - **Auto mode:** a hook `ask` still shows the prompt. The classifier can deny the call but cannot approve it silently.
    Before v2.1.211 it could approve an unsandboxed Bash command. Installed is 2.1.304, so no ask rule needs to become deny.

## Open questions for Oliver

- None open. (Device name at large text: Oliver accepted the ellipsis; added to the spec 2026-10-24.)

## Runs

### 2026-12-06 evening — v1.6 consolidation, phone check and merge (`chore/v1.6-consolidate`; long run, part 2)

- [x] Oliver merged the three v1.6 branches into `master` (`a474ab9`, `a17f2ca`, `66fb6fb`); only the third had a conflict, in STATE.md, resolved with `feat/biggest-wins`' version. Compared with `66fb6fb^1`: it dropped the 6 Dec device-verify install tick (restored verbatim, `597e7fd`); the other dropped lines were archived on purpose by run 9.
- [x] Gate on each merge result on `master` (detached, `--rerun-tasks`): 385 / 414 / 428 tests, 0 failures, `assembleDebug` pass; the last APK equals the combined-tree build of part 1 (`d157c178…`).
- [x] One Private DNS chain: both Quick Wins and the check row (off and Automatic) resolve to `PRIVATE_DNS_SETTINGS` (network settings, `private_dns_settings` highlight, then Settings); the VPN Action's "Includes Private DNS" line is text only, no button. One test pins all entry points and replaces four overlapping ones.
- [x] Review L4 (run 6): `PRIVACY_SETTINGS`, `NETWORK_SETTINGS`, `LOCATION_SETTINGS`, `APP_MANAGEMENT_SETTINGS` removed with their chains (never stored by name). Test first: "every link type has a caller" failed on exactly those four, passes after.
- [x] STATE archived to the last three runs (137 lines): run 5, its follow-up and step 0 → `docs/state-archive/2026-12.md`, run 4's 29 Nov checks → `2026-11.md`; checked line by line.
- [x] Gate: `compileDebugKotlin`, `testDebugUnitTest --rerun` (426 tests, 0 failures), `assembleDebug --rerun-tasks` (APK `94210b75…`). Own diff review against `master`: nothing to block.
- [x] Phones (device-verify, APK `94210b75…`, installed sha256 equal on the Pixel 8 and the S8; app screens only, `docs/screens/v1.6-consolidate/`):
  - Pixel 8, Private DNS off: Enable Private DNS +6, VPN +13 "Includes Private DNS (+6)"; its button → `Settings$NetworkDashboardActivity` "Network and Internet", no toast. Automatic: Set a Private DNS provider +3 → same page; Details row (−3) button → same page. Restored with `settings delete` (baseline `null`, read back).
  - Pixel 8 Camera & Mic → Privacy controls (`SubSettings`), two backs to return. Biggest wins: Dashboard → Details → Dashboard three times, the dump taken as the first command after each return shows the same rows (+11, +10, +5) and "9 Total" as before (`p8-08`, `p8-10*`); heading and row titles all at x=179 (L2).
  - S8: both Private DNS keys `null`; row "Not set on this phone. Android's default is / Automatic; some phones show this as Off." on two clean lines, −3 (`s8-01`). Ad ID "Open Ad Settings" → Play services `AdsIdentitySettingsActivity`, no toast. Biggest wins fits: screen lock +11, VPN +10, Disable Advertising ID +5, All actions; titles aligned (`s8-03`).
  - Crash buffers empty, app alive on both; both phones on the home screen; nothing changed on the S8; the Pixel 8's debug Ad ID force-show toggle used and switched back off.
- [ ] Not verified on a phone: the Pixel 8 Ad ID button (its Ad ID is confirmed, the screen offers only "Reset verification", not tapped; passed on the S8); the device-admin row button (no non-system admin on either free phone, nothing activated; `am start` of `Settings$DeviceAdminSettingsActivity` opens "Device admin" on the Pixel 8); a flash shorter than a frame after the tab return (screenshots and dumps can't catch it); the Settings highlight itself (app screens only).
- [x] Merged into local `master` with `--no-ff` right after this commit; not pushed (Oliver's call: merged with the two COULD NOT VERIFY items above, which this branch doesn't touch).

### 2026-12-06 evening — v1.6 runs 5, 6, 9: Cursor round 1 fixed on the branches (long run, part 1)

- [x] Inbox empty; Oliver: no ROADMAP block. Three findings files (no High) saved by Cursor; Oliver: fix all, no round 2. Each finding proven first by a test that failed before the fix (M1 of run 9: a structure test, see below), resolution line per finding in its findings file, committed on its branch.
- [x] `feat/private-dns-partial` (`9aaaad4`): M1 `""` is unset for both keys; M2 an unreadable `private_dns_default_mode` counts as unset (VPN rule and −3 apply); L1 two status texts into `strings.xml`; L2 `PrivacyIssue` derives the partial deduction from `isPartial`. 6 new tests failed before; gate 385 tests, 0 failures, `assembleDebug --rerun-tasks` pass.
- [x] `feat/settings-deep-links` (`9a24204`): M1 Enable Private DNS → `PRIVATE_DNS_SETTINGS`; M2 Ad ID chain ends `ACTION_PRIVACY_SETTINGS` (10+), `ACTION_SETTINGS` (all); L3 Camera & Mic keeps `ACTION_PRIVACY_SETTINGS` on 13+ (spec section 5 table updated); L5 a component that doesn't parse is skipped. 5 new tests failed before; gate 380 tests, 0 failures, APK pass. L4 left for the consolidation, L6 (device-admin page) for its phone check.
- [x] `feat/biggest-wins` (`d48b37e`): M1 the Dashboard takes `checkStates` from MainScreen (no own `MaintenanceManager`); L1 Ad ID review decided from the impact-filtered Actions; L2 spacer 16.dp, row padding 4.dp (Oliver's call: 4 not 8, compact on the S8); L3 `actionsCount` and its test removed. M1's proof is a structure test (`DashboardCheckStatesTest`, failed before): no JVM Compose tests here; the visible flash is for the phone check, screenshots can't catch one frame. Gate 365 tests, 0 failures, APK pass.
- [x] Trial merges (`--no-commit`, aborted): only conflict `HANDOFF.md` (biggest-wins vs private-dns-partial). Merged both earlier branches into `feat/biggest-wins` (`cea5041`, `1078406`), keeping its `HANDOFF.md`; `ActionType`/`IntentHelper` (both add `PRIVATE_DNS_SETTINGS`) merged as one entry, no duplicate strings. Gate on the combined tree: 428 tests, 0 failures, `assembleDebug --rerun-tasks` pass (`d157c178…`).
- [x] Found: MainScreen's own `getCheckStates()` isn't wrapped in `remember` (pre-existing): a new Flow per MainScreen recomposition; its value survives the restart, so no flash. Low; not changed.
- [x] Oliver's three merges into `master`, then the consolidation branch, its phone check and merge: part 2 (above).

### 2026-12-06 — v1.6 run 9: Biggest wins (`feat/biggest-wins`; Pixel 8, S8 look)

- [x] Built per spec 4.10 and call 14: `RankedFixes.rankedFixes` = active Quick Wins at their gain + due manual reviews at `pointValue` (5), biggest first, Quick Wins first on a tie; Dashboard card "Biggest wins" with the first 3, each tappable (Quick Win detail, Ad ID screen, or the review), "All actions" → Actions; no card when empty; the Actions tile counts the same list. Oliver's call: the Advertising ID review counts the Ad ID check's deduction and only when the "Disable Ad ID" Quick Win isn't listed (one fix, no gain the score can't give).
- [x] Tests first: 12 new (`RankedFixesTest`), 10 failed on the skeleton (empty list; tile 4 instead of 3 with the Ad ID fix counted twice); after: 363 tests, 0 failures. Gate: `compileDebugKotlin`, `testDebugUnitTest --rerun`, `assembleDebug --rerun-tasks` pass (APK `965eb0cc…`).
- [x] Pixel 8 (installed sha256 = APK; screens `docs/screens/biggest-wins/`): card Set a screen lock +11, Turn on a VPN +7, Disable Developer Options +5 (beats the due Location review on the tie); tile 8 = 7 Quick Wins + 1 due review; each row opens its detail with the same points; All actions → Actions. With Dev Options ignored: the Location review +5 joins the card, opens its review, tile 7; restored. Private DNS off → card VPN +13, Screen lock +11, Enable Private DNS +6, tile 9; fixed from the card → "Private DNS fixed · +6 pts · Score 48", card and tile back. Crash buffer empty; Private DNS, the accessibility timeout and the ignored Quick Win restored.
- [x] S8: card fits (no cut titles, footer visible); Disable Advertising ID +5 opens Privamatic's Ad ID screen; tile 15 = 12 Quick Wins + 3 due reviews (the due Ad ID review isn't counted beside its Quick Win). Crash buffer empty.

The 2026-12-06 v1.6 run 6 (settings deep links), run 5 (Private DNS partial), its follow-up (Samsung default mode) and the long unattended run's step 0 (repo rules of 29 Nov): `docs/state-archive/2026-12.md`.
The 2026-11-29 v1.6 run 4 Pixel 8 checks and merge, the 2026-11-27 v1.6 run 4 build and review run, the 2026-11-27 device-verify rules run, the 2026-11-26 v1.6 run 2+3 review round 2 and merge, the 2026-11-25 v1.6 run 2+3 external review round 1, the 2026-11-24 v1.6 run 2+3 build and first Pixel 8 gate, the 2026-11-23 v1.6 run 1 (stock-safe advice), v1.6 spec decisions run, v1.6 spec design run and v1.5.3 release run, the 2026-11-22 overnight readout run, the 2026-11-22 BootReceiver re-arm run, the 2026-11-22 guard serial assignments run, the 2026-11-21 snapshot fix build, review and evening Pixel 8 runs, the 2026-11-21 snapshot alarm time design run, the 2026-11-21 48 h change cap run, the 2026-11-20 HQ section v1.3 run, the 2026-11-18 runs (wrap-up, review branch stays checked out, widget hardening review), the 2026-11-17 runs (device-verify under the sandbox, HQ section v1.2), the 2026-11-10 sandbox run (with its 11-11 follow-up and tiny pass), the 2026-11-07 run (legacy test device) and the 2026-11-05 runs (private device details, second layer and branch cleanup, inbox `STATE:` lines): `docs/state-archive/2026-11.md`.
Earlier runs of this feature (2026-10-24 review round 1 and merge, build rounds 2–3, 2026-10-23, 2026-10-22 rounds A–D, 2026-10-21 design run) and the 2026-10-25 release, keyboard and tracker-contract runs: `docs/state-archive/2026-10.md`.
