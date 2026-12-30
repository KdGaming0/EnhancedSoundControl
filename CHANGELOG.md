## Update 1.1.0

### New Features
- **New look for the sound menu:** the menu has been redesigned to be cleaner and easier to read. Your sounds are still on the left and the selected sound on the right, and everything you could do before is still there.
- **Undo and redo:** changed something by mistake? Undo it with the new buttons at the top of the menu, or with **Ctrl + Z** and **Ctrl + Y**. This covers volume, frequency, reset and island changes, up to 100 steps back, until you close the menu.
- **Themes:** pick between **Transparent** (the default), **Dark** and **Light** with the theme button at the top of the menu, or with the new **Menu theme** setting.

### Improvements
- **UI Lib is no longer needed.** Everything the menu uses is now included in the mod, so you can remove UI Lib if none of your other mods need it.
- Resetting a sound from the Edited list no longer asks first when it has island settings, since you can now undo it. **Reset all** still asks.

### Bug Fixes
- A setting with an unknown value in the config file now goes back to its default instead of causing problems.

## Update 1.0.0

### New Features
- **New sound menu:** the menu has been rebuilt from scratch as one screen, with your sounds on the left and the selected sound's settings on the right.
  - **Recent**, **All** and **Edited** tabs.
  - **Sort** the list by last played, most played, nearest, edited first or name.
  - **Categories** filters by Minecraft's own sound categories (Music, Weather, Hostile Creatures and so on), and you can pick more than one at once. On Hypixel SkyBlock, it also includes a **SkyBlock Music** option to list all island music tracks together.
  - Each sound shows its category and sound ID with clear labels, when and where it last played, and badges like [Vol 50%] or [Muted]. A dot marks sounds that just played, and hovering a row shows any text that was cut off.
  - The selected sound gets a detailed info panel on the right with a large name, its category and sound ID, a **Copy id** button (copies the full id) and new flat Volume and Frequency sliders, each with its own reset button, plus more information about the sound.
- **See where a sound came from:** every sound you've heard shows how many times it played, how long ago, how far away and in which direction, and what it was near, for example a mob, a block, or you and the item you were holding.
- **Show in world:** select a sound you've heard and press **Show in world** to see where it plays (15 seconds by default, adjustable in Settings). Markers show through walls, and an arrow at the edge of the screen points to sounds behind you.
- **Hide subtitles of muted sounds:** a new setting (off by default) that stops subtitles from showing sounds you've muted, or plays that Frequency skipped. Other mods still notice these sounds.
- **Vanilla sliders affecting edited sounds:** a new setting for which of the vanilla volume sliders still affect sounds you've set a volume for: Master and the category sliders, Master only, or none.
- A short chat message after you join a world shows how to open the sound menu (and, after updating, that the mod has changed). It stops once you've opened the menu.
- Added support for Minecraft 26.3 and 26.4, alongside 26.1 and 26.2.
- **NeoForge support:** the mod now also runs on NeoForge for Minecraft 26.1, 26.2, 26.3 and 26.4. Everything works the same as on Fabric except the Hypixel SkyBlock island settings, which are Fabric-only.
- **OneConfig mod toggle (Fabric):** Enhanced Sound Control can now be turned on and off directly from its mod card in OneConfig.

### Improvements
- **Island overrides on Hypixel SkyBlock are easier to use:** instead of a separate island editor, pick one or more islands with checkboxes under **Editing:** in the sound's panel (or **Everywhere** to edit the default). The panel shows whether the selected islands use their own values, Everywhere values, or mixed values (with a tooltip explaining mixed sliders), and lists every island the sound has its own values on, each with its own **Remove** button.
  - The island list now includes all known SkyBlock islands (plus any others you've visited or set values for) in a scrollable dropdown.
  - On SkyBlock, a sound's badges show the volume that plays on the island you're on.
  - Outside SkyBlock, the panel notes when a sound has island values, so you know they're there.
- **Normal and Silent mode** are now a two-sided switch in the menu's header that switches with one click, and Silent mode shows a red note beside the title. In Silent mode, you let a sound through by raising its volume, and the Edited tab lists the sounds you've let through. In the settings, **Silent mode** is now **Sound mode**, a choice between Normal and Silent; if you had Silent mode on, it stays on.
- **New shortcut:** the sound menu now opens with **Left Alt + S**, so S and other keys stay free for other mods. The **Sound menu modifier key** setting picks Alt, Shift, Control or no modifier, and the key itself can be changed in Controls. Pressing the shortcut again closes the menu.
- Changes in the sound menu now apply right away to sounds that are already playing, like music and jukebox records. Switching modes, turning the mod off or moving to another island does too.
- **Frequency works on continuous sounds** like a riding minecart. Moving the slider affects sounds that are already playing, both up and down.
- **New Frequency chance on restart** (previously "Re-roll looping sounds") now gives a continuous sound a new chance to play each time it starts up, for example each time a minecart starts moving. It's on by default for new installs.
- The Recent list now always updates live, but holds still while your mouse is over it, so the sound you want to click stays put.
- Resetting a sound from the Edited list now resets its island settings too, and asks first when it has any.
- Clearer names and descriptions for the volume and Frequency settings.
- **Open Sound Menu** button at the top of the mod's settings menu, and `/soundcontrol config` opens the settings menu.

### Bug Fixes
- Fixed volumes above 100% not always making a sound louder.
- Fixed one damaged entry in the settings file causing other settings to be lost. A copy of the original file is now kept.

### Other Changes
- Your sound settings from 0.2.0 carry over when you update, and a copy of the old settings file is kept next to the new one.
- Removed the **Copy to...** button for islands, the **Allowed** tab and **Allow** / **Mute** buttons of Silent mode, the **Pause** button and the **Live-update recent list** setting. The new menu covers what they were for.

### Contributors
- Massive thanks to **feba10** for testing and providing value feedback for this update.

## Update 0.2.0

### ✨ New

### Silent mode
- Flip the mod around so every sound starts muted and you turn up only the ones you want to hear, instead of hunting down the ones you don't. Switch between Normal and Silent with the mode button in the top-left of the sound menu.
  - Each mode keeps its own separate list, so switching back and forth never loses your work — your Normal mode changes stay exactly as they were while you build up your allowed sounds, and the other way round.
  - Muted sounds still show up in the Recent tab, so you can find the ones you want and click **Allow** to let them through. Allow and Mute are single buttons, so you don't have to drag a slider to an exact value.

### Changed

- **Frequency now plays nicely with other mods.** Turning a sound's frequency down used to stop the sound before anything else in the game could notice it, which could quietly break other mods that react to sounds. Frequency now silences those plays instead of hiding them, so other mods keep working normally while you still hear nothing.

## Update 0.1.1

- Changed the default keybind to open the menu from **K** to **N** to avoid conflicts with other mods.
- A few internal changes to make the code cleaner and easier to maintain.

## Update 0.1.0

- Initial Release
