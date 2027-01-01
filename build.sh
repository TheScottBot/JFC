#!/bin/sh
# Every check. The hooks run this on a copy of what is being committed or pushed.
set -eu
cd "$(dirname "$0")"
# Git apps start hooks without the shell's settings, so JAVA_HOME may be missing there.
# macOS also has a java command that only says to install Java, so it has to be tried, not just found.
if [ -z "${JAVA_HOME:-}" ] && ! java -version >/dev/null 2>&1; then
    JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
    [ -x "$JAVA_HOME/bin/java" ] || { echo "build.sh: no Java found; set JAVA_HOME" >&2; exit 1; }
    export JAVA_HOME
fi
./gradlew --build-cache --console=plain -q check
