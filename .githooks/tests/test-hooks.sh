#!/bin/sh
# Tests the message rules alone, then through git in a throwaway repository.
set -eu
hooks=$(cd "$(dirname "$0")/.." && pwd)
work=$(mktemp -d "${TMPDIR:-/tmp}/jfc-hook-tests.XXXXXX")
trap 'rm -rf "$work"' EXIT
unset GIT_DIR GIT_WORK_TREE GIT_INDEX_FILE
count=0
pass() { count=$((count + 1)); }
broken() { echo "FAILED: $1" >&2; exit 1; }
good() { if "$@" >"$work/out" 2>&1; then pass; else cat "$work/out"; broken "should pass: $label"; fi; }
# A refusal must come from the rules, not from a hook that is missing or broken.
bad() {
    if "$@" >"$work/out" 2>&1; then broken "should be refused: $label"; fi
    grep -q '^commit message: ' "$work/out" || { cat "$work/out"; broken "refused without a reason: $label"; }
    pass
}
message() { printf "$1" | sh "$hooks/check-message.sh"; }

label=plain; good message 'feat(app): add a thing\n\nAdds the thing.\n'
label=breaking; good message 'fix(we-2)!: change a thing\n\nChanges it.\n'
label=merge; good message "Merge branch 'x'\n"
label='ordinary words'; good message 'build(app): x\n\nBuilt with Kotlin. Made by hand.\n'
label='no scope'; bad message 'feat: add\n\nBody.\n'
label='unknown type'; bad message 'wip(app): add\n\nBody.\n'
label='no body'; bad message 'feat(app): add\n'
label='no blank line'; bad message 'feat(app): add\nBody.\n'
label='long title'; bad message "feat(app): $(printf '%070d' 0)\n\nBody.\n"
label='co-author'; bad message 'feat(app): add\n\nBody.\n\nCo-Authored-By: Someone <a@b.c>\n'
label='generated with'; bad message 'feat(app): add\n\nGenerated with [Claude Code](https://x)\n'
label='attributed merge'; bad message "Merge branch 'x'\n\nCo-Authored-By: Someone <a@b.c>\n"

git init -q -b main "$work/repo"
cd "$work/repo"
git config user.name Test; git config user.email test@example.invalid; git config commit.gpgsign false
mkdir .githooks; cp "$hooks/check-message.sh" "$hooks/commit-msg" .githooks/
git config core.hooksPath .githooks; git add .
label='good commit'; good git commit -q -m 'feat(app): one' -m 'Body.'
label='bad title through git'; bad git commit -q --allow-empty -m 'nope'
label='co-author through git'
bad git commit -q --allow-empty -m 'feat(app): two' -m 'Body.' -m 'Co-Authored-By: Someone <a@b.c>'
[ "$(git rev-list --count HEAD)" = 1 ] || broken "a refused commit was recorded"
echo "$count hook checks passed"
