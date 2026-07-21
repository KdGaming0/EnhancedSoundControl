<div align="center">

[![Available on Modrinth](https://raw.githubusercontent.com/intergrav/devins-badges/c7fd18efdadd1c3f12ae56b49afd834640d2d797/assets/cozy/available/modrinth_vector.svg)](https://modrinth.com/mod/enhanced-sound-control)
[![Chat with us on Discord](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/social/discord-plural_vector.svg)](https://discord.gg/FCPP2WPZ3U)
[![Requires Fabric API](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/requires/fabric-api_vector.svg)](https://modrinth.com/mod/fabric-api)

</div>
<div align="center">

[![Modrinth Downloads](https://img.shields.io/modrinth/dt/enhanced-sound-control?color=00AF5C&label=downloads&logo=modrinth&style=flat-square)](https://modrinth.com/mod/enhanced-sound-control)
[![Join Fluxer](https://img.shields.io/badge/Join-Fluxer-5865F2?style=flat-square)](https://fluxer.gg/3jJy9cp6)

# Enhanced Sound Control

**Precise control over every sound in the game — per-sound volume up to 200%, adjustable play frequency, or a full mute, all from one searchable menu.**
</div>

## Features

### Per-Sound Volume
Set any sound's volume between **0% and 200%**. Unlike the vanilla options, going above 100% genuinely amplifies — quiet sounds you keep missing can finally be heard, and loud ones can be tamed. Changes apply instantly to new and already-playing sounds alike.

### Per-Sound Frequency
Thin out repetitive sounds without silencing them completely. At **70% frequency** a sound only plays 70% of the time; at **0%** it's muted entirely. Perfect for sounds that are fine occasionally but annoying on repeat. Looping sounds roll once and keep their result for their lifetime — or enable re-rolling in the config.

### Recent Sounds Tab
A live feed of every sound event as it plays, newest first, with play counts and how long ago it fired. Hear something annoying? Open the menu and it's right at the top, ready to edit. The list can be paused while you work — recording keeps going in the background.

### All Sounds Tab
Browse and search every registered sound event in the game, with a category filter — **Blocks, Entities, Items, Music, UI, Ambient, and Other**. Sounds are shown with their vanilla subtitle names ("Creeper hisses") so you don't have to decode raw ids.

### Edited Tab
Everything you've tweaked in one place, with a summary of each change ("Vol 70% · Freq 10%"). Reset sounds individually, or clear them all at once.

### Edit Panel
Select any sound to get **Volume** and **Frequency** sliders, a **Test** button that previews the sound with your volume tweak applied, and a **Reset** button. The menu is styled after modern vanilla screens, doesn't pause the game, and stays live while it updates. Changes save automatically.

---

## Configuration

Open the sound menu with **`/soundcontrol`**. Settings are available via the **Settings** button in the menu or **Mod Menu → Enhanced Sound Control → Config**. Enhanced Sound Control uses MidnightLib, so all options are editable in-game with live saving.

| Option | Description |
|--------|-------------|
| Mod Enabled | Master toggle for all sound tweaks. |
| Live-Update Recent List | Refresh the Recent tab as new sounds play. |
| Strip "minecraft:" Namespace | Show `entity.creeper.hurt` instead of `minecraft:entity.creeper.hurt`. |
| Re-Roll Looping Sounds | Re-roll the frequency check on every loop instead of once per sound. |
| Recent List Size | How many recent sounds to remember (10–50). |

Per-sound tweaks are stored separately in `config/enhancedsoundcontrol.tweaks.json`.

---

## Installation

1. Install Minecraft with **Fabric Loader** for 26.1+.
2. Download the latest `.jar` from [Modrinth](https://modrinth.com/mod/enhanced-sound-control).
3. Place **Fabric API** and **UI Lib** in your `mods` folder. MidnightLib is bundled inside the Enhanced Sound Control jar — no separate download needed.
4. Launch the game and run `/soundcontrol`.

## Support & Community

Found a bug or have a feature request? Come say hi.

[![Chat with us on Discord](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/social/discord-plural_vector.svg)](https://discord.gg/FCPP2WPZ3U)
[![Join Fluxer](https://img.shields.io/badge/Join-Fluxer-5865F2?style=flat-square)](https://fluxer.gg/3jJy9cp6)

## Support the Project

If you'd like to support continued development, you can do so on **Ko-fi** — every contribution is appreciated.

[**Support on Ko-fi →**](https://ko-fi.com/kdgaming1)

## Credits & Attribution

- [UI Lib](https://daqem.com/projects/ui-lib) by Daqem — the menu framework
- [MidnightLib](https://midnightdust.eu/wiki/midnightlib/) by MidnightDust — configuration

> AI tools were extensively used during the creation of this project.
