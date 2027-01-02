![JFC: Just Fucking Copy. Phone numbers without the spaces](docs/banner.svg)

# JFC

Just Fucking Copy. Swipe in from a bottom corner on Android and the phone number
on screen lands on your clipboard, without the spaces that web forms refuse.

<p align="center">
<img src="docs/images/jfc-demo.gif" width="400" alt="A contact shows the number +44 7700 900123, with spaces. A swipe in from the bottom corner opens JFC's panel, which says it copied 07700900123. The number is then pasted into a booking form, which accepts it.">
</p>

<p align="center"><em>A demonstration with an invented contact. The panel is drawn by JFC's own code; the
phone, the contact, the swipe and the form around it are drawn too. JFC passes over
numbers like this one, which are kept for drama, so the panel is given it.</em></p>

**There is no release yet.** JFC supports Android 10 and later, but has only been
tried on a Pixel 10 Pro with Android 17.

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

With the United Kingdom as home, `+44 (0)7400 123456` becomes `07400123456`. You can
choose `+44` or `0044` instead. A foreign number always keeps its country code.

From the clipboard it cleans more than numbers:

| You copied | You can paste |
|---|---|
| A card number, `4111 1111 1111 1111` | `4111111111111111` |
| A price, `£1,234.50` | `1234.50` |
| A link, `https://example.com/?utm_source=x` | `https://example.com/` |

IBANs, sort codes, email addresses and plain text work too. JFC asks where a text
could be two things, and each kind has its own settings.
[The specification](docs/SPECIFICATION.md#5-what-gets-cleaned) has every kind and rule.

## Without the corner swipe

These work whichever assistant you use:

| From | How |
|---|---|
| Quick Settings | Edit the tiles and add **Clean clipboard** |
| Any app's share button | Share text to **Clean with JFC** |
| Selected text | Choose **Clean with JFC** in the menu that appears. In a text box it replaces the selection, except in Chrome, which ignores the answer |

## Before you install it

- **It has to be your default assistant**, in place of your current one, because that
  is what receives the corner swipe. It reads the screen only when you swipe.
- **Changing assistant makes Android reset two things.** Use text from screen has to
  be turned on, and holding the power button may need setting back to how you had it.
  Setup opens both settings. Circle to Search is not affected.
- **No internet access**, and nothing you copy is stored.
- **Android may say that JFC pasted from your clipboard.** It has to read the clipboard
  to clean it, and to undo a copy.

[PRIVACY.md](PRIVACY.md) has the rest.

## More

| | |
|---|---|
| [docs/SPECIFICATION.md](docs/SPECIFICATION.md) | What JFC is. Anything it does differently is a bug |
| [PRIVACY.md](PRIVACY.md) | What it reads, keeps and hides |
| [SECURITY.md](SECURITY.md) | What it trusts, and how to report a problem |
| [TESTING.md](TESTING.md) | The tools you need, every suite, and where things are |
| [IMPLEMENTATION_DEVIATIONS.md](IMPLEMENTATION_DEVIATIONS.md) | Where the work departs from the specification |

## Working on it

This runs every check and builds the app:

```bash
./build.sh
```

Turn the git hooks on once per clone. They run the checks before each commit and push,
and hold commit messages to `type(scope): summary` with a short body:

```bash
git config core.hooksPath .githooks
```

With [mise](https://mise.jdx.dev), run `mise trust` once, then `mise tasks` lists a
command for each job: `check`, `hooks`, `phone`, `update` and `demo`.

## Credits

Phone number rules come from Google's
[libphonenumber](https://github.com/google/libphonenumber), and checks on cards, IBANs
and email addresses from
[Commons Validator](https://github.com/apache/commons-validator), both under Apache 2.0.
Links are cleaned with the [ClearURLs](https://github.com/ClearURLs/Rules) rules, under
LGPL 3.0, and a few of JFC's own. The colours are the
[Thyme theme](https://github.com/punkdev-fyi/thyme-theme), release 1.1.0.

## Licence

MIT. See [LICENSE](LICENSE).
