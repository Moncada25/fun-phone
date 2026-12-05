---
name: implement-plan-phase
description: Implement the next unchecked phase of a Fun Phone plan in docs/plans/, validate it and tick its boxes. Use after create-plan, once the user approved the plan.
argument-hint: "[plan path] [phase number]"
---

# Implement plan phase

1. Open the plan (the newest file in `docs/plans/` if no path was given) and take the first phase
   with unchecked boxes, or the phase the user named.
2. Run `git status --short` and note files that are not yours.
3. Implement only that phase: its contracts, files and tests. Anything else you find goes to the
   plan as a note, not into this change.
4. Validate with every row the phase lists and with `./scripts/check.sh`, which runs the guards
   and the Gradle tasks of the modules you changed. When a `funphone:*` rule or a guard fails,
   follow the document its message names; never add your own code to a baseline.
5. Tick the boxes of the phase in the plan, and record any decision that changed with its reason.
6. Report what changed, what was validated with which result, and what was not run and why.
   Commit or open a pull request only if the user asks (skills `git-commit` and
   `create-pull-request`).
