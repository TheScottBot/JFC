#!/bin/sh
# Makes the README's demonstration, docs/images/jfc-demo.gif, on the phone on USB. JFC's own code draws its panel, and
# the debug app draws the phone, contact, swipe and form around it. Nothing is shown on the phone or read from it, so
# it can stay locked, and its clipboard is left alone. Leaves the debug app on the phone.
#     sh scripts/record-demo.sh [FILE]
set -eu
output=${1:-}
# A path given is from where the script was started.
case $output in "" | /*) ;; *) output=$PWD/$output ;; esac
cd "$(dirname "$0")/.."
[ -n "$output" ] || output=$PWD/docs/images/jfc-demo.gif
. test/phone-app.sh
package=fyi.punkdev.jfc
fail() { echo "record-demo: $*" >&2; exit 1; }

build_test_app
install_app "$test_app" || fail "a JFC signed with another key has to be uninstalled by hand first"
work=$(mktemp -d "${TMPDIR:-/tmp}/jfc-demo.XXXXXX")
trap 'rm -rf "$work"' EXIT
trap 'exit 130' INT
trap 'exit 143' HUP TERM

answer=$(adb shell am broadcast --include-stopped-packages -n "$package/.DemoReceiver" </dev/null)
case $answer in *"drew "*) ;; *) fail "the app drew nothing: $answer" ;; esac
adb exec-out run-as "$package" tar -cf - -C files demo >"$work/demo.tar"
adb shell run-as "$package" rm -r files/demo </dev/null
tar -xf "$work/demo.tar" -C "$work"
mkdir -p "$(dirname "$output")"
"${JAVA_HOME:+$JAVA_HOME/bin/}java" scripts/AssembleGif.java "$work/demo" "$work/demo.gif"
mv "$work/demo.gif" "$output"
echo "record-demo: made $output"
