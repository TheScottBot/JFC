#!/bin/sh
# Every check. The hooks run this on a copy of what is being committed or pushed.
set -eu
cd "$(dirname "$0")"
./gradlew --build-cache --console=plain -q check
