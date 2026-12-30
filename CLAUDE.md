# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Enhanced Sound Control — a Fabric and NeoForge client mod for Minecraft giving per-sound-event volume, play-frequency and mute control from an in-game menu, with optional per-SkyBlock-island overrides on Hypixel. This branch is a from-scratch rewrite (see Architecture).

## Build system: Stonecutter multi-version, multi-loader

This project targets multiple Minecraft versions (26.1, 26.2, 26.3 and 26.4) on two loaders (Fabric, NeoForge) from **one shared source tree** using [Stonecutter](https://stonecutter.kikugie.dev/) (`dev.kikugie.stonecutter`). Stonecutter's "split buildscript" layout: one project per version and loader (`26.3-fabric`, `26.3-neoforge`, …, declared by `mc(...)` in `settings.gradle.kts`), each built by its loader's script — `build.fabric.gradle.kts` (Loom via `dev.kikugie.loom-back-compat`) or `build.neoforge.gradle.kts` (ModDevGradle `net.neoforged.moddev`).

- All source lives once in `src/main/java` / `src/main/resources` — **never edit anything under `versions/`**, it's generated build output (each subfolder is a per-project working copy Stonecutter creates from `src`).
- The active project for IDE editing/running is set in `stonecutter.gradle.kts` (`stonecutter active "26.3-fabric"`) — this is what `versions/<active>` reflects and what the IDE edits and runs. A bare `./gradlew build` still builds every project.
- Loader-conditional code uses the Stonecutter constants `fabric` / `neoforge` (`//? if fabric`, from the project name). Keep loader code out of the shared code: `loader/FabricEntrypoint` and `loader/NeoForgeEntrypoint` (each file wholly inside its condition; use only `//` comments there, since the inactive one becomes a block comment) subscribe to their loader's events and call `EnhancedSoundControl`'s handlers; `Platform` holds the rest (`configDir()`, `SKYBLOCK`). Resources: `fabric.mod.json` and `META-INF/neoforge.mods.toml` are both templates, each excluded from the other loader's jar.
- Version-conditional code uses Stonecutter comment preprocessing and the `replacements.string(...)` block in `stonecutter.gradle.kts`, e.g. the MC 26.2 screen-access API rename (`mc.screen` → `mc.gui.screen()`) and the HUD split out of `Gui` (`mc.gui.getChat()` → `mc.gui.hud.getChat()`) are handled there, not with runtime version checks.
- Per-version dependency values (NeoForge, Fabric API, MidnightLib, HM API, ModMenu versions, NeoForge's Maven `mod.mc_range`) live in `stonecutter.properties.toml` under `["26.1"]` / `["26.2"]` / `["26.3"]` / `["26.4"]` sections; shared values (mod id/name/version, fabric loader, Enhanced UI) are at the top of that file. Sections are matched by project name by default, so both buildscripts call `sc.properties.tags(...)` with the project name minus its loader. `deps.midnightlib_version` has no loader suffix; each script appends `-fabric` / `-neoforge`. The Loom version is **not** there: loom-back-compat 0.4.3 reads `loomx.loom_version` only as a Gradle property, so it lives in `gradle.properties`.
- ResourcePackCached (`deps.rpc_version`) is pinned by Modrinth version **ID**, not version number — `1.3.0-fabric` names both a 1.20.3–1.21.11 build and the 26.x build, and the Modrinth maven resolves the wrong one.

Common commands (run from repo root; `gradlew`/`gradlew.bat` are the Stonecutter root wrapper):

```
./gradlew build                          # builds every project (26.1/26.2/26.3/26.4 × fabric/neoforge)
./gradlew :26.3-fabric:build             # builds one project explicitly
./gradlew :26.3-fabric:buildAndCollect   # builds + copies jar/sources jar into build/libs/<mod.version>/
./gradlew :26.3-fabric:runClient         # launches the game (Fabric)
./gradlew :26.3-neoforge:runClient       # launches the game (NeoForge)
./gradlew publishToAllPlatforms          # sequential Modrinth+CurseForge publish across all projects (needs MODRINTH_TOKEN/CURSEFORGE_TOKEN)
```

There is no `chiseledBuild` task registered in this project — a bare `./gradlew build` already covers every project. Jars and published versions carry the loader (`…+26.3-neoforge.jar`, `v1.0.0-mc26.3-neoforge`); both loaders publish to the same Modrinth/CurseForge projects.

There is no test suite in this repo currently — `./gradlew build` (compile + jar + `processResources`) is the only automated check.

Java 25 toolchain (Adoptium) for all versions; `enhancedsoundcontrol.mixins.json` gets `compatibilityLevel` from `processResources` (`${java}` → `JAVA_25`). Gradle **itself** must also run on Java 25 (Stonecutter 0.10 and Loom 1.19 require it): `gradle/gradle-daemon-jvm.properties` pins the daemon to Adoptium 25 and Gradle downloads it if missing. Regenerate it with `./gradlew updateDaemonJvm --jvm-version=25 --jvm-vendor=adoptium`. IntelliJ gets a `<version>-<loader> - Client` run configuration per project on Gradle sync: ModDevGradle's are Application configurations using the IntelliJ **project SDK** (must be a Java 25 JDK); Loom's (`runConfigs.named("client")` turns on `ideConfigGenerated`, which Loom does only for a root project) are Gradle configurations running `:<project>:runClient`, so they use the toolchain like the `runClient` tasks.

The shared `run/` directory (game instance, options, worlds) is intentionally shared across all versions and both loaders (`runDir = "../../run"` in `build.fabric.gradle.kts`, `gameDirectory` in `build.neoforge.gradle.kts`) so login/worlds/settings persist regardless of which version you launch.

## Architecture

**This is the `rewrite` branch**, written fresh for 26.3 and backported to 26.1/26.2 with Stonecutter conditions (`//? if >=26.2` / `>=26.3`) and the screen replacements; write new code against 26.3 (Fabric is the active project) and check every version and loader with a full `./gradlew build`. The old implementation is on `main` but is not a model for this code. The sound menu was built from the 18-step "Sound menu plan"; `IMPLEMENTATION_LOG.md` has a per-step entry with the reasoning.

`EnhancedSoundControl` is the shared core (the loader entry points call its `init()` and event handlers: start/end tick, client started, disconnect, level change, stopping). It creates the long-lived singletons as `public static final` fields: `SOUND_SETTINGS` (store), `PLAY_LOG`, `SOUND_FINDER`, `VISITED_ISLANDS`, `ISLANDS`. Everything runs on the client thread except `GainLimit` (sound thread).

Packages under `com.github.kdgaming0.enhancedsoundcontrol`:

- **`settings`** — the data model and its only writer. `SoundSettings` (immutable) → per `SoundMode` (Normal/Silent, each its own list and baseline) a `SoundProfile` → per sound id a `SoundEntry` (an Everywhere `SoundTweak` plus island overrides) → `SoundTweak(volume 0–200, frequency 0–100)`. `SoundScope` is Everywhere or a lowercase island key. `SoundSettingsStore` swaps whole snapshots on every edit (readers never see half an edit; `restore` puts an earlier `snapshot()` back, for undo) and saves `config/enhancedsoundcontrol.tweaks.json` 20 ticks after the last change; `SoundSettingsJson` reads/writes it with schema migration. Store semantics: `get` shows a scope's value or its fallback (Everywhere → mode baseline, island → Everywhere); `resolve` is what playback uses (island override, else Everywhere, else baseline); island overrides are kept even when equal to Everywhere until removed.
- **`config`** — `ModConfig` (MidnightLib, `config/enhancedsoundcontrol.json`): Mod enabled (`modEnabled`: off plays everything as vanilla, except Test previews), `soundMode` (a `SoundMode`, read through `activeMode()`; `register` turns a pre-1.0 `"silentMode": true` into Silent), `listedVolumeBase` (what a set volume is a percentage of), `reRollLoopingSounds`, `hideMutedSubtitles` (see `playback`), `menuTheme` (a `UiThemeMode`, default Transparent; the menu's theme button sets it too), `modifierKey` (held with the menu key; `ModifierKey.isHeld()`), `hideMinecraftNamespace` (see `catalog/SoundIds`) and `recentListSize` (cap on `PlayLog`'s heard sounds). Gson loads an unknown enum name as null, so the `loadValuesFromJson` override puts those back to their default: add any new enum setting there. `onTabInit` adds an Open Sound Menu row that saves like Done first (MidnightLib's Esc/Cancel reload the file, dropping unsaved edits).
- **`playback`** — applying settings. `mixin/SoundEngineMixin` wraps vanilla's one volume calculation (`calculateVolume(float, SoundSource)`, from both `play` and the per-tick recalculation) and calls `SoundPlayback`: resolve with the current island, mute by returning volume 0 (never cancel `play`, so other mods' sound listeners still fire), roll Frequency per instance as a kept number 0–99 that plays while below Frequency (`WeakHashMap`; the slider acts live and looping sounds don't flicker), drawn again when the sound's own volume goes from 0 to above 0 if `reRollLoopingSounds` (a minecart starting to move). `mixin/ChannelMixin` (head of `Channel.setVolume`, so every path) calls `GainLimit` to raise a channel's OpenAL gain cap the first time its volume goes above 1.0, so 200% is really louder; each sound gets a fresh source, so the cap is never lowered. `mixin/SubtitleOverlayMixin` cancels vanilla's subtitle for a play `SoundPlayback.isSilent` (0% volume or lost Frequency roll, making the roll early since listeners fire before the volume check) when `hideMutedSubtitles` is on; other listeners still get every play. `SoundPreview` is the Test button's sound: it carries its own volume, ignores Frequency and is not logged.
- **`heard`** — what was actually heard. `PlayRecorder` is a vanilla `SoundEventListener` (fires before the volume check, so muted sounds are still recorded) that adds a `SoundPlay` (id, category, position, world number, time, `PlayContext`: nearest entity within 2 blocks, block, "at you" + held item) to `PlayLog` (last 512 plays + a `HeardSound` summary for the latest `recentListSize` ids, in a `LinkedHashMap` moved with `putLast` on each play and trimmed from the front — not access-ordered, since `heard()` is read every frame; memory only; on disconnect or a new client level the plays are cleared and the world number bumped, so `PlayLog.isHere` drops older positions — every Hypixel island is the same dimension). `PlayDescription` words it, separately for when ("×12 · 3s ago") and where ("4 blocks NE · near Cow"). Context is a hint, never a filter.
- **`catalog`** — `SoundCatalog` turns `SoundManager.getAvailableSounds()` into `CatalogEntry(id, name = subtitle or id, categories, plainName)` (`plainName` is `name.getString()` made once; sort and rows read it, never `getString()` per call), rebuilt each time the menu opens. Categories are the heard ones, else guessed from the id. `SoundIds.display` is how ids are shown (no `minecraft:` when `hideMinecraftNamespace`); copying and search use the full id.
- **`menu`** — the one-screen sound menu. `SoundMenu` owns the open key (S + `ModConfig.modifierKey`, default Left Alt) and one pending screen request: the key opens at `START_CLIENT_TICK` (opening a screen releases keys, so S doesn't walk the player back a tick), commands at end of tick (chat closes after them). The same key closes the menu (`SoundMenu.isMenuKey`, checked in `SoundMenuScreen.keyPressed`; ignored while a text box has focus if the modifier is None, Shift or Right Alt, `ModifierKey.typesText()`), as do Done and Esc. `SoundControlCommand`: `/soundcontrol` (menu), `/soundcontrol config` (settings). `WelcomeNotice`: a one-time chat message (welcome on a fresh install, update if `config/enhancedsoundcontrol.json` already existed before `MidnightConfig.register`; hidden `ModConfig.notice`/`noticeShown`), posted once per connection after 100 ticks in the world with no screen open, naming `SoundMenu.shortcut()` and a clickable `/soundcontrol`; done once the menu opens (`SoundMenuScreen.added()`), else after 3 posts. `SoundMenuState` holds the choices (view, query, categories, selected sound, picked islands; per-view `SoundSort` kept until the game closes) and outlives the widgets, as do `SoundListCard` and `SoundDetail`; its sets are replaced on every change, never edited in place, so they can be compared and kept.
- **`menu/SoundMenuScreen`** — an Enhanced UI `UiScreen`: a `UiToolbar` (title when it fits, Normal | Silent `UiSegmentedControl`, undo/redo, theme, settings, Done), `SoundListCard` at the left and `SoundDetail` at the right. On a big screen the menu, toolbar included, is one centred block of at most `MAX_MENU_W` (list 450px, details 290px). `build()` runs again after every change, so keep state outside widgets and give each a stable key (keeps focus and scroll). Changes to sound settings go through `change` (one undo step) or `changeLive` (inside a slider drag, which is one step as a whole), never straight to the store, or undo misses them. The `UiHistory` holds `SoundSettings` snapshots and lasts until the menu closes; undoing also switches to the mode the change was made in. `tick()` rebuilds when the detail cards are out of date (which covers the island changing), but not during a drag or with a popup open. Only Reset all asks first (`UiConfirm`), and mentions island overrides only if there are any. Esc closes at once unless a search is typed. The menu doesn't pause the game, so `added()` resumes sounds a pausing screen opened from it (the settings) paused; vanilla resumes only when no screen is open.
- **`menu/SoundListCard`** — the left card: views (`SoundView`: Recent/All/Edited) and Reset all, search (`SoundSearch`), Sort and Categories dropdowns (on a row of their own when search would get under 100px), and a `UiVirtualList` of `SoundRow`s. In Silent mode the card's title says unedited sounds are muted. The rows are worked out again only when the `Filter` record, or the settings/log version it follows, changes; new plays are held back while the mouse is over the list and limited to one a second. A changed filter scrolls to the top. The card is only as high as its rows need (`showRows`). The search field is the one widget kept between builds, so typing goes on as it was. A `SoundRow` is not a widget: two lines (name, `SoundSummary`, when; category · id, where), its texts made when first drawn, "when" cut before the name and the id before where, with cut text in a tooltip. `SoundSummary` is plain text ("Vol 50% · 2 islands", "Muted") for what plays on the current island; the island count shows only on SkyBlock. Edited rows have a reset icon at the right end (red while hovered), which resets island overrides too; Delete does the same for the selected row.
- **`menu/SoundDetail`** — the right cards, in a `UiSidebar` inside a `UiScrollArea`: the sound (category, id, heard, where, Copy id / Test / Show in world), Playback (on SkyBlock the Editing checklist and a status line; Volume and Frequency `UiSlider`s with reset buttons) and, on SkyBlock, Island overrides with a remove button each. Several islands can be edited at once; differing values show as `UiSlider.MIXED`. Off SkyBlock, a sound with island values gets a note to join SkyBlock to edit them. `isOutdated()` compares a `Shown` record with how things are now. Text that can change at any time is a `Line` read every frame, worded by `HeardText`, which makes a text again only when something in it changes.
- **`finder`** — Show in world. `SoundFinder` (one sound for `ModConfig.showInWorldDuration` seconds, default 15; markers are that sound's `PlayLog` plays, fading over 5 s) and `FinderHud`, a Fabric `HudElement` / NeoForge `GuiLayer` (below chat) that projects positions with `GameRenderer.projectPointToScreen` (so markers show through walls and F1 hides them) and draws edge arrows using the camera's axes. Ends when the menu opens, on a new client level or disconnect.
- **`island`** — Fabric only in effect: HM API is Fabric-only, so on NeoForge `IslandTracker` never subscribes, there is never an island and `Platform.SKYBLOCK` is false (island values in the file are kept but never shown or applied; `SoundDetail` hides its "join SkyBlock" note). `IslandTracker` subscribes to HM API `LocationUpdateS2CPacket`; the island is the `mode` when `serverType` is `SKYBLOCK`. `VisitedIslands` keeps key → Hypixel's display name (`map`; a blank one never replaces a known one) in `config/enhancedsoundcontrol.islands.json`, falling back to `enhancedsoundcontrol.island.<key>` lang names, then the title-cased key; the island selector lists those, `KNOWN_ISLANDS` and islands with overrides.

There is no `ui` package: widgets, popups, colours and icons come from Enhanced UI (see below). Ask `SoundMenuScreen.THEME` for colours and sprites while drawing and never cache them, since the theme can change at any time; `UiTheme.ON_DARK` is for text drawn straight over the world (the menu's title, `FinderHud`). A part only this mod needs belongs here, one other mods could use belongs in the library.

Convention carried over: all user-facing text goes in `assets/enhancedsoundcontrol/lang/en_us.json` (literal `%` must be written `%%`), not `Component.literal` with English text.

## External dependencies of note

- **Enhanced UI** (`com.github.kdgaming0:enhanced-ui-<loader>`, mod id `enhanced_ui`) — the Enhanced mods' own menu library, which the sound menu is built on (`UiScreen`, `UiWidget`, `UiVirtualList`, …); embedded in the built jar like MidnightLib. Both buildscripts get it only from `https://maven.kdhub.dev/releases` (public, no login), not the local Maven, so a new version must be released there (`./gradlew publish` in the Enhanced-UI repo) before raising `deps.enhanced_ui`; each script appends `+<minecraft>`.
- **MidnightLib** — settings framework; bundled/embedded in the built jar (`include(...)` on Fabric, `jarJar(...)` on NeoForge), not a runtime-only dependency. On NeoForge it adds the mod list's Config button itself (no Mod Menu there).
- **HM API** (`net.azureaaron:hm-api`) — Hypixel Mod API client; also embedded, Fabric only. Enables SkyBlock island detection without server-side support.
- **fabric.mod.json and META-INF/neoforge.mods.toml are templated** — placeholders like `${id}`, `${version}`, `${minecraft}`, `${enhanced_ui}` are expanded by the `processResources` task from Stonecutter properties; don't hand-edit resolved values into the checked-in template files. (`processResources` also runs `expand` over `*.mixins.json`, so `$`/`${` in those files is meaningful.)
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
