#!/usr/bin/env bash
set -euo pipefail

hooks_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
repo_root="$(cd "$hooks_dir/../.." && pwd)"
failures=0
cases=0

run_hook() {
    local hook="$1"
    local payload="$2"
    local status=0
    output="$(printf '%s' "$payload" | "$hooks_dir/$hook" 2>&1)" || status=$?
    if ((status == 2)); then
        decision=deny
    elif ((status == 0)) && grep -q '"permissionDecision": "ask"' <<<"$output"; then
        decision=ask
    elif ((status == 0)); then
        decision=allow
    else
        decision="error($status)"
    fi
}

expect() {
    local expected="$1"
    local hook="$2"
    local payload="$3"
    cases=$((cases + 1))
    run_hook "$hook" "$payload"
    if [[ "$decision" != "$expected" ]]; then
        failures=$((failures + 1))
        printf 'FAIL %s expected %s, got %s for %s\n' "$hook" "$expected" "$decision" "$payload" >&2
    fi
}

bash_payload() {
    jq -cn --arg cmd "$1" '{tool_name: "Bash", tool_input: {command: $cmd}}'
}

file_payload() {
    jq -cn --arg tool "$1" --arg path "$2" --arg text "${3:-}" '
        if $tool == "Write" then {tool_name: $tool, tool_input: {file_path: $path, content: $text}}
        elif $tool == "Edit" then {tool_name: $tool, tool_input: {file_path: $path, old_string: "x", new_string: $text}}
        elif $tool == "MultiEdit" then {tool_name: $tool, tool_input: {file_path: $path, edits: [{old_string: "x", new_string: $text}]}}
        else {tool_name: $tool, tool_input: {file_path: $path}} end'
}

expect deny guard-bash.sh "$(bash_payload 'export GITHUB_TOKEN=abc')"
expect deny guard-bash.sh "$(bash_payload 'cd app && export FOO=1')"
expect deny guard-bash.sh "$(bash_payload 'printenv')"
expect deny guard-bash.sh "$(bash_payload 'env | sort')"
expect deny guard-bash.sh "$(bash_payload 'set')"
expect deny guard-bash.sh "$(bash_payload 'cat keystore.properties')"
expect deny guard-bash.sh "$(bash_payload 'grep STORE gradle.properties.private')"
expect deny guard-bash.sh "$(bash_payload 'keytool -list -keystore ~/Documents/Data/key_prod.jks')"
expect deny guard-bash.sh "$(bash_payload 'git push --force origin feat/x')"
expect deny guard-bash.sh "$(bash_payload 'git push origin main')"
expect deny guard-bash.sh "$(bash_payload 'git commit --no-verify -m wip')"
expect ask guard-bash.sh "$(bash_payload 'git commit -m "feat: x"')"
expect ask guard-bash.sh "$(bash_payload 'git add -A && git commit -m x')"
expect ask guard-bash.sh "$(bash_payload 'git push -u origin feat/x')"
expect ask guard-bash.sh "$(bash_payload 'gh pr create --title x')"
expect ask guard-bash.sh "$(bash_payload 'git reset --hard HEAD~1')"
expect ask guard-bash.sh "$(bash_payload 'git clean -fd')"
expect ask guard-bash.sh "$(bash_payload './gradlew clean')"
expect ask guard-bash.sh "$(bash_payload './gradlew :app:ktlintFormat')"
expect allow guard-bash.sh "$(bash_payload './scripts/export-play-listing.py')"
expect allow guard-bash.sh "$(bash_payload 'set -euo pipefail; ./gradlew testDebugUnitTest')"
expect allow guard-bash.sh "$(bash_payload 'env JAVA_HOME=/opt/jdk ./gradlew assembleCommunityDebug')"
expect allow guard-bash.sh "$(bash_payload './setup-keystore.sh --help')"
expect allow guard-bash.sh "$(bash_payload 'git status --short')"
expect allow guard-bash.sh "$(bash_payload 'git log --oneline -5')"
expect allow guard-bash.sh "$(bash_payload 'git check-ignore -v keystore.properties')"
expect allow guard-bash.sh "$(bash_payload 'gh pr view 72')"
expect allow guard-bash.sh "$(bash_payload './gradlew ktlintCheck')"

expect deny guard-files.sh "$(file_payload Read "$repo_root/keystore.properties")"
expect deny guard-files.sh "$(file_payload Read "$repo_root/gradle.properties.private")"
expect deny guard-files.sh "$(file_payload Read /Users/me/Documents/Data/release.jks)"
expect deny guard-files.sh "$(file_payload Edit "$repo_root/core/database/src/main/java/AppDatabase.kt" '.fallbackToDestructiveMigration()')"
expect deny guard-files.sh "$(file_payload MultiEdit "$repo_root/core/database/src/main/java/AppDatabase.kt" '.fallbackToDestructiveMigrationOnDowngrade()')"
expect deny guard-files.sh "$(file_payload Edit "$repo_root/gradle/libs.versions.toml" 'hilt-android = { group = "com.google.dagger", name = "hilt-android" }')"
expect deny guard-files.sh "$(file_payload Edit "$repo_root/app/build.gradle.kts" 'implementation("com.google.firebase:firebase-analytics")')"
expect deny guard-files.sh "$(file_payload Write "$repo_root/build.gradle.kts" 'id("com.google.gms.google-services")')"
expect allow guard-files.sh "$(file_payload Read "$repo_root/gradle.properties")"
expect allow guard-files.sh "$(file_payload Read "$repo_root/AGENTS.md")"
expect allow guard-files.sh "$(file_payload Edit "$repo_root/app/build.gradle.kts" '"firebase" to false,')"
expect allow guard-files.sh "$(file_payload Edit "$repo_root/core/database/src/main/java/AppDatabase.kt" 'addMigrations(MIGRATION_41_42)')"
expect allow guard-files.sh "$(file_payload Edit "$repo_root/AGENTS.md" 'No usar fallbackToDestructiveMigration.')"

expect allow post-edit.sh "$(file_payload Edit "$repo_root/README.md" 'x')"
expect allow post-edit.sh "$(file_payload Edit /tmp/outside.kt 'x')"
expect allow post-edit.sh "$(file_payload Edit "$repo_root/feature/notes/src/main/res/values/strings.xml" 'x')"

expect allow stop-check.sh '{"hook_event_name": "Stop", "stop_hook_active": true}'

if ((failures > 0)); then
    printf '%d of %d agent hook cases failed.\n' "$failures" "$cases" >&2
    exit 1
fi
printf 'Agent hooks: %d cases pass.\n' "$cases"
