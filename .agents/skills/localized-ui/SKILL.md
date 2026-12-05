---
name: localized-ui
description: Build or change Fun Phone Compose UI with localized strings in the five languages, semantic theme roles and accessible controls. Use for any new or changed screen, component or visible text.
---

# Localized UI

## Steps

1. Read `DESIGN.md`, the closest shared component in `:core:designsystem` or `:core:ui` and an
   equivalent screen. Reuse before you create.
2. Text:
   - Add every visible string, including `contentDescription`, to `values/strings.xml` of the
     module that uses it (`core/ui/src/main/res` when several modules share it) and to
     `values-es`, `values-de`, `values-fr` and `values-pt` of that module, with matching names,
     placeholders and plurals.
   - Read it with `stringResource(R.string...)` or `CoreUiR` for shared strings. Literal text in
     `Text`, `BasicText` or `contentDescription` fails `funphone:no-hardcoded-ui-text`.
   - Format dates, times, numbers and currency with localized formatters.
3. Color: neutral-first. `primary` only for main actions and focus, `primaryContainer` for
   selection and active states, surface roles for the rest. Never `primary.copy(alpha = ...)` or the
   `secondary`/`tertiary` roles (`funphone:accent-hierarchy`).
4. State: collect with `collectAsStateWithLifecycle()`, hoist durable state, keep `@Immutable`
   models, and give `items()` stable keys.
5. Accessibility: 48 dp targets, semantics on actionable controls and layouts that survive large
   text and compact, medium and expanded widths.
6. Validate: `./scripts/verify-localization.sh`, `./gradlew ktlintCheck`, the module's unit tests
   and `assembleCommunityDebug`. For visual changes, capture light and dark screenshots on an
   emulator for the pull request.
