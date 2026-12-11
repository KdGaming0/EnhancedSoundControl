# AGENTS.md

Guidance for AI coding agents working in this repository.

All project guidance — build system (Stonecutter multi-version/multi-loader), commands, architecture and conventions — lives in [CLAUDE.md](CLAUDE.md). Read it before making changes; it applies to every agent, not just Claude Code.

Key rules in brief (see CLAUDE.md for details):

- Edit source only in `src/main/java` / `src/main/resources` — **never edit anything under `versions/`** (generated per-project copies).
- Loader-specific code goes in `loader/FabricEntrypoint` / `loader/NeoForgeEntrypoint` (Stonecutter `//? if fabric` / `neoforge`); version differences use Stonecutter comments or `replacements` in `stonecutter.gradle.kts`, not runtime checks.
- All user-facing text goes in `assets/enhancedsoundcontrol/lang/en_us.json` (literal `%` written as `%%`).
- There is no test suite; `./gradlew build` (Java 25) is the only automated check.

## graphify

This project has a knowledge graph at graphify-out/ with god nodes, community structure, and cross-file relationships.

Rules:
- For codebase questions, first run `graphify query "<question>"` when graphify-out/graph.json exists. Use `graphify path "<A>" "<B>"` for relationships and `graphify explain "<concept>"` for focused concepts. These return a scoped subgraph, usually much smaller than GRAPH_REPORT.md or raw grep output.
- If graphify-out/wiki/index.md exists, use it for broad navigation instead of raw source browsing.
- Read graphify-out/GRAPH_REPORT.md only for broad architecture review or when query/path/explain do not surface enough context.
- After modifying code, run `graphify update .` to keep the graph current (AST-only, no API cost).

