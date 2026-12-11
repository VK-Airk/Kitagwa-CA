# KCA changelog

## 1.19 series

**KCA 1.19.6 shipped December 11, 2026 for Minecraft 26.2 and 26.3.** This update covers the windowed settings work from 1.18 and all 1.19 builds through 1.19.6. The last GitHub release before this series was 1.17.14. [Compare the two releases](https://github.com/VK-Airk/Kitagwa-CA/compare/v1.17.14...v1.19.6)

### Finding a setting

- The home screen is a draggable diamond map inside the KCA window. Click Nucleus to reveal Speedruns, Waypoints, and Gambling. Hover one to reveal its shortcuts. The highlighted path stays connected to the open branch when you move the pointer away.
- Escape goes back one level immediately. Inside settings, the bottom rail marks the active section with a filled diamond. Hold the pointer at either end to scroll through more sections.
- NPC highlights lives under Waypoints. Opening General keeps Timer and Music visible on the map. The portrait opens the art credits, and the home button beside search takes you back to the map.

### Editing settings and previewing rewards

- Settings pages use a common layout for controls and HUD previews. See a sample Purple Pad countdown in each timer style, check your speedrun display, or preview crystal icons in the chosen order and layout.
- In **CN Gambling**, the Animation tab starts with the enable switch and game choice. Drop chances, Timing, Effects and Audio each have a tab. Test animation is available from every tab. Open the separate 3D reward preview, drag the item to rotate it, adjust its size, and replay the spin before applying the pose.
- In **Dungeons → Secrets and rooms**, edit the secrets message in a movable window over the settings page. Nucleus run history also uses the updated menu typography and controls.

### Crystal Nucleus runs

- During Briefcase Slots and Crystal Vault cinematics, KCA suppresses the gameplay HUD and delays the final reward title until the reveal. Vault and Loot Ladder cues follow animation timing.
- Ordinary Briefcase wins can land three matching symbols anywhere on the six reels, including the last reel. Quick Claw, Jade Dye and Divan’s Alloy keep their six-symbol jackpot. The animation displays the server’s reward.
- Edit all eight reward headings together under **CN Gambling → Effects → Customize → Reward titles**.
- The pet reminder checks for five collected crystals or a Metal Detector in hand in the Mines of Divan.

### Appearance and performance

- **General → Appearance** offers Book Serif by default, a Minecraft font option, a choice of diamond or pill switches, a selection color, and an animation speed. The smaller diamond switches retain their click areas.
- The home portrait has a frame and ribbon. You can pin Marin or use the rotating gallery. SkyBlock item art includes the Living Timecharm for Timer and the High Class Archfiend Dice for Gambling.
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
