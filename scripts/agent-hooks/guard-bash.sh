#!/usr/bin/env bash
set -euo pipefail

command -v jq >/dev/null 2>&1 || {
    printf 'Fun Phone agent hooks need jq on PATH.\n' >&2
    exit 2
}

input="$(cat)"
cmd="$(jq -r '.tool_input.command // empty' <<<"$input")"
[[ -n "$cmd" ]] || exit 0

deny() {
    printf 'Blocked by the Fun Phone harness: %s\nConvention: AGENTS.md §10 (agent hooks).\n' "$1" >&2
    exit 2
}

ask() {
    jq -n --arg reason "$1" '{
        hookSpecificOutput: {
            hookEventName: "PreToolUse",
            permissionDecision: "ask",
            permissionDecisionReason: $reason
        }
    }'
    exit 0
}

starts='(^|[;&|(`]|\$\(|[[:space:]])'

if [[ "$cmd" =~ ${starts}(export[[:space:]]|printenv([[:space:]]|$)|env[[:space:]]*($|[;&|])|set[[:space:]]*($|[;&|])) ]]; then
    deny "commands that print or export the environment can leak tokens and signing secrets."
fi

if [[ "$cmd" =~ (keystore\.properties|gradle\.properties\.private|local\.properties|\.jks([^[:alnum:]_]|$)|\.keystore([^[:alnum:]_-]|$)) ]] &&
    [[ ! "$cmd" =~ ^[[:space:]]*git[[:space:]]+(check-ignore|status) ]]; then
    deny "signing files and local credentials stay out of the agent's reach. Ask the user to run this command."
fi

if [[ "$cmd" =~ ${starts}git[[:space:]]+push([[:space:]].*)?[[:space:]](--force|-f|--force-with-lease)([[:space:]=]|$) ]]; then
    deny "force pushes rewrite shared history. Ask the user to run it."
fi

if [[ "$cmd" =~ ${starts}git[[:space:]]+push([[:space:]].*)?[[:space:]]([^[:space:]]+:)?(refs/heads/)?main([[:space:]]|$) ]]; then
    deny "main is protected: push a branch and open a pull request."
fi

if [[ "$cmd" =~ ${starts}git[[:space:]]+(commit|push)([[:space:]].*)?[[:space:]]--no-verify([[:space:]]|$) ]]; then
    deny "--no-verify skips the repository checks."
fi

if [[ "$cmd" =~ ${starts}git[[:space:]]+(commit|push)([[:space:]]|$) ]] ||
    [[ "$cmd" =~ ${starts}gh[[:space:]]+pr[[:space:]]+(create|merge)([[:space:]]|$) ]]; then
    ask "AGENTS.md rule 1: commits, pushes and pull requests happen only when the user asks for them."
fi

if [[ "$cmd" =~ ${starts}git[[:space:]]+(reset[[:space:]]+--hard|clean[[:space:]]+-[[:alpha:]]*f|checkout[[:space:]]+--[[:space:]]|restore[[:space:]]) ]]; then
    ask "AGENTS.md rule 2: this discards work in the checkout. Confirm nothing of the user's is lost."
fi

if [[ "$cmd" =~ gradlew([[:space:]].*)?[[:space:]](clean|ktlintFormat|[^[:space:]]*:ktlintFormat)([[:space:]]|$) ]]; then
    ask "AGENTS.md §7: clean and ktlintFormat can disturb work in progress. Prefer the focused check."
fi

exit 0
