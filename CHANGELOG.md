# Unreleased

- Added support for Minecraft 26.3.
- **Smoother sound menu:** the menu now uses a fraction of the CPU it did before, especially when scrolling the full sound list, and opens faster.
- **Show in world:** select a sound you've heard and press Show in world to see where it plays for the next 30 seconds. Markers show through walls, and an arrow at the edge of the screen points to sounds behind you.
- **Per-island sounds on Hypixel SkyBlock:** pick an island under "Editing:" in the sound menu to give a sound its own volume and frequency there. The panel shows whether an island uses its own values or the Everywhere ones, lists every island a sound has its own values on, and **Remove override** returns an island to the Everywhere values. Only islands you've visited are listed, by their in-game names.
- Fixed sounds from a server or island you'd left still showing a distance, sorting as nearby and being marked by Show in world after you moved on.
- Fixed clicks on the island list under "Editing:" sometimes pressing the button underneath it instead.
- Fixed the sound menu slowing down in rain or near farms when sorted by when or how often sounds played.
- "Edited first" now lists both groups A to Z, so the order no longer shifts as sounds play.
- Clicking outside an open dropdown in the sound menu now closes it.
- **Mod enabled** setting: turn it off to hear every sound as in vanilla and compare, without losing your settings.
- Fixed a playing sound (like a minecart) not getting louder when raised above 100% until it restarted.
- **Frequency works on continuous sounds like a riding minecart.** Changing the slider now affects sounds that are already playing, both up and down.
- **Re-roll looping sounds** setting (on by default): a continuous sound decides again whether to play each time it starts up, for example each time a minecart starts moving.
- Fixed sounds like a riding minecart staying silent after opening the settings from the sound menu and going back.
- Your sound settings from earlier versions of the mod are now kept when you update.
- Changes in the sound menu now apply right away to sounds already playing, like music and jukebox records. Switching modes, turning the mod off or moving to another island does too.
- Fixed one damaged entry in the settings file causing all of that sound's settings to be lost. A copy of the original file is kept.
- Fixed a slider in the sound menu sometimes showing an old value after letting go of it somewhere else.
- Fixed a possible crash when picking an island in "Editing:" with the keyboard.
- Fixed the mod's icon not showing in the Mods list.
- In Silent mode, a sound set to exactly 100% now follows the "Set volumes are a percentage of" setting like any other volume.
- The sound menu now opens with **Left Alt + S**, so S and other keys stay free for other mods. The **Sound menu modifier key** setting picks Alt, Shift, Control or none.
- Sound ids no longer show the "minecraft:" prefix (setting: **Hide "minecraft:" in sound ids**). Copy id still copies the full id.
- **Recent list size** setting (10–50, default 20): the Recent list keeps that many different sounds, using less memory.
- **Open Sound Menu** button at the top of the mod's settings, and `/soundcontrol config` to open the settings.
- Amber in the sound menu now marks what you've changed; the selected sound and the open tab use white and grey instead.
- Resetting a sound from the Edited list now asks first when it would also remove island settings.
- On SkyBlock, a sound's badges in the list now show the volume that plays on the island you're on.
- Normal and Silent mode are now a two-sided switch in the menu's header, and Silent mode shows a red note so it's easy to tell it's on.
- Text in the sound menu is easier to read over bright skies and snow.
- The sound settings panel no longer spreads across the whole screen on wide monitors.
- Text in the sound menu wraps properly on small screens.
- Your private island is now listed as "Private Island" instead of "Dynamic".
- The mod's settings are grouped under General, Playback and Sound Menu headings, and hovering an option's name now explains it too.
- Cleaner Recent / All / Edited tabs in the sound menu: the open tab is underlined, and the Edited tab shows how many sounds you've edited.
- **Reset all** now stays in the same place on every tab, greyed out when there's nothing to reset, so the toolbar no longer jumps around.
- Tidier sound list: badges like [Vol 50%] sit right after the sound's name, so the id and where it was heard are no longer cut off on edited sounds. Sounds with no position (music, UI clicks) no longer say "no position" in the list.
- The Sort and Categories dropdowns now show their full text, and the search box matches their look.
- Slimmer scrollbar in the sound list.
- The selected sound's category is shown as a small tag under its name, and the id is no longer repeated when it's the same as the name.
- Clearer sound list: each sound shows its category, where it last played and edit badges like [Vol 50%] or [Muted]. A dot marks sounds that just played, and hovering a row shows any text that was cut off.
- Sounds without a subtitle no longer show their id twice.
- When and where a sound was heard now shows in every list, not just Recent.
- Reset buttons are now simple icons.
- The sound menu has a close button (×) in the top right, and pressing the sound menu key again closes it.
- The sound menu's two halves are now framed panels that line up.
- The sound details panel is split into clear sections, with a larger sound name and its category.
- On SkyBlock, each island with its own values for a sound is listed with its own **Remove** button.
- With no sound selected, the details panel explains how to get started and shows how many sounds you've edited.
- The selected sound in the list is now marked with an amber outline.
- Outside SkyBlock, sounds no longer show an island count; instead the details panel notes when a sound has SkyBlock island values and that you can edit them on SkyBlock.
- New flat Volume and Frequency sliders with the value beside them, highlighted when changed, and a mark at 100% volume.
- Fixed the sound menu closing when typing a capital S (or an AltGr character) in the search box with Shift or Right Alt as the sound menu modifier key.
- Fixed edit badges in the sound list spilling over the reset button on narrow screens. Badges that don't fit are now grouped as "+2" and shown in full when you hover the sound.
- The sound menu works better on small screens and at high GUI scales: the details panel scrolls so island overrides and their Remove buttons can always be reached, the tabs, buttons and search box no longer overlap or cut each other off, and the title moves out of the way of the header buttons.

# 0.2.0

## ✨ New

### Silent mode
- Flip the mod around so every sound starts muted and you turn up only the ones you want to hear, instead of hunting down the ones you don't. Switch between Normal and Silent with the mode button in the top-left of the sound menu.
  - Each mode keeps its own separate list, so switching back and forth never loses your work — your Normal mode changes stay exactly as they were while you build up your allowed sounds, and the other way round.
  - Muted sounds still show up in the Recent tab, so you can find the ones you want and click **Allow** to let them through. Allow and Mute are single buttons, so you don't have to drag a slider to an exact value.

## Changed

- **Frequency now plays nicely with other mods.** Turning a sound's frequency down used to stop the sound before anything else in the game could notice it, which could quietly break other mods that react to sounds. Frequency now silences those plays instead of hiding them, so other mods keep working normally while you still hear nothing.

# 0.1.1

- Changed the default keybind to open the menu from **K** to **N** to avoid conflicts with other mods.
- A few internal changes to make the code cleaner and easier to maintain.

# 0.1.0

- Initial Release
