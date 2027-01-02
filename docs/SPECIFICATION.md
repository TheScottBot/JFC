# JFC: Just Fucking Copy, specification

Version 2, dated 1 January 2027. Replaces version 1 of the same date, which
existed only in conversation.

Section 13 holds every change since. Where it differs from anything before it, section
13 is right.

## Applying the datum

- **Datum:** [engineering datum](https://github.com/punkdev-fyi/datum) version 3.1,
  1 January 2027. Its rules apply here and are not repeated.
- **Optional modules:** none. Module A does not apply because Kotlin is memory
  safe. Module B does not apply because this is one product.
- **Beyond the datum:** the rules for reading the screen in section 4, and the
  limit on steps in section 1.
- **Identifiers:** `CP` is a phase of this document and `CD` is a decision.

### What had and had not been read

Read from source on 1 January 2027:

- JFN at commit `1fa2dc2`: application source, manifest, build files, hooks,
  continuous integration and F-Droid recipe
- the theme file and the ClearURLs rules file at the commits in section 8
- the build files and licences of the chosen libraries

Not read, and therefore Plan stage work:

- the datum's three reference repositories
- the full Android documentation pages behind section 3, which were read only as
  search extracts

Nothing in this document has been run on an Android device by its author. The
owner has confirmed by hand that, with a third party assistant selected, the
corner swipe opens that assistant and Circle to Search still works.

## 1. Purpose

Android apps add spaces to phone numbers to make them readable, then keep those
spaces when the number is copied. Strict web forms reject them, and removing them
by hand on a phone is fiddly.

JFC is an Android app that puts a clean copy on the clipboard. Swipe in from a
bottom corner, then paste.

- **MUST** take fewer steps than copying a number and removing its spaces by hand.
- **MUST NOT** affect Circle to Search or the power button.
- **MUST** request no permissions, including internet.
- **MUST** store settings only, never screen text or copied content.
- **MUST** ask when more than one reading is plausible.

Removing whitespace and link tracking is the core job and is always on.
Everything else is the user's choice.

JFC supports Android 10 and later.

## 2. What it is not

- It does not expand short links, convert currency or check that an account
  exists. Each of those needs internet.
- It does not add an entry to another app's copy menu or to the paste bubble over
  an empty text box. Android offers no way to do either.
- It is not a voice assistant. It occupies the assistant role only to receive the
  gesture.

## 3. Platform facts

Each row **MUST** be confirmed against the full page during the Plan stage.

| Fact | Consequence | Source |
|---|---|---|
| An app needs focus, or to be the current keyboard, to read the clipboard from Android 10 | Read only once the JFC window has focus | [Android 10 privacy changes](https://developer.android.com/about/versions/10/privacy/changes) |
| Android 12 and later tell the user when an app reads the clipboard | Unavoidable, so the README explains it | [Secure clipboard handling](https://developer.android.com/privacy-and-security/risks/secure-clipboard-handling) |
| A sensitive flag keeps a clip out of the copy preview | Set it on cards, bank details and one time codes | [Android 13 behaviour changes](https://developer.android.com/about/versions/13/behavior-changes-all) |
| The default assistant can receive the text of the screen being viewed | Read the number without a copy first | [Assistant content](https://developer.android.com/training/articles/assistant) |
| The user can turn off screen text for the assistant | Fall back to the clipboard and say why | [Assistant content](https://developer.android.com/training/articles/assistant) |
| Launching from a tile with a plain intent throws in apps targeting Android 14 or later | Use the pending intent form from API 34 and the older form below it | [Android 14 behaviour changes](https://developer.android.com/about/versions/14/behavior-changes-14) |
| A text selection action is told whether the text is read only, and can return a replacement | Replace in place when editable, otherwise copy | [Intent reference](https://developer.android.com/reference/android/content/Intent) |

## 4. Ways in

| Way in | Input | Output | Role |
|---|---|---|---|
| Corner swipe, as the default assistant | Screen text, then clipboard | Clipboard | Main |
| Quick Settings tile | Clipboard | Clipboard | Extra |
| Share sheet, plain text | Shared text | Clipboard | Extra |
| Text selection, read only | Selection | Clipboard | Extra |
| Text selection, editable | Selection | Replaces the selection and leaves the clipboard alone | Extra |

The extras serve anyone who keeps another assistant. All ways in **MUST** share
one cleaning path.

### 4.1 The corner swipe

| JFC finds | It does |
|---|---|
| One phone number on screen | Copies it clean, confirms briefly and closes |
| Several phone numbers on screen | Lists them, and one tap copies the chosen one |
| A phone number on screen, and a clipboard changed in the last minute that needs cleaning | Offers both |
| No phone numbers on screen | Cleans the clipboard |
| Nothing to clean | Says so and closes |

- Numbers that are the same once parsed count as one, however they are written.
- Only phone numbers are read from the screen in this version. Every other kind is
  cleaned from the clipboard.
- **MUST NOT** use a screenshot, the microphone or the lock screen.
- **MUST** discard screen text when the JFC window closes.
- If the app being viewed withholds its text, JFC **MUST** say so and clean the
  clipboard instead.

### 4.2 Input limits

Clipboard, shared and selected text is limited to 10,000 characters. Screen text
is limited to 2,000 pieces of 10,000 characters each.

## 5. What gets cleaned

| Kind | Recognised when | Checked by |
|---|---|---|
| Phone number | Valid for its country code or for the home country | libphonenumber |
| Card | Valid card number of 13 to 19 digits | Commons Validator |
| IBAN | Valid length and check digits for its country | Commons Validator |
| Email | One address, with or without a `mailto:` prefix or a display name | Commons Validator |
| Link | Starts with `http` or `https` | ClearURLs rules |
| Sort code | Three pairs of digits that cannot be a date | JFC |
| One time code | An English code word such as OTP or passcode, and exactly one candidate | JFC |
| Price | One amount with a currency symbol or code | JFC, using Java locale data |
| Plain text | Nothing else matches | JFC |

### 5.1 Phone numbers

The examples use a number reserved for fiction, to show the formats only.
libphonenumber rejects it as invalid, so section 12 says what tests use instead.

| Found | Result with the United Kingdom as home |
|---|---|
| `01632 960123` | `01632960123` |
| `+44 1632 960123` | `01632960123` |
| `+44 (0)1632 960123` | `01632960123` |
| `0044 1632 960123` | `01632960123` |

- The default is the `0` form, however the number was written.
- The `0` form applies only to home country numbers. Others use the foreign
  number setting, because dropping their country code makes a different number.
- **MUST NOT** hold dialling rules or country lists in JFC. It only removes the
  remaining punctuation and swaps `+` for `00`.
- An extension **MUST** cause a question, because no output format can hold one.
- A home style number that is not valid for the home country is treated as plain
  text, and the panel offers it with its spaces removed.

### 5.2 Prices

| Copied | United Kingdom or Ireland | Germany |
|---|---|---|
| `£1,234.50` | `1234.50` | `1234,50` |
| `1.234,50 €` | `1234.50` | `1234,50` |
| `10,50 €` | `10.50` | `10,50` |
| `1.234 €` | Ask: `1234` or `1.234` | `1234` |

- With both marks present, the last is the decimal mark.
- **MUST** ask when the locale's reading gives more decimal places than the
  currency uses. Guessing wrong there is an error of a thousand times.
- **MUST NOT** infer a locale from the currency. Ireland and Germany share the euro
  and write it differently.
- Spaces and apostrophes count as thousands separators.

### 5.3 Links

- Apply the ClearURLs tracking rules and exceptions, and unwrap its redirect links.
  None of this needs internet.
- Keep referral tags, because some people share them on purpose.
- Ignore the file's blocking rules. JFC cleans links and does not block them.
- Everything not removed **MUST** stay byte for byte, unless the link was
  unwrapped.

### 5.4 Plain text

Remove formatting, invisible characters, and leading and trailing whitespace.
Spaces between words stay.

## 6. Interface

### 6.1 Panel

A small dialogue at the bottom of the screen, showing:

- what was recognised, with before and after; cards and IBANs show only their last
  four characters
- every other format, one tap each, always including one with no spaces
- Undo, which restores the original clip and its sensitive flag
- a button for settings

| Result | Behaviour |
|---|---|
| One certain match | Copies at once, then closes after the system's recommended accessibility timeout unless touched |
| One certain match in editable text | Replaces and closes at once; Undo belongs to the host app |
| Uncertain, or the kind is set to ask first | Changes nothing until the user chooses |

### 6.2 Settings

Opened from the app icon or the panel.

| Setting | Choices, default first |
|---|---|
| Phone format | `0`, `+` or `00` |
| Home country | From the phone, or any that libphonenumber supports |
| Foreign numbers, when `0` is chosen | `+` or `00` |
| Card | Digits only, or groups of four |
| IBAN | No spaces, or groups of four |
| Sort code | Six digits, or pairs joined by hyphens |
| Link | Keep the text around it, or link only |
| One time code | Code only, or whole message |
| Email | Address only, or keep the display name |
| Price locale | From the phone, or pick one |
| Price decimal mark | Match the locale, always a full stop, or always a comma |
| Currency symbol | Remove, or keep |
| Brackets in plain text | Keep, or remove |
| Smart quotes | Keep, or straighten |
| Line breaks | Keep, or join |
| Panel | Closes by itself, or stays open |

- Every kind also offers Clean automatically (the default), Ask first, or Leave
  alone. Leave alone still gets the core cleaning.
- Each choice shows a live example.
- A format tapped in the panel changes that copy only, never the default.
- Reset restores every default, after confirming.
- An unreadable saved setting returns to its default, with a visible notice and a
  log entry.

### 6.3 First run

Opening JFC for the first time explains the corner swipe and links to the two
system settings it needs: the default assistant, and the swipe itself. It **MUST**
say plainly that JFC replaces the current assistant, and that it sees the screen
only when the user swipes.

### 6.4 Look

The icon, panel and settings use the Thyme theme in both light and dark mode.

| Use | Token |
|---|---|
| Background | `panel_fill` |
| Cleaned text and headings | `primary_text` |
| Settings descriptions | `secondary_text` |
| Original text and labels | `dim_text` |
| Dividers | `divider_colour` |
| Selected format | `selection_fill` and `selection_text`, with a tick |
| Border and keyboard focus | `outline_colour` |

Type is Android's own, so it follows the user's text size. The panel has to be
readable one handed and outdoors, so every text pairing **MUST** meet WCAG AA
contrast.

## 7. Design

Two Gradle modules, so the compiler keeps Android out of the logic:

- `cleaning`: pure Kotlin and the libraries in section 8
- `app`: assistant, tile, activities, settings storage and clipboard

```kotlin
interface Recogniser {
    val kind: ContentKind
    val options: List<CleaningOption>

    fun recognise(
        capturedText: NormalisedText,
        preferences: CleaningPreferences,
    ): List<Recognition>
}

data class Recognition(
    val kind: ContentKind,
    val forms: List<CleanedForm>, // The user's default comes first.
    val isCertain: Boolean,
    val isSensitive: Boolean,
)
```

| Part | Sole responsibility |
|---|---|
| `NormalisedText` | Length limit, invisible characters and unusual spaces |
| `SeparatorRemover` | Removing spaces and punctuation, for every kind |
| One `Recogniser` per kind | Recognising, formatting and declaring its options |
| `TextCleaner` | Turning all matches into one outcome: apply, ask, or nothing to clean |
| `TrackingRules` | Reading and applying the ClearURLs file |
| `TextSource` | Supplying text and the kinds it accepts, one per way in |
| `TextDestination` | Delivering the result to the clipboard or the selection |

- The screen is a `TextSource` like any other. It accepts phone numbers only, and
  widening that **MUST NOT** need a change to `TextCleaner`.
- The outcome **MUST NOT** depend on the order of recognisers.
- The panel and settings screen **MUST** build themselves from the recognisers. A
  new kind takes one class and one registration.
- All recognisers **MUST** share one table driven test harness.
- Library types **MUST NOT** appear outside the recogniser that uses them.
- A phone number inside longer copied text is a match but not a certain one, so it
  causes a question.

Assistant services stay bound while JFC holds the role. The always running part
**MUST** do nothing until the user swipes.

## 8. Dependencies and copied files

| What | Version | Licence |
|---|---|---|
| [libphonenumber](https://github.com/google/libphonenumber) | `v9.0.46` | Apache 2.0 |
| [Commons Validator](https://github.com/apache/commons-validator) | `1.11.0` | Apache 2.0 |
| [ClearURLs rules](https://github.com/ClearURLs/Rules), `data.min.json` | commit `0024e1640fb7fe28be7309963685946e37e575dc` | LGPL 3.0 |
| [Thyme theme](https://github.com/punkdev-fyi/thyme-theme), `thyme.json` | release `v1.1.0` | MIT |

SHA-256 digests:

```text
a5caba925ac314621c6f007bed3c9192bb20e225cec30571ab4a557e90683da1  data.min.json
b4044e0fa40fe2f25b95ebe333184c0ca1eed330245d2274e7a6b066668918ad  thyme.json
```

- Both files are exact copies, and continuous integration checks their digests.
- ClearURLs ships with its own licence beside it. JFC itself is MIT.
- Android colours are generated from `thyme.json`, never typed in.
- Commons Validator brings four older Apache libraries. If it cannot work without
  them, raise swapping its IBAN check for
  [jbanking](https://github.com/marcwrobel/jbanking), which has no runtime
  dependencies.
- The Plan stage records the remaining dependency facts the datum asks for.

## 9. What changes from JFN

**Keep:** the build, hooks, continuous integration, F-Droid recipe and minimum
Android version.

**Change:**

- App ID `fyi.punkdev.jfc`, its own signing key, and a fresh hook history baseline.
- The test of the built app fails on any requested permission.
- JFN uses the implicit `it` parameter and short names. The datum wins.
- JFN turns off a backup lint check because it stores nothing. JFC stores settings,
  so that reason no longer holds.
- JFN writes its error messages and theme colours by hand. JFC uses string
  resources and generated colours.
- Add the datum's prose scan and the documents JFN lacks.

`SECURITY.md` and `PRIVACY.md` are both required, because JFC reads untrusted
text that may hold personal data.

## 10. Decisions

| | Settled as | Why |
|---|---|---|
| **CD1** | libphonenumber for phone numbers | Maintained, and home grown rules go wrong abroad |
| **CD2** | English only for one time codes in this version | More languages raise the risk of wrong matches |
| **CD3** | Brackets are a setting, kept by default | Some brackets are content |
| **CD4** | Commons Validator for cards, IBANs and emails | One maintained library covers all three |
| **CD5** | ClearURLs rules, bundled unmodified | Maintained, and works offline |
| **CD6** | The corner swipe is the main way in | See below |

None are open.

**Rejected for CD6:**

| Route | Why not |
|---|---|
| Entry in the Contacts copy menu | Android has no way to add one |
| Entry in the paste bubble | Android offers it only when text is selected |
| Tile as the main way in | More effort than deleting a space |
| Accessibility service | Far more access than the job needs |
| JFC as a keyboard | Still an extra step, with a worrying system warning |
| Plugin for another keyboard | Means giving up Gboard |
| Row on the contact card | Needs contact permissions that Android is restricting |
| Tapping the back of the phone | Does not suit a case and grip |

## 11. Phases

### CP0: prove the corner swipe

- **Work:** a throwaway assistant that reads the screen and copies one clean phone
  number.
- **Excluded:** settings, theme, panel and every other kind, because none of it
  matters if this fails.
- **Assumptions to verify:** Contacts shares its text with an assistant; the
  assistant window can read the clipboard; Android accepts an assistant with no
  voice features; no permission has to be requested.
- **Tests first:** one number, several, duplicates and none, from invented screen
  text.
- **Done when:** the tests pass. **Author gate:** 20 swipes in a row on a contact
  paste clean on the author's Pixel, and Circle to Search and the power button
  behave as before.

If Contacts withholds its text, stop and raise it. Copying first and then swiping
would still work, but fails the limit on steps in section 1.

CP0 code is discarded. Its findings are recorded and kept.

### CP1: cleaning core and phone numbers

- **Work:** the `cleaning` module, `TextCleaner`, phone numbers and plain text, with
  their options.
- **Excluded:** Android code, so the logic is proven alone.
- **Assumptions to verify:** the size libphonenumber adds; that the Java version
  matches the Python port used to check the examples in this document.
- **Tests first:** every format and option, a bracketed `0`, extensions, foreign
  numbers, a number invalid at home, a number inside a sentence, oversized input.
- **Done when:** the tests pass and a planted Android import fails the build.

### CP2: the app

- **Work:** the corner swipe, panel, Undo, settings, first run and Thyme.
- **Excluded:** other kinds and the extra ways in, so the main route is proven with
  known behaviour.
- **Assumptions to verify:** library resources survive release shrinking; the panel
  and keyboard do not collide.
- **Tests first:** every row of the table in 4.1, source and destination doubles,
  Undo, settings after a restart, options from an invented recogniser appearing with
  no screen changes, generated colours, contrast, no permissions.
- **Done when:** the checks pass. **Author gate:** everyday use on the author's
  Pixel, use with TalkBack, and the look judged beside tfii.

### CP3: cards, bank details, codes and emails

- **Work:** those recognisers, their options and the sensitive flag.
- **Excluded:** checking whether an account exists, which needs internet.
- **Assumptions to verify:** Commons Validator without its older dependencies; how
  real one time code messages are laid out.
- **Tests first:** failed checksums, a sort code that could be a date, two candidate
  codes, cards against phone numbers.
- **Done when:** the checks pass. **Author gate:** the copy preview hides sensitive
  results.

### CP4: prices, links and the extra ways in

- **Work:** price and link recognisers, the ClearURLs reader, the tile, share sheet
  and text selection.
- **Excluded:** currency conversion and short link expansion, which need internet.
- **Assumptions to verify:** Android and desktop Java agree on decimal marks; every
  ClearURLs pattern works on Android; replacing selected text works in Chrome.
- **Tests first:** the price table in 5.2, yen, a currency with three decimal
  places, encoded links, fragments, redirects, links inside text.
- **Done when:** the checks pass. **Author gate:** a price copied from a real German
  site, and each extra way in tried once.

### CP5: release

- **Work:** required documents, store listing and F-Droid recipe.
- **Excluded:** new behaviour.
- **Assumptions to verify:** F-Droid accepts the libraries, the bundled rules and
  the two module build.
- **Tests first:** the prose scan fails on a planted violation.
- **Done when:** continuous integration and the F-Droid build pass. **Author gate:**
  the signed release installed and used.

## 12. Fixtures

Valid phone numbers in tests come from libphonenumber's own examples. Numbers
reserved for fiction, such as the one in section 5.1, serve as invalid ones.

## 13. Changes since version 2

### 13.1 How to read this section

- Sections 1 to 12 stay as they were written. An addition names what it replaces. Where
  one differs without saying so, the addition still wins, and a later addition wins over
  an earlier one.
- The opening's "What had and had not been read" and the appendix describe version 2 on
  the day it was written. What has been tried on a phone since is in the
  [evaluation record](evaluation/ACTUAL_CONTRACT_EVALUATION.md).
- The library versions in section 8 and the code in section 7 are implementation
  details, so they are no longer part of the contract. The rules in both sections
  still are.
- The versions and digests of the two copied files in section 8 stay part of it, and are
  kept up to date there, so that they are written down once. They
  decide which links are cleaned and which colours are shown, and they prove that the
  copies are exact.

All additions are dated 1 January 2027.

JFC has been tried on Android 17 only. Android 10 to 16 are supported as section 1 says,
and a fault on any of them is a bug.

| Phase | State |
|---|---|
| CP0, CP1 | Built |
| CP2, CP3, CP4 | Built. Their author gates are open |
| CP5 | Not built. What only it describes is not yet expected of the software |

### 13.2 Permission and assistant

Replaces "request no permissions" and "must not affect the power button" in section 1,
and "fails on any requested permission" in section 9.

- JFC requests one permission, `READ_ASSIST_STRUCTURE_SCREEN_CONTENT`, and **MUST
  NOT** request another. Without it Android 17 gives an assistant no screen text.
  It is granted on install, with no prompt.
- The test of the built app fails on any other permission.
- Android resets two things when the assistant changes: whether the assistant may use
  text from the screen, and what holding the power button does. JFC cannot prevent
  that, so setup says so and opens both settings. JFC itself never changes what the
  power button does.
- Android can forget the running assistant during an update. JFC **MUST** make it
  reconnect after every update of itself.

### 13.3 What is read from the screen

Replaces "only phone numbers are read from the screen" in section 4.1, and "it
accepts phone numbers only" in section 7.

| JFC finds | It does |
|---|---|
| One phone number or one time code on screen | Copies it clean, confirms briefly and closes |
| Several results, of either kind | Lists them, and one tap copies the chosen one |
| A result on screen, and a clipboard changed in the last minute that needs cleaning | Offers both, unless they give the same result |
| Neither on screen | Cleans the clipboard |

- No other kind is looked for on the screen.
- With two apps side by side, only the one in use is read.
- The clipboard is read on every swipe, even when the screen has a result. That is how a
  recent copy can be offered, and how Undo can put the original back.
- A code that stands alone is read together with the text just before it. Emails often
  print a code in bold, which makes it a text of its own.
- A code on screen that is not certain is passed over, where the clipboard would cause
  a question. Otherwise it would get in the way of a phone number.
- Results of one kind that would copy the same text are one result, wherever they were
  found.
- A phone number inside other text on screen is certain. An extension still causes a
  question.
- A screen over a limit in section 4.2 is refused whole, because one cut short could
  hide a second result. JFC then cleans the clipboard.
- The panel says why when it used the clipboard because the app withheld its text,
  the user has turned screen text off, or the screen is over a limit.
- It says that the clipboard is too long only when there is no result from the screen.
  Otherwise the clipboard is not what was asked for, and the result has replaced it.
- It always says when the clipboard could not be read.
- An app that sends nothing within 1.5 seconds counts as withholding its text.
- Screen text that was read before the panel last closed belongs to an earlier swipe. It
  is dropped if it arrives late, and never used for a later swipe.

### 13.4 What gets cleaned

Adds to section 5. Replaces "that cannot be a date" in its table, and the removal of every
invisible character in section 5.4.

**Every kind**

- A kind found inside longer text on the clipboard is not certain. The whole text,
  trimmed and with its links cleaned, is offered beside it.
- Once the whole text is certain to be one thing, other kinds found inside it are
  dropped. The digits of an IBAN are not offered as a card.
- Formatting alone counts as something to clean.
- A clipboard that holds several texts is cleaned as one, with a line break between them.
  One that holds a file or an image has nothing to clean.
- Some apps copy a link as a web address and not as text. One that starts with `http` or
  `https` is cleaned like any other link, and the result is copied as text.
- Text that is already clean still offers its other formats.

**Phone numbers**

- A home number is one with the home country's calling code. Jersey numbers get the
  `0` form when the United Kingdom is home.
- The home country comes from the SIM card, or else from the phone's language.

**Cards and IBANs**

- A card may be from any network. One that starts with 0 is not a card, because one in
  ten foreign numbers dialled with `00` would pass the check digit.
- Among other text, a card counts only in the groups that cards are printed in, or
  with no spaces.
- An IBAN may be written in small letters. The result is in capitals.

**Sort codes**

- The pairs are separated by spaces or by hyphens, not a mix. Six digits with no
  separator are not a sort code.
- One that could be a date, with the day, the month or the year first, causes a question
  on its own. Inside other text it is left alone.

**One time codes**

- A code is 4 to 10 capitals and digits with at least one digit, or two groups of three
  digits.
- The code words are code, passcode, PIN, OTP and one time password. Sort code,
  postcode, discount code and similar phrases do not count.
- Prices, dates, links, phone numbers, network addresses and the last digits of a card
  are not candidates.
- One that looks like a year, or is in a text over 500 characters, is not certain.

**Emails**

- Two different addresses are not a match.
- The rest of a `mailto:` link, such as its subject, is dropped.

**Plain text**

- Removing brackets removes the marks and keeps what they hold.
- Invisible characters stay where they change what is seen, as in Persian, Hindi and
  compound emoji.

**Links**

Adds to section 5.3.

- Applying the rules repeats until nothing is left to remove, so the target of a
  redirect is cleaned too. So that no link can hold JFC up, it stops after 50 steps, and
  undoes at most five encodings beyond the one the redirect added.
- A tracking name over 200 characters stays, and so does a link whose site name is over
  253, which is longer than any site can have.
- A redirect is unwrapped only to another web link. The encoding the redirect added is
  undone, and any that belongs to the target stays.
- A name alone after the hash is a place on the page, so it stays.
- JFC adds rules of its own for tracking that the ClearURLs rules do not know yet. They
  are kept in a separate file, so the ClearURLs copy stays exact, and they only ever
  remove what is listed here. Everything else about a link is treated as above.

| Site | Also removed | Kept, as an example |
|---|---|---|
| Spotify | `sci`, `pi`, `dlsi`, `sp_cid` | `t`, the place to start playing from, and `pt`, an invitation to a playlist |
| X and Twitter, on a link to a post | Everything after the question mark | The address of the post, which is all it needs |
| Instagram | `igsi`, `stkn`, `srtk`, `mdxt`, `ndid`, `ig_rid`, `dlrf`, `psln`, `cplk`, `rpxt`, `obrf`, `xtok`, `exln`, `vrfl`, `click_source` | `img_index`, the picture to show |
| Threads | `xmt`, `igshid`, `stkn` | |
| TikTok | `is_from_webapp`, `sender_device`, `web_id`, `sec_uid`, `sec_user_id`, `share_app_id`, `share_author_id`, `share_item_id`, `share_link_id`, `share_region`, `social_share_type`, `ug_btm`, `trackParams`, `tt_from`, `embed_source`, `enter_method`, `refer`, `referer_url`, `referer_video_id` | `lang` |
| LinkedIn | `rcm`, `midToken`, `midSig`, `trkEmail`, `original_referer` | |
| SoundCloud | `si` | `in`, the playlist it is played from |
| Reddit | `ref` | `context`, how much of a conversation to show |
| Snapchat | `share_id` | `locale` |
| eBay | `ssspo`, `sssrc`, `ssuid`, `itmmeta`, `itmprp`, `amdata`, and, where there is no `campid`, `mkcid`, `mkevt` and `mkrid` | `var`, the colour or size, and `campid`, which is a referral |
| Etsy | `ref` | `variation0`, the colour or size |
| Temu | `from_share`, `refer_source`, and every name that starts with `refer_page_`, `refer_share_`, `_oak_` or `_x_` | `goods_id` and `sku_id` |
| AliExpress | `pdp_npi`, `pvid`, `algo_exp_id`, `curPageLogUid`, `utparam`, `utparam-url` | Names that start with `aff_`, which are referrals |
| Apple Music | `itsct`, `itscg` | `i`, the song, and `at`, which is a referral |
| Netflix | `trkid` | |
| Google Maps | `g_ep`, `g_st` | |
| BBC | `xtor`, `ocid`, `ns_campaign`, `ns_fee`, `ns_linkname`, `ns_mchannel`, `ns_source`, and every name that starts with `at_` | |

- A rule covers a site and every site under it, in each country the site has an address of
  its own.
- X changes the name of its tracking from one share to the next, so a list of names would
  always be behind.
- A name is listed only where a published list or report says that it is tracking.

- With several links in one text, all are cleaned. Link only gives each once, one per
  line.
- The plain text settings apply to the text around a link, and never to the link.
- Leave alone skips only the choice of what to copy. Removing tracking is always on, as
  section 1 says, so the link is still cleaned and the text around it stays.
- Punctuation that ends the sentence is not part of a link, and neither is a closing
  bracket that was opened before it.
- A link explains nothing about the text around it. A phone number beside one still
  causes a question. A one time code message that also holds a link is still a code.

**Prices**

Adds to section 5.2.

- The currency can be before or after the amount: a symbol, a symbol with letters such
  as US$, a three letter code, or the letters the chosen place uses, such as kr.
- A code before a whole number can be words, as in TOP 10, so it asks. Among other text
  it is passed over.
- Two amounts in one text are not a price, because neither can be chosen for
  the user.
- A price among other text causes a question, as a phone number does.
- When JFC asks, it offers only the readings the digits allow. `0,999` cannot be 999.
- A minus sign is kept. A dash in place of the cents, as in `12,- €`, goes.
- The panel offers both decimal marks, each with and without the currency.
- The price locale is a list of places, each with a language, because some places write
  prices differently in each of their languages.

### 13.5 Panel

Replaces "then closes after the system's recommended accessibility timeout unless
touched" in section 6.1.

- The panel closes by itself after 3 seconds, and fades for the last half second of
  that. Where the user has asked Android for more time, it stays for that long.
- A touch brings it back and starts the time again.
- A screen reader or a keyboard holds it open until the next action. So do a question,
  and the setting that keeps it open.
- The phone's own buttons, such as volume, are not a keyboard. They leave the time as it
  is.
- Where animations are turned off it does not fade.
- Pressing outside the panel closes it.
- From Android 13 the panel sits 112 dp above the bottom, clear of Android's own preview
  of a copy.
- From one and a half times the usual text size, its buttons are stacked.
- If Android refuses to put the original clip back, the panel says so and keeps the
  cleaned copy.

### 13.6 Sensitive text

Adds to section 6.1.

- Cards, IBANs, sort codes and one time codes are marked as sensitive when copied.
- Cards and IBANs show their last four characters. Sort codes and one time codes show in
  full, because their reader needs to check them.
- Text that another app marked as sensitive stays marked and is hidden completely. A
  card or an IBAN still shows its last four characters.
- A copied text offered whole is as sensitive as what was found inside it. It is hidden
  if that includes a card or an IBAN.

### 13.7 Settings, first run and look

Adds to sections 6.2, 6.3 and 6.4. Replaces "two system settings" in section 6.3, and "each
choice shows a live example" in section 6.2 for the panel setting, which has nothing to
show one of.

- Android may back up the settings. That setup was seen is not backed up, because a new
  phone needs it again.
- A saved choice that the phone no longer offers, such as a place that an update of
  Android removed, counts as unreadable.
- The notice about an unreadable setting is kept until the panel or the settings have
  shown it. A selection replaced at once shows no panel, so it leaves the notice for later.
- If a change or a reset cannot be saved, the settings say so, and that the change may be
  lost. They never say that a reset is done when it is not.
- Setup covers four settings: the assistant, text from the screen, the
  swipe, and the power button.
- The theme file comes from the Thyme theme's own repository, in place of tfii. Section 8
  names the release. Every colour and size is the same as before.
- Thyme has one set of colours, which are dark. They are used in both light and dark
  mode.

### 13.8 The extra ways in

Adds to section 4. Replaces "replaces the selection" in its table where the other app does
not take the answer.

- The tile, the share sheet and text selection show the same panel as the corner swipe,
  over the app being used. The same settings, closing time and Undo apply.
- The tile cleans the clipboard only, whatever is on the screen. From the lock screen it
  waits until the phone is unlocked.
- Shared text, and selected text that cannot be edited, is copied even when it is clean
  already, because it is not on the clipboard yet.
- Selected text that can be edited and is unclear shows the panel, and one tap puts the
  choice in its place. Clean text stays as it is, and the panel says so.
- Whether the selection changes is up to the app it is in. Chrome asks for the cleaned text
  and then ignores it, whichever app gives it, so text in a web page stays as it was. JFC
  cannot tell that this happened.
- An app that shares no text, such as one sharing a file, gets a message saying so.
- Other apps see "Clean with JFC", and Quick Settings shows "Clean clipboard".
- No other app can make JFC change the clipboard without handing it the text.
- The panel closes when its app goes out of sight.

### 13.9 When something goes wrong

Adds to sections 4 and 6.1.

- If cleaning fails, the panel says that JFC could not clean the text. Nothing is copied
  or replaced, and the clipboard stays as it was. The log names the kind of failure and
  never holds the text.
- Every way in waits at most 1.5 seconds for its window to get focus, which Android asks
  for before it lets the clipboard be read. After that it goes on without the clipboard,
  and the panel says that the clipboard could not be read. Replacing a selection does not
  need the clipboard, so it goes on without saying so.
- The log holds actions, counts, lengths and the names of settings. It **MUST NOT** hold
  anything that was read or copied.
- Undo is offered only once the clipboard has been read, because there is nothing to put
  back before that.

## Appendix: checked and not checked

| Claim | Status |
|---|---|
| Phone number formats, including the bracketed `0` and a number invalid at home | Run through the Python port of libphonenumber, 9.0.46, with a real number that is not recorded here |
| Decimal marks for the United Kingdom, Ireland and Germany | Run on desktop Java 21 |
| All 1,098 ClearURLs patterns tried compile | Run on desktop Java 21 |
| Corner swipe and Circle to Search work together | Confirmed by the author on their own phone with a third party assistant |
| Everything JFC itself would do on Android | Not checked; CP0 |
