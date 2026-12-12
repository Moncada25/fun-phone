---
name: create-plan
description: Plan a larger Fun Phone change as reviewable vertical-slice phases, each with its contracts and the validation that proves it. Use when a task touches several modules, a Room schema, Telecom, security or more than one screen.
argument-hint: "[task]"
---

# Create plan

Research first, then plan, then implement one phase at a time with `implement-plan-phase`.

## Research

1. Read AGENTS.md, the canonical source for the area (see its "Fuentes de verdad" table) and the
   `docs/conventions/` documents the change touches.
2. Find the entry points, the closest existing screen or repository to copy, the tests that cover
   them and the guards in `scripts/` that apply. A subagent is worth it for a search that spans many
   modules, when only its conclusion matters.
3. Resolve facts from the code. Ask the user only about intent or real tradeoffs, in one message.

## Plan

Write `docs/plans/<YYYY-MM-DD>-<slug>.md`:

```markdown
# <goal in one sentence>

## Decisions
- <decision>: <why>, <alternative discarded>

## Phases
### Phase 1: <what a user can do when it lands>
- [ ] Contracts: <UiState, repository interface, entity and migration, strings, navigation>
- [ ] Files: <paths>
- [ ] Tests: <the few tests that prove it: JVM first, Compose or instrumented when needed>
- [ ] Validation: <rows of AGENTS.md §6>
```

Rules for phases:

- Each phase is a vertical slice that compiles, passes its checks and could ship alone.
- Order the phases so persistence and contracts land before the UI that uses them.
- A Room change gets its own phase with the migration test.
- Name the manual checks (device, OEM, carrier) a phase cannot automate.

Show the plan and wait for the user's go before implementing.
