# JFC

Just Fucking Copy. Swipe in from a bottom corner on Android and the phone number
on screen lands on your clipboard, without the spaces that web forms refuse.

Android apps add spaces to phone numbers to make them readable, then keep them
when you copy. JFC takes them out, so you can paste.

**There is no app to install yet.** The swipe has been proven on a Pixel 10 Pro
with Android 17, and the cleaning code is written and tested. The app around them
comes next.

## How it will work

1. Open a contact, or anything else showing a phone number.
2. Swipe in from a bottom corner.
3. Paste.

| JFC finds | It does |
|---|---|
| One number | Copies it clean |
| Several numbers | Asks which one |
| No number | Cleans what is already on the clipboard |

With the United Kingdom as home, `+44 (0)7400 123456`, `0044 7400 123456` and
`07400 123 456` all become `07400123456`. You can choose `+44` or `0044` instead.
A foreign number always keeps its country code.

Cards, bank details, one time codes, emails, prices and links are planned.

## Privacy

- No internet access, no analytics, and nothing you copy is stored.
- One permission, `READ_ASSIST_STRUCTURE_SCREEN_CONTENT`. Android 17 gives an
  assistant no screen text without it.
- JFC has to be your default assistant, in place of your current one, because that
  is what receives the corner swipe. It reads the screen only when you swipe.
- Changing assistant makes Android reset two things. **Use text from screen** has
  to be turned on, and holding the power button may need setting back to how you
  had it. Circle to Search is not affected.

JFC will support Android 10 and later.

## Working on it

You need a JDK, version 17 or later. Gradle fetches everything else. This runs
every check:

```bash
./build.sh
```

Turn the git hooks on once per clone:

```bash
git config core.hooksPath .githooks
```

They run the checks before each commit and push. They also want commit messages
written as `type(scope): summary` with a short body, and refuse attribution lines.

| Where | What |
|---|---|
| `cleaning/` | The cleaning code. Pure Kotlin, so Android cannot creep in |
| `docs/evaluation/` | What was tried on a real phone, and what it showed |
| `IMPLEMENTATION_DEVIATIONS.md` | Where the work departs from its specification |

Phone number rules come from Google's
[libphonenumber](https://github.com/google/libphonenumber), under Apache 2.0.

## Licence

MIT. See [LICENSE](LICENSE).
