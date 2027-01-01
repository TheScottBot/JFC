# Security

## Reporting a vulnerability

Report it privately at
<https://github.com/punkdev-fyi/JFC/security/advisories/new>, or with "Report a
vulnerability" on the repository's Security tab. Please do not open a public
issue for it.

There is no release yet. Once there is, only the latest one gets fixes.

## What JFC trusts

Nothing it reads. Text from the screen, the clipboard and other apps is all
treated as untrusted:

- Text over 10,000 characters is refused, never cut short. So is a screen with more
  than 2,000 pieces of text.
- The cleaning code has no access to Android, files or the network.

## What the app does

- It requests one permission, for screen text. It has no internet access. A check
  on the built app fails on any other permission.
- It reads the screen only on a corner swipe, looks only for phone numbers and one
  time codes, and lets go of the text when the panel closes. It asks for no screenshot
  and does not run from the lock screen.
- Links are cleaned with rules inside the app. No link is opened or looked up.
- It reads the clipboard on every corner swipe, even when the screen has a result, so that
  a recent copy can be offered and Undo can put it back. The tile reads it to clean it.
  Shared text and selected text that cannot be edited read it for Undo alone. Replacing a
  selection never reads it. Nothing else does.
- Only settings are stored, and Android may back them up. Screen text and copied
  text are never stored.
- The log holds actions, counts, lengths and the names of settings, never text.
- Only Android can start its services.
- Any app can hand it text to clean, by sharing it or from a selection. JFC shows its
  panel over that app and puts the result on the clipboard, or hands it back where the
  selection can be edited. It never hands over what was on the clipboard, and no other
  app can have the clipboard cleaned.
- Text that another app marked as sensitive stays hidden in the panel, but for the last
  four characters of a card or an IBAN. It stays marked when copied or put back.
- Cards, IBANs, sort codes and one time codes are marked as sensitive when copied.
  The panel shows the last four characters of a card or an IBAN, and a sort code or
  a one time code in full.
