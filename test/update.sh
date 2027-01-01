#!/bin/sh
# Updates JFC on a connected phone several times and checks that Android still has it running as the assistant.
# Run by hand, never by a hook. JFC has to be the assistant already, and the app signed with the key it has there.
#     sh test/update.sh [APK]
# With no APK it builds the debug app and uses that.
# Android rebinds an assistant in the middle of its own update. When the package is missing at that moment it
# forgets the assistant, still shows it as chosen in settings, and a swipe does nothing.
set -eu
app=${1:-}
# A path given is from where the script was started.
case $app in "" | /*) ;; *) app=$PWD/$app ;; esac
cd "$(dirname "$0")/.."
. test/phone-app.sh
package=fyi.punkdev.jfc
updates=8
phone() { adb shell "$@" </dev/null; }
is_running() { ! phone dumpsys voiceinteraction | grep -q "No active implementation"; }

phone cmd role get-role-holders android.app.role.ASSISTANT | grep -qx "$package" ||
    { echo "Make JFC the assistant first" >&2; exit 1; }

[ -n "$app" ] || { build_test_app; app=$test_app; }

failed=0
for update in $(seq "$updates"); do
    # Android starts a stopped assistant again, so every update begins from one that runs.
    phone am force-stop "$package"; sleep 1
    is_running || { echo "FAILED: not running before update $update"; exit 1; }
    install_app "$app"; sleep 2
    is_running || { echo "FAILED: forgotten after update $update"; failed=$((failed + 1)); }
done
echo "$((updates - failed)) of $updates updates kept the assistant"
[ "$failed" -eq 0 ]
