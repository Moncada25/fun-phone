#!/usr/bin/env bash

set -uo pipefail

serial=${1:-}

if [ -z "$serial" ]; then
    printf 'Usage: %s <emulator-serial>\n' "$0" >&2
    exit 2
fi

repo_root=$(git rev-parse --show-toplevel 2>/dev/null) || {
    printf 'Run this script inside a Git repository.\n' >&2
    exit 1
}
cd "$repo_root"

tests_status=0
ANDROID_SERIAL="$serial" ./gradlew connectedCommunityDebugAndroidTest connectedDebugAndroidTest \
    --continue --stacktrace || tests_status=$?

smoke_status=0
if ANDROID_SERIAL="$serial" ./gradlew :app:installCommunityDebug; then
    ./scripts/smoke-emulator-incoming-call.sh "$serial" || smoke_status=$?
else
    smoke_status=$?
fi

if (( tests_status != 0 )); then
    printf 'FAIL instrumented tests (exit %s). Reports: */build/reports/androidTests/connected/\n' \
        "$tests_status" >&2
fi
if (( smoke_status != 0 )); then
    printf 'FAIL incoming-call smoke (exit %s).\n' "$smoke_status" >&2
fi
if (( tests_status != 0 || smoke_status != 0 )); then
    exit 1
fi

printf 'Instrumented tests and incoming-call smoke passed on %s.\n' "$serial"
