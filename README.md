![JFC: Just Fucking Copy. Phone numbers without the spaces](docs/banner.svg)

# JFC

Just Fucking Copy. Swipe in from a bottom corner on Android and the phone number
on screen lands on your clipboard, without the spaces that web forms refuse.

Android apps add spaces to phone numbers to make them readable, then keep them
when you copy. JFC takes them out, so you can paste.

**There is no release yet.** The app works on a Pixel 10 Pro with Android 17 and
is being tried out.

## How it works

1. Open a contact, or anything else showing a phone number.
2. Swipe in from a bottom corner.
3. Paste.

| JFC finds | It does |
|---|---|
| One number | Copies it clean |
| Several numbers | Asks which one |
| A number, and something copied in the last minute that needs cleaning | Offers both |
| A message with a one time code | Copies the code |
| Neither | Cleans what is already on the clipboard |

The panel shows what was copied, offers the other formats and can undo it. Settings
open from the panel or the app's icon.

With the United Kingdom as home, `+44 (0)7400 123456`, `0044 7400 123456` and
`07400 123 456` all become `07400123456`. You can choose `+44` or `0044` instead.
A foreign number always keeps its country code.

From the clipboard it cleans more kinds:

| You copied | You can paste |
|---|---|
| A card number, `4111 1111 1111 1111` | `4111111111111111` |
| An IBAN, `GB82 WEST 1234 5698 7654 32` | `GB82WEST12345698765432` |
| A sort code, `12-34-56` | `123456` |
| A message, `Your code is 123456.` | `123456` |
| An email address, `Person <person@example.com>` | `person@example.com` |
| A price, `£1,234.50` | `1234.50`, or `1234,50` where that is how prices are written |
| A link, `https://example.com/?utm_source=x` | `https://example.com/` |

Each kind has its own settings, and can be cleaned at once, asked about or left
alone. Where a text could be two things, such as a sort code that could be a date,
JFC asks. A price such as `1.234 €` is one of those: it can be a thousand or just over
one.

Links lose their tracking with the [ClearURLs](https://github.com/ClearURLs/Rules)
rules, which are built in. Referral tags stay, and nothing is looked up online.

## Without the corner swipe

These work whichever assistant you use:

| From | How |
|---|---|
| Quick Settings | Edit the tiles and add **Clean clipboard** |
| Any app's share button | Share text to **Clean with JFC** |
| Selected text | Choose **Clean with JFC** in the menu that appears. In a text box it replaces the selection |

Chrome ignores the replacement, whichever app it comes from, so text typed into a web
page there stays as it was.

## Privacy

- No internet access, no analytics, and nothing you copy is stored. Android may back up
  your settings.
- One permission, `READ_ASSIST_STRUCTURE_SCREEN_CONTENT`. Android 17 gives an
  assistant no screen text without it.
- To clean or undo a copy JFC has to read the clipboard, so from Android 12 the
  phone may say that it pasted from it. Text marked as sensitive stays hidden.
- Cards, bank details and one time codes are marked as sensitive, so Android hides
  them in its preview. JFC's own panel shows the last four characters of a card or
  an IBAN.
- JFC has to be your default assistant, in place of your current one, because that
  is what receives the corner swipe. It reads the screen only when you swipe.
- Changing assistant makes Android reset two things. **Use text from screen** has
  to be turned on, and holding the power button may need setting back to how you
  had it. Circle to Search is not affected.

JFC supports Android 10 and later. It has only been tried on Android 17.

## Working on it

You need a JDK, version 17 or later, and the Android SDK with platform 37.0 and
build tools 36.0.0. Gradle fetches everything else. This runs every check and
builds the app:

```bash
./build.sh
```

Turn the git hooks on once per clone:

```bash
git config core.hooksPath .githooks
```

They run the checks before each commit and push. They also want commit messages
written as `type(scope): summary` with a short body, and refuse attribution lines.

### With mise

[mise](https://mise.jdx.dev) is optional. It fetches the right Java and gives each job
one command. Install it with `brew install mise`, then run `mise trust` here once.

| Command | What it does |
|---|---|
| `mise run check` | Every check, then the app |
| `mise run hooks` | Turns on the git hooks |
| `mise run phone` | Puts the test version on your phone and tries every way in |
| `mise run update` | Updates the app on your phone eight times, and checks that the swipe survives |

Each task only calls a script. Gradle stays with its wrapper, and the Android SDK with
Android Studio.

### How work is done

Work follows the [engineering datum](https://github.com/punkdev-fyi/datum). A change
to what JFC does is written into the specification no later than the commit that
makes it.

| Where | What |
|---|---|
| `cleaning/` | The cleaning code. Pure Kotlin, so Android cannot creep in |
| `app/` | The swipe, the panel, settings and setup |
| `TESTING.md` | Every suite, what it covers and what only a person can check |
| `test/` | `apk.sh` checks the built app. `phone.sh` tries the swipe on a phone, `update.sh` an update |
| `docs/SPECIFICATION.md` | What JFC is. Anything it does differently is a bug |
| `docs/evaluation/` | What was tried on a real phone, and what it showed |
| `IMPLEMENTATION_DEVIATIONS.md` | Where the work departs from its specification |

Phone number rules come from Google's
[libphonenumber](https://github.com/google/libphonenumber). Checks on cards, IBANs
and email addresses come from
[Commons Validator](https://github.com/apache/commons-validator). Both are under
Apache 2.0. The colours come from the
[Thyme theme](https://github.com/punkdev-fyi/thyme-theme), release 1.1.0.

## Licence

MIT. See [LICENSE](LICENSE).
