# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Enhanced Sound Control — a Fabric client mod for Minecraft giving per-sound-event volume, play-frequency and mute control from an in-game menu, with optional per-SkyBlock-island overrides on Hypixel. This branch is a from-scratch rewrite (see Architecture).

## Build system: Stonecutter multi-version

This project targets multiple Minecraft versions (26.1, 26.2 and 26.3) from **one shared source tree** using [Stonecutter](https://stonecutter.kikugie.dev/) (`dev.kikugie.stonecutter`), layered with `dev.kikugie.loom-back-compat`.

- All source lives once in `src/main/java` / `src/main/resources` — **never edit anything under `versions/`**, it's generated build output (each subfolder is a per-version working copy Stonecutter creates from `src`).
- The active version for IDE editing/running is set in `stonecutter.gradle.kts` (`stonecutter active "26.1"`) — this is what `versions/<active>` reflects and what a bare `./gradlew build` targets.
- Version-conditional code uses Stonecutter comment preprocessing and the `replacements.string(...)` block in `stonecutter.gradle.kts`, e.g. the MC 26.2 screen-access API rename (`mc.screen` → `mc.gui.screen()`) and the HUD split out of `Gui` (`mc.gui.getChat()` → `mc.gui.hud.getChat()`) are handled there, not with runtime version checks.
- Per-version dependency values (Fabric API, UILib, MidnightLib, HM API, ModMenu versions) live in `stonecutter.properties.toml` under `["26.1"]` / `["26.2"]` / `["26.3"]` sections; shared values (mod id/name/version, fabric loader) are at the top of that file. The Loom version is **not** there: loom-back-compat 0.4.3 reads `loomx.loom_version` only as a Gradle property, so it lives in `gradle.properties`.
- ResourcePackCached (`deps.rpc_version`) is pinned by Modrinth version **ID**, not version number — `1.3.0-fabric` names both a 1.20.3–1.21.11 build and the 26.x build, and the Modrinth maven resolves the wrong one.

Common commands (run from repo root; `gradlew`/`gradlew.bat` are the Stonecutter root wrapper):

```
./gradlew build                     # builds every configured version (26.1, 26.2, 26.3)
./gradlew :26.1:build               # builds a specific version explicitly
./gradlew :26.1:buildAndCollect     # builds + copies jar/sources jar into build/libs/<mod.version>/
./gradlew :26.1:runClient           # launches the game (loom), active version's run config
./gradlew publishToAllPlatforms     # sequential Modrinth+CurseForge publish across all release versions (needs MODRINTH_TOKEN/CURSEFORGE_TOKEN)
```

There is no `chiseledBuild` task registered in this project — a bare `./gradlew build` already covers every version.

There is no test suite in this repo currently — `./gradlew build` (compile + jar + `processResources`) is the only automated check.

Java 25 toolchain (Adoptium) for all versions; `enhancedsoundcontrol.mixins.json` gets `compatibilityLevel` from `processResources` (`${java}` → `JAVA_25`). Gradle **itself** must also run on Java 25 (Stonecutter 0.10 and Loom 1.19 require it): `gradle/gradle-daemon-jvm.properties` pins the daemon to Adoptium 25 and Gradle downloads it if missing. Regenerate it with `./gradlew updateDaemonJvm --jvm-version=25 --jvm-vendor=adoptium`.

The shared `run/` directory (game instance, options, worlds) is intentionally shared across all versions (`runDir = "../../run"` in `build.gradle.kts`) so login/worlds/settings persist regardless of which version you launch.

## Architecture

**This is the `rewrite` branch.** All mod code from `main` was removed; what's left is a bare `EnhancedSoundControl` `ClientModInitializer`, an empty `enhancedsoundcontrol.mixins.json` (package `...enhancedsoundcontrol.mixin`), the `fabric.mod.json` template, the icon, and an empty `en_us.json`. The old implementation (and its design notes in this file) is still on `main` for reference. Document the new architecture here as it is built.

Convention carried over: all user-facing text goes in `assets/enhancedsoundcontrol/lang/en_us.json` (literal `%` must be written `%%`), not `Component.literal` with English text.

## External dependencies of note

- **UILib** (`com.daqem.uilib`) — menu/widget framework (wired in, not yet used on this branch).
- **MidnightLib** — settings framework; bundled/embedded in the built jar (`include(...)` in `build.gradle.kts`), not a runtime-only dependency.
- **HM API** (`net.azureaaron:hm-api`) — Hypixel Mod API client; also embedded. Enables SkyBlock island detection without server-side support.
- **fabric.mod.json is templated** — placeholders like `${id}`, `${version}`, `${minecraft}`, `${uilib}` are expanded by the `processResources` task from Stonecutter properties; don't hand-edit resolved values into the checked-in template file. (`processResources` also runs `expand` over `*.mixins.json`, so `$`/`${` in those files is meaningful.)
- There is **no classTweaker / access widener** — the mod needs no widened access. An empty `enhancedsoundcontrol.ct` used to be wired through loom's `accessWidenerPath` and `fabric.mod.json`; it was removed as dead config. Re-add both wirings together if one is ever needed.

## graphify

This project has a knowledge graph at graphify-out/ with god nodes, community structure, and cross-file relationships.

Rules:
- For codebase questions, first run `graphify query "<question>"` when graphify-out/graph.json exists. Use `graphify path "<A>" "<B>"` for relationships and `graphify explain "<concept>"` for focused concepts. These return a scoped subgraph, usually much smaller than GRAPH_REPORT.md or raw grep output.
- If graphify-out/wiki/index.md exists, use it for broad navigation instead of raw source browsing.
- Read graphify-out/GRAPH_REPORT.md only for broad architecture review or when query/path/explain do not surface enough context.
- After modifying code, run `graphify update .` to keep the graph current (AST-only, no API cost).

# Development Workflow

## Documentation

- `CLAUDE.md`: Project architecture and design overview.
- `IMPLEMENTATION_LOG.md`: Record of implementation decisions and reasoning. Keep entries concise (maximum 500 lines total).
- Note that `IMPLEMENTATION_LOG.md`, `graphify-out/`, and `.claude/` are gitignored — they're local working context, not part of the published repo, so they won't show up in diffs or PRs.

## Workflow

### 1. Investigate First

Before writing any code, investigate the requested feature or reported issue.

- If any requirement is unclear, **stop and ask for clarification** before proceeding. Do not make assumptions. It is better to clarify early than to implement the wrong solution.
- Explain your findings briefly after the investigation.
- If the investigation naturally splits into independent tasks (for example, tracing a rendering bug, auditing mixin order, and checking overlay lifecycle), suggest running parallel sub-agents, with one agent handling each independent task. Only suggest this when it provides a meaningful speed or quality improvement.

### 2. Present a Plan

After completing the investigation:

- Present a short implementation plan or specification.
- Explain how you intend to solve the problem.
- Wait for explicit approval before writing any code.

### 3. Implement

Once approval has been given:

- Implement the planned changes.
- Keep the implementation focused on the approved scope.
- Avoid unrelated refactoring unless it is required to complete the task safely.

### 4. Validate

Before considering the work complete:

- Run all relevant tests.
- Run:

```bash
./gradlew build
```

to ensure the project builds successfully and all automated checks pass.

If manual in-game testing is required, clearly describe:

- what should be tested
- how to reproduce it
- what the expected result is

Wait for the user to complete manual testing and report back with the results before finalizing the task.

### 5. Documentation

After all testing has passed:

- Add a concise entry to `IMPLEMENTATION_LOG.md` describing:
    - what changed
    - why the change was made
    - any notable implementation decisions

- Run:

```bash
graphify update .
```

to keep the project graph up to date.

- If the work fixes a bug or introduces a user-visible feature, update `CHANGELOG.md` with a short, non-technical description suitable for end users. Avoid implementation details and internal terminology.

## General Principles

- Investigate before implementing.
- Ask for clarification instead of assuming.
- Do not write code before approval.
- Validate all changes before considering the task complete.
- Keep documentation up to date with every completed change.

### Scope Control

Only modify files that are necessary for the requested change. Avoid unrelated formatting changes, refactoring, or file reorganizations unless explicitly requested or required to complete the task safely.

### Preserve Existing Behavior

Unless the request explicitly changes existing functionality, preserve current behavior. If a proposed implementation requires changing existing behavior or introduces trade-offs, explain them in the implementation plan and wait for approval.
