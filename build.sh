#!/bin/sh
# Every check, then the debug and release apps. The hooks run this on a copy of what is being committed or pushed.
set -eu
cd "$(dirname "$0")"
. test/environment.sh
sh test/repository-tests.sh
sh test/repository.sh
# Files copied from elsewhere must stay exact copies.
shasum -a 256 --quiet -c copied-files.sha256
./gradlew --build-cache --console=plain -q check assembleDebug assembleRelease
# The newest build tools, so that the app is checked with what built it or later.
tools=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
for app in app/build/outputs/apk/release/*.apk; do sh test/apk.sh "$app" "$tools"; done
