# Implementation deviations

| Rule | What is done instead | Why | Decided | Covering test |
|---|---|---|---|---|
| Datum 0.1: no git writes | Small commits straight to `main`, with worktrees where they help, each removed once merged | Trunk based work, as in tfii and JFN | The author, 1 January 2027 | `.githooks/tests/test-hooks.sh` covers the message rules |
