# Security

## Reporting a vulnerability

Report it privately at
<https://github.com/TheScottBot/JFC/security/advisories/new>, or with "Report a
vulnerability" on the repository's Security tab. Please do not open a public
issue for it.

There is no release yet. Once there is, only the latest one gets fixes.

## What JFC trusts

Nothing it reads. Text from the screen, the clipboard and other apps is all
treated as untrusted:

- Text over 10,000 characters is refused, never cut short.
- The cleaning code has no access to Android, files or the network.

The app itself is not written yet. This file will cover it when it is.
