# Fun Phone instructions for GitHub Copilot

[AGENTS.md](../../AGENTS.md) is the only instruction file for coding agents in this repository.
Read it before any change and follow it over anything in this file.

- Skills live in `.agents/skills/`. Run `./scripts/link-agent-harness.sh` to expose them in
  `.github/skills/`.
- Conventions that code can check are rules: `./scripts/check.sh` runs all of them, and each
  failure names the document that explains the convention.
- Versions, SDK levels and module lists live in their canonical files (see the "Fuentes de verdad"
  table of AGENTS.md), never here.
