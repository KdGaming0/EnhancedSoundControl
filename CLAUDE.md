# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Enhanced Sound Control — a Fabric client mod for Minecraft giving per-sound-event volume (0–200%), play-frequency (0–100% chance to play), and full mute, editable live from an in-game menu (`/soundcontrol`, or the `N` keybind — optionally gated behind a held Alt via `requireModifierKey`). Adds optional per-SkyBlock-island overrides on Hypixel via HM API location packets, and a **silent mode** that inverts the whole mod into an allowlist (everything muted, stored entries are the exceptions).

## Build system: Stonecutter multi-version

This project targets multiple Minecraft versions (26.1 and 26.2) from **one shared source tree** using [Stonecutter](https://stonecutter.kikugie.dev/) (`dev.kikugie.stonecutter`), layered with `dev.kikugie.loom-back-compat`.

- All source lives once in `src/main/java` / `src/main/resources` — **never edit anything under `versions/`**, it's generated build output (each subfolder is a per-version working copy Stonecutter creates from `src`).
- The active version for IDE editing/running is set in `stonecutter.gradle.kts` (`stonecutter active "26.1"`) — this is what `versions/<active>` reflects and what a bare `./gradlew build` targets.
- Version-conditional code uses Stonecutter comment preprocessing and the `replacements.string(...)` block in `stonecutter.gradle.kts`, e.g. the MC 26.2 screen-access API rename (`mc.screen` → `mc.gui.screen()`) and the HUD split out of `Gui` (`mc.gui.getChat()` → `mc.gui.hud.getChat()`) are handled there, not with runtime version checks.
- Per-version dependency values (Fabric API, UILib, MidnightLib, HM API, ModMenu versions) live in `stonecutter.properties.toml` under `["26.1"]` / `["26.2"]` sections; shared values (mod id/name/version, fabric loader) are at the top of that file.

Common commands (run from repo root; `gradlew`/`gradlew.bat` are the Stonecutter root wrapper):

```
./gradlew build                     # builds every configured version (26.1 and 26.2)
./gradlew :26.1:build               # builds a specific version explicitly
./gradlew :26.1:buildAndCollect     # builds + copies jar/sources jar into build/libs/<mod.version>/
./gradlew :26.1:runClient           # launches the game (loom), active version's run config
./gradlew publishToAllPlatforms     # sequential Modrinth+CurseForge publish across all release versions (needs MODRINTH_TOKEN/CURSEFORGE_TOKEN)
```

There is no `chiseledBuild` task registered in this project — a bare `./gradlew build` already covers every version.

There is no test suite in this repo currently — `./gradlew build` (compile + jar + `processResources`) is the only automated check.

Java 25 toolchain (Adoptium) for all versions; `enhancedsoundcontrol.mixins.json` is at `compatibilityLevel` JAVA_25 accordingly.

The shared `run/` directory (game instance, options, worlds) is intentionally shared across all versions (`runDir = "../../run"` in `build.gradle.kts`) so login/worlds/settings persist regardless of which version you launch.

## Architecture

**Entry point**: `EnhancedSoundControl` (`ClientModInitializer`) wires up MidnightLib config init, `SoundTweaks.load()`, `HypixelLocation.init()`, a sound-played listener that feeds `RecentSounds`, a per-tick debounced-save hook, and the `/soundcontrol` client command.

**Playback hook — `mixin/SoundEngineMixin`**: the only mixin in the mod, targeting `SoundEngine`.
- `@Inject` at `play()` HEAD rolls frequency but **does not cancel** — it only records the verdict in a `WeakHashMap` (`ROLL_CACHE`) keyed by instance. Looping sounds roll once per instance unless `reRollLoopingSounds` is enabled. It early-outs on `frequency >= MAX_FREQUENCY` before touching that cache — silent mode makes `getEffective` non-null for *every* sound, so without it every looping sound would take a cache entry.
- `@WrapOperation` around `calculateVolume(float, SoundSource)` scales volume, applied at both call sites (initial gain and ticking-sound updates) so amplification above 100% (which vanilla's own volume field can't do — it clamps to `[0,1]`) works for continuously-updated sounds too. It is also where a **lost frequency roll becomes volume 0**. The cache lookup is gated behind `frequency < MAX_FREQUENCY` so untouched and volume-only sounds never touch the map; a missing entry means "play", which is what lets a live frequency change un-silence an instance already in flight.
- Every rolled instance is cached, not just looping ones — the volume hook re-runs each tick for ticking sounds, so a verdict must outlive the single `play()` call that produced it or a suppressed sound would flicker.
- Both hooks resolve tweaks via `SoundTweaks.getEffective(id)`, which is island-aware. Preview playback (the edit panel's Test button) is exempted from the frequency roll via `SoundTweaks.isPreview(instance)` but still gets the volume tweak.

**`sound/SoundTweaks`** (+ package-private **`sound/SoundTweaksIo`**): the tweak store and its persistence (`config/enhancedsoundcontrol.tweaks.json`, debounced 1.5s after the last change, flushed on client stop). Each sound has a base ("Everywhere") tweak plus a map of SkyBlock island-mode-key → override tweak; a sound with nothing customized isn't stored at all. `SoundTweaks` owns the in-memory store, the public API, and the debounce decision; `SoundTweaksIo` owns the file path, Gson, and the formats (v3 = two profiles; v2 = flat `"sounds"` + learned island names; legacy v1 flat files load as base-only — both older formats load into the normal profile). Two resolution methods that are easy to confuse:
- `getEffective(id)` — **playback** resolution: current island's override if the player is on that island, else base, else the baseline (`null` in normal mode = untouched, the mixin's fast-path early-out; `MUTED` in silent mode, where no such fast path exists).
- `resolveForTarget(id, mode)` — **UI** resolution for an explicitly chosen scope; `null` mode means "Everywhere".

**Baselines / silent mode**: the store holds **two independent profiles** — `NORMAL_TWEAKS` and `SILENT_TWEAKS` — selected by `EnhancedSoundControlConfig.silentMode`, each with its own *baseline*, the values a sound plays at when nothing is stored for it:

| Profile | Baseline | An entry means |
|---|---|---|
| normal | `DEFAULT` (100/100) | turn this one down/up — a blocklist |
| silent | `MUTED` (0/100) | let this one through — an allowlist |

Everything baseline-sensitive compares against `baseline()`, **not** against `DEFAULT`. The critical one is `setScoped`: it prunes a base equal to the baseline, so in silent mode writing 100/100 *stores* an entry instead of deleting one. `Tweak.isBaseline()` is the mode-aware sibling of `isDefault()` (which still means literally 100/100) and `summarize()` is mode-aware too. Keep the profiles separate — sharing one set would turn every normal-mode volume reduction into a pre-allowed silent-mode entry. `SoundTweaksIo` writes through `putLoaded` + `pruneLoaded()` rather than `setScoped`, because the inactive profile must not be pruned against the active profile's baseline.

**Nothing in the mod silences a sound by cancelling `play()` — every path does it with volume 0.** `SoundEngine.play` notifies its `SoundEventListener`s *after* `calculateVolume` but *before* it bails on `volume == 0` (`play()` lines ~388 and ~397 respectively), so a silenced sound is still seen by everything listening for it: the mod's own `RecentSounds`, vanilla subtitles, and any other mod reacting to sound cues. A HEAD cancel is invisible to all of them — it would leave Recent permanently empty, make silent mode's allowlist workflow impossible, and (the reason frequency was converted to this scheme) silently break third-party mods that key off sound events. Don't "optimize" either path back into a cancel.

Vanilla's own `volume == 0` check then returns `NOT_STARTED` before `channelAccess.createHandle`, so a silenced one-shot costs no channel. Instances reporting `canStartSilent()` (ticking/looping sounds) and `SoundSource.MUSIC` are the exception and do keep a silent channel. Consequence of the whole approach: vanilla subtitles still show for muted *and* frequency-suppressed sounds.

A `revision()` counter bumps on every mutation; GUI components key their caches and rebuilds off it rather than diffing state.

**`hypixel/HypixelLocation` + `hypixel/SkyBlockIslands`**: island tracking is decoupled from tweak logic. `HypixelLocation` listens to HM API's `hyevent:location` packets (network thread, `volatile` state) to know the current SkyBlock mode key, clearing it on disconnect or non-SkyBlock/error responses. `SkyBlockIslands` maps mode keys to display names, has a built-in table for known islands, and "learns" unknown ones from live location packets (persisted so newly-added Hypixel islands are usable immediately, and so a sound edited against a since-renamed/removed island keeps a readable name).

The `hypixel` package must not depend on `sound` — that was the project's only package cycle. Learning fires a `volatile` `SkyBlockIslands.setOnLearned(...)` callback instead, wired to `SoundTweaks::islandNamesChanged` in `onInitializeClient` **before** `SoundTweaks.load()` / `HypixelLocation.init()`. Keep it that way.

**GUI (`gui/`)**: `SoundControlScreen` + `SoundControlState` (a shared singleton holding search/tab/selection state, so the menu reopens where you left it) drive `components/`. The list area is a **sheet machine** — `SoundControlState.Sheet` is `NONE` (the sound list), `ISLAND_EDITOR`, or `COPY_PICKER`, and the island UIs replace the list in place rather than opening sub-screens.

- `ListTabComponent` (Recent/All/Edited tabs) → `SoundEntryRow` → `RowHitBox`; `SoundListComponent` scrolls them via `CullingScrollWidget`.
- `SoundEditPanel` (right pane: Test, Reset, "Edit per island") and `IslandEditorComponent` (per-island pane) both embed `TweakSliderGroup` — the shared Volume/Frequency `PercentSlider` pair, revision-keyed store sync, and write-back. **Slider logic belongs in `TweakSliderGroup`, not in either panel**; that duplication was already removed once.
- `CopyIslandsComponent` is the explicit copy-to-islands sheet — nothing is written until confirm.
- The header's mode button (at x=8, where the title text used to be drawn — 8 + 96 + 8 is exactly `SIDE_RESERVE`, so no other layout math changed) toggles silent mode behind the standard 3-click `ConfirmClicks`, in both directions. `applyMode` replaces the screen outright rather than patching it, because the silent-mode banner shifts every content offset.

Silent mode changes labels, not structure: Edited tab → "Allowed", Reset all → "Clear list", `SoundEditPanel`'s Reset → Allow/Mute, and `IslandEditorComponent`'s single action button → Remove override / Allow here / Mute here (`actionFor` is recomputed at both render and click time so the label and the action can't disagree). Its status line is phrased around outcome rather than override presence, and splits "override + audible" on whether the base is audible — the override grants permission when everything is muted, but only changes the value when the sound is already allowed. Prefer this label-level approach over new widgets; a per-row allow/mute toggle was considered and rejected as buying one click for a hit target on every row.

Island-scoping contract (previously in a since-deleted `island-scope-spec.md`; now carried by the class javadocs): selecting an island **never** writes; only a slider drag writes; programmatic `setPercent` must stay silent; `TweakSliderGroup`'s `requireScope` flag is what stops the island editor writing while no island is picked. The main-panel sliders always edit the "Everywhere" base, on or off SkyBlock.

Shared GUI helpers, so new code doesn't re-grow the duplication: `UiColors` (ARGB constants), `ConfirmClicks` (the triple-click "Sure? (n)" state machine — public, since `SoundControlScreen` lives in `gui` rather than `gui.components`), `IslandRows` (island name + "(here)" + override-summary row drawing), `util/TextUtil.titleCaseWords`, `SoundNames` (display names, plus `normalizeQuery`/`matchesNormalized` — the cached search path; don't lowercase per-id in a filter loop).

**Localization**: all user-facing text lives in `assets/enhancedsoundcontrol/lang/en_us.json`. Go through `util/Lang` — `Lang.text(key, args)` for anything taking a `Component`, `Lang.get(key, args)` only where a raw String is needed for measuring/truncation; both prefix `enhancedsoundcontrol.gui.`. **Don't add `Component.literal` with English text.** Two literals are intentional: the raw sound-id row tooltip and the `✕` close glyph. Note that `SoundNames.CATEGORIES`/`categoryOf` return stable lowercase *keys* that drive the All-tab filter by `equals()` — translate them only at draw time via `SoundNames.categoryLabel`, and likewise `SoundControlState.Tab` holds a key, not a label. Literal `%` in a lang string must be written `%%`.

**Config**: two independent systems — `config/EnhancedSoundControlConfig` (MidnightLib-backed, user-facing toggles like `modEnabled`, `silentMode`, `reRollLoopingSounds`, `requireModifierKey`, live-editable via Mod Menu, stored at `config/enhancedsoundcontrol.json`) vs. `sound/SoundTweaks`' own JSON file (per-sound data, not exposed through MidnightLib). `silentMode` is the single source of truth for which profile is active — `SoundTweaks` reads it rather than mirroring it, so toggling it from Mod Menu can't desync. Write it through `SoundTweaks.setSilentMode` (persists + bumps the revision); the sound menu's mode button does.

**Threading**: `getEffective` is read from sound-engine threads, `HypixelLocation`/`SkyBlockIslands` are written from the network thread, and the GUI writes from the render thread. `SoundTweaks`' maps are `ConcurrentHashMap` and its mutable scalars `volatile` for that reason — don't swap them back to plain `HashMap`/fields. The MidnightLib config statics (`modEnabled`, `silentMode`, …) are deliberately *not* volatile, matching the framework's own field handling; a stale read only misapplies the previous value to a single sound.

**Performance constraint**: `RecentSounds.record` and the mixin's `getEffective` lookup are the only code that runs while the menu is closed, i.e. on every sound the game starts. Keep both allocation-free and O(1); see the perf entry in `IMPLEMENTATION_LOG.md` for what was already tuned (and why `CullingScrollWidget` exists).

## External dependencies of note

- **UILib** (`com.daqem.uilib`) — the menu/widget framework the GUI is built on.
- **MidnightLib** — settings framework; bundled/embedded in the built jar (`include(...)` in `build.gradle.kts`), not a runtime-only dependency.
- **HM API** (`net.azureaaron:hm-api`) — Hypixel Mod API client; also embedded. This is what makes SkyBlock island detection possible without server-side support.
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
