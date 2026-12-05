---
name: create-rule
description: Turn one Fun Phone convention into a deterministic rule (a funphone ktlint rule, a scripts/ guard or an agent hook) that fails in seconds and names its document. Use right after the user corrects you on a convention, or when they describe one to enforce. When no rule can check it exactly, write a minimal doc that says why.
argument-hint: "[convention]"
---

# Create rule

A convention written only in prose holds when an agent loads it, reads it the way the maintainer
does and a reviewer catches the miss. A **rule** fails in seconds and tells the agent what to do
instead. Take one convention and make it a rule; when that is impossible, document it in a few
lines with the reason.

Inspired by `create-rule` from CodelyTV/agent-harness, adapted to this repository.

## Input

- No argument: take the convention from the conversation, meaning what the user corrected and your
  version before the correction.
- A description: take the convention from it and from the code.

Ask only if the convention reads two ways or its scope is unclear, with every question in one
message.

## Principles

- **Exact or document.** Write a rule when it covers the whole convention and reports only real
  violations. A rule that has to guess (which lambda runs during composition, which class is a
  screen) is no rule: document the convention instead.
- **Baseline.** The rule is an error for new code. Code that already breaks it is its baseline. The
  baseline only shrinks, and you leave that code as it is.
- **Red, then green.** A rule counts once you have seen it fail on a violation and seen the
  repository pass.
- **The rule holds the how, the doc holds the why.**

## Steps

1. **Pin it down.** In one sentence each: what code must or must not do, its scope (modules, source
   sets, file types), its exceptions, the reason, and one real example that follows it and one that
   breaks it.
2. **Find what exists.** Check `docs/conventions/README.md`, the `funphone:*` rules in
   `ktlint-rules/`, the guards in `scripts/verify-*.sh`, `scripts/agent-hooks/` and the lint setup
   in `build-logic/convention/src/main/kotlin/FunPhoneAndroid.kt`. Extend a rule that already covers
   part of the convention, and repair one that stays green on a violation.
3. **Choose the first rung that covers it with no guess:**
   1. The type system or an API shape (sealed type, `@Immutable`, a private constructor).
   2. A built-in ktlint standard rule enabled in `.editorconfig`, or a built-in Android Lint check.
   3. A custom rule in `:ktlint-rules` for Kotlin source (`ktlint-rules/src/main/kotlin/...`,
      registered in `FunPhoneRuleSetProvider`).
   4. A guard in `scripts/verify-*.sh` for what ktlint cannot parse: XML resources, the manifest,
      Gradle files or checks that cross files. Add it to the `guards` list of `scripts/check.sh`
      (which CI runs) and, if it runs in under a second, to `scripts/agent-hooks/post-edit.sh`.
   5. A hook in `scripts/agent-hooks/` for agent actions, such as commands or files the agent must
      not touch.

   A new dependency needs the user's yes. If they decline, go one rung down.
4. **Write the rule.** Error severity. The message says what to do instead and ends with
   `Convention: docs/conventions/<doc>.md`. Encode the exceptions the convention allows inside the
   rule.
5. **Measure the baseline with the rule itself**, never with a text search: run
   `./gradlew ktlintCheck --continue` and read `*/build/reports/ktlint/**`. Record each file at the
   end of `.editorconfig` as `[path]` plus `ktlint_funphone_<rule> = disabled`. `BaselineTest`
   fails when an entry no longer breaks its rule. Fix the violations instead when they are a
   handful of one-line changes.
6. **Prove it.** Add a red and a green case to `ktlint-rules/src/test/.../FunPhoneRulesTest.kt`
   (or to `scripts/agent-hooks/test-hooks.sh` for a hook), then run
   `./gradlew :ktlint-rules:test ktlintCheck`. Both must pass with the repository green.
7. **Write the minimal doc** in `docs/conventions/<name>.md` and add a row to
   `docs/conventions/README.md`:

   ```markdown
   # <title>

   <what it is, in one sentence>

   **Why**: <the reason>

   Enforced by: <tool> · <rule>
   ```

   Without a rule, replace the last line with `**Not enforced**: <why no rule can check it
   exactly>` and add the shortest good and bad example. Ask for the why in one line if nobody said
   it.
8. **Link it from AGENTS.md.** Add `Enforced by: <tool> · <rule>` under the line of AGENTS.md that
   states the convention, or add that line if the convention is new.
9. **Report** in a few lines: the convention, the rule or why it stays a doc, the size of the
   baseline and how to migrate a file out of it (fix the code, delete its `.editorconfig` entry).
   Commit only if the user asks.
