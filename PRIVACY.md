# Privacy

JFC handles whatever is on your screen or your clipboard when you use it, which can
be personal: a phone number, a card or a one time code.

## What it reads

- **The screen, only when you swipe.** JFC has to be your default assistant, in place
  of your current one, because that is what receives the corner swipe. It looks for
  phone numbers and one time codes, and takes no screenshot.
- **The clipboard, when you swipe or use the tile, and when you share or select text.**
  It needs it to clean what you copied, and to put it back if you press Undo. From
  Android 12 the phone may say that JFC pasted from your clipboard. Selected text that
  JFC replaces in its place is the exception: the clipboard is not read.
- **Text you share or select,** when you choose Clean with JFC.

It asks for one permission, `READ_ASSIST_STRUCTURE_SCREEN_CONTENT`, which Android
grants on install. Android 17 gives an assistant no screen text without it.

## What it does with it

- It works in memory, and lets go of the text when the panel closes.
- The result goes on the clipboard, or in place of the text you selected.
- Cards, IBANs, sort codes and one time codes are marked as sensitive, so Android
  hides them in its preview of a copy. JFC's own panel shows the last four characters
  of a card or an IBAN, and a sort code or a one time code in full.
- Text that another app marked as sensitive stays marked, and stays hidden in the
  panel, but for those same last four characters.

## What it keeps

- Only your settings. Android may back them up with the rest of your phone.
- The phone's log says what JFC did, how many results it found and how long a copy
  was. It never holds the text.

## What it does not do

- It has no internet access, so nothing is sent to anyone. Links are cleaned with rules
  inside the app, and are never opened or looked up.
- No analytics, adverts or accounts.

## What it cannot protect you from

- Other apps and keyboards that can read the clipboard once the result is on it.
- Someone looking at your screen while the panel is open.
