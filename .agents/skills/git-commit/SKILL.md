---
name: git-commit
description: Commit Fun Phone changes with a Conventional Commit message, the maintainer's personal identity and no agent trailers. Use only when the user asks you to commit.
argument-hint: "[what to commit]"
---

# Git commit

AGENTS.md rule 1: commit only when the user asks for it. The Claude Code hook asks for confirmation
before every `git commit`.

## Steps

1. Run `git status --short` and `git diff --stat`. Stage only the files of this change: never files
   the user changed for something else, secrets, `build/` output or unexpected Room schemas.
2. Check the identity. Commits to `Moncada25/fun-phone` use the maintainer's personal GitHub noreply
   email, not a work address: read `git config user.email` and ask if it does not end in
   `@users.noreply.github.com`.
3. Write the message:
   - Subject: `<type>(<scope>): <imperative summary>`, at most 72 characters, in English, no final
     period.
   - Types: `feat`, `fix`, `refactor`, `perf`, `test`, `docs`, `build`, `ci`, `chore`.
   - Scope: the feature or area, such as `dialer`, `notes`, `vault`, `settings`, `ui`, `db`,
     `telecom`, `release`, `agents` or `lint`. Leave it out when the change is repository-wide.
   - Body: why the change exists and what it changes, wrapped at 72 characters. Name what was not
     validated.
   - No `Co-Authored-By` trailer for agents and no "Generated with" line.
4. One commit per logical change. When the user asks for one commit per phase or per step, split
   the staging accordingly.
5. Never use `--no-verify`, `--amend` on pushed commits or a force push. Push only if the user asks,
   after `gh auth status` confirms the active account owns the repository.
