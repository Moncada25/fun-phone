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
    --continue --stacktrace --max-workers=1 || tests_status=$?

evidence_dir="$repo_root/build/instrumented-suite"
rm -rf "$evidence_dir"
mkdir -p "$evidence_dir"
{
    printf 'model=%s\n' "$(adb -s "$serial" shell getprop ro.product.model | tr -d '\r')"
    printf 'release=%s\n' "$(adb -s "$serial" shell getprop ro.build.version.release | tr -d '\r')"
    printf 'sdk=%s\n' "$(adb -s "$serial" shell getprop ro.build.version.sdk | tr -d '\r')"
    printf 'fingerprint=%s\n' "$(adb -s "$serial" shell getprop ro.build.fingerprint | tr -d '\r')"
} > "$evidence_dir/device.txt"

smoke_status=0
if ANDROID_SERIAL="$serial" ./gradlew :app:installCommunityDebug; then
    SMOKE_EVIDENCE_DIR="$evidence_dir/smoke" \
        ./scripts/smoke-emulator-incoming-call.sh "$serial" 2>&1 |
        tee "$evidence_dir/smoke-output.txt"
    smoke_status=${PIPESTATUS[0]}
else
    smoke_status=$?
    printf 'The app could not be installed, so the smoke did not run.\n' \
        > "$evidence_dir/smoke-output.txt"
fi
printf '%s\n' "$smoke_status" > "$evidence_dir/smoke-status.txt"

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
