# Testing

You need a JDK, version 17 or later, and the Android SDK with platform 37.0 and build tools 36.0.0. Gradle fetches
everything else.

| Suite | Command | Where it runs |
|---|---|---|
| Everything below that needs no phone, and both builds of the app | `./build.sh` | Any computer with the tools above, the hooks, and GitHub |
| Cleaning | `./gradlew :cleaning:test` | As above |
| App logic | `./gradlew :app:testDebugUnitTest` | As above |
| Built app | `sh test/apk.sh`, which `build.sh` runs | As above |
| Repository | `sh test/repository.sh`, which `build.sh` runs. mise and continuous integration have to name the same Java | As above |
| Repository checks | `sh test/repository-tests.sh`, which `build.sh` runs. Plants the faults that the last suite must find | As above |
| Git hooks | `sh .githooks/tests/test-hooks.sh` | Before a push, and GitHub |
| Corner swipe | `sh test/phone.sh`. Add `--install` to put the debug app on the phone first | By hand, on a connected and unlocked phone |
| Updates | `sh test/update.sh`, followed by the path of a built app, or by nothing for the debug app | As above |

## With mise

[mise](https://mise.jdx.dev) is optional. It fetches the right Java and gives each job one command. Install it with
`brew install mise`, then run `mise trust` here once.

| Command | What it does |
|---|---|
| `mise run check` | Every check, then the app |
| `mise run hooks` | Turns on the git hooks |
| `mise run phone` | Puts the test version on your phone and tries every way in, after asking |
| `mise run update` | Updates the app on your phone eight times, and checks that the swipe survives, after asking |
| `mise run demo` | Makes the README's demonstration again, after asking |

Each task only calls a script. Gradle stays with its wrapper, and the Android SDK with Android Studio. The last three use
the phone on USB, never an emulator, and leave the debug app on it.

## The phone suites

`test/phone.sh` replaces what is on the clipboard. Each says at its top what it needs.

## The demonstration

`sh scripts/record-demo.sh` makes `docs/images/jfc-demo.gif` again. The debug app draws it in memory, so nothing is shown
on the phone or read from it, and its clipboard is left alone. It refuses a GIF over 15 seconds or 3 MB.

- JFC's own: the panel, its words, and the formats it offers.
- Drawn or invented: the phone, the contact, the finger, Android's preview of the copy, and the form.
- Changed: the digits. JFC passes over the numbers Ofcom keeps for drama, so it decides on one it accepts, and
  +44 7700 900123 is then put in its place.

## Where things are

| Where | What |
|---|---|
| `cleaning/` | The cleaning code. Pure Kotlin, so Android cannot creep in |
| `app/` | The swipe, the panel, settings and setup |
| `test/` | `apk.sh` checks the built app. `phone.sh` tries the swipe on a phone, `update.sh` an update |
| `scripts/` | `record-demo.sh` makes the README's demonstration |
| `docs/SPECIFICATION.md` | What JFC is. Anything it does differently is a bug |
| `docs/evaluation/` | What was tried on a real phone, and what it showed |
| `IMPLEMENTATION_DEVIATIONS.md` | Where the work departs from its specification |

Work follows the [engineering datum](https://github.com/punkdev-fyi/datum). A change to what JFC does is written into
the specification no later than the commit that makes it.

## What covers the specification

| Section | Covered by |
|---|---|
| 5 and 13.4, what gets cleaned | One test class for each recogniser, and `EveryKindTest` |
| 13.2, permission and assistant | `test/apk.sh`, `test/update.sh` |
| 5.2, 5.3 and 13.4, prices and links | `PriceRecogniserTest`, `TrackingRulesTest`, `LinkRecogniserTest` |
| 4 and 13.8, the extra ways in | `SingleTextTest`, `HandedTextTest`, `PanelControllerTest`, `test/phone.sh` |
| 4.1 and 13.3, what is read from the screen | `CornerSwipeTest`, `EveryKindTest`, `test/phone.sh` |
| 6.1 and 13.5, panel | `PanelControllerTest`, `FadingClosingTimerTest`, `test/phone.sh` |
| 13.6, sensitive text | `MaskingTest`, `DisclosureTest`, `EveryKindTest` |
| 6.2, settings | `SettingsStoreTest`, `SettingsLayoutTest`, `WordingTest` |
| 13.7 and 13.9, failures and lost settings | `DecisionAttemptTest`, `PanelControllerTest`, `SettingsStoreTest`, `PreferenceFileChoicesTest` |
| 13.3, late screen text | `ScreenArrivalTest` |
| 6.4, look | `ThemeTest`, `test/apk.sh` |

## Not tested automatically

- The fade was measured once from a recording of the phone. `test/phone.sh` checks only that the panel closes.
- Backup, the setup pages and large text were checked by hand or not at all. The evaluation record says which.
- A disk that refuses to save and a screen that arrives late are played by stand ins. Neither can be caused on the phone.
- The limit on waiting for focus was tried by hand. The evaluation record says how.
- The tile itself is pressed by hand. `test/phone.sh` opens what it opens.
- Selecting text in another app is done by hand, as Android hides that menu from test tools.

## Fuzz run

`FuzzTest` is part of the cleaning tests. It puts 5,000 made up texts through every kind with settings picked at random.
Each has to finish in time, and a cleaned link must have nothing left to clean. The texts change on every run, and a
failure prints the seed that brings its text back. Hostile text at the length limit is in `EveryKindTest`.

## Author gates

| Phase | Waiting for |
|---|---|
| CP2 | Everyday use on the Pixel, use with TalkBack, and the look beside tfii |
| CP3 | The copy preview hides sensitive results |
| CP4 | A price copied from a real German site, and each extra way in tried once |
