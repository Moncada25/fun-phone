#!/usr/bin/env bash
set -uo pipefail

command -v jq >/dev/null 2>&1 || exit 0

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
input="$(cat)"
file_path="$(jq -r '.tool_input.file_path // empty' <<<"$input")"
[[ -n "$file_path" ]] || exit 0

case "$file_path" in
    "$repo_root"/*) relative="${file_path#"$repo_root"/}" ;;
    /*) exit 0 ;;
    *) relative="$file_path" ;;
esac

guards=()
case "$relative" in
    */res/values*/strings.xml | */res/values*/plurals.xml | */res/values*/arrays.xml)
        guards+=(verify-localization.sh)
        ;;
    */AndroidManifest.xml)
        guards+=(verify-telecom-contract.sh verify-feature-boundaries.sh)
        ;;
    *.kt)
        guards+=(verify-android-only.sh verify-feature-boundaries.sh verify-accent-color-contract.sh verify-quality-contract.sh)
        ;;
    *.gradle.kts | gradle/libs.versions.toml | settings.gradle.kts)
        guards+=(verify-android-only.sh verify-feature-boundaries.sh)
        ;;
esac
((${#guards[@]} > 0)) || exit 0

failed=0
report=""
for guard in "${guards[@]}"; do
    if ! output="$(cd "$repo_root" && "./scripts/$guard" 2>&1)"; then
        failed=1
        report+=$'\n'"scripts/$guard failed after editing $relative:"$'\n'"$(tail -n 20 <<<"$output")"$'\n'
    fi
done

if ((failed)); then
    printf 'Fun Phone guards found a problem. Fix it before you continue.%s' "$report" >&2
    exit 2
fi
exit 0
