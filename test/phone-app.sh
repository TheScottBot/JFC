# Picks the phone and puts the test version on it, for the scripts that need one. Sourced from the repository's root.
# The one phone on USB, so that a running emulator is neither tested nor installed to.
ANDROID_SERIAL=${ANDROID_SERIAL:-$(adb -d get-serialno)}
export ANDROID_SERIAL

build_test_app() {
    . test/environment.sh
    ./gradlew --build-cache --console=plain -q assembleDebug
}
# For the main profile alone. An incremental install can make Android forget the assistant.
install_app() { adb install --user 0 --no-incremental -r "$1" >/dev/null; }
test_app=app/build/outputs/apk/debug/app-debug.apk
