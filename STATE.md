# Privamatic — STATE

Task list and evidence log. The rules for keeping it are in CLAUDE.md. Keep this file under about 150 lines.
Older runs move to `docs/state-archive/YYYY-MM.md`.

## Current

Released version is v1.5.2 (versionCode 10), tagged on `2a95fa3`; live on F-Droid (Oliver, 2026-11-07).
v1.5.3 (versionCode 11) is pushed and tagged `v1.5.3` on `00e9d4d` (Oliver, 2026-11-23); not yet confirmed live on F-Droid.
The Pixel 8 runs the v1.5.4 tracker list debug build (`8d9f9b07…`, 10 Dec); the S8 the run 4 build (`b958e9e7…`, 29 Nov). The Pixel 8 has a screen lock since 9 Dec (Oliver); Stay awake is on.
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

- [ ] [L] v1.5.4 (was v1.6 "the loop"; Oliver, 9 Dec): the finished v1.6 runs (1, 2+3, 4, 5, 6, consolidation; Biggest wins removed) ship as 1.5.4. Review fix run `fix/v1.5.4-review-fixes` built, phone-checked, review round 1 (5 Low) fixed, merged and pushed (`origin/master` at `b3569c0`). The tracker list update is merged into local `master` (10 Dec, not pushed). Next: the release run (notes draft in spec 4.9).
- [x] [S] v1.5.4 tracker list update (10 Dec, `chore/v1.5.4-trackers-update`): same 432 trackers as June, only another label order; 436 unit tests, 0 failures; Pixel 8: the same 7 apps before and after, Trackers tile = SDK header. Evidence in the 10 Dec run.
- [ ] [M] v1.5.4 release run: agree the notes (draft in spec 4.9), versionCode/versionName, fastlane changelog, `assembleRelease`, tag commands for Oliver.
- [ ] [S] Review round 1 L1 and L3 seen only partly on a phone: L1 (a quiet result removes an older "Couldn't check") needs a failed scan; L3's sub-tab dismissal came a few seconds after the snackbar showed, within reach of its own 4 s timeout. Check at the release run's phone pass.
- [ ] [S] Run 4: Fingerprint tile opens biometric enrolment, not verified on a phone. The tile shows only once a screen lock is set (call 1); the Pixel 8 has none and the S8 has no Biometrics check (Android 9). Check it once a phone with a screen lock and no fingerprint is free (Oliver, 29 Nov: merge without it). 9 Dec: the Pixel 8 has a screen lock and a fingerprint enrolled, so still not seen.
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

### 2026-12-10 — v1.5.4 tracker list update (`chore/v1.5.4-trackers-update`; Pixel 8)

- [x] Compared the bundled list (28 Jun) with Oliver's download of 10 Dec (`exodus-trackers.json`, untracked): valid JSON, same `{"trackers": {...}}` shape, same one-line format, both 571,866 bytes but different checksums (`4fe6319f…` → `bf6922f7…`).
  - Trackers 432 → 432: added 0, removed 0, renamed 0 (by id), `code_signature` changed 0. Newest entries in both: 5 Dec 2023.
  - The only difference: the order of the category labels inside 93 entries. No other field changed.
  - Category labels `TrackerCategory.fromJsonName` doesn't know: none. Keys `SdkScanner` reads (`name`, `code_signature`, `categories`) missing: none. 4 trackers have an empty signature, in both lists.
  - So the scan should find the same apps and trackers; only the order of the category chips on the SDK tab can change (confirmed on the Pixel 8 below).
- [x] `TrackersAssetTest` (6 tests): names, `code_signature` strings, regex compile, known categories. `SdkScanner` builds no regex (it splits at `|` and compares the start of class names), so the test also checks that each part is a plain class name prefix. JSON is read by a small reader in the test: `org.json` is only a stub in unit tests, and this needs no new dependency. Old list: 436 tests, 0 failures; new list: the same.
- [x] No app code changed: data-only run, external review skipped as agreed for this run.
- [x] Gate: `compileDebugKotlin`; 436 unit tests, 0 failures; `assembleDebug --rerun-tasks`, APK `8d9f9b07…`, the list inside it is the new one.
- [x] First try stopped: `adb devices -l` showed the Pixel 8 as `no permissions`. Oliver re-plugged it.
- [x] Pixel 8 (device-verify, app data kept): scan on the old build `97defbc8…` first, then `8d9f9b07…` installed (installed checksum equal), cold start, new scan. Both scans: 7 apps, same apps, same tracker count for each; none new, none gone. Dashboard Trackers tile "7 apps" = SDK header (`docs/screens/v1.5.4-trackers-update/after-dashboard.png`). UXCam's chips went from Profiling, Analytics to Analytics, Profiling. Crash buffer empty after the run; phone on its home screen, unlocked, with the new debug build.
  - The 5 apps of 9 Dec were an older stored scan; a fresh scan the same evening already gave 7 (9 Dec run). Not an effect of the new list.
  - Before the run the crash buffer held one system entry (`init`, 20:01), nothing from Privamatic.
  - The SDK tab screenshots are not committed: they name personal apps on the phone.
  - One lock check was sent with a pipe, which the device rules forbid; it stayed in the sandbox and never reached the phone.
- [x] Own diff review against `master`: nothing to block. Merged into local `master` with `--no-ff`, not pushed.
- [x] ROADMAP block of 10 Dec applied: Later, detect trackers whose signature starts with a dot (after 1.5.4).
- Found: 4 trackers (Sizmek, Schibsted, Tealium, AdsWizz) have signatures starting with a dot, which `SdkScanner` skips on purpose, so they are never detected. The same with the old list.

### 2026-12-09 — v1.5.4 review fixes (`fix/v1.5.4-review-fixes`; Pixel 8)

- [x] ROADMAP block of 9 Dec applied (v1.6 loop line → v1.5.4, two Now items, Open decision on v1.6's feature, Later: preinstalled apps); the inbox's 6 Dec block dropped as superseded by it.
- [x] Oliver's hands-on review of the v1.6 build on the Pixel 8 (6 Dec): rescan animation and the Quick Wins logic stay; snackbars only on a point change; Dashboard tiles per his approved mock-up. Result goes into the v1.5.4 review fix run. (2026-12-09)
- [x] Pixel 8 now has a screen lock (Oliver, 9 Dec); runs stop and ask him to unlock it if it locks. (2026-12-09)
- [x] Oliver decided (9 Dec): the finished v1.6 work ships as 1.5.4; 1.6 waits for a real feature. (2026-12-09)
- [x] Investigation (code reading, a hypothesis until the phone check):
  - Snackbars: `PrivacyViewModel.onScanSuccess` sends `ScanEvent.Finished` (outcome from `ScanFeedback.between`) for every scan with a trigger; `onScanFailed` sends `ScanEvent.Failed`. `MainScreen` collects them and shows every one (`ScanFeedbackText.text`), "Not fixed yet" with a Check again action. Triggers: return from Settings `FixReturn` (`IntentHelper.consumeRescanOnReturn`, from `QuickWinDetailScreen` and `ManualCheckDetailScreen`), `CheckAgain` (Quick Win page), `ManualDone` (Mark as done, Actions and review page), `AdIdConfirmed`/`AdIdReset`, and `Rescan`: the top-bar rescan icon and the Dashboard's pull to refresh. `Rescan` is the only scan the user starts without a fix in mind.
  - Tracking tile: shows `getTrackingIssuesCount()` (failing, non-security, non-informational checks that cost points), and both Tracking and Security call `selectTab(DETAILS)` without choosing a Details tab, so they open whichever Details tab was open last (Checks after an app start, SDK after a visit there). `DashboardScreen.kt` is the same at `v1.5.3` (`git diff v1.5.3 master` on it: empty), so the bug is released.
  - Apps with trackers: `SdkScanResult.findings` holds only apps with at least one tracker (`SdkScanner.scanApp` returns null otherwise); the SDK tab's header counts `findings.size`. The last result is saved in DataStore (`sdk_scan_prefs`) and loaded on app start (`loadSdkResults`), so it survives a restart: no new storage needed.
- [x] Built per `docs/specs/v1.5.4-review-fixes.md`: `ScanFeedback.isShown` (points changed, or `UserScan.Rescan`); `MainScreen` skips the snackbar otherwise (the open Quick Win page still updates) and dismisses a showing one on a bottom-tab change. Dashboard: Checks (`getChecksIssuesCount` = tracking + security, opens Details › Checks), Trackers (`appsWithTrackersCount` from the cached SDK result, "Scan apps" before one; opens Details › SDK), Actions unchanged; both via `AppNavigationState.openDetails`. Four unused tile strings replaced; no translations exist (only `values/`), so no keys to keep. Spec 4.9: 1.5.4 notes draft (5 lines), marked for the release run.
- [x] Gate: `compileDebugKotlin`; `testDebugUnitTest --rerun` 428 tests, 0 failures (16 new: `SnackbarRuleTest`, `DashboardTilesTest`, 2 in `AppNavigationStateTest`); `assembleDebug --rerun-tasks` APK `7374a75d…`, installed copy equal. Own diff review against `master`: nothing to block.
- [x] Pixel 8 (device-verify; `docs/screens/v1.5.4-review-fixes/`): old build Tracking 13 + Security 2, Actions 7 → new build Checks 15, Trackers 5 apps, Actions 7, in that order. Trackers → SDK tab, header 5 apps; from the SDK tab, Checks → Details › Checks. After `pm clear`: "Scan apps" → SDK tab; after the scan "7 apps" = header, still after a cold start. Back from Developer options unchanged and after Check again: no snackbar (dumps at 2 s and 6–8 s). Mark as done on the due Location review: "Location review done · +5 pts · Score 48". Dashboard rescan: "No change · Score 48"; tapping Actions 1.6 s later: gone. Crash buffer empty; phone on its home screen, unlocked.
- [ ] Fingerprint tile (run 4): COULD NOT VERIFY: the Pixel 8 has a fingerprint enrolled ("Available and enrolled"), so no fingerprint Action shows.
- [x] Found: the Pixel 8's app data was cleared for the "Scan apps" check (trusted list, ignored items, history of the debug app gone; new state: score 48, one SDK scan, Location review done).
- [x] Oliver ran Cursor review round 1 on fix/v1.5.4-review-fixes (non-Claude model, 9 Dec): 0 High, 0 Medium, 5 Low; findings in docs/reviews/fix-v1.5.4-review-fixes-findings-1.md. (2026-12-09)
- [x] Review round 1 fixed (all 5 Low accepted; outcomes in the findings file): L2 and L4 proven first by unit tests that failed before (`openDetails(CHECKS)` after `openBreakdown()`; a user Rescan merged into a running `FixReturn` scan with no change); L2 `openDetails` clears the Breakdown request; L4 `PendingUserScan`/`ScanEvent.Finished` carry `userRescan`, `isShown(outcome, userRescan)`; L1 a hidden result cancels the older snackbar; L3 a Details sub-tab switch dismisses it; L5 dead Not fixed yet action removed. L1 and L3 are Compose-only (no JVM harness). Gate: 430 tests, 0 failures.
- [x] Pixel 8 re-check (device-verify, APK `97defbc8…`, installed copy equal, app data kept; `docs/screens/v1.5.4-review-fixes/r1-*`): Checks tile → Details › Checks list after the SDK tab; back from Developer options unchanged: no snackbar (dumps at 2–3 s and 6–8 s); Dashboard rescan "No change · Score 48"; crash buffer empty; phone on its home screen with the debug build. Details sub-tab switch after a rescan: snackbar gone on SDKs, but the switch came a few seconds after it appeared, so its own 4 s timeout can't be ruled out (L3 only partly shown). L1 not reproduced on a phone: needs a failed scan.

The 2026-12-06 evening Biggest wins removal, v1.6 consolidation (part 2) and runs 5, 6, 9 Cursor round 1 fixes (part 1), the 2026-12-06 v1.6 run 9 (Biggest wins, removed again the same evening), run 6 (settings deep links), run 5 (Private DNS partial), its follow-up (Samsung default mode) and the long unattended run's step 0 (repo rules of 29 Nov): `docs/state-archive/2026-12.md`.
The 2026-11-29 v1.6 run 4 Pixel 8 checks and merge, the 2026-11-27 v1.6 run 4 build and review run, the 2026-11-27 device-verify rules run, the 2026-11-26 v1.6 run 2+3 review round 2 and merge, the 2026-11-25 v1.6 run 2+3 external review round 1, the 2026-11-24 v1.6 run 2+3 build and first Pixel 8 gate, the 2026-11-23 v1.6 run 1 (stock-safe advice), v1.6 spec decisions run, v1.6 spec design run and v1.5.3 release run, the 2026-11-22 overnight readout run, the 2026-11-22 BootReceiver re-arm run, the 2026-11-22 guard serial assignments run, the 2026-11-21 snapshot fix build, review and evening Pixel 8 runs, the 2026-11-21 snapshot alarm time design run, the 2026-11-21 48 h change cap run, the 2026-11-20 HQ section v1.3 run, the 2026-11-18 runs (wrap-up, review branch stays checked out, widget hardening review), the 2026-11-17 runs (device-verify under the sandbox, HQ section v1.2), the 2026-11-10 sandbox run (with its 11-11 follow-up and tiny pass), the 2026-11-07 run (legacy test device) and the 2026-11-05 runs (private device details, second layer and branch cleanup, inbox `STATE:` lines): `docs/state-archive/2026-11.md`.
Earlier runs of this feature (2026-10-24 review round 1 and merge, build rounds 2–3, 2026-10-23, 2026-10-22 rounds A–D, 2026-10-21 design run) and the 2026-10-25 release, keyboard and tracker-contract runs: `docs/state-archive/2026-10.md`.
