#!/usr/bin/env bash
set -euo pipefail

command -v jq >/dev/null 2>&1 || {
    printf 'Fun Phone agent hooks need jq on PATH.\n' >&2
    exit 2
}

input="$(cat)"
tool="$(jq -r '.tool_name // empty' <<<"$input")"
file_path="$(jq -r '.tool_input.file_path // .tool_input.notebook_path // empty' <<<"$input")"
[[ -n "$file_path" ]] || exit 0
file_name="$(basename "$file_path")"

deny() {
    printf 'Blocked by the Fun Phone harness: %s\nConvention: %s\n' "$1" "$2" >&2
    exit 2
}

case "$file_name" in
    keystore.properties | gradle.properties.private | local.properties | *.jks | *.keystore)
        deny "$file_name holds signing material or local credentials. Ask the user for what you need from it." \
            "AGENTS.md §6 (Release o build logic)"
        ;;
esac

case "$tool" in
    Write) written="$(jq -r '.tool_input.content // empty' <<<"$input")" ;;
    Edit) written="$(jq -r '.tool_input.new_string // empty' <<<"$input")" ;;
    MultiEdit) written="$(jq -r '[.tool_input.edits[]?.new_string] | join("\n")' <<<"$input")" ;;
    *) exit 0 ;;
esac
[[ -n "$written" ]] || exit 0

if [[ "$file_name" == *.kt && "$written" == *fallbackToDestructiveMigration* ]]; then
    deny "Room never falls back to a destructive migration. Add an auto-migration or a manual Migration and a migration test." \
        "docs/conventions/room-migrations.md"
fi

case "$file_name" in
    libs.versions.toml | *.gradle.kts)
        if grep -Eiq 'com\.google\.firebase|firebase-[a-z]|crashlytics|com\.google\.gms|google-services|play-services-(ads|analytics|measurement)|io\.sentry|com\.google\.dagger|dagger\.hilt|hilt-android|io\.insert-koin|amplitude|mixpanel|appcenter|segment\.analytics' <<<"$written"; then
            deny "this adds DI, analytics, crash reporting or cloud tracking, which need an explicit architecture and privacy decision." \
                "docs/conventions/manual-dependency-injection.md, PRIVACY_DATA_FLOW.md"
        fi
        ;;
esac

exit 0
