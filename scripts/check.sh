#!/usr/bin/env bash
set -uo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$repo_root"

guards=(
    "scripts/verify-android-only.sh"
    "scripts/agent-hooks/test-hooks.sh"
    "scripts/verify-telecom-contract.sh"
    "scripts/verify-feature-boundaries.sh"
    "scripts/verify-source-format.sh"
    "scripts/verify-quality-contract.sh"
    "scripts/verify-doc-sources.py"
    "scripts/verify-accent-color-contract.sh"
    "scripts/verify-localization.sh"
    "scripts/verify-performance-tools.sh"
    "scripts/verify-play-listing.sh"
    "scripts/verify-public-ready.sh --current-only"
)

mode=affected
base_ref=origin/main

usage() {
    cat <<'EOF'
Usage: scripts/check.sh [--guards | --full] [--base <ref>]

Runs the checks of .github/workflows/pr-checks.yml on this checkout.

  (default)     guards, then the Gradle tasks of the modules changed since <ref>
  --guards      only the fast guards and the agent hook cases, without Gradle
  --full        guards, then the Gradle tasks of every module
  --base <ref>  revision to compare against (default: origin/main)
EOF
}

while (($# > 0)); do
    case "$1" in
        --guards) mode=guards ;;
        --full) mode=full ;;
        --base)
            [[ $# -ge 2 ]] || {
                usage >&2
                exit 2
            }
            base_ref="$2"
            shift
            ;;
        -h | --help)
            usage
            exit 0
            ;;
        *)
            usage >&2
            exit 2
            ;;
    esac
    shift
done

failed=()

run_step() {
    local name="$1"
    shift
    local started output status
    started=$(date +%s)
    output="$("$@" 2>&1)"
    status=$?
    if ((status == 0)); then
        printf 'PASS %s (%ss)\n' "$name" "$(($(date +%s) - started))"
    else
        printf 'FAIL %s\n%s\n\n' "$name" "$(tail -n 30 <<<"$output")"
        failed+=("$name")
    fi
}

for guard in "${guards[@]}"; do
    read -ra command <<<"$guard"
    run_step "$guard" "./${command[0]}" "${command[@]:1}"
done

if [[ "$mode" != guards ]]; then
    if [[ "$mode" == full ]]; then
        plan="$(./scripts/ci-affected-modules.py --full 2>/dev/null)"
    else
        if ! git rev-parse --verify --quiet "$base_ref^{commit}" >/dev/null; then
            printf 'Unknown base revision %s. Fetch it or pass --base <ref>.\n' "$base_ref" >&2
            exit 2
        fi
        plan="$(./scripts/ci-affected-modules.py --base "$base_ref" 2>/dev/null)"
    fi
    tasks="$(sed -n 's/^tasks=//p' <<<"$plan")"
    lint_variants="$(sed -n 's/^lint_variants=//p' <<<"$plan")"
    if [[ -z "$tasks" ]]; then
        printf 'SKIP Gradle: no Gradle module changed since %s\n' "$base_ref"
    else
        read -ra task_list <<<"$tasks"
        read -ra variant_list <<<"$lint_variants"
        lint_started_at=$(date +%s)
        run_step "gradlew ${#task_list[@]} tasks" ./gradlew "${task_list[@]}" --continue
        if ((${#variant_list[@]} > 0)); then
            run_step "lint ratchet" env LINT_RUN_STARTED_AT="$lint_started_at" \
                ./scripts/verify-lint-ratchet.sh "${variant_list[@]}"
        fi
    fi
fi

if ((${#failed[@]} > 0)); then
    printf '%d check(s) failed: %s\n' "${#failed[@]}" "${failed[*]}"
    printf 'Each failure names the convention or document to follow.\n'
    exit 1
fi
printf 'All checks passed (%s).\n' "$mode"
