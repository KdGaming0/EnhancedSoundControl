<div align="center" style="text-align: center">

[![Available on Modrinth](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/modrinth_vector.svg)](https://modrinth.com/mod/enhanced-sound-control) [![Chat with us on Discord](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/social/discord-plural_vector.svg)](https://discord.gg/FCPP2WPZ3U) [![Supported on Fabric](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/supported/fabric_vector.svg)](https://modrinth.com/mod/enhanced-sound-control/versions?l=fabric) [![Available for NeoForge](https://raw.githubusercontent.com/cassiancc/Cassians-Badges/refs/heads/main/cozy/NeoForge.svg)](https://modrinth.com/mod/enhanced-sound-control/versions?l=neoforge)

[![Modrinth Downloads](https://img.shields.io/modrinth/dt/enhanced-sound-control?color=00AF5C&label=downloads&logo=modrinth&style=flat-square)](https://modrinth.com/mod/enhanced-sound-control) [![Join Fluxer](https://img.shields.io/badge/Join-Fluxer-5865F2?style=flat-square)](https://fluxer.gg/3jJy9cp6)

# Enhanced Sound Control

**Change the volume and how often any sound plays, or mute it, from one searchable menu. See where a sound came from, and on Hypixel SkyBlock give sounds different values for each island.**

</div>

<div align="center" style="text-align: center">

<img src="https://raw.githubusercontent.com/KdGaming0/EnhancedSoundControl/main/docs/images/hero.webp" alt="Opening the sound menu, picking Minecart rolls from the Recent list, turning up its Volume and Frequency, then pressing Show in world" width="900">

</div>

## Features

- **[Sound Menu](#sound-menu):** Every sound in the game in one menu, with Recent, All, and Edited tabs, search, sorting, and category filters.
- **[Volume](#volume):** Set any sound from 0% to 200%.
- **[Frequency](#frequency):** Make a sound play only some of the time — great near noisy farms.
- **[Where a Sound Came From](#where-a-sound-came-from):** See how often a sound played, how long ago, how far away, and what it was near.
- **[Show in World](#show-in-world):** Markers show where a sound is playing.
- **[Silent Mode](#silent-mode):** Mute everything and only hear the sounds you choose to turn up.
- **[Island Settings](#island-settings-hypixel-skyblock-fabric-only):** Give a sound different settings on each Hypixel SkyBlock island. (Fabric only)

### Sound Menu

<img src="https://raw.githubusercontent.com/KdGaming0/EnhancedSoundControl/main/docs/images/sound-menu.webp" alt="The sound menu: the Recent list on the left with Bell rings selected, and its Volume set to 150% in the panel on the right" width="450" align="right" style="float: right; margin-left: 16px">

Press <kbd>Left Alt</kbd> + <kbd>S</kbd> or type `/soundcontrol` to open the menu. A list with recently played sounds is on the left, and the settings for the sound you select are on the right. Changes save automatically and apply right away.

- **Recent:** The sounds you just heard, newest first by default (you can change the sort order). Heard something loud? Open the menu, and it's right at the top ready to be turned down.
- **All:** Every sound in the game, including sounds from other mods and resource packs.
- **Edited:** Every sound you've changed, with a reset button on each row and a **Reset all** button.
- **Search** by name ("Creeper hisses") or by id (`entity.creeper.primed`).
- **Sort** by last played, most played, nearest, edited first, or name.
- **Categories:** Filter by Minecraft's sound categories (Music, Weather, Hostile, Blocks, and so on), plus **SkyBlock Music** on Hypixel SkyBlock. You can pick more than one.
- **Undo and redo:** Take back a change with the buttons at the top of the menu, or with <kbd>Ctrl</kbd> + <kbd>Z</kbd> and <kbd>Ctrl</kbd> + <kbd>Y</kbd>. Works until you close the menu.
- **Themes:** Switch between Transparent, Dark, and Light with the theme button at the top of the menu.

Each row shows the sound's name, category, and id, plus what you've changed, like **Vol 50%** or **Muted**.

In the panel on the right you can **Copy id**, press **Test** to hear the sound at the volume you set, and change its **Volume** and **Frequency**.

<br clear="right">

### Volume

Set any sound between **0% and 200%**. Make quiet sounds louder, make loud ones quieter, or set a sound to 0% to mute it.

By default, the volume you set is a percentage of what the sound would normally play at, so your vanilla Music & Sounds sliders still apply. With the **Vanilla sliders affecting edited sounds** setting, you can choose **Master + category** (default), **Master only** (ignores category sliders), or **None** (ignores all vanilla sliders). For example, if you set a sound to 50% and the Master slider is at 80%, the sound plays at 40% with **Master + category** or **Master only**, or at 50% with **None**.

### Frequency

Frequency is how often a sound plays. At **70%**, a sound plays about 70% of the time. At **0%**, it never plays.

Frequency also works on continuous sounds, like a riding minecart. With **New Frequency chance on restart** on (the default), the sound gets a new chance to play every time it starts up again, for example each time a minecart starts moving.

### Where a Sound Came From

<img src="https://raw.githubusercontent.com/KdGaming0/EnhancedSoundControl/main/docs/images/where-a-sound-came-from.webp" alt="Sound rows in the Recent list, with Cow moos selected showing ×38 · just now · 9 blocks NE · near Cow" width="450" align="right" style="float: right; margin-left: 16px">

Every sound you've heard shows how many times it played, how long ago, how far away and in which direction, and what it was near: a mob, a block, or you and the item you were holding. For example: `×12 · 3s ago` and `4 blocks NE · near Cow`.

<br clear="right">

### Show in World

<img src="https://raw.githubusercontent.com/KdGaming0/EnhancedSoundControl/main/docs/images/show-in-world.webp" alt="Show in world for Cow moos: markers over the cows in their pen, each with its distance" width="450" align="right" style="float: right; margin-left: 16px">

Select a sound you've heard and press **Show in world**. The menu closes, and for the next 15 seconds (configurable from 5 to 60 seconds in Settings) markers show where that sound plays, including through walls. Arrows at the edge of the screen point toward sounds behind you or out of view.

<br clear="right">

### Silent Mode

<img src="https://raw.githubusercontent.com/KdGaming0/EnhancedSoundControl/main/docs/images/silent-mode.webp" alt="The sound menu in Silent mode, with a red note in the header and the Edited list showing the few sounds turned back up" width="450" align="right" style="float: right; margin-left: 16px">

Turn the mod around: in Silent mode **every sound is muted**, and you raise the volume of only the sounds you want to hear. Switch between **Normal** and **Silent** with the switch at the top of the menu.

Each mode keeps its own list. Switching between them never changes your edits in the other mode.

<br clear="right">

### Island Settings (Hypixel SkyBlock) (Fabric only)

<img src="https://raw.githubusercontent.com/KdGaming0/EnhancedSoundControl/main/docs/images/island-settings.webp" alt="The Editing dropdown in the sound panel open on Hypixel SkyBlock, listing Everywhere and SkyBlock islands" width="450" align="right" style="float: right; margin-left: 16px">

On Hypixel SkyBlock, a sound can have different settings on each island. For example, you could mute block-breaking sounds in the Garden but keep them normal everywhere else.

- Use the **Editing** dropdown in the sound's panel to pick **Everywhere** or one or more islands using checkboxes. The panel shows whether the selected islands use their own values, the Everywhere values, or different values from each other.
- The dropdown lists all known SkyBlock islands, plus any other islands you've visited or set values for.
- Each island with its own values is listed under **Island overrides**, with a trash button that removes them.

While you're on an island, its settings apply. Everywhere else, including off SkyBlock, the Everywhere settings apply. This works in Silent mode too, so a sound can be let through on one island and stay muted on the rest.

Island settings are **Fabric only** and not available in NeoForge.

<br clear="right">

## Settings

Open the settings with the gear button at the top of the menu, `/soundcontrol config`, Mod Menu (Fabric), or the mod list (NeoForge).

| Setting                                | What it does                                                                                                    |
| -------------------------------------- | --------------------------------------------------------------------------------------------------------------- |
| Mod enabled                            | Off: every sound plays like vanilla, so you can compare. Your settings are kept.                                |
| Sound mode                             | Normal, or Silent: every sound is muted except the ones you give a volume.                                      |
| Vanilla sliders affecting edited sounds | Which vanilla volume sliders still affect sounds you set a volume for: Master + category, Master only, or none. |
| New Frequency chance on restart        | Continuous sounds get a new Frequency chance each time they start up again.                                     |
| Hide subtitles of muted sounds         | Hides subtitles for muted sounds and plays skipped by Frequency. Off by default.                                |
| Menu theme                             | Look of the sound menu: Transparent (default), Dark, or Light.                                                  |
| Sound menu modifier key                | The key you hold with <kbd>S</kbd> to open the menu: Alt, Shift, Control, or none.                              |
| Hide "minecraft:" in sound ids         | Shows `entity.cow.ambient` instead of `minecraft:entity.cow.ambient`. Copy id still copies the full id.        |
| Recent list size                       | How many different sounds the Recent list keeps (10–50, default 20).                                            |
| Show in world duration (seconds)       | How long markers stay active after clicking Show in world (5–60, default 15).                                   |

## Keybinds and Commands

| Action                    | Key / Command                                                           |
| ------------------------- | ----------------------------------------------------------------------- |
| Open or close the menu    | <kbd>Left Alt</kbd> + <kbd>S</kbd> (both can be changed, see below)     |
| Open the menu             | `/soundcontrol`                                                         |
| Open the settings         | `/soundcontrol config`                                                  |

Change <kbd>S</kbd> in **Options → Controls → Key Binds**, and <kbd>Left Alt</kbd> with the **Sound menu modifier key** setting. With the modifier set to none, <kbd>S</kbd> alone opens the menu, so pick a key nothing else uses.

## Installation

Client-side only. Putting it on a server does nothing.

**Fabric:** You need the [Fabric Loader](https://fabricmc.net/use/installer/), [Fabric API](https://modrinth.com/mod/fabric-api) and optionally [Mod Menu](https://modrinth.com/mod/modmenu).

**NeoForge:** You need [NeoForge](https://neoforged.net/).

Drop those and the [latest Enhanced Sound Control](https://modrinth.com/mod/enhanced-sound-control/versions) in your `mods` folder, and you are ready to play. Enhanced UI and MidnightLib (and HM API on Fabric) are included in the mod, so you don't need to download them. UI Lib is no longer needed since 1.1.0.

As of writing this, Enhanced Sound Control supports Minecraft 26.1, 26.2, 26.3, and 26.4 for Fabric and NeoForge. All supported versions are on the [versions page](https://modrinth.com/mod/enhanced-sound-control/versions).

If you want a complete modpack for Hypixel SkyBlock, you can use my [SkyBlock Enhanced modpack](https://modrinth.com/modpack/skyblock-enhanced). It comes with many SkyBlock mods, giving you everything you may need in one download.

## Compatibility

Should work with most mods. Muted sounds are still played at 0% volume instead of being cancelled, so other mods that react to sounds still notice them. Found a conflict? [Report it](https://github.com/KdGaming0/EnhancedSoundControl/issues).

## FAQ

**Is this allowed on Hypixel?**

It's client-side and only changes the sounds you hear. It doesn't automate anything or give an unfair advantage. As with any mod, use it at your own discretion.

**How do I open the menu?**

Press <kbd>Left Alt</kbd> + <kbd>S</kbd> in a world, or type `/soundcontrol`.

**I'm updating from 0.2.0. Will I lose my settings?**

Nope. Your sound settings carry over, and a copy of the old file is kept next to the new one. 1.0.0 is a full rewrite, so the menu looks different. The main changes are:

- The menu opens with <kbd>Left Alt</kbd> + <kbd>S</kbd> instead of <kbd>N</kbd>.
- The separate island editor is gone. Pick one or more islands under **Editing** in the sound's panel instead.
- The **Copy to...** button for islands, the **Allowed** tab, the **Allow** / **Mute** buttons, the **Pause** button, and the **Live-update recent list** setting were removed. The new menu covers what they were for.

## Support & Community

Found a bug or have a feature request? Come say hi.

- **Chat:** [Discord](https://discord.gg/FCPP2WPZ3U) or [Fluxer](https://fluxer.gg/3jJy9cp6)
- **Bug reports:** [GitHub Issues](https://github.com/KdGaming0/EnhancedSoundControl/issues)
- **Source code:** [GitHub](https://github.com/KdGaming0/EnhancedSoundControl)

If you'd like to support development, you can do so on [Ko-fi](https://ko-fi.com/kdgaming1). Every contribution is appreciated.

## Need a Minecraft Server?

[![Bisect Hosting Banner](https://www.bisecthosting.com/partners/custom-banners/8a1e1ba8-343f-4e31-a276-a1eba99388f3.webp)](https://www.bisecthosting.com/SBE)

Enhanced Sound Control is partnered with **Bisect Hosting**. They're great for modded Minecraft, set up fast, and their support actually answers. Use code **SBE** for **25% off** your first month.

👉 [Get a server here](https://www.bisecthosting.com/SBE). Every server bought through this link supports Enhanced Sound Control's development.

## Credits & Attribution

**Libraries**

- [Enhanced UI](https://github.com/KdGaming0/Enhanced-UI): the menu library of the Enhanced mods.
- [MidnightLib](https://modrinth.com/mod/midnightlib) by MidnightDust: the settings menu.
- [HM API](https://github.com/AzureAaron/hm-api) by AzureAaron: Hypixel Mod API client, used to detect SkyBlock islands.

**Inspiration**

- [Sound Controller](https://github.com/BVengo/sound-controller) by BVengo: the per-sound volume workflow, the 0–200% volume range, searchable and edited-sound lists, and test/reset controls.
- [SoundsBeGone](https://github.com/meza/SoundsBeGone) by Meza: the recently played sounds list and play frequency for repetitive sounds.

These projects inspired features and design. Enhanced Sound Control has its own code, menu, settings format, and SkyBlock features.
