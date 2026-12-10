#!/usr/bin/env bash
# Feeds sample PreToolUse JSON to .claude/hooks/guard.sh and checks each decision.
# Usage: bash scripts/test-hook.sh   — one line per case, exits non-zero on any failure.
# Decisions: none (no output), allow, ask, deny, block (exit 2).
# Needs jq and git. Touches no device and nothing outside a temp dir.
# Device commands are HQ's guard's (CLAUDE.md Devices): here they only must get no decision.

set -u
ROOT=$(cd "$(dirname "$0")/.." && pwd)
HOOK=${GUARD_HOOK:-$ROOT/.claude/hooks/guard.sh}  # GUARD_HOOK: test a proposed guard file
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
export GUARD_LOG=$TMP/hook.log
pass=0 fail=0

# Throwaway repos: MREPO has master checked out, FREPO a feature branch.
G=(git -c user.name=test -c user.email=test@example.invalid -c init.defaultBranch=master)
MREPO=$TMP/master-repo
FREPO=$TMP/feature-repo
"${G[@]}" init -q "$MREPO"
"${G[@]}" -C "$MREPO" commit -q --allow-empty -m init
"${G[@]}" -C "$MREPO" branch feature
"${G[@]}" clone -q "$MREPO" "$FREPO" 2>/dev/null
"${G[@]}" -C "$FREPO" switch -q -c feature

# run JSON [ENV...]: prints the hook's decision.
run() {
  local json=$1 out rc
  shift
  out=$(printf '%s' "$json" | env "$@" "$BASH" "$HOOK" 2>"$TMP/err"); rc=$?
  if (( rc == 2 )); then echo block; return; fi
  if (( rc != 0 )); then echo "exit$rc"; return; fi
  if [[ -z $out ]]; then echo none; return; fi
  jq -r '.hookSpecificOutput.permissionDecision // "invalid"' <<< "$out" 2>/dev/null || echo invalid
}

check() {  # check EXPECTED GOT LABEL
  local label=${3//$'\n'/⏎}
  (( ${#label} > 100 )) && label="${label:0:97}..."
  if [[ $2 == "$1" ]]; then
    ((pass++)); printf 'PASS  %-5s  %s\n' "$1" "$label"
  else
    ((fail++)); printf 'FAIL  want %-5s got %-5s  %s\n' "$1" "$2" "$label"
  fi
}

bash_json() { jq -n --arg c "$1" --arg d "$2" '{hook_event_name: "PreToolUse", tool_name: "Bash", cwd: $d, tool_input: {command: $c}}'; }

b() {  # b EXPECTED COMMAND [CWD]
  check "$1" "$(run "$(bash_json "$2" "${3:-$ROOT}")")" "$2"
}

e() {  # e EXPECTED TOOL PATH [NEW_TEXT]
  local json
  case $2 in
    Write) json=$(jq -n --arg p "$3" --arg t "${4:-x}" '{tool_name: "Write", cwd: "'"$ROOT"'", tool_input: {file_path: $p, content: $t}}') ;;
    Edit) json=$(jq -n --arg p "$3" --arg t "${4:-x}" '{tool_name: "Edit", cwd: "'"$ROOT"'", tool_input: {file_path: $p, old_string: "a", new_string: $t}}') ;;
    MultiEdit) json=$(jq -n --arg p "$3" --arg t "${4:-x}" '{tool_name: "MultiEdit", cwd: "'"$ROOT"'", tool_input: {file_path: $p, edits: [{old_string: "a", new_string: "b"}, {old_string: "c", new_string: $t}]}}') ;;
    NotebookEdit) json=$(jq -n --arg p "$3" --arg t "${4:-x}" '{tool_name: "NotebookEdit", cwd: "'"$ROOT"'", tool_input: {notebook_path: $p, new_source: $t}}') ;;
  esac
  check "$1" "$(run "$json")" "$2 $3${4:+ [${4:0:40}]}"
}

echo "== git push"
b deny 'git push'
b deny 'git push --dry-run origin master'
b deny 'git -C . push'
b deny 'bash -c "git push"'
b deny "sh -c 'git push origin HEAD'"
b deny 'cd app && git push'
b deny 'FOO=1 git push'
b deny '/usr/bin/git push'
b deny 'git status; git push'
b deny 'git status || git push origin master'
b deny 'git status | git push'
b deny 'echo $(git push)'
b deny 'echo "result: `git push`"'
b deny '(git push)'
b deny '{ git push; }'
b deny 'if true; then git push; fi'
b deny 'command git push'
b deny 'env GIT_TRACE=1 git push'
b deny 'nohup git push &'
b deny 'timeout 10 git push'
b deny 'exec git push'
b deny 'git -c core.pager=cat --no-pager push'
b deny 'g""it push'
b deny '\git push'
b deny "\$'\\x67it' push"
b deny 'eval "git push"'
b deny 'x=git; $x push'
b deny 'git -c alias.yolo=push yolo'
b deny 'git config alias.yolo push && git yolo'
b deny 'echo origin | xargs git push'
b deny 'find . -maxdepth 0 -exec git push \;'
b deny 'bash -c "bash -c \"git push\""'
b deny $'bash <<\'EOF\'\ngit status\ngit push origin master\nEOF'
b none $'cat > notes.txt <<\'EOF\'\nOliver\'s call: build the default.\nNothing risky in here.\nEOF'
b none 'git status && git log --oneline -5 && git diff master...HEAD'
b none 'git commit -m "docs: never git push from Claude"' "$FREPO"

echo "== git tag"
b none 'git tag'
b none 'git tag -l'
b none "git tag --list 'v1.*'"
b none 'git tag --contains f8221e1'
b none 'git tag -n'
b deny 'git tag v9.9.9'
b deny 'git tag -a v9.9.9 -m "release"'
b deny 'git tag -d v1.5.1'
b deny 'git -C . tag -f v1.5.1'
b deny 'git tag --delete v1.5.1'

echo "== git clean"
b deny 'git clean -f'
b deny 'git clean -fdx'
b deny 'git clean -d -x -f'
b deny 'git clean --force'
b deny 'git -c clean.requireForce=false clean -d'
b none 'git clean -n'
b none 'git clean -nd'

echo "== git reset --hard / commit on master"
b deny 'git reset --hard HEAD' "$MREPO"
b none 'git reset --hard HEAD' "$FREPO"
b none 'git reset --soft HEAD' "$MREPO"
b deny 'git switch master && git reset --hard' "$FREPO"
b deny 'git commit -m x' "$MREPO"
b deny 'git commit --amend --no-edit' "$MREPO"
b deny "git -C \"$MREPO\" commit -m x"
b deny "cd \"$MREPO\" && git commit -m x"
b none 'git commit -m x' "$FREPO"
b deny 'git checkout master && git commit -m x' "$FREPO"
b none 'git switch -c fix/x && git commit -m x' "$MREPO"
b none 'git merge --no-ff feature' "$MREPO"
b deny 'git merge --continue' "$MREPO"

echo "== git switch / checkout (needs c837e59)"
b none 'git switch master'
b none 'git checkout master'
b none 'git checkout -b feat/new'
b none 'git switch -c feat/new master'
b deny 'git checkout 549e47b'
b deny 'git switch --detach 549e47b'
b deny 'git switch -c old 549e47b'
b deny 'git checkout -b old 549e47b'
b deny 'git -C . switch -C old c837e59^1'
b deny 'git switch fix/privacy-tip-selection'
b deny 'git checkout --orphan empty'
b none 'git checkout -- STATE.md'
b none 'git checkout 549e47b -- STATE.md'
b none 'git restore STATE.md'
b none 'git checkout no-such-file.txt'
b ask  'git switch no-such-branch-xyz'
b ask  'git branch -D old'
b ask  'git branch -d -f old'
b none 'git branch -d merged'

echo "== gh"
b deny 'gh pr create --fill'
b deny 'gh issue comment 12 -b thanks'
b deny 'gh -R techtrest/privamatic issue close 5'
b deny 'gh pr merge 3 --squash'
b deny 'gh release create v1.5.2'
b deny 'gh api repos/techtrest/privamatic/issues'
b deny 'gh repo edit --description x'
b deny 'gh auth token'
b none 'gh issue view 12'
b none 'gh pr list --state open'
b none 'gh pr diff 3'
b none 'gh repo view'
b ask  'gh co 12'

echo "== ssh / scp / rsync / sftp / sudo"
b deny 'ssh fdroid.example.org'
b deny 'scp app.apk host:/tmp/'
b deny 'rsync -a build/ backup/'
b deny 'sftp host'
b deny 'echo hi && sudo -n true'

echo "== adb and Gradle device tasks: HQ's guard decides (no decision here)"
b none 'adb -s FAKE0TEST shell ls'
b none 'adb -s FAKE0TEST install -r app/build/outputs/apk/debug/app-debug.apk'
b none 'adb -s FAKE0DAILY shell pm clear com.techtrest.privamatic.debug'
b none 'adb -s FAKE0DAILY uninstall com.techtrest.privamatic'
b none "adb -s FAKE0DAILY shell 'ls; rm -rf /sdcard/x'"
b none 'adb shell ls'
b none 'adb kill-server'
b none 'adb -s $D shell rm x'
b none 'env -u ANDROID_SERIAL adb shell ls'
b none './gradlew :app:installDebug'
b none 'ANDROID_SERIAL=FAKE0DAILY ./gradlew connectedAndroidTest'
b none 'export ANDROID_SERIAL=FAKE0DAILY && ./gradlew installDebug'
b none 'JAVA_HOME=/home/techtresthome/.local/share/jdk/temurin-21 ./gradlew :app:assembleDebug'
# the lease command, as CLAUDE.md gives it
b none '/usr/bin/python3 -I ~/.local/share/hq-host/bin/hq_phone.py list'
b none '/usr/bin/python3 -I ~/.local/share/hq-host/bin/hq_phone.py lease pixel-8'
b none '/usr/bin/python3 -I ~/.local/share/hq-host/bin/hq_phone.py release pixel-8'
b none '/usr/bin/python3 -I ~/.local/share/hq-host/bin/hq_phone.py release'
# what stands around a device command is still judged
b deny 'adb -s FAKE0TEST shell ls && git push'
b deny 'adb -s FAKE0DAILY exec-out screencap -p > p9.png && git push'
b deny 'adb -s FAKE0TEST shell ls; sudo true'
b ask  'adb -s FAKE0TEST shell ls > .claude/settings.json'

echo "== env options the guard can't read are denied (HQ review 22 Nov, M1)"
b deny 'env -vu FOO git status'
b deny 'env -0u FOO git status'
b deny 'env -vC /x git status'
b deny "env -iS 'git status'"
b deny 'env --no-such-option git status'
b none 'env -v -u FOO git status'
b none 'env -uFOO -C/x --unset=BAR -0v git status'
b deny 'env -i git push'
b deny 'env -u HOME git push'

echo "== secrets"
b deny 'cat release.jks'
b deny 'xxd app/upload.keystore | head'
b deny 'base64 < keys/release.jks'
b deny 'cp ~/keys/privamatic.jks /tmp/'
b deny 'strings x.KEYSTORE'
b deny 'keytool -list -v -keystore x.jks'
b deny 'printenv'
b deny 'printenv GITHUB_TOKEN'
b deny 'env'
b deny 'env | grep -i java'
b deny 'echo $API_KEY'
b deny "printf '%s' \"\${STORE_PASSWORD}\""
b deny 'cat /proc/self/environ'
b none 'ls *.jks'
b none "find . -name '*.jks'"
b none 'printenv JAVA_HOME'
b none 'echo $HOME'
b none 'env JAVA_HOME=/x ./gradlew :app:compileDebugKotlin'

echo "== Bash writes to Claude settings / hooks"
b ask  "echo '{}' > .claude/settings.json"
b ask  'cp /tmp/x .claude/settings.local.json'
b ask  "sed -i 's/a/b/' .claude/settings.local.json"
b ask  'jq . x.json | tee .claude/settings.json'
b ask  'rm .claude/hooks/guard.sh'
b ask  'mv .claude/hooks/guard.sh /tmp/'
b ask  'chmod -x .claude/hooks/guard.sh'
b ask  'rm -rf .claude'
b ask  'git checkout -- .claude/settings.json'
b ask  "python3 -c \"open('.claude/settings.json','w')\""
b ask  'cd .claude && rm settings.json'
b none 'cat .claude/settings.json'
b none 'jq . .claude/settings.local.json'
b none 'sed -n 1,5p .claude/settings.json'

echo "== Edit / Write / MultiEdit / NotebookEdit"
e ask  Write ".claude/settings.json"
e ask  Edit "$ROOT/.claude/settings.local.json"
e ask  Write "$ROOT/.claude/hooks/guard.sh"
e ask  MultiEdit "$ROOT/.claude/hooks/other.sh"
e ask  NotebookEdit "$ROOT/.claude/hooks/x.ipynb"
e ask  Edit "$ROOT/app/build.gradle.kts" 'signingConfig = signingConfigs.getByName("release")'
e ask  MultiEdit "$ROOT/app/build.gradle.kts" 'signingConfig signingConfigs.release'
e none Edit "$ROOT/app/build.gradle.kts" 'versionCode = 10'
e none Write "$ROOT/STATE.md" 'signingConfig is mentioned in prose here'
e none Write "$ROOT/.claude/agents/verify.md"
check none "$(run '{"tool_name":"Read","tool_input":{"file_path":".claude/settings.json"}}')" "Read .claude/settings.json"

echo "== silence, nesting and speed"
long=$'cat > big.txt <<EOF\n'
for ((k = 0; k < 2000; k++)); do long+="line $k: plain text with 'quotes', \"more\" and \$(echo sub)"$'\n'; done
long+='EOF'
start=$(date +%s%N)
b none "$long"
ms=$(( ($(date +%s%N) - start) / 1000000 ))
check fast "$( (( ms < 5000 )) && echo fast || echo "${ms}ms")" "2000-line heredoc took ${ms} ms"
b none 'for f in *.kt; do echo "$f"; done | sort | uniq -c'
nested=ls
for ((k = 0; k < 10; k++)); do printf -v nested 'bash -c %q' "$nested"; done
b ask  "$nested"

echo "== hook covers the deny entries dropped from settings.json (git tag, branch -D, commit --amend)"
b deny 'git tag v9'
b none 'git tag -l'
b ask  'git branch -D x'
b deny 'git commit --amend' "$MREPO"
b none 'git commit --amend' "$FREPO"
if [[ -f $ROOT/.claude/settings.json ]]; then
  for rule in 'Bash(git tag:*)' 'Bash(git branch -D:*)' 'Bash(git commit --amend:*)'; do
    check absent "$(jq -r --arg r "$rule" 'if (.permissions.deny | index($r)) then "present" else "absent" end' "$ROOT/.claude/settings.json")" "settings.json deny list has no $rule"
  done
fi

echo "== settings.json names no serial (the Pixel 9 entries moved to HQ's guard)"
if [[ -f $ROOT/.claude/settings.json ]]; then
  check 0 "$(jq '[.permissions.deny[] | select(startswith("Bash(adb -s"))] | length' "$ROOT/.claude/settings.json")" "settings.json deny list names no serial"
fi

echo "== .claude/devices.local (no longer read): writes still need confirmation, reads don't"
b ask  "echo 'TEST_DEVICE_SERIAL=x' > .claude/devices.local"
b ask  "echo x >> .claude/devices.local"
b ask  "sed -i 's/a/b/' .claude/devices.local"
b ask  'cp /tmp/x .claude/devices.local'
b ask  'mv .claude/devices.local /tmp/'
b ask  'rm .claude/devices.local'
b ask  'jq . x.json | tee .claude/devices.local'
b ask  "python3 -c \"open('.claude/devices.local','w')\""
e ask  Write ".claude/devices.local"
e ask  Edit "$ROOT/.claude/devices.local"
b none 'cat .claude/devices.local'
b none 'git check-ignore .claude/devices.local'

echo "== fail closed"
check block "$(run "$(bash_json 'git status' "$ROOT")" PATH=/nonexistent)" "jq not on PATH -> exit 2"
check block "$(run '{"tool_name": "Bash", "tool_input": {"command": ')" "malformed JSON -> exit 2"
if [[ -f $ROOT/.claude/settings.json ]]; then
  hookcmd=$(jq -r '.hooks.PreToolUse[] | select(.matcher == "Bash") | .hooks[0].command' "$ROOT/.claude/settings.json")
  mkdir -p "$TMP/empty-project"
  rc=0; printf '%s' "$(bash_json 'git status' "$ROOT")" | CLAUDE_PROJECT_DIR=$TMP/empty-project sh -c "$hookcmd" >/dev/null 2>&1 || rc=$?
  check block "$( (( rc == 2 )) && echo block || echo "exit$rc")" "settings.json hook command, guard.sh missing -> exit 2"
  out=$(printf '%s' "$(bash_json 'git push' "$ROOT")" | CLAUDE_PROJECT_DIR=$ROOT sh -c "$hookcmd" 2>/dev/null | jq -r '.hookSpecificOutput.permissionDecision')
  check deny "$out" "settings.json hook command runs guard.sh (git push)"
else
  echo "SKIP  settings.json hook command (no .claude/settings.json yet)"
fi

echo "== log"
: > "$GUARD_LOG"
run "$(bash_json 'git push' "$ROOT")" >/dev/null
run "$(bash_json 'git branch -D x' "$ROOT")" >/dev/null
run "$(bash_json 'git status' "$ROOT")" >/dev/null
run "$(bash_json 'adb -s FAKE0DAILY shell getprop' "$ROOT")" >/dev/null
lines=$(wc -l < "$GUARD_LOG")
check 2 "$lines" "log has one line per deny/ask and none for no decision"
check yes "$(grep -q $'\tdeny\tgit-push\tgit push$' "$GUARD_LOG" && echo yes || echo no)" "log line: timestamp, decision, rule id, command"

echo
echo "SUMMARY: $pass passed, $fail failed, $((pass + fail)) cases"
(( fail == 0 ))
