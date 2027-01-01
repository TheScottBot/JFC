#!/bin/sh
# Checks the files themselves, rather than what they build.
#     sh test/repository.sh [FOLDER]
set -eu
cd "${1:-$(dirname "$0")/..}"

# mise and continuous integration each name their Java, so both must name the same version.
versions() { grep -oE "$1" "$2" | grep -oE '[0-9][0-9.]*$' | sort -u | tr '\n' ' '; }
here=$(versions '^java = "temurin-[0-9.]+' mise.toml)
there=$(versions 'java-version: "[0-9.]+' .github/workflows/ci.yml)
[ -n "$here" ] && [ "$here" = "$there" ] ||
    { echo "FAILED: mise.toml and ci.yml must name the same Java: mise.toml: $here, ci.yml: $there" >&2; exit 1; }
echo "1 repository check passed"
