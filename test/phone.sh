#!/bin/sh
# End to end checks of the corner swipe on a connected, unlocked phone. Run by hand, never by a hook: it replaces
# what is on the clipboard. Needs the debug app, set as the assistant, with Use text from screen on and every
# setting at its default.
#     sh test/phone.sh [--install]
# With --install it first builds the debug app and puts it on the phone.
set -eu
cd "$(dirname "$0")/.."
. test/phone-app.sh
package=fyi.punkdev.jfc
failed=0
phone() { adb shell "$@" </dev/null; }

phone dumpsys window | grep -q isKeyguardShowing=false || { echo "Unlock the phone first" >&2; exit 1; }
phone cmd role get-role-holders android.app.role.ASSISTANT | grep -qx "$package" ||
    { echo "Make JFC the assistant first" >&2; exit 1; }

if [ "${1:-}" = --install ]; then
    build_test_app
    install_app "$test_app" || { echo "A JFC signed with another key has to be uninstalled by hand first" >&2; exit 1; }
    sleep 2
fi

# Opening each invented screen restarts the assistant, which would hide one that Android had already forgotten.
if phone dumpsys voiceinteraction | grep -q "No active implementation"; then
    echo "FAILED: Android has forgotten the assistant" >&2; exit 1
fi

read_phone() { phone 'uiautomator dump /sdcard/jfc.xml >/dev/null 2>&1; cat /sdcard/jfc.xml; rm -f /sdcard/jfc.xml'; }
# Just after an install Android can report a launch that never happened, with a time of 0.
invent() {
    for attempt in 1 2 3; do
        if phone "am start -S -W -n $package/.InventedScreenActivity $1" | grep -q 'TotalTime: [1-9]'; then
            sleep 1; return 0
        fi
        sleep "$attempt"
    done
    echo "The invented screen did not open" >&2; exit 1
}
swipe() { phone input keyevent KEYCODE_ASSIST; sleep 0.8; }
# Reading the phone's screen takes longer than the panel stays up. A key press keeps it open.
hold() { phone input keyevent KEYCODE_TAB; }
close() { phone input keyevent KEYCODE_BACK; sleep 0.4; }
# refuse NAME WORDS: what the last expect saw must not hold the words.
refuse() {
    if printf '%s' "$contents" | grep -qF "$2"; then echo "FAILED: $1"; failed=1; else echo "ok: $1"; fi
}
# expect NAME WORDS...: every one of the words has to be on the phone's screen.
expect() {
    name=$1; shift
    contents=$(read_phone)
    for words in "$@"; do
        printf '%s' "$contents" | grep -qF "$words" || { echo "FAILED: $name: no '$words'"; failed=1; return 0; }
    done
    echo "ok: $name"
}
# Presses what the last expect saw, before the panel closes by itself.
press() {
    bounds=$(printf '%s' "$contents" | tr '>' '\n' | grep -F "text=\"$1" | sed -n '1s/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p')
    [ -n "$bounds" ] || { echo "FAILED: nothing to press: $1"; failed=1; return 0; }
    # shellcheck disable=SC2086 # Four numbers, split on purpose.
    set -- $bounds
    phone input tap $((($1 + $3) / 2)) $((($2 + $4) / 2)); sleep 0.4
}

invent "--es texts 'Invented Person|07400 123456' --es clipboard clean"
swipe; hold; expect "one number is copied" "Copied from the screen" "07400123456" "Undo"
press Undo; hold; expect "Undo says so" "The clipboard is back as it was"
close; invent "--ez paste true"; expect "Undo put the original back" "Pasted: clean."

invent "--es texts '07400 123456|0121 234 5678' --es clipboard clean"
swipe; hold; expect "several numbers are listed" "Choose what to copy" "07400123456" "01212345678"
press 01212345678; hold; expect "one tap copies the chosen one" "Copied from the screen"
close; invent "--ez paste true"; expect "the chosen one is on the clipboard" "Pasted: 01212345678."

invent "--es texts 'No number here' --es clipboard '0121 234 5678'"
swipe; hold; expect "with no number the clipboard is cleaned" "Cleaned the clipboard" "01212345678"; close

invent "--es texts 'No number here' --es clipboard clean"
swipe; hold; expect "nothing to clean" "Nothing to clean"; close

invent "--es texts '07400 123456' --es clipboard '0121 234 5678'"
swipe; hold; expect "a recent clipboard is offered too" "Choose what to copy" "from the screen" "from the clipboard"; close

invent "--es texts '07400 123456' --es clipboard clean --ez keyboard true"
swipe; hold; expect "the panel shows while a keyboard is open" "Copied from the screen" "Close"; close

invent "--es texts 'No number here' --es clipboard ' invented secret ' --ez sensitive true"
swipe; hold; expect "a sensitive copy stays hidden" "Cleaned the clipboard" "Was: ••••"
press Undo; close; invent "--ez paste true"
expect "Undo keeps the sensitive flag" "Pasted, sensitive:  invented secret ."

invent "--es texts '07400 123456' --es clipboard clean"
swipe; sleep 4
if read_phone | grep -qF "Copied from the screen"; then echo "FAILED: the panel closes by itself"; failed=1
else echo "ok: the panel closes by itself"; fi

# On one more format, one tap has to be enough, and a touch must not hold the panel open for good.
invent "--es texts '07400 123456' --es clipboard clean"
swipe; hold; expect "another format is offered" "+447400123456"
close; swipe; press +447400123456; sleep 4
if read_phone | grep -qF "Copied from the screen"; then echo "FAILED: a touched panel closes too"; failed=1
else echo "ok: a touched panel closes too"; fi
invent "--ez paste true"; expect "one tap changes the format" "Pasted: +447400123456."

invent "--es texts '07400 123456' --es clipboard clean"
# Focus is the camera button half pressed. It is a button of the phone's own, as volume is, and does nothing here.
swipe; phone input keyevent KEYCODE_FOCUS; sleep 4
if read_phone | grep -qF "Copied from the screen"; then echo "FAILED: a button of the phone leaves the time alone"; failed=1
else echo "ok: a button of the phone leaves the time alone"; fi

invent "--es texts 'No number here' --es clipboard '4111 1111 1111 1111'"
swipe; hold; expect "a card shows its last four digits" "Card number, from the clipboard" "•••• 1111"
refuse "no more of a card is shown" "4111"
close; invent "--ez paste true"; expect "a card is copied as sensitive" "Pasted, sensitive: 4111111111111111."

invent "--es texts 'No number here' --es clipboard 'GB82 WEST 1234 5698 7654 32'"
swipe; hold; expect "an IBAN shows its last four characters" "IBAN, from the clipboard" "•••• 5432"
refuse "no more of an IBAN is shown" "WEST"
close; invent "--ez paste true"; expect "an IBAN is copied as sensitive" "Pasted, sensitive: GB82WEST12345698765432."

invent "--es texts 'No number here' --es clipboard '12-34-56'"
swipe; hold; expect "a sort code is cleaned" "Sort code, from the clipboard" "123456"
close; invent "--ez paste true"; expect "a sort code is copied as sensitive" "Pasted, sensitive: 123456."

invent "--es texts 'No number here' --es clipboard '20-12-25'"
swipe; hold; expect "a sort code that could be a date is asked about" "Choose what to copy" "201225"; close

invent "--es texts 'No number here' --es clipboard 'Your code is 123456.'"
swipe; hold; expect "a code is found in its message" "One time code, from the clipboard" "123456"
close; invent "--ez paste true"; expect "a code is copied as sensitive" "Pasted, sensitive: 123456."

invent "--es texts 'Invented Shop|Your 2FA Verification Code is 123456 Inbox' --es clipboard clean"
swipe; hold; expect "a code is found on the screen" "One time code, from the screen" "123456"
close; invent "--ez paste true"; expect "a code from the screen is sensitive" "Pasted, sensitive: 123456."

invent "--es texts 'Your verification code is |123456|, please use this' --es clipboard clean"
swipe; hold; expect "a code in bold is found on the screen" "One time code, from the screen" "123456"
close; invent "--ez paste true"; expect "only the code in bold is copied" "Pasted, sensitive: 123456."

invent "--es texts 'No number here' --es clipboard 'mailto:person@example.com'"
swipe; hold; expect "an email address is cleaned" "Email address, from the clipboard" "person@example.com"
close; invent "--ez paste true"; expect "an email address is not sensitive" "Pasted: person@example.com."

invent "--es texts 'No number here' --es clipboard 'See https://example.com/?utm_source=x now'"
swipe; hold; expect "the tracking goes from a link" "Link, from the clipboard" "See https://example.com/ now" "Only the link"
close; invent "--ez paste true"; expect "the text around a link stays" "Pasted: See https://example.com/ now."

spotify=https://open.spotify.com/track/abc
invent "--es texts 'No number here' --es clipboard '$spotify?si=x&utm_source=copy-link&sci=spotify%3Acard-config%3Ax'"
swipe; hold; expect "a Spotify link is cleaned" "Link, from the clipboard" "$spotify&#10;Only the link"
close; invent "--ez paste true"; expect "only the Spotify link is copied" "Pasted: $spotify."

invent "--es texts 'No number here' --es clipboard 'https://x.com/a/status/1?EC=x&s=20'"
swipe; hold; expect "a link to a post on X is cleaned" "Link, from the clipboard" "https://x.com/a/status/1&#10;Only the link"; close

invent "--es texts 'No number here' --es address '$spotify?si=x'"
swipe; hold; expect "a link copied as a web address is cleaned" "Link, from the clipboard" "$spotify&#10;Only the link"
press Undo; hold; expect "Undo works for a web address" "The clipboard is back as it was"; close

invent "--es texts 'No number here' --es clipboard '£1,234.50'"
swipe; hold; expect "a price is cleaned" "Price, from the clipboard" "1234.50" "With a comma"
close; invent "--ez paste true"; expect "only the number is copied" "Pasted: 1234.50."

invent "--es texts 'No number here' --es clipboard '1.234 €'"
swipe; hold; expect "a price that reads two ways is asked about" "Choose what to copy" "1234" "1.234"; close

# The other ways in. Quotes are for the phone's own shell.
hand() { phone "am start -W -n $package/.HandedTextActivity -t text/plain $1" >/dev/null; sleep 0.8; }
send=android.intent.action.SEND; text=android.intent.extra.TEXT
process=android.intent.action.PROCESS_TEXT; selected=android.intent.extra.PROCESS_TEXT
invent "--es clipboard original"
hand "-a $send --es $text 'https://example.com/?fbclid=x'"
hold; expect "shared text is cleaned" "Copied what was shared" "https://example.com/" "Undo"
press Undo; hold; expect "Undo works for shared text" "The clipboard is back as it was"; close
invent "--ez paste true"; expect "the original is back after sharing" "Pasted: original."
hand "-a $send"; hold; expect "sharing no text says so" "No text arrived"; close
hand "-a $process --ez android.intent.extra.PROCESS_TEXT_READONLY true --es $selected '0121 234 5678'"
hold; expect "selected text that cannot be edited is copied" "Copied the selection" "01212345678"; close
invent "--ez paste true"; expect "it is on the clipboard" "Pasted: 01212345678."
invent "--es clipboard original --es selection '0121 234 5678'"
expect "selected text that can be edited is replaced at once" "Replaced with: 01212345678."
invent "--ez paste true"; expect "the clipboard is left alone" "Pasted: original."
invent "--es selection '1.234 €'"; hold
expect "an unclear selection is asked about" "Choose what to put in its place" "1.234"
press 1.234; sleep 0.4; expect "one tap replaces it" "Replaced with: 1."
invent "--es clipboard '0121 234 5678' --ez tile true"; hold
expect "what the tile opens cleans the clipboard" "Cleaned the clipboard" "01212345678"; close
invent "--es clipboard clean --ez tile true"; sleep 4
if read_phone | grep -qF "Nothing to clean"; then echo "FAILED: that panel closes by itself"; failed=1
else echo "ok: that panel closes by itself"; fi

invent "--es texts '07400 123456' --es clipboard clean"
swipe; hold; expect "the panel has a settings button" "Settings"
press Settings; sleep 0.5; expect "it opens the settings" "Just Fucking Copy" "Phone format"; close
exit $failed
