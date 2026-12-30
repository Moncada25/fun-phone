---
name: create-pull-request
description: Open or update a Fun Phone pull request in English, following the repository template, with validation results and before/after evidence of what the change does. Use only when the user asks for a pull request.
argument-hint: "[base branch]"
---

# Create pull request

Reviewers review what the change does, not every line. The pull request must show it.

## Steps

1. Confirm the branch is not `main`, the work is committed and the user asked to push. Run
   `gh auth status` and make sure the active account owns the repository before `git push -u`.
2. Run `./scripts/check.sh` (the same checks as `.github/workflows/pr-checks.yml`) unless it
   already passed on the current commit, plus any row of AGENTS.md §6 it does not cover, such as
   instrumented tests. Record each command and its result.
3. Gather evidence for anything a user can see or hear:
   - UI: screenshots or a short recording, before and after, in light and dark when the change
     touches color. Capture from an emulator with `adb exec-out screencap -p > after.png` or
     `adb shell screenrecord`. Use only fake data: no real contacts, numbers, notes or passwords.
   - Calls: the rows of `TELECOM_REGRESSION_MATRIX.md` that you covered and the ones left for a
     device.
   - Architecture: a Mermaid diagram when the change moves a boundary between modules or layers.
4. Write the title and the body **in English** (AGENTS.md rule 12), whatever the conversation
   language:
   - Title: the Conventional Commit summary of the whole change, at most 72 characters.
   - Body: follow `.github/PULL_REQUEST_TEMPLATE.md`. Fill **What changes and why**, attach the
     evidence in **Screenshots**, tick only the checklist items you actually ran, and state in
     **AI use** what an AI assisted with.
   - In **How it was checked**, list each command and its result, what was not validated and why, and
     any manual check left.
   - No "Generated with" line.
5. Create it with `gh pr create --base main --title ... --body-file ...`, or update an existing one
   with `gh pr edit`. Report the URL.
