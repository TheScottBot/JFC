# Implementation deviations

| Rule | What is done instead | Why | Decided | Covering test |
|---|---|---|---|---|
| Datum 0.1: no git writes | Small commits straight to `main`, with worktrees where they help, each removed once merged | Trunk based work, as in tfii and JFN | The author, 1 January 2027 | `.githooks/tests/test-hooks.sh` covers the message rules |
| Specification section 1: request no permissions | Declares `READ_ASSIST_STRUCTURE_SCREEN_CONTENT` and nothing else | Android 17 gives an assistant no screen text without it. It is granted at install with no prompt. Targeting Android 16 avoids it, but the system then takes a screenshot on every swipe | The author, 1 January 2027 | Owed in CP2: the test of the built app fails on any other permission |
