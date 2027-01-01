# Evaluation record

Applies specification version 2 and engineering datum version 2.
(1 January 2027: now datum version 3.1. See the end.)

## CP0: prove the corner swipe

Recorded 1 January 2027. CP0 is **closed**: the author cleared its gate the same day.

| Used | Version |
|---|---|
| Phone | Pixel 10 Pro, Android 17 (API 37), build CP4A.261205.008.B3, patch 2026-12-05 |
| Google Contacts | 4.94.17.1045479007 |
| Build | Android plugin 9.5.3, Gradle 9.9.4, platform 37, build tools 36.0.0 |
| libphonenumber | 9.0.46 |
| Platform source | Android SDK sources 37.0; AOSP `frameworks/base` branches `main` and `android17-release`; AOSP `packages/modules/Permission` branch `main` |

The spike was a throwaway app, `fyi.punkdev.jfc.spike`, kept outside this repository.
It logged counts, lengths and timings, never text.

### Assumptions

| Assumption in the specification | Result |
|---|---|
| No permission has to be requested | **False for apps targeting Android 17**, see below |
| Android accepts an assistant with no voice features | **Partly.** It must name a speech recogniser, or it is rejected. A stub that refuses every request is enough |
| The assistant window can read the clipboard | **True**, once the window has focus, 20 to 80 ms after the swipe in most runs |
| Contacts shares its text with an assistant | **Not yet known.** No swipe on a contact has been made with a working build. (Later on 1 January 2027: **true** on this phone, see the first real screens) |

### Screen text on Android 17

Read from `VoiceInteractionManagerService` and `VoiceInteractionSessionConnection`, then run on
the phone with invented screens showing one number, two numbers and none.

| Build | Permission | Screen text | Screenshot also requested |
|---|---|---|---|
| Targets 37, `usesAssistData` only | None | None arrives | No |
| Targets 37, also `usesAssistStructureScreenContent` | None | None arrives | No |
| Targets 37, both attributes | `READ_ASSIST_STRUCTURE_SCREEN_CONTENT` | Arrives | No |
| Targets 36 | None | Arrives | Yes, on every swipe |

- The permission is a normal one: granted at install, with no prompt.
- With text arriving, all three invented screens gave the right count. One number was on the
  clipboard within 45 ms of the swipe.
- Without the permission the system sends a structure with one empty view, not an error. An app
  cannot tell this from a screen that has no text.

### First real screens

Swiped by the author on 1 January 2027, with the build that targets 37 and declares the permission.
The log shows each number came from the screen, not the clipboard.

| Screen | Swipes | Pieces of text | Numbers found | Swipe to clipboard |
|---|---|---|---|---|
| A contact | 1 | 18 | 1 | 26 ms |
| A notes app | 2 | 2 | 1 each time | 9 and 29 ms |

The author reported that both worked. Which screen was which comes from the author's account, because
the log does not name apps.

### Other findings

- **Switching assistant turned screen text off.** The setting read 1 before the switch and 0 after.
  The system wrote it in the same moment as the new assistant. The user has to turn on
  **Use text from screen**, so first run needs a third setting beside the two in section 6.3.
  Platform source also offers `ACTION_REQUEST_READ_SCREEN_CONTEXT` to ask for this; not tried.
- Taking the assistant role left the default speech recogniser alone. Platform source resets the
  recogniser when the current assistant is uninstalled, so choose another assistant first.
- A fallback to the clipboard looked exactly like success when the clipboard already held the
  number. The panel has to say where a number came from.
- On one swipe no answer about the screen arrived within 2 seconds, so a time limit is needed.
- Android's documentation pages for assistants do not mention the recogniser, the attributes or the
  permission. They were found in platform source.

### Tests

Six tests on invented screen text: one number, six ways of writing it including invisible
characters, several, duplicates, none and a foreign number. Five were seen to fail before the code
existed. The test for none passed from the start, so it was proven by planting a looser match,
which it caught.

### Author gate

Cleared on 1 January 2027 on the author's word. What was written down is the author's message, not a log
of each swipe:

- 20 swipes worked.
- Circle to Search works.
- The power button works, after one change. Switching assistant reset what holding it does. Once the
  author set it back, the phone kept to it and the corner swipe still worked.

Section 1 says JFC must not affect the power button. The reset comes with changing assistant and JFC has no
part in it after that, so first run in CP2 has to warn about it and show where to set it back.

### Still to do

- The datum's three reference repositories have not been read. That is owed before CP1.
  (Later on 1 January 2027: read, see CP1.)

### Decision on the permission

Settled by the author on 1 January 2027: JFC declares `READ_ASSIST_STRUCTURE_SCREEN_CONTENT` and targets
Android 17. Targeting Android 16 was turned down. `IMPLEMENTATION_DEVIATIONS.md` holds the departure from
section 1.

## CP1: cleaning core and phone numbers

Recorded 1 January 2027. The automated criteria pass here and on GitHub. They are still to be reproduced by
the author. CP1 has no author gate.

### Reference repositories

| Repository | Commit | Read |
|---|---|---|
| FtrIO | `7e214d5` | File list, `StrategyToggleParser.cs`, `StrategyTests.cs` |
| ftrio-python | `b95ec4e` | File list, `strategy_toggle_parser.py`, `test_strategies.py` |
| ftrio-rust | `e814d40` | File list, `strategy_parser.rs`, `strategies.rs` tests |

Taken from them: one class per strategy behind one interface, parts passed in through the constructor, a
fallback that always comes last, tables of cases, and names that say what a test proves.

### Assumptions

| Assumption | Result |
|---|---|
| The size libphonenumber adds | 273,081 bytes to a shrunk release build of the CP0 spike: 315,063 with it, 41,982 without |
| The Java version matches the Python port used for the examples | The Python port was not run again. Every format in section 5.1 was run on the Java version with one of its own example numbers, and each gives the documented result |

### Dependency: libphonenumber 9.0.46

| Asked by the datum | Answer |
|---|---|
| What it provides | Finding, validating and formatting phone numbers for every country |
| Why not the platform | The `cleaning` module has no Android, and the Java library has no phone number rules. Android's own were not evaluated |
| Maintenance and licence | Maintained by Google, Apache 2.0 |
| Security | Parses untrusted text. Input is limited to 10,000 characters first. No network |
| Tests | The phone number table, which also checks its numbers against the library's own examples |
| Cost to replace | One class, `PhoneNumberRecogniser`. No library type appears outside it |

### Readings of the specification

Where the text left room, this is what was built:

- **Home numbers** are those with the home country's calling code. A Jersey number therefore gets the `0` form
  when the United Kingdom is home, as it does when dialled there.
- **Removing brackets** removes the marks and keeps what they hold.
- **Nothing to clean** still carries the other formats, so the panel can offer a number that is invalid at home
  with its spaces removed, as section 5.1 asks.
- **A number inside a sentence** is offered beside the whole text, trimmed.
- **Invisible characters** stay where they are visible in effect: joiners in Persian, Hindi and compound emoji,
  and the tags that make the flags of England, Scotland and Wales.

### Reproduction report

| | |
|---|---|
| Command | `./build.sh`, and `sh .githooks/tests/test-hooks.sh` |
| Toolchain | Java 25.0.4.1, Gradle 9.9.4, Kotlin 2.2.10, JUnit 6.1.3, macOS 27.3 |
| Tests | 70 passed, none skipped. 24 hook checks passed |
| Warnings | None. Warnings are errors |
| Planted Android import | Fails the build |
| Planted faults | 10 of 10 caught. The first round missed one, which gained a test |
| Hostile input | At the length limit, no shape tried took over 50 ms |

### Found on the way

- Two faults in hooks copied from JFN: a build that failed silently ended the hook before it gave a reason, and
  the test for a bad message was refused for having nothing to commit, so it never reached the message rules.
  Both are fixed here and remain in JFN.
- Git apps start hooks without `JAVA_HOME`. `build.sh` now looks inside Android Studio.

### Still to do

- The prose scan the datum asks for on every change is planned in CP5. Until then dashes are checked by hand.
- The regular expressions have run on desktop Java only. CP2 has to run them on a phone.

## CP2: the app

Done on 1 January 2027, on a Pixel 10 Pro with Android 17, API 37, build CP4A.261205.008.B3.

### Assumptions

| Assumption | Result |
|---|---|
| Library resources survive release shrinking | They do. The shrunk app found and cleaned a number on another app's screen, and `test/apk.sh` checks that the files are there |
| The panel and the keyboard do not collide | They do not. Android hides the keyboard when the panel opens |
| The regular expressions work on Android | They do. Four shapes of text just under the length limit took 39 to 195 ms, from swipe to decision |

### Found on the phone

- **Android's preview of a copy covers the bottom corner.** It sat on top of Undo and Settings for as long as the
  panel was open. Apps cannot turn it off, so from Android 13 the panel stays 112 dp above the bottom.
- **Android tints a focused row**, which made its text hard to read. The tint now shows only while pressing.
- **Large text broke a button's label in the middle of a word.** From one and a half times the usual size the
  buttons are stacked.
- Just after an install, adb can report opening a screen that never opened. `test/phone.sh` tries again.

- **An update could stop the swipe for good.** Found in use on 1 January 2027, after this record was first written.
  Android rebinds the assistant in the middle of its update. If the package is missing at that moment it records no
  assistant, and the code that follows the update reconnects only when one is recorded (`VoiceInteractionManagerService`,
  Android 17). Settings still show JFC as chosen. 2 of 8 updates did this. `UpdateReceiver` now marks the service as
  changed after an update, which makes Android reconnect: a phone in that state recovered, and 16 of 16 updates then
  kept the assistant (`test/update.sh`). The swipe test had missed it, because it restarts JFC before each case.

- **A touch held the panel open for good.** Found in use on 1 January 2027: one panel stayed for 76 seconds where
  others closed after 5. A touch now starts the time again. The same touch redrew the panel under the finger,
  so the first tap on another format was lost. Both have tests.

### Readings of the specification

- **Light and dark:** Thyme has one set of colours, which are dark. They are used in both.
- **A screen over its limits** is refused whole, because one cut short could hide a second number.
- **An extension on screen** causes a question, as it does on the clipboard.
- **Sensitive text** is hidden completely. Showing the last four characters is for cards and IBANs, in CP3.
- **Formatting alone** counts as something to clean.
- **The panel closes** after 3 seconds, fading for the last half second, or later where the person has asked Android
  for more time. The author chose this on 1 January 2027, after trying 5 seconds and then 2. Where animations are
  turned off it does not fade. A touch brings it back and starts the time again. A screen reader or a keyboard stops it until the next action.
- **Settings are backed up** by Android. That setup was seen is not, as a new phone needs it again.

### Reproduction report

| | |
|---|---|
| Command | `./build.sh`, then `sh test/phone.sh` with the debug app installed and set as the assistant |
| Toolchain | As in CP1, with Android Gradle plugin 9.5.3, platform 37.0 and build tools 36.0.0 |
| Tests | 127 passed, none skipped: 95 for cleaning and 32 for the app. 29 checks of the built app passed |
| On the phone | 18 of 18 passed |
| Warnings | None. Warnings and lint findings are errors |
| Planted faults | 10 of 10 caught, in the permission, the theme, the lock screen, Undo, settings, wording and the swipe's rules |

### Author gate

Not cleared. Only the author can say: everyday use on the Pixel, use with TalkBack, and the look beside tfii.

### Not checked

- Any Android version but 17, and any phone but this one.
- The messages for screen text turned off, an app that withholds its text, and a saved setting that cannot be
  read, as seen on the phone. Their rules are covered by tests.
- Undo of a copied image or file from another app. Android may refuse it, and the panel says so if it does.

## CP3: cards, bank details, codes and emails

Done on 1 January 2027, on the same phone as CP2. Started while the author gate of CP2 was still open, at the
author's request.

### Assumptions

| Assumption | Result |
|---|---|
| Commons Validator works without the libraries it depends on | It does. Only its XML rules need them, and JFC uses none of those |
| It survives release shrinking | It does. The shrunk app cleaned a card, an IBAN and an email address on the phone |
| One time codes have a known shape | Google's SMS User Consent page gives 4 to 10 letters and digits with at least one digit. JFC takes capitals only, because small letters would match ordinary words |

### Dependency: Commons Validator 1.11.0

| Asked by the datum | Answer |
|---|---|
| What it provides | The card check digit, IBAN countries, lengths and check digits, and what counts as an email address |
| Why not the platform | The Java library has none of these |
| Maintenance and licence | Maintained by Apache, Apache 2.0. SHA-256 `b7e1dcdc60d581de82934f4600e25af9ad9366730af1704ddcbf459e4dcc85e5` |
| Security | Parses untrusted text. Input is limited to 10,000 characters first. No network |
| Size | The shrunk app went from 390,475 to 476,800 bytes, which includes the rest of CP3 |
| Cost to replace | Three classes: `CardRecogniser`, `IbanRecogniser` and `EmailRecogniser`. No library type appears outside them |

Its list of internet domain endings is fixed in each version, so an address under a newer one is not recognised.

### Readings of the specification

- **A kind found inside other text** causes a question, as a phone number does. A certain match of the whole text
  explains what is inside it, so the digits of an IBAN are not also offered as a card.
- **A sort code that could be a date** causes a question on its own. Inside a sentence it is left alone. A date is
  read with the day, the month or the year first.
- **Six digits with nothing between them** are not a sort code, because the specification asks for three pairs.
- **A card number never starts with 0.** One in ten foreign numbers dialled with `00` would pass the check digit.
- **A code that looks like a year, or is in a text over 500 characters,** causes a question, because copying it
  drops the rest. Words such as sort code, postcode and discount code do not count as a code word.
- **Sort codes and one time codes** are shown in full in the panel. Only cards and IBANs are cut to four characters.
- **A message that also holds a card number** is hidden in the panel.

### Found in use

- **A code in an email on screen was not found.** The specification allows only phone numbers from the screen, so
  JFC looked at the clipboard, which held an older number. The swipe now finds one time codes on screen too. One
  that is not certain is passed over there, or an article with a year in it would get in the way of a phone number.
- **Gmail gives a bold code as a text of its own,** apart from the words before it. A code that stands alone is now
  read together with the text just before it. That email also printed a network address, whose groups of digits
  could have counted as a second code.

### Reproduction report

| | |
|---|---|
| Command | `./build.sh`, then `sh test/phone.sh` with the debug app installed and set as the assistant |
| Toolchain | As in CP2 |
| Tests | 264 passed, none skipped: 223 for cleaning and 41 for the app. 29 checks of the built app passed |
| On the phone | 35 of 35 passed |
| Warnings | None. Warnings and lint findings are errors |
| Planted faults | 20 of 20 caught, in every new recogniser, the masking and the rules between kinds |
| Copy preview | Dots for a card, an IBAN, a sort code and a one time code. An email address is shown |

`SettingsLayoutTest` from CP2 expected exactly 9 options. The five new kinds bring 10 more, so it now expects 19,
as the author agreed on 1 January 2027.

### Author gate

Not cleared. Only the author can say that the copy preview hides sensitive results.

### Not checked

- Messages with real codes, which vary more than the invented ones.
- Copy previews made by other phone makers, and any Android version but 17.

## CP4: prices, links and the extra ways in

Done on 1 January 2027, on the same phone as CP2. Started while the author gates of CP2 and CP3 were still open, at the
author's request.

### Assumptions

| Assumption | Result |
|---|---|
| Android and desktop Java agree on decimal marks | For 2,777 of the 2,784 places and currencies both know. They differ for English in Colombia, Estonia, Georgia, Latvia, Lithuania and Ukraine, and for Romansh. Tests use none of those. JFC follows the phone |
| Every ClearURLs pattern works on Android | It does. All 1,098 compile, and on 14 links each gave the same matches on the phone as on the desktop |
| Replacing selected text works in Chrome | It does not, in Chrome 159. A test app that answered at once with no window was ignored too. It works in an ordinary Android text box |

### Copied file: ClearURLs rules

| Asked by the datum | Answer |
|---|---|
| What it provides | The tracking parameters, exceptions and redirects of 206 providers |
| Licence | LGPL 3.0, whose text is beside it in the repository and in the app |
| Integrity | An exact copy. The build checks both digests, and the check of the built app compares them again |
| Size | 106,504 bytes before compression. The shrunk app went from 476,800 to 538,424 bytes with all of CP4 |
| Security | Only data. Its patterns run on untrusted text, which is limited to 10,000 characters, a host of 253 and a name of 200 |

### Compared with ClearURLs

Its own code was run over 2,044 links made from every pattern in the file, and 2,012 came out the same. Of the other 32,
31 are on sites it blocks, where it removes everything and JFC only cleans. The last redirects to a host named `a=`.

On purpose, JFC differs in three more ways. It keeps a bare anchor, undoes only the encoding that a redirect added, and
takes a target with no scheme as `https`.

### Found on the way

- **Reading the JSON** needed a small reader, because Java has none and Android's is not available to the `cleaning`
  module. It refuses whatever the file does not use.
- **Links set to Leave alone kept their tracking,** though the specification has that removal always on. Removing
  brackets could then break the link too. Found by reading the code against the specification, and fixed.
- **What the swipe and the other ways in share** moved out of `SwipeSession` into `PanelPresenter`.

### Reproduction report

| | |
|---|---|
| Command | `./build.sh`, then `sh test/phone.sh` with the debug app installed and set as the assistant |
| Toolchain | Kotlin 2.5.0, otherwise as in CP2 |
| Tests | 375 passed, none skipped: 327 for cleaning and 48 for the app. 38 checks of the built app passed |
| On the phone | 52 of 52 passed. The shrunk app then cleaned a redirect link and a price, and showed the list of places |
| Warnings | None. Warnings and lint findings are errors |
| Planted faults | 20 of 20 caught, two of them only after their tests were strengthened |
| Fuzz run | 5,000 texts on every run. 120,000 once, with nothing found |

### Author gate

Not cleared. It needs a price copied from a real German site, and each extra way in tried once.

### Not checked

- The tile itself. What it opens is checked.
- Sharing from other apps. The request they send is checked.
- Selections in other browsers, and any Android version but 17.

## Specification and code compared

Done on 1 January 2027, in both directions. Each rule went into the specification first, then a failing test, then the
code.

| Found | Now |
|---|---|
| A failure while cleaning was never shown or logged | The panel says so, and the log names the kind of failure |
| The tile, share sheet and selection waited for focus with no limit | They go on after 1.5 seconds |
| Undo was offered though the clipboard had never been read | It is offered only once it has been |
| The notice about an unreadable setting was lost when a selection was replaced at once | It is kept until a screen has shown it |
| A setting that could not be saved looked saved | The settings say that it may be lost |
| Screen text arriving late could be used for the next swipe. Android reads it on a thread of its own, so nothing prevented it | It is dropped |
| Volume up and down both held the panel open | The phone's own buttons no longer do |
| The specification said that a clipboard that is too long is always mentioned | Only when the screen gave no result, as the code did. After a copy from the screen the notice would be untrue |

| | |
|---|---|
| Tests | 394 passed, none skipped: 330 for cleaning and 64 for the app. 38 checks of the built app passed |
| On the phone | 53 of 53 passed |
| No focus, by hand | With the notification shade open, shared text was copied after 1.5 seconds, with the notice and no Undo |
| Unreadable setting, by hand | One was planted. Replacing a selection left it in place, and the next panel gave the notice and removed it |
| Quick swipes, by hand | Four in a row each used their own screen |

**Not seen on the phone:** cleaning that fails, a disk that refuses to save, and a screen that arrives late. Only the
tests show those.

## Kotlin 2.5.0

Done on 1 January 2027, in place of 2.2.10. Versions before 2.4.20 can run code from a tampered build cache
([GHSA-r937-wjx7-w2jp](https://github.com/advisories/GHSA-r937-wjx7-w2jp)), and 2.2.10 fully supports Gradle only up
to 8.14. Kotlin 2.5.0 fully supports Gradle up to 9.8.1 and the Android plugin up to 9.4.1, so 9.9.4 and 9.5.3 are
still slightly ahead of it.

| Checked | Result |
|---|---|
| One compiler | Gradle uses 2.5.0 for both modules, in place of the 2.2.10 that the Android plugin asks for |
| Code changes needed | None. 264 tests and 29 checks of the built app pass, and 35 of 35 on the phone |
| Size of the shrunk app | 478,668 bytes, from 478,252 |
| Clean build | 9 seconds, from 8 |
| Warnings | None. One about a future Gradle version is gone |

**Known gap:** GitHub's code scanning fails on the Kotlin code, because CodeQL 2.27.7 supports only versions below
2.4.30. Its source already lists 2.5.0. Kotlin 2.4.21 would have been scanned and passes the same tests. The author
chose to stay on 2.5.0 and wait, on 1 January 2027. Until a scan passes, no open alerts does not mean none were found.

## Datum version 3

Read on 1 January 2027 from <https://github.com/punkdev-fyi/datum> at commit `4c11720`, and compared with version 2 at
`330036b`.

| Asked by version 3 | In JFC |
|---|---|
| The three hooks, tracked and turned on | There, and the same as the template's but for its history baseline, two fixes and a longer hook test |
| The hooks' checks in continuous integration, from the same scripts | There |
| Commit message rules, with no credit to a tool | Enforced by `commit-msg` and in continuous integration |
| `docs/SPECIFICATION.md` | There since the same day |
| One worktree for each piece of work | Followed from this change on. Earlier work was done in the main checkout |
| `TESTING.md` | Added with this change. Version 2 asked for it too |

The template was read at its newest commit that day. It still has two faults that are fixed here: a build that fails
without a word ends `pre-commit` before it gives a reason, and the hook tests accept any failure as a refusal. Both are
for the template's owner. JFN was noted to have them in CP1.

### Version 3.1

Read on 1 January 2027 at commit `4e84889`. It makes one change: a specification may hold an implementation detail
where a specific reason means it must, and says why. The commits and digests of the two copied files therefore stay in
the specification, with their reason.
