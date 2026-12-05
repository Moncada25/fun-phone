#!/usr/bin/env bash
set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
skills_root="$repo_root/.agents/skills"
agent_skill_dirs=(.claude/skills .github/skills .opencode/skills)
quiet=false

usage() {
    printf 'Usage: %s [--quiet]\n' "$(basename "$0")"
    printf 'Links every skill in .agents/skills into the folder each agent reads.\n'
}

while (($# > 0)); do
    case "$1" in
        --quiet) quiet=true ;;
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

log() {
    [[ "$quiet" == true ]] || printf '[link-agent-harness] %s\n' "$*"
}

[[ -d "$skills_root" ]] || {
    printf 'Missing %s\n' "$skills_root" >&2
    exit 1
}

for agent_dir in "${agent_skill_dirs[@]}"; do
    target_dir="$repo_root/$agent_dir"
    if [[ -L "$target_dir" ]]; then
        log "$agent_dir is a symlink; leaving it as is"
        continue
    fi
    mkdir -p "$target_dir"

    for link in "$target_dir"/*; do
        [[ -L "$link" ]] || continue
        destination="$(readlink "$link")"
        if [[ "$destination" == *".agents/skills/"* && ! -e "$link" ]]; then
            rm "$link"
            log "removed stale $agent_dir/$(basename "$link")"
        fi
    done

    for skill in "$skills_root"/*/; do
        name="$(basename "$skill")"
        link="$target_dir/$name"
        relative="../../.agents/skills/$name"
        if [[ -L "$link" && "$(readlink "$link")" == "$relative" ]]; then
            continue
        fi
        if [[ -e "$link" || -L "$link" ]]; then
            log "skipped $agent_dir/$name: a different file already exists there"
            continue
        fi
        ln -s "$relative" "$link"
        log "linked $agent_dir/$name"
    done
done
