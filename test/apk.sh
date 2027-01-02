#!/bin/sh
# Checks the built app itself: what Android will see, before it reaches a phone.
#     sh test/apk.sh APK BUILD_TOOLS
set -eu
apk=$1 tools=$2
here=$(cd "$(dirname "$0")/.." && pwd)
manifest=$("$tools/aapt2" dump xmltree --file AndroidManifest.xml "$apk")
badging=$("$tools/aapt2" dump badging "$apk")
resources=$("$tools/aapt2" dump resources "$apk")
classes=$("$tools/dexdump" "$apk")
count=0
has() { printf '%s' "$2" | grep -qiF -e "$3" || { echo "FAILED: $1" >&2; exit 1; }; count=$((count + 1)); }

has "app ID" "$badging" "package: name='fyi.punkdev.jfc'"
has "app name" "$badging" "application: label='Just Fucking Copy'"
permissions=$(printf '%s\n' "$badging" | grep '^uses-permission' || true)
[ "$permissions" = "uses-permission: name='android.permission.READ_ASSIST_STRUCTURE_SCREEN_CONTENT'" ] ||
    { echo "FAILED: screen text is the only permission: $permissions" >&2; exit 1; }
count=$((count + 1))

# Android finds these by name, so shrinking must leave them alone.
for class in SwipeAssistantService SwipeSessionService RefusingRecognitionService SettingsActivity SetupActivity \
    UpdateReceiver HandedTextActivity ClipboardActivity ClipboardTileService; do
    has "$class is declared" "$manifest" "fyi.punkdev.jfc.$class"
    has "$class survived shrinking" "$classes" "'Lfyi/punkdev/jfc/$class;'"
done
has "only Android may press the tile" "$manifest" "android.permission.BIND_QUICK_SETTINGS_TILE"
has "only Android may start the assistant" "$manifest" "android.permission.BIND_VOICE_INTERACTION"

# Without these Android 17 sends no screen text and no error.
# Shrinking renames the file, so its path is looked up.
assistant_path=$(printf '%s\n' "$resources" | sed -n '/ xml\/assistant$/{n;s/.*(file) \([^ ]*\).*/\1/p;}')
assistant=$("$tools/aapt2" dump xmltree --file "$assistant_path" "$apk")
for attribute in supportsAssist usesAssistData usesAssistStructureScreenContent; do
    printf '%s' "$assistant" | grep -qE ":$attribute\(0x[0-9a-f]+\)=true" ||
        { echo "FAILED: the assistant declares $attribute" >&2; exit 1; }
    count=$((count + 1))
done
if printf '%s' "$assistant" | grep -qE 'usesAssistScreenshots|supportsLaunchVoiceAssistFromKeyguard'; then
    echo "FAILED: no screenshots and no lock screen" >&2; exit 1
fi
count=$((count + 1))

# Every colour in the theme file must reach the app unchanged. JFC draws no glow, so shrinking drops that one.
colours=$(sed -n -e '/"glow_colour"/d' -e 's/^ *"\([a-z_]*\)": "#\([0-9a-f]\{6\}\)",*$/\1 \2/p' "$here/app/theme/thyme.json")
[ -n "$colours" ] || { echo "FAILED: no colours in the theme file" >&2; exit 1; }
while read -r name value; do
    printf '%s\n' "$resources" | grep -A1 "color/$name\$" | grep -qiE "#(ff)?$value\$" ||
        { echo "FAILED: colour $name is $value" >&2; exit 1; }
    count=$((count + 1))
done <<COLOURS
$colours
COLOURS

# libphonenumber reads its rules from files that shrinking could drop.
unzip -l "$apk" | grep -q 'com/google/i18n/phonenumbers/data/PhoneNumberMetadataProto_GB' ||
    { echo "FAILED: the phone number rules are in the app" >&2; exit 1; }
count=$((count + 1))

# The ClearURLs rules are an exact copy, and their licence has to travel with them. JFC adds a few of its own.
for file in clearurls/data.min.json clearurls/LICENSE tracking/extra.json; do
    unzip -p "$apk" "$file" | cmp -s - "$here/cleaning/src/main/resources/$file" ||
        { echo "FAILED: $file of the link rules is in the app unchanged" >&2; exit 1; }
    count=$((count + 1))
done
echo "$count app checks passed"
