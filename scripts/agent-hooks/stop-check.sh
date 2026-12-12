#!/usr/bin/env bash
set -uo pipefail

command -v jq >/dev/null 2>&1 || exit 0
[[ -z "${FUN_PHONE_STOP_CHECK:-}" ]] || exit 0
export FUN_PHONE_STOP_CHECK=1

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
input="$(cat)"

[[ "$(jq -r '.stop_hook_active // false' <<<"$input")" == "true" ]] && exit 0
[[ -n "$(git -C "$repo_root" status --porcelain 2>/dev/null)" ]] || exit 0

if ! output="$(cd "$repo_root" && ./scripts/check.sh --guards 2>&1)"; then
    printf 'The finished change fails the Fun Phone guards. Fix what each message names, or say in your reply what is still failing and why.\n%s\n' "$(grep -A 30 '^FAIL' <<<"$output" | head -n 60)" >&2
    exit 2
fi
exit 0
