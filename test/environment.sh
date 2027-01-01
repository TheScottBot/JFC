# Finds Java and the Android SDK for the scripts that build. Sourced. POSIX sh.
# Git apps start hooks without the shell's settings, so JAVA_HOME may be missing there.
# macOS also has a java command that only says to install Java, so it has to be tried, not just found.
if [ -z "${JAVA_HOME:-}" ] && ! java -version >/dev/null 2>&1; then
    JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
    [ -x "$JAVA_HOME/bin/java" ] || { echo "no Java found; set JAVA_HOME" >&2; exit 1; }
    export JAVA_HOME
fi
ANDROID_HOME=${ANDROID_HOME:-$HOME/Library/Android/sdk}
export ANDROID_HOME
