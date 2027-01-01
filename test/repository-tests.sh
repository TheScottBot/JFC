#!/bin/sh
# Proves each check in repository.sh: it must refuse a planted fault, and for the right reason.
set -eu
root=$(cd "$(dirname "$0")/.." && pwd)
work=$(mktemp -d "${TMPDIR:-/tmp}/jfc-repository-tests.XXXXXX")
trap 'rm -rf "$work"' EXIT
workflow=$work/.github/workflows/ci.yml
count=0
start() {
    mkdir -p "$work/.github/workflows"
    cp "$root/mise.toml" "$work/"; cp "$root/.github/workflows/ci.yml" "$workflow"
}
change() { sed "$1" "$2" >"$work/changed"; mv "$work/changed" "$2"; }
passes() {
    sh "$root/test/repository.sh" "$work" >"$work/out" 2>&1 || { cat "$work/out"; echo "FAILED: should pass: $1" >&2; exit 1; }
    count=$((count + 1))
}
refuses() {
    if sh "$root/test/repository.sh" "$work" >"$work/out" 2>&1; then echo "FAILED: should be refused: $1" >&2; exit 1; fi
    grep -qF "$2" "$work/out" || { cat "$work/out"; echo "FAILED: refused for another reason: $1" >&2; exit 1; }
    count=$((count + 1))
}

start; passes "the files as they are"
start; change 's/java-version: .*/java-version: "24"/' "$workflow"; refuses "another Java in ci.yml" "the same Java"
start; change 's/temurin-[0-9]*/temurin-24/' "$work/mise.toml"; refuses "another Java in mise.toml" "the same Java"
start; change '/^java = /d' "$work/mise.toml"; refuses "no Java in mise.toml" "the same Java"
echo "$count tests of the repository checks passed"
