# Testing

| Suite | Command | Where it runs |
|---|---|---|
| Everything below that needs no phone, and both builds of the app | `./build.sh` | Any computer with the tools in the README, the hooks, and GitHub |
| Cleaning | `./gradlew :cleaning:test` | As above |
| App logic | `./gradlew :app:testDebugUnitTest` | As above |
| Built app | `sh test/apk.sh`, which `build.sh` runs | As above |
| Git hooks | `sh .githooks/tests/test-hooks.sh` | Before a push, and GitHub |
| Corner swipe | `sh test/phone.sh` | By hand, on a connected and unlocked phone |
| Updates | `sh test/update.sh`, followed by the path of a built app | As above |

The phone suites replace what is on the clipboard. Each says at its top what it needs.

## What covers the specification

| Section | Covered by |
|---|---|
| 5 and 13.4, what gets cleaned | One test class for each recogniser, and `EveryKindTest` |
| 13.2, permission and assistant | `test/apk.sh`, `test/update.sh` |
| 4.1 and 13.3, what is read from the screen | `CornerSwipeTest`, `EveryKindTest`, `test/phone.sh` |
| 6.1 and 13.5, panel | `PanelControllerTest`, `FadingClosingTimerTest`, `test/phone.sh` |
| 13.6, sensitive text | `MaskingTest`, `DisclosureTest`, `EveryKindTest` |
| 6.2, settings | `SettingsStoreTest`, `SettingsLayoutTest`, `WordingTest` |
| 6.4, look | `ThemeTest`, `test/apk.sh` |

## Not tested automatically

- The fade was measured once from a recording of the phone. `test/phone.sh` checks only that the panel closes.
- Backup, the setup pages and large text were checked by hand or not at all. The evaluation record says which.
- There is no fuzz run. Each kind is given hostile text at the length limit, and has to finish in time.

## Author gates

| Phase | Waiting for |
|---|---|
| CP2 | Everyday use on the Pixel, use with TalkBack, and the look beside tfii |
| CP3 | The copy preview hides sensitive results |
