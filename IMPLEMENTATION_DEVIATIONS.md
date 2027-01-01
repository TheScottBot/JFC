# Implementation deviations

| Rule | What is done instead | Why | Decided | Covering test |
|---|---|---|---|---|
| Datum 0.1: no git writes | Small commits straight to `main`, with worktrees where they help, each removed once merged | Trunk based work, as in tfii and JFN | The author, 1 January 2027 | `.githooks/tests/test-hooks.sh` covers the message rules |
| Specification section 1: request no permissions | Declares `READ_ASSIST_STRUCTURE_SCREEN_CONTENT` and nothing else | Android 17 gives an assistant no screen text without it. It is granted at install with no prompt. Targeting Android 16 avoids it, but the system then takes a screenshot on every swipe | The author, 1 January 2027 | `test/apk.sh` fails on any other permission |
| Datum 0.4: an earlier phase's test is not modified | `TextCleanerTest` from CP1 calls the cleaner through a `TextSource`, and compares results without the new `original` field | Section 7 asks for `TextSource`, which CP1 left out. No assertion was removed or loosened, and `CornerSwipeTest` checks the new field | Not decided: raised with the author in CP2 | `TextCleanerTest`, `CornerSwipeTest` |
