#!/usr/bin/env bash

set -euo pipefail

serial=${1:-}
app_id=${2:-com.bookverse.contacts.community.debug}
call_number=5550101

wait_seconds=${SMOKE_WAIT_SECONDS:-30}
evidence_dir=${SMOKE_EVIDENCE_DIR:-}

capture_evidence() {
    if [ -z "$evidence_dir" ]; then
        return
    fi
    mkdir -p "$evidence_dir"
    adb -s "$serial" shell dumpsys telecom > "$evidence_dir/telecom.txt" 2>&1 || true
    adb -s "$serial" shell dumpsys notification --noredact \
        > "$evidence_dir/notifications.txt" 2>&1 || true
    adb -s "$serial" logcat -d -t 4000 > "$evidence_dir/logcat.txt" 2>&1 || true
    printf 'Smoke evidence saved to %s.\n' "$evidence_dir" >&2
}

wait_until() {
    local deadline=$((SECONDS + wait_seconds))
    until "$@"; do
        if (( SECONDS >= deadline )); then
            return 1
        fi
        sleep 1
    done
}

if [ -z "$serial" ]; then
    printf 'Usage: %s <emulator-serial> [application-id]\n' "$0" >&2
    exit 2
fi

if [ "$(adb -s "$serial" shell getprop ro.kernel.qemu | tr -d '\r')" != "1" ]; then
    printf 'Refusing to simulate a call on non-emulator device %s.\n' "$serial" >&2
    exit 1
fi

if ! adb -s "$serial" shell pm path "$app_id" >/dev/null 2>&1; then
    printf '%s is not installed on %s.\n' "$app_id" "$serial" >&2
    exit 1
fi

previous_dialer=$(adb -s "$serial" shell cmd role get-role-holders \
    --user 0 android.app.role.DIALER 2>/dev/null | tr -d '\r' | head -1) || previous_dialer=""
if [ -z "$previous_dialer" ] || ! adb -s "$serial" shell pm path "$previous_dialer" >/dev/null 2>&1; then
    previous_dialer=$(adb -s "$serial" shell telecom get-default-dialer | tr -d '\r' | head -1) || previous_dialer=""
fi

restore_state() {
    adb -s "$serial" emu gsm cancel "$call_number" >/dev/null 2>&1 || true
    adb -s "$serial" shell cmd role remove-role-holder \
        --user 0 android.app.role.DIALER "$app_id" >/dev/null 2>&1 || true
    if [ -n "$previous_dialer" ]; then
        adb -s "$serial" shell cmd role add-role-holder \
            --user 0 android.app.role.DIALER "$previous_dialer" >/dev/null 2>&1 || true
    fi
}
trap restore_state EXIT

adb -s "$serial" shell cmd role add-role-holder \
    --user 0 android.app.role.DIALER "$app_id" >/dev/null
adb -s "$serial" emu gsm call "$call_number" >/dev/null

notification_is_posted() {
    adb -s "$serial" shell dumpsys notification --noredact | grep -q "pkg=$app_id"
}

call_is_gone() {
    ! adb -s "$serial" shell dumpsys telecom | grep -q "$call_number"
}

if ! wait_until notification_is_posted; then
    printf 'Incoming-call notification was not observed for %s.\n' "$app_id" >&2
    capture_evidence
    exit 1
fi

adb -s "$serial" emu gsm cancel "$call_number" >/dev/null

if ! wait_until call_is_gone; then
    printf 'Synthetic call remained in Telecom after cancellation.\n' >&2
    capture_evidence
    exit 1
fi

printf 'Synthetic incoming-call smoke passed on %s; previous dialer restored.\n' "$serial"
