# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Enhanced Sound Control — a Fabric client mod for Minecraft giving per-sound-event volume (0–200%), play-frequency (0–100% chance to play), and full mute, editable live from an in-game menu (`/soundcontrol`). Adds optional per-SkyBlock-island overrides on Hypixel via HM API location packets.

## Build system: Stonecutter multi-version

This project targets multiple Minecraft versions (26.1 and 26.2) from **one shared source tree** using [Stonecutter](https://stonecutter.kikugie.dev/) (`dev.kikugie.stonecutter`), layered with `dev.kikugie.loom-back-compat`.

- All source lives once in `src/main/java` / `src/main/resources` — **never edit anything under `versions/`**, it's generated build output (each subfolder is a per-version working copy Stonecutter creates from `src`).
- The active version for IDE editing/running is set in `stonecutter.gradle.kts` (`stonecutter active "26.1"`) — this is what `versions/<active>` reflects and what a bare `./gradlew build` targets.
- Version-conditional code uses Stonecutter comment preprocessing and the `replacements.string(...)` block in `stonecutter.gradle.kts`, e.g. the MC 26.2 screen-access API rename (`mc.screen` → `mc.gui.screen()`) is handled there, not with runtime version checks.
- Per-version dependency values (Fabric API, UILib, MidnightLib, HM API, ModMenu versions) live in `stonecutter.properties.toml` under `["26.1"]` / `["26.2"]` sections; shared values (mod id/name/version, fabric loader) are at the top of that file.

Common commands (run from repo root; `gradlew`/`gradlew.bat` are the Stonecutter root wrapper):

```
./gradlew build                     # builds the active version only
./gradlew :26.1:build                # builds a specific version explicitly
./gradlew :26.1:buildAndCollect     # builds + copies jar/sources jar into build/libs/<mod.version>/
./gradlew chiseledBuild             # builds all configured versions
./gradlew :26.1:runClient           # launches the game (loom), active version's run config
./gradlew publishToAllPlatforms     # sequential Modrinth+CurseForge publish across all release versions (needs MODRINTH_TOKEN/CURSEFORGE_TOKEN)
```

There is no test suite in this repo currently.

The shared `run/` directory (game instance, options, worlds) is intentionally shared across all versions (`runDir = "../../run"` in `build.gradle.kts`) so login/worlds/settings persist regardless of which version you launch.

## Architecture

**Entry point**: `EnhancedSoundControl` (`ClientModInitializer`) wires up MidnightLib config init, `SoundTweaks.load()`, `HypixelLocation.init()`, a sound-played listener that feeds `RecentSounds`, a per-tick debounced-save hook, and the `/soundcontrol` client command.

**Playback hook — `mixin/SoundEngineMixin`**: the only mixin in the mod, targeting `SoundEngine`.
- `@Inject` at `play()` HEAD gates frequency: rolls a chance and cancels playback (`PlayResult.NOT_STARTED`) if it misses. Looping sounds roll once per instance (cached in a `WeakHashMap`) unless `reRollLoopingSounds` is enabled.
- `@WrapOperation` around `calculateVolume(float, SoundSource)` scales volume, applied at both call sites (initial gain and ticking-sound updates) so amplification above 100% (which vanilla's own volume field can't do — it clamps to `[0,1]`) works for continuously-updated sounds too.
- Both hooks resolve tweaks via `SoundTweaks.getEffective(id)`, which is island-aware. Preview playback (the edit panel's Test button) is exempted from the frequency gate via `SoundTweaks.isPreview(instance)` but still gets the volume tweak.

**`sound/SoundTweaks`**: the tweak store and its persistence (`config/enhancedsoundcontrol.tweaks.json`, debounced 1.5s after the last change, and flushed on client stop). Each sound has a base ("Everywhere") tweak plus a map of SkyBlock island-mode-key → override tweak; a sound with nothing customized isn't stored at all. Playback resolution is: current island's override if one exists and the player is on that island, else the base tweak. Handles both the current v2 file format (with island overrides + learned island names) and loading legacy v1 flat files as base-only.

**`hypixel/HypixelLocation` + `hypixel/SkyBlockIslands`**: island tracking is decoupled from tweak logic. `HypixelLocation` listens to HM API's `hyevent:location` packets (network thread, `volatile` state) to know the current SkyBlock mode key, clearing it on disconnect or non-SkyBlock/error responses. `SkyBlockIslands` maps mode keys to display names, has a built-in table for known islands, and "learns" unknown ones from live location packets (persisted so newly-added Hypixel islands are usable immediately, and so a sound edited against a since-renamed/removed island keeps a readable name).

**GUI (`gui/`)**: `SoundControlScreen` + `SoundControlState` (search/tab/selection state) drive `components/`: `ListTabComponent` (Recent/All/Edited tabs), `SoundEntryRow`, `SoundEditPanel` (Volume/Frequency `PercentSlider`s, Test, Reset), and `IslandPickerComponent` (single-select target picker) + `CopyIslandsComponent` (explicit copy-to-islands sheet) for the SkyBlock per-island override UI. The full behavioral contract for island scoping — the single-target model, what Reset/Test/copy actions do and don't write — is specified in `island-scope-spec.md`; consult it before changing selection or override logic, its acceptance criteria section is the source of truth for edge cases.

**Config**: two independent systems — `config/ModConfig` (MidnightLib-backed, user-facing toggles like `modEnabled`, `reRollLoopingSounds`, live-editable via Mod Menu) vs. `sound/SoundTweaks`' own JSON file (per-sound data, not exposed through MidnightLib).

## External dependencies of note

- **UILib** (`com.daqem.uilib`) — the menu/widget framework the GUI is built on.
- **MidnightLib** — settings framework; bundled/embedded in the built jar (`include(...)` in `build.gradle.kts`), not a runtime-only dependency.
- **HM API** (`net.azureaaron:hm-api`) — Hypixel Mod API client; also embedded. This is what makes SkyBlock island detection possible without server-side support.
- **fabric.mod.json / *.mixins.json are templated** — placeholders like `${id}`, `${version}`, `${minecraft}` are expanded by the `processResources` task from Stonecutter properties; don't hand-edit resolved values into the checked-in template files.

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
