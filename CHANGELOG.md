# KCA changelog

## 1.22 series

**KCA 1.22.8 for Minecraft 26.2 and 26.3** · [All changes since 1.21.6](https://github.com/VK-Airk/Kitagwa-CA/compare/v1.21.6...v1.22.8)

### Crystal Hollows

- The speedrun timer waits for all four Keeper returns. At 5/5 crystals it skips any unfinished collection steps and moves to **Place all crystals**. The fifth placement finishes the run.
- Rejoin the same Crystal Hollows lobby to restore your custom waypoints, temple route, map landmarks and NPC markers. KCA checks the server name and world clock to avoid restoring markers after a lobby reset.
- Under **Nucleus → HUD & alerts → Local messages**, choose screen alerts, private chat or both for missing Keeper tools and accepted Goblin Eggs. Edit text, colors and placeholders for those messages, Bal spawning and Bal arrival. Party announcements have separate controls.
- Click **Set route** in the inventory to learn the next five crystal pickups for this lobby. Click again to cancel. Drag splits under **Speedruns → Splits** to reorder them manually. The crystal checklist follows the route when sync is on.
- Open **Map layers → Edit layers** and click a landmark on the preview or pick it from the list. Set its visibility, icon and hex color. Choose Expedition, Gem Route or Letters for the landmarks. The player marker defaults to the rotating Expedition pointer.
- **Nucleus → CN Rewards** groups the animation, drop chances, timing, effects and audio controls. Try a local preview with `/kca test reward`. Briefcase Slots has more three-in-a-row layouts, slower finishes on select reveals and occasional near misses. These animations show loot you already earned.

### Dungeons and party chat

- Secret reports use in-game counts and can include results already displayed by Noamm. Missing counts show as **N/A**. KCA no longer asks for personal Hypixel keys or polls player profiles for secrets.
- Dungeon PBs can use cached Skyblocker profile data or local KCA records. Profile scans no longer initiate requests through FishMod or Skyblocker. If no profile is cached, use Tiered Achievements to sync Nucleus runs and **Edit sets** to enter your tool count.
- **!pb** shows the responding player's lobby and all-time Nucleus records. Use **!pb playername** to address a specific KCA player. Add **help** after a command to see its guide. Invalid arguments no longer trigger usage replies.

### Dyes and controls

- **General → Dyes** predicts Vincent’s 2× and 3× dye rotations. Browse six SkyBlock years at a time or jump back to the current year.
- Minecraft’s keybind menu now includes shortcuts for KCA, the HUD editor, the Hollows map editor and pausing or resuming a Nucleus run. Inventory controls follow the selected KCA typeface. Map and menu icons account for uneven transparent borders.

## 1.21 series

**KCA 1.21.6 ships December 17, 2026 for Minecraft 26.2 and 26.3.** Both builds include the full 1.21 series since [1.20.3](https://github.com/VK-Airk/Kitagwa-CA/compare/v1.20.3...v1.21.6).

### Crystal Hollows runs

- **Nucleus → Crystal checklist → Follow speedrun order** starts on. Reorder your route in **Speedruns → Splits** and the checklist follows it, including crystals you skip timing. Changes apply to your next run. Switch sync off to use your saved manual order.
- Open **Speedruns → Personal best** to compare all-time and lobby records, then select a record to inspect its splits. Enable **Lobby PB** on the Timer tab or use `/kca speedrun pb` to check both times privately.
- Rejoining the same lobby restores its record when the server ID and world clock match. A reset starts a fresh record. If KCA cannot identify the lobby, its record lasts for the current visit.
- Under **HUD & alerts → Map layers → Edit layers**, keep the original cross or choose an arrow, chevron or triangle that turns with you.

### Ragnarock Axe and Crimson Armor

- **Dungeons → Dungeon misc** can report your estimated Strength bonus in local chat and show a ten-second countdown after a confirmed cast. Enable either option independently. Cancelled casts and repeat cues no longer start extra countdowns.
- Pick Minecraft numbers, a draining hollow sword, a segmented bar or a simple bar. Choose a swatch or enter a hex color, then move and resize the HUD. Try `/kca ragtest` for a preview or `/kca ragdebug` to check cast detection.
- The Kuudra branch is now **Crimson**. Open **Crimson swipes** or use `/kca crimson` for a customizable three-block range circle. You can include estimated armor reach, require Crimson pieces or show the circle only at ten Dominus stacks. The original artwork remains available through `/kca kuudra`.

### Settings and messages

- Speedruns groups the timer, goals, splits, records and history in one place. Timer and stopwatch controls share one page. Achievement cards use the menu typeface and show progress and hints together.
- Edit Ragnarock, dungeon and party messages with insert buttons and a preview. Existing templates still work. Local notices use the **KCA »** prefix.

## 1.20 series

**KCA 1.20.3 shipped December 11, 2026 for Minecraft 26.2 and 26.3.** This summary covers the full 1.20 series since [1.19.6](https://github.com/VK-Airk/Kitagwa-CA/compare/v1.19.6...v1.20.3).

### Chest value and profit

- Open **General → Gameplay → Chest overlay** to enable chest estimates. Classic shows a text list. Detailed, KCA and Fancy include item icons. Sort by value, quantity or name.
- Drag the list to move it, drag the bottom-right corner to resize it, or scroll for more items. You can also set the width, visible rows and scale. Position and size are saved.
- Hover a row to mark each matching stack in the open chest or active storage page. This also works with Skysoft’s storage grid. Copies on other pages and items in your inventory stay unmarked.
- Set selling fees and extra costs. Dungeon profit can include the opening price. Enable **Storage profit** to show net estimates for storage too. Missing prices mark totals as partial and hide the net.
- KCA reuses cached prices and grouped rows. Price refreshes and changes in your player inventory no longer force the chest contents to be rebuilt.

### HUDs and navigation

- **General → Appearance → Set all HUD styles** applies one style across the supported HUDs. You can still override them individually. Simple uses Classic for the chest overlay. Disabled chest overlays stay off.
- Timer styles save independently. Gameplay has more room below Timer. CN Rewards opens directly, with Sounds and Themes still available through search and the section bar.
- Search includes settings, descriptions, tabs and party command aliases. Each build updates its search list from the settings screens.

### Party chat and resource packs

- Party commands handle formatted names and ranks, check which source mods are available and clear pending replies when leaving a party. The SBO integration handles both direct and queued replies.
- **General → Gameplay → SkyBlock pack priority** places the accepted server pack below your local packs on reload, keeping the order you chose for your packs. Turn the setting off to use the usual order.

## 1.19 series

**KCA 1.19.6 shipped December 11, 2026 for Minecraft 26.2 and 26.3.** This update covers the windowed settings work from 1.18 and all 1.19 builds through 1.19.6. The last GitHub release before this series was 1.17.14. [Compare the two releases](https://github.com/VK-Airk/Kitagwa-CA/compare/v1.17.14...v1.19.6)

### Finding a setting

- The home screen is a draggable diamond map inside the KCA window. Click Nucleus to reveal Speedruns, Waypoints, and CN Rewards. Hover one to reveal its shortcuts. The highlighted path stays connected to the open branch when you move the pointer away.
- Escape goes back one level immediately. Inside settings, the bottom rail marks the active section with a filled diamond. Hold the pointer at either end to scroll through more sections.
- NPC highlights lives under Waypoints. Opening General keeps Timer and Music visible on the map. The portrait opens the art credits, and the home button beside search takes you back to the map.

### Editing settings and previewing rewards

- Settings pages use a common layout for controls and HUD previews. See a sample Purple Pad countdown in each timer style, check your speedrun display, or preview crystal icons in the chosen order and layout.
- In **CN Rewards**, the Animation tab starts with the enable switch and game choice. Drop chances, Timing, Effects and Audio each have a tab. Test animation is available from every tab. Open the separate 3D reward preview, drag the item to rotate it, adjust its size, and replay the spin before applying the pose.
- In **Dungeons → Secrets and rooms**, edit the secrets message in a movable window over the settings page. Nucleus run history also uses the updated menu typography and controls.

### Crystal Nucleus runs

- During Briefcase Slots and Crystal Vault cinematics, KCA suppresses the gameplay HUD and delays the final reward title until the reveal. Vault and Loot Ladder cues follow animation timing.
- Ordinary Briefcase wins can land three matching symbols anywhere on the six reels, including the last reel. Quick Claw, Jade Dye and Divan’s Alloy keep their six-symbol jackpot. The animation displays the server’s reward.
- Edit all eight reward headings together under **CN Rewards → Effects → Customize → Reward titles**.
- The pet reminder checks for five collected crystals or a Metal Detector in hand in the Mines of Divan.

### Appearance and performance

- **General → Appearance** offers Book Serif by default, a Minecraft font option, a choice of diamond or pill switches, a selection color, and an animation speed. The smaller diamond switches retain their click areas.
- The home portrait has a frame and ribbon. You can pin Marin or use the rotating gallery. SkyBlock item art includes the Living Timecharm for Timer and the High Class Archfiend Dice for CN Rewards.
- The menu reuses branch geometry and text layout, pages the rail without rebuilding the full settings screen, and draws the winter snowbank in one pass at typical window sizes.

## 1.17.14 · November 29, 2026

Available for Minecraft 26.2 and 26.3.

- Brighter lighting brings out the original texture colors on 3D drops in the loot ladder, final reveal, and rotation preview.
- The ladder now climbs through Bundle, Divan Fragment, Precious Pearl, Jaderald, Gemstone Mixture, Flawless Gemstone, Quick Claw, and Divan's Alloy. The steps follow the music and the final prize lands on the payout beat.
- Near misses pull two full-size drops across the vault opening. The next drop rocks back or slides into place. Only the awarded item spins, and flat reward spins are optional.
- The Legacy 3D reward preview lets you adjust the final rotation and size. Jade Dye has its own ending and editable title.
- Added Prism wheel styles, a dedicated Ubik cooldown HUD, and Browse-style settings navigation. The Timer branch opens countdown, stopwatch, and Ubik settings.

## 1.16.1 · November 28, 2026

Fabric builds are available for Minecraft 26.2 and 26.3. Use the download and Fabric API for your Minecraft version.

### Minecraft 26.3

- Updated mouse clicks, keyboard shortcuts and editable sliders for the new input system. The port uses the 26.3 rendering pipeline for crystal trails and 3D rewards, and reads the Hollows lobby day from the updated world clock.

### HUD and settings

- **Timer & stopwatch** appears in **General → Move all HUD** even when both clocks are idle. Drag to move it and scroll over it to change its size.
- Drag a settings window by the title bar or resize it from the lower-right corner. Submenus keep the window’s position and size.
- **Nucleus → Speedruns** uses the same window for Timer, Personal best and Run history. Run history includes Recent, Fastest and Most profit filters.

### Crystal and Trial Vaults

- **Uncover** breaks the mossy shell into angled shards. In 3D, the last two pieces move apart before the reward comes forward.
- **Loot ladder** shows Quick Claw paw-forward. Divan’s Alloy holds through the final beat without flashing back to Quick Claw.
- Removed the first-person Trial Vault ending. Existing selections switch to the regular Trial Vault, which ejects rewards through the lid.

### Achievements

- Removed **Gigachad** and **Soy**, the achievements for rolling 100 and 0 spin power. The update clears those two unlocks from existing saves.

[Downloads](README.md) · [Feature guide](KCA-README.md) · [Older downloads](archive/README.md)
