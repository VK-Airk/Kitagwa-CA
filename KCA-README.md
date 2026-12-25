# Kitagawa Codex Addons

## SkyBlock packs and chest prices

Open **/kca → General → Gameplay**. **SkyBlock pack priority** starts on. On the next resource reload it puts the accepted Hypixel SkyBlock pack below your local packs, keeping their order. This does not download, delete or force-enable any pack.

Enable **Game HUD**, then open **Gameplay → Chest overlay** and choose a style. Chest value starts off. Classic lists items and values as text. Detailed, KCA and Fancy add icons and a panel. Regular chests, Ender Chest pages, backpacks and individual Wood through Bedrock dungeon reward chests are supported.

- Drag with an empty cursor to move the list. Drag the lower-right grip to change its width and maximum visible rows. Scroll over the list to see the other items. Use **Chest scale** to resize the text, icons and controls together. **Reset chest panel** restores automatic placement and size.
- Sort by value, quantity or name. Hover a row to highlight its matching chest slots using your item background shape and menu accent. **Highlight chest slots** works independently of always-on rarity backgrounds.
- Dungeon reward chests show estimated net after your selling fee, extra costs and, by default, the chest opening price. Enable **Storage profit** to apply the same fee and extra costs to ordinary chests and backpacks. Click the number on a slider to type an exact amount. Missing prices or an unknown required opening cost hide the net. These estimates do not affect what you pay in game.

KCA uses cached Bazaar buy prices and limited lowest BIN data. For missing quotes it checks available Skysoft and FishMod price caches. Base item prices exclude upgrades. Unpriced items make totals partial. There are no per-slot network requests.

## Search and HUD styles

Type a setting name, part of its description or a party command such as `!ptme`. Scroll through matches or press Enter to open the first visible result. Settings open on the matching tab. Conditional controls still depend on their parent setting. The build indexes literal labels in the settings sheets, and party command search uses KCA's command catalog.

Use **General → Appearance → Set all HUD styles** to choose Simple, KCA, Purple Pad Fancy or Detailed. The choice applies to Nucleus, clocks, the Purple Pad Timer, secrets and the chest overlay if enabled. Simple maps to Classic in chests. You can still change each style separately. In GUI settings, **Apply to all HUDs** copies the selected style.

## Crystal Nucleus reward settings

Open **Nucleus → CN Rewards** to choose a wheel, vault or briefcase slots animation for rewards you already earned. These client-side effects take no wagers and cannot change server drops or grant items. The test button and `/kca test reward` simulate a reveal locally. Use **Drop chances** for per-drop animation odds, **Timing** for playback speed, **Effects** for titles and visuals, and **Audio** for sound. **Test animation** previews the selected drop in a world. Choose **3D model** under Reward display to open its rotation preview.

In **Briefcase Slots**, a regular match can start on any of the first four reels, including across the center latch. Quick Claw, Divan's Alloy and Jade Dye line up all six. Some spins slow down on a fixed schedule. Only loot bags and Divan Fragments with a total bundle value below 1M coins keep the case locked. The reels show the outcome of your run and never change what you receive.

## Windowed menu

Open `/kca` and click a main diamond to open its branch. Under Nucleus, hover Speedruns or Waypoints for shortcuts, or click CN Rewards to set up reward animations. The active path stays highlighted while you move the pointer. Drag the map to pan and press Escape to return one level.

Open **General → Appearance** for the menu font, diamond switches, highlight color, and animation speed. On a settings page, hold the pointer over a section rail arrow to keep scrolling. Find **NPC highlights** under **Waypoints** and use the Timer shortcut on the home map for clocks.

### Controls and split order

- Open **Options → Controls → Key Binds → Kitagawa Codex Addons (KCA)**, or use **General → Gameplay → Minecraft controls**. Bind Open KCA, Edit HUD layout, Edit Crystal Hollows map and Pause or resume Nucleus run here. These four shortcuts start unbound. Existing waypoint, skip and quick-spin bindings are preserved.
- In **Nucleus → Speedruns → Splits**, drag a grip or split label to the pink insertion line. Release to save or press Escape to cancel. You can still use the arrows. Place all crystals stays last. When Follow speedrun order is enabled, the checklist uses the new route for your next run.
- Open **Nucleus → HUD & alerts → Local messages** to choose screen alerts, private chat, both or neither for missing Keeper tools and accepted Goblin Eggs. Choose **Edit text** for the color palette, placeholders and live previews. Bal spawning and Bal arrival have separate private messages. **Quiet chat** silences local chat notifications. Party announcements stay under **Party messages**.
- KCA saves temple markers, custom coordinates, map landmarks and recorded NPC positions when you leave a recognized Hollows lobby. Rejoin the same server with a matching world clock to restore them. KCA keeps up to 32 recent lobbies locally for 24 hours.
- Under **Nucleus → Waypoints**, use **Jungle Temple** for placement, **Custom waypoints** for per-lobby markers and clipboard transfers, and **Display** for outlines, visibility and colors.

### Hollows landmarks, stash, and testers

- Open **Nucleus → HUD & alerts → Map layers → Edit layers** to choose a player pointer and landmark icons independently. **Player** defaults to **Expedition**, the rotating Minecraft pointer. **Gem Route** uses a gold arrow. **Cross** stays fixed.
- **Display → All landmarks** applies Letters, Expedition or Gem Route to all pins while keeping colors and visibility. In **Landmarks**, select any of the 12 entries directly or click a pin or legend entry in the sample map. Hidden pins stay in the list so you can restore them.
- Choose an icon, visibility and color per landmark. Enter six hex digits with or without #, use a swatch or choose **Auto** to reset the color. Item icons keep their artwork and use the chosen color on their border. Invalid values leave the last valid color intact.

- Use `/kca map set mines_of_divan 633 82 412` to set a landmark for this lobby. Press Tab after `/kca map set ` to see all supported names. A manual pin takes priority over chat and Skyblocker discoveries.
- Use `/kca map share` to send all known Hollows landmarks to party chat with their original X, Y, and Z. Party members can read the message with any client. KCA clients also pick up the named coordinates.
- `/kca stash` shows the latest item and material counts reported by SkyBlock. Enable or disable its HUD under Nucleus → HUD & alerts. With your inventory open, click **[Edit stash]** below its count. Drag the text to move it, scroll over it to resize, and use the two controls to choose which counts and areas to display. Click **[Done]** to finish. A question mark means the current count is unknown.
- Under Nucleus → HUD & alerts, enable Low tools alert and Mole check on tool reminder to see your pet status when restocking. Enable SkyBlock’s Pet tab widget to identify your active pet before a summon or swap.
- To award a pink **BETA** badge, edit `src/main/resources/assets/kca/beta-testers.txt` before building. Enter one Minecraft Java username or hyphenated UUID per line. Save the file, run `.\build.ps1` in the project folder, and distribute the updated JAR to viewers. General → Appearance → Beta badges controls visibility on each viewer’s client.

KCA is a client-side Fabric mod for Minecraft 26.3. Open its skill tree with `/kca` or the configure button in Mod Menu. Select Nucleus, General, Dungeons, Chat (fourth branch) or Crimson. Type a setting in the search bar, or search from chat with `/kca secrets color`. Select a result to open its page. General has home-screen shortcuts for Achievements, Timer and Move all HUD. Select the CN Rewards leaf on the Nucleus branch to open its animation settings directly.

## KCA 1.17.14

Brighter lighting on reward models in the loot ladder, final reveals, and rotation preview.

## KCA 1.17.13

Precious Pearl now appears immediately before Jaderald on the loot ladder.

## KCA 1.17.12

Gemstone Mixture, Flawless Gemstone, and Precious Pearl now fill the loot ladder between Jaderald and Quick Claw. Each can be the winning drop. Extra steps share the musical intervals leading up to the final reveal.

## KCA 1.17.11

The loot ladder slides two full-size prizes through the vault opening. The wheel’s spring motion pulls the next prize into view, rocks back, then either returns to the current drop or tips over to a winning Quick Claw or Alloy. Only the awarded item spins.

## KCA 1.17.10

With Near misses enabled, a winning Quick Claw or Divan’s Alloy can slip back mid-reveal before landing on the payout beat. The ladder rolls a bounded tease duration each time. Quick Claw appears later on long climbs. Ladder previews slide upright and only the awarded item spins. The Legacy 3D reward preview includes a Size slider from 50% to 100%, starting at 85%.

## KCA 1.17.9

Winning a non-dye reward gives it one full turn at the payout, after the last shard falls in Uncover. Classic also turns once during the count. Jade Dye keeps its three revolutions and spins 17% faster. Flat rewards stay upright by default. Enable **Spin 2D rewards** beside **Legacy 3D reward** to rotate flat ladder items and final drops.

## KCA 1.17.8

Loot Ladder changes items on the same tier cues as the music and win titles. Classic Jade Dye makes three forward turns and settles into the ending pose shown in the rotation viewer. Other rewards make two turns, and the ladder previews spin on their accents.

## KCA 1.17.7

**Dungeons → Dungeon misc** has two independent Ragnarock options. Strength in chat reports the estimated bonus locally after a completed cast. The gold Cast label shows an attempt. KCA waits for the CASTING indicator or a matching completion sound before starting 200 server ticks of strength. A local clock takes over if tick packets stop. Choose **Minecraft timer**, **Strength bar** or **Simple bar** under **Countdown style**. Saved Hollow sword layouts now use Strength bar at the same position. Each segment of the Strength bar represents two seconds. Simple bar is a single strip without an icon. The two bars share **Fill color** and keep their frame visible as the buff runs out. Use **Edit HUD** to move or resize the countdown. Both options start off. Open **Rag message → Edit text**. Click **Strength** or **Time** to insert a live value. Select words and click a color, **Bold** or **Plain**, or choose a color before typing. The preview uses a sample bonus of 988. Click **Save** to apply your draft. **Default** restores the original wording and colors. Turn on **Strength in chat** to receive the message. Local notices use the prefix **KCA »**. Try `/kca ragtest` to preview the HUD for ten seconds and check the last cast status. For a 30-second local check, hold the axe, run `/kca ragdebug`, then right-click once. The check reports axe recognition, server confirmation or cancellation, and whether the HUD drawing code ran. Pick a swatch for the circle, gauge fill or timer numbers. You can also enter an exact hex color.

**Crimson → Crimson swipes** or `/kca crimson` opens the range guide. The red circle estimates melee reach at ten Dominus stacks. It cannot predict the random swipe direction. The base radius is fixed at three blocks. Turn off Include armor reach for a three-block circle. Only at 10 stacks waits for the full Dominus indicator in your action bar. Two Hot or better pieces add one block, two Basic pieces add half a block, and mixed sets with only one upgraded piece use the lower estimate. The guide starts off. `/kca kuudra` still opens the original artwork.

**General → Dyes** shows Vincent’s predicted 2× and 3× dyes. Browse six SkyBlock years at a time or return to the current year. The predictions use the local clock and a deterministic shuffle. No API key is needed.

KCA inventory controls, the stash display and the chest value panel use the typeface under **General → Appearance**.

The tool split waits for four different Keeper returns or the final server confirmation. At 5/5, the timer skips unfinished collection steps and moves to **Place all crystals** if enabled. The fifth placement finishes the run.

**Set route** in your Crystal Hollows inventory learns one full sequence of five crystal pickups. Click before your first pickup. **Cancel** discards a recording. KCA uses the lobby route for subsequent runs and the synced checklist. Use **Speedruns → Splits → Use default** to return to your manual order. A recognized lobby keeps its route until reset. Unidentified lobbies keep it for the visit.

**Nucleus → Speedruns** groups timer controls, goals and alerts, split editing, personal bests and run history. Split changes apply to the next run.

**Crystal checklist → Follow speedrun order** is on by default. Use the arrows in **Speedruns → Splits** to change the route. The checklist shows the five crystals in that order, even if you skip timing a pickup. Turn sync off to return to your saved manual order.

**Speedruns → Personal best** compares your all-time record with **This lobby**. Select either time to see its splits. KCA checks the server ID and world clock when you rejoin. If it cannot identify the lobby, the record lasts for that visit. **Timer → Lobby PB** controls the extra HUD line. Use `/kca speedrun pb` to check both times privately.

The Timer branch under General opens the countdown, stopwatch and Ubik HUD settings. General → Appearance → Menu background controls the themed background in Branches and Browse.

Each Loot Ladder upgrade slides in from the right and lands on its musical accent. The ladder runs 10% faster at the same speed setting. Final rewards make a small turn and settle at the configured angle. Speedrun HUD measurements, reward lettering and 3D reward rendering do less work per frame. Bal detection tracks loaded magma cubes after one initial scan, and NPC interactions search only nearby entities.

## KCA 1.17.6

Branches restores the compact 1.15 window, pixel buttons and square switches. Browse remembers its own window size. Enabling Legacy 3D reward opens a live model viewer. Use Preview beside the switch to revisit it and change the pitch, yaw or roll.

## KCA 1.17.5

Browse keeps its navigation and search while editing a feature. Settings buttons use flatter corners. Branches opens with the 1.15 rectangular diagram and window size. Existing players can select Branches in the title bar. The loot ladder pulls the next item farther into view. Near misses default to off for both wheels and Briefcase Slots.

## KCA 1.17.4

General → Appearance controls the themed menu background, animation effects and menu font. The Helvetica-style option uses an installed font and shows its name. Browse groups Nucleus tools, run tracking and reward settings, with older section names still searchable.

## KCA 1.17.3

Browse uses category navigation and a responsive grid of settings cards. Branches shows the same destinations as a connected tree of circular icons.

## KCA 1.17.2

**Ubik’s Cube HUD** shows your Split or Steal cooldown in SkyBlock and turns green with **Ready** when it expires. It appears after KCA sees you open the game or receives its cooldown message. KCA remembers the result for your Minecraft account across restarts. Toggle it under **General → Timer → Ubik HUD**, or use `/kca hud` to select **Ubik’s Cube**, drag it, scroll to resize it, and toggle the ready alert separately.

## KCA 1.17.1

- Settings buttons, switches and sliders use smooth corners and scalable labels at different window sizes.
- 3D drops settle into a shallow front view. The X, Y and Z controls still adjust the final orientation.
- In **CN Rewards → Effects → Reward titles**, the value tiers are **MAX LOSE** below 1M, **BIG WIN** from 1M, **SUPER WIN** from 2.5M, **MEGA WIN** from 10M, **EPIC WIN** from 50M, **RARE DROP!** from 250M and **INSANE WIN** from 1B. **JADE DYE!** overrides the final value heading for Jade Dye. These defaults also apply in 1.17.0. Through 1.16.1, the final tier followed the bundle total and Jade Dye also drew its own heading.

## KCA 1.17.0

- Select **Prism wheel** in CN Rewards → Animation. Under **Wheels**, pick Aurora, Ember or Midnight and a Classic, Sprint or Glide roll. Mado’s original remains available as **Legacy wheel**.
- **Titles** lets you rename each value tier and the dedicated Jade Dye heading. **Vaults** settings control the dye’s crystal flight and halo separately. The final heading uses the item’s value. The coin counter includes the whole bundle.
- The loot ladder normally stops at the earned item. With near misses enabled it can lean toward the next prize. One in 1,000 eligible ladders shows a false Alloy. Uncover tugs at the last shard, with a slide-away decoy on one in 100 eligible reveals.
- Window buttons and switches have rounded edges and keep keyboard and mouse focus feedback.

## Party reports and Nucleus settings in 1.11.0

- `!ping` measures one round trip to the connected Minecraft server. `!pb` or `!cnpb` asks each responding KCA client for its current lobby and all-time Crystal Nucleus PBs. Use `!cnpb Alex` to request only Alex's records. Alex needs the updated KCA with party replies and PB enabled. A missing time appears as `none`. IQ's Kuudra record is available through `!kpb` or `!kuudrapb`. `!lowest` shares the last completed dungeon's lowest non-Mage counts.
- Open **Dungeons → Secrets and rooms → Secrets message → Fewest** to customize the summary. Use **Kick prompt** to edit the wording and enable either prompt. Among known non-Mages, KCA compares 65% of each player's share of secrets and 35% of their share of rooms. An incomplete result or tied lowest score breaks the streak. A separate prompt tracks four consecutive blood-door times over 25 seconds with the same sole Mage. Mort's map line starts the clock. The door announcement gives the team's time. Clicking the local prompt sends a party kick. With General's test commands enabled, `/kca test lowest` shows a local sample.
- `/kca nucleus pb`, `times`, `runs`, `count`, `lobbyStats`, `safe`, `syncRuns`, `skip` and `stop` are local commands. Explicit requests still show feedback with Quiet chat on.
- Under **Nucleus → Speedruns**, select checkpoints for the next run. With Place off the final enabled checkpoint finishes it. With all checkpoints off, placing five crystals finishes it. Use the Skip split button, `/kca nucleus skip`, or bind **Skip Nucleus split** in Controls when an objective sticks. The timer keeps elapsed time and removes the skipped checkpoint from that run. Run counter and Crystal checklist can be toggled separately.
- **CN Rewards → Drop chances** controls frequency and the game per drop. **Animate every bundle** chooses one featured reward per completed bundle, including a generic bundle reveal when there is no featured item. Choose **Random vault** for Crystal or Trial, or **Random game** for all games. Auto ending follows the actual selection. **Style** has separate Wheel and Vaults tabs. Timing continues to control speed.

## Install

1. Close Minecraft and put `KCA-1.22.8-mc26.3.jar` in your active 26.3 Fabric mods folder.
2. Replace your previous KCA JAR. Move any standalone Purple Pad Timer or Mado Nucleus Utilities JAR out of the active folder. KCA uses the existing Nucleus, dungeon and timer settings. Other Noamm features still require Noamm. If you keep Noamm and see two dungeon reports, switch off one chat printer.
3. Use Java 25+, Fabric Loader 0.19.5+, and Fabric API 0.167.0+ for 26.3. Mod Menu is optional.

## Party chat commands

- `!p <full name>`, `!inv` and `!invite` invite a named player. `!k <prefix>` kicks one unambiguous party member.
- `!reinv`, `!reinvite` and `!rpt` share one KCA switch. A teammate running KCA remembers the requester for 60 seconds and invites them five seconds after their confirmed departure. `!kpt` separately invites the last confirmed kick.
- `!holding`, `!show` and `!showitem` post the held item’s name to party chat. For Hypixel’s clickable item link, use its separate `/show hand` command.
- In **Dungeons → Secrets and rooms**, **Fewest** compares non-Mages and includes ties. KCA ranks rooms and secrets independently. It skips a ranking if any eligible count is missing or a class is unknown. LOCAL is the default for new settings. Select PARTY to share the summary.

Open the fourth branch or use `/kca chat`. Switch off the other mods’ incoming party-command listeners and enable **Party replies** in KCA. The listener starts off on installation. Anyone in the party can send a trigger, including players using vanilla or a different mod. Party management actions use your account’s normal server permissions.

- **Commands** lets you search by alias or provider. Select a command to see its usage, provider, aliases and switch. In party chat, `!help 2` lists another page. Put `help` after a command for its guide, such as `!pb help` or `!chim help`. KCA silently ignores invalid arguments.
- **Routing** accepts comma-separated trigger prefixes and incoming channel labels. Keep `!` for other mods’ usual spelling. KCA sends party replies with `/pchat` by default, even with a Skyblocker `/pc` shortcut. It reads incoming Hypixel party messages before display formatting.
- `!k <prefix>` and `!pt <prefix>` check the current Hypixel party list on demand. An exact name wins, and a unique case-insensitive prefix resolves to the full username. Multiple matches ask for more letters. Use `!ptme` by itself to transfer to the sender. Bare `!pt` shows usage.
- After a confirmed kick, any remaining party member can type `!warp` and then `!kpt` (also `!invlast`) to invite the last kicked player back. KCA listens for the server removal message even for manual kicks. The invite goes through the responding client’s normal party permissions.
- Coordinates, party management and floor/tier queues work directly. Source-backed commands such as `!chims` read the responding player’s installed mod. Keep trackers running and individual Odin/Noamm features enabled if you use those handlers. A missing provider produces a private notice. In Routing, `!profit` can use IQ (Kuudra) or SBO (Diana). Auto prefers IQ. `!profits` explicitly uses SBO.
- `!all inv` and `!allinv` toggle All Invite. The optional 60-second reset starts when Hypixel confirms your client enabled the setting. A subsequent state change or disconnect cancels it.

### Shortcuts and local testing

Open the editor directly with `/kca shortcuts`. Skysoft inventory buttons also use these mappings. A button configured with `ep` runs the same shortcut as typing `/ep`. Leave **KCA shortcuts** and the shortcut groups you use on. Your party reply switch is independent.

| Shortcut group | When it runs | Example |
| --- | --- | --- |
| Commands | The whole command matches what you typed. | `/pc` switches to party chat. |
| Command arguments | A matching word expands and the rest of your command stays in place. | `/m Alex hi` becomes `/msg Alex hi`. |
| Key bindings | A key or combination is pressed during gameplay. | Choose New shortcut, record the keys, and enter a command. |

KCA saves to `config/kca/shortcuts.json` using Skyblocker’s `commands`, `commandArgs` and optional `keyBindings` objects. First launch reads the profile’s Skyblocker file if present. **Import Skyblocker** adds missing mappings and preserves existing KCA edits. The Void warp shortcut is `/void`. The `/calc` shortcut still opens Skyblocker’s calculator. Turning off KCA shortcuts hands control back to Skyblocker if enabled.

Enable **General → Test commands**, then open **Chat → Tester**. Try a party trigger, a full incoming line, or a slash shortcut. Simple replies and supported tracker values use local data. Actions such as `!warp` and `/pd` show the proposed command. Commands delegated to an external action handler identify its provider. Testing works while the live party listener is switched off.

## Nucleus

Select **Spreadsheet** at the bottom of a Nucleus settings page to open the linked Google Sheet.

Open Nucleus from the Divan's Alloy branch or with `/kca nucleus`. The Nucleus sections share one settings window. Select a sidebar entry, or use the arrows below the list on shorter windows. Nucleus features are compiled into KCA using the 26.1 source for version 2.0.0. History, config paths and keybind IDs carry over.

| Section | Features |
| --- | --- |
| Tool Finder | Metal Detector chest locator, detector sounds, scavenged tool and set rates. |
| HUD & alerts · NPC highlights | Marks King Yolkar, Professor Robot, the four Keepers and Door Guardians when spotted. Clear markers forgets their recorded locations. |
| HUD & alerts · Alerts | Wrong-pet, low-tool and bad-lobby alerts. Bal timer and spawn status, Bal pet drop animation, lobby day, and Terror armor stack display. |
| Customization | Menu themes, themed wheel effects and seasonal effects. |
| Waypoints · Jungle Temple | Automatic Door Guardian or manual placement, waypoint colors, connecting lines, through-wall rendering and range dimming. |
| Waypoints · Custom waypoints | Place and manage your own per-lobby waypoints. |
| CN Rewards | Bundle wheel, preview drop, speeds and odds. Use Random to choose eligible games. Enable gameplay HUD and reward animations to see previews. |
| Sounds | Mixer, objective sound, custom files, individual trigger switches and wheel sound packs on one page. |
| Speedruns | Safe warp mode, automatic activation after a configurable number of runs, Nucleus timer, crystal splits, run history, personal bests and lobby run summaries. |

**Start distance** under **Speedruns** adds 0–64 blocks beyond the original Nucleus start area. Enter the start area first, then leave by more than this distance to trigger the timer. Zero retains the original timing.

## Kuudra

Select the Kuudra branch or use `/kca kuudra` to open the supplied Kitagawa illustration. Click the illustration to see its creator credit.

## Dungeons

- **Purple Pad Timer** retains the F7/M7 Storm countdown, Simple Mode, preview, and drag-to-move and resize editor. Use `/purplepad help` for commands.
- Open **Dungeons → Secrets and rooms**. **Hide Blade split recap** silences Blade Addons’ final splits chat summary. It starts off. **Display** shows the party during a run. **GUI settings → Simple** shows only your secret and room counts on one line. Select **Move / resize**, drag the preview, and use the scroll wheel or the + and âˆ’ buttons to resize. Save or press Enter to apply. Choose **Secrets color** and **Rooms color** independently. Escape cancels. The preview works outside dungeons. **Chat print** cycles through LOCAL, PARTY and OFF. LOCAL prints one KCA » row per tracked player even when Quiet chat is on. PARTY shares the rows at a limited rate. Leaving the run shows pending rows locally. **Lowest** cycles through OFF, LOCAL and PARTY. It reports the fewest total credited rooms (solo plus shared) and fewest run secrets separately, excludes every Mage and lists ties. Missing classes or values make the result partial. When Noamm supplies its end-of-run rows, KCA uses those counts and shows one copy while Chat print is on. The toggles work independently, and both start enabled.
- **Secrets message** changes the wording on the counter and in the final chat report. Click the insert buttons to add names, secret counts, room totals and deaths. Select words to color them or apply bold. Colors appear locally. Party chat uses plain text. Check the preview, then select **Save**. **Default** followed by **Save** restores the original wording.
- **General → Achievements** includes three single-run dungeon milestones for your own totals. Find 10 secrets, clear 5 rooms solo, or share 3 room clears in one completed run.
- A line like `Archer: 3-5 Rooms | 9 Secrets` means three rooms cleared alone and two more with another player present. Rooms are credited from the first observed map checkmark and player positions. Clears missed by your client can be absent from the report.
- KCA reads `/secretcount` during the countdown, at the start, at boss entry and on the score screen. If the party disbands or warps before the final response, the recap can use the boss-entry reading. Live secret counts refresh about every 30 seconds during the clear. Rooms update approximately every quarter second. An ellipsis means the HUD is waiting for data. **N/A** means the report lacks matching readings for that player.
- KCA uses in-game counts for each player. If Noamm already prints a clear report, KCA can also read those results. KCA does not start network lookups for secret counts.
- Dungeon PBs use cached Skyblocker profile data when available and otherwise show records saved by KCA. Nucleus run and backpack scans can read the same local cache. Without a cached profile, use Tiered Achievements to sync runs or **Edit sets** in your inventory for tools. KCA never asks you for a Hypixel key or requests a profile through another mod.

## Achievement milestones

Open **General → Achievements**. Cycle **All achievements** to filter by Dungeons, Nucleus or General. Dungeon achievements show their goals and are grouped by runs, secrets, rooms, floors, Master Mode and Storm. Other branches also support Hidden and Hinted filters. Hidden cards conceal their title and goal until earned or revealed. One hint refreshes daily at 00:00 UTC. The header shows when the next hint is available. Version 1.5.6 adds 42 milestones.

| Goal | Thresholds |
| --- | --- |
| Finish a tracked dungeon run on each floor | F1–F7 and M1–M7, one achievement per floor |
| Total tracked dungeon runs | 5, 25, 100, 250, 500 |
| Total confirmed personal dungeon secrets | 25, 100, 500, 1,000, 5,000 |
| Total solo room clears | 10, 50, 150, 500, 1,000 |
| Total shared room clears | 10, 50, 150, 500, 1,000 |
| Crystal Nucleus runs | 5, 25, 100, 250 |
| Crystal Nucleus best time | 8:00, 4:00, 3:00, 1:45 or faster |

New dungeon totals begin with the first tracked run in this version. Enable Display or Chat print in Secrets and rooms for tracking. Floor credit uses the floor named in the end-of-run report. Room credit uses observed map clears. Secret credit requires a confirmed personal start and end count. KCA checks existing saved Nucleus totals and best times on startup.

## GUI settings

General uses black panels with sakura-pink accents. Dungeons and Nucleus use their selected accent over cool blue or warm brown shadows respectively. Change either accent in General. With Menu FX off, each branch keeps a static tinted background.

Open **General → GUI settings** or the footer shortcut on a HUD feature page. Choose **Purple Pad Timer**, **Secrets and rooms**, or **Nucleus text HUDs**, then select a style. **Simple** draws text only, **KCA** uses an adjustable dark backdrop, and **Purple Pad Fancy** uses a colored pixel frame. The preview updates immediately. The Nucleus choice applies to speedruns, alerts, scavenger tracking, lobby day, Bal and Terror stacks. Special effects such as the reward wheel retain their own visuals. The original timer settings window applies its timer draft when you press **Save**.

## Global settings and commands

- **General** contains the KCA master switch, quiet chat, test commands, gameplay HUD visibility, menu effects and the two branch palettes. **Achievements** tracks Nucleus milestones, dungeon runs, solo rooms, secrets, the Storm timer and HUD placement. Dungeons also has a countdown color selector. The master switch leaves settings accessible.
- **/kca <setting name>** searches from chat. **/kca settings**, **/kca nucleus** and **/kca dungeons** open their respective pages.
- **/kca hud** opens the shared HUD editor. All nine movable overlays appear together, including disabled ones. Click a preview to select it and reveal its switches in the footer. Drag the selected overlay to move it, or scroll over an overlay to resize it. The arrows let you select overlapping previews. Alerts has separate switches for wrong pet, low tools and bad lobby. Bal has separate timer and detector switches.
- **/kca reload** rereads saved timer, counter and Nucleus settings and the Nucleus run store.
- **/kca test timer**, **/kca test secrets**, and **/kca test report** preview the countdown, open the counter preview, or print sample output locally. Enable **Test commands** first. The timer preview also needs the timer enabled.

## Command reference

| Command | Action |
| --- | --- |
| `/kca`, `/kca help` | Open the skill tree or print command help. |
| `/kca settings`, `/kca dungeons`, `/kca nucleus` | Open General, Dungeons or Nucleus. |
| `/kca search`, `/kca search <words>`, `/kca <setting name>` | Open global search or search for a setting. |
| `/kca hud`, `/kca reload` | Move and resize overlays or reload saved KCA settings and Nucleus run data. |
| `/kca waypoint`, `/kca waypoint mode` | Open Jungle Temple settings at Automatic placement. |
| `/kca waypoint rightguardian` | Place the three right-guardian offsets once from your feet inside the Jungle Temple. Stand on the higher-X guardian's block. |
| `/kca set waypoint` | Place the three offsets from your feet using the preset selected in settings. Both placement shortcuts work in either mode and preserve the saved preset. |
| `/kca nucleus times`, `/kca nucleus runs` | Print Nucleus run history. |
| `/kca nucleus stop`, `/kca nucleus lobbyStats` | Reset the current speedrun or print lobby totals. |
| `/kca nucleus safe`, `/kca nucleus syncRuns` | Toggle safe warp mode or sync the official run count from the Tiered Achievements menu. |
| `/kca disableTabwarn` | Dismiss future tab warnings. |
| `/purplepad`, `/purplepad gui`, `/purplepad help` | Open timer settings or print timer help. |
| `/purplepad on`, `/purplepad off` | Enable or disable the timer. |
| `/purplepad simple on`, `/purplepad simple off` | Select Simple or Purple Pad Fancy. |
| `/purplepad position <x> <y>` | Set GUI pixel coordinates. X ranges from âˆ’1 to 10000 and Y from 0 to 10000. Use âˆ’1 for horizontal centering. |
| `/purplepad scale <value>`, `/purplepad reload` | Set timer scale from 0.5 to 6 or reload its saved configuration. |

In `/kca settings`, turn on **KCA** and **Test commands**. The switch takes effect in the current world. Type `/kca test` for the list. Explicit test replies appear locally with **Quiet chat** enabled.

| Test command | Action |
| --- | --- |
| `/kca test timer`, `/purplepad preview` | Preview the countdown for 2.8 seconds. The timer and Game HUD must be enabled to see it. |
| `/kca test secrets`, `/kca test report` | Open the sample counter editor or print sample results in local chat. |
| `/kca test debug` | Print detected area, waypoints, timers, pet and tracker state. |
| `/kca test unlock` | Unlock all Nucleus themes for this session. |
| `/kca test season <season>` | Preview a seasonal theme. Choices are `none`, `winter`, `christmas`, `new_year`, `valentine`, `st_patrick`, `easter`, `anniversary` and `halloween`. Use `auto` to follow the calendar again. |

## Jungle Temple offsets

Open **Nucleus → Waypoints → Jungle Temple** or search for **guardian**. **Automatic placement** selects automatic detection of the higher-X Door Guardian or manual placement from your current block. In Manual mode, stand at the intended origin inside the temple and choose **Set now** or use the capture hotkey. **Offsets** chooses the original first point (+3,+8,+63) or the reference first point (+4,+10,+65). Both presets use (+29,âˆ’32,+65) and (+29,âˆ’32,+48) for points two and three. Switching presets clears the old temple markers.

## Artwork

Each fresh home-screen opening selects one of the three home artworks, including the Kamen Rider portrait. Each appears once per shuffled rotation, with no consecutive repeats. Selecting the portrait opens the complete image in Credits with its dimensions and available attribution. The Kamen Rider and glasses portraits use the artists’ original 2000 Ã— 2925 and 1545 Ã— 1545 images. Resizing the menu or returning from a branch keeps that selection. The Kuudra artwork stays on its rose-red branch. Your earlier Marin portrait is the mod icon. The main menu displays large sakura-pink KCA initials in the Minecraft font. To use your own logo, add `assets/kca/textures/logo.png` to an enabled resource pack. A transparent 4:1 image, such as 160 by 40 pixels, fits the reserved space. The menu checks for it when it opens. The General branch uses Precursor Gear from the Hypixel SkyBlock pack. Nucleus uses the pack's Divan's Alloy and Dungeons uses the looshyblock BETA v0.5 Hyperion.

## Performance

Tool Finder searches for the Jade anchor across multiple client ticks. Each slice visits at most 12 chunk sections and checks up to 1,024 cells or barrier-walk steps. Nearby chest searches skip sections without chest blocks. Bal discovery polls every five ticks while absent and follows the loaded body every tick. The scavenger HUD refreshes its text four times per second. Dungeon map calibration retries on changed map data, and the achievement list reuses its layout between updates.

## Build and verification

Unzip the source and run `pwsh -File ./build.ps1` with a JDK 25 toolchain on PATH. The script uses the installed OneClient libraries and Mod Menu compile-time API. Use `-OneClientRoot`, `-MinecraftJar`, `-FabricApiJar` or `-ModMenuJar` to override paths. It compiles, runs timer, HUD geometry and dungeon report tests, and packages the JAR in the build directory.

The dungeon tests cover solo and shared room credit, repeated checkmarks, previously cleared maps, and missing or reset secret counters. The menu, global search, master switch, test-command switch, counter scale persistence, and shared HUD editor were also checked in an isolated Minecraft 26.2 client. Live Hypixel parity and FPS gains have not been measured.

General offers Full, Subtle and Off for Menu FX. The General achievements include using global search, changing Menu FX, opening Credits and editing the HUD. In Nucleus, open HUD & alerts for the Alerts and NPC highlights subtabs.

Drag a settings window by its title bar or resize it from the lower-right corner. Timer, Personal best and Run history use the same window position and size. In **General → Move all HUD**, drag **Timer & stopwatch** to place it and scroll over it to resize it. Its editor preview is available even when both clocks are idle.

In **Nucleus → Speedruns**, Personal best shows your fastest saved time and its cumulative splits. Run history marks matching times with a pink trophy. In **Nucleus → CN Rewards → Timing**, switch off Opening sequence to spin immediately. Gold pointer mount restores the large disc and Wheel sparkles controls the glints on rare slices.

### Nucleus vault and dungeon milestones

Under Nucleus → CN Rewards, select **Animation – Trial vault** and choose **Test animation** to preview five crystal locks opening onto your reward. Wheel and Trial vault share the final rare-drop celebration. The wheel uses a small rose peg by default. Enable **Original wheel arrow** for the orange flapper.

General → Achievements → Dungeons includes personal total-secret milestones up to 100,000 and run-time targets for F1–F7 and M1–M7. KCA reads the time from the server’s boss defeat line on tracked runs. The Dungeons report and HUD can use their existing settings, and no splits mod is required.

The Reward animation volume slider is available in both Animation and Sounds. Set it to 0% to mute previews and real reveals, or 100% for normal volume. Final reveal volume controls the ending as a percentage of that level and defaults to 25%. CN Rewards offers Wheel, Trial vault, Crystal vault and Briefcase slots. Ending – Auto pairs each game with its own reveal. You can also choose any ending independently. Crystal vault has five evenly spaced sockets around the arch. Topaz turns in the crown. Crystals fly in from beyond the screen with colored trails, turn upright in the stone, and light the large crystal clusters on the arch. Topaz dives into a loop before rising to the crown. The pink Trial vault loops every key, opens its top shutter, and ejects up to two other recognized bundle drops and then the selected reward before the finale. Test animation uses example loot for the first pops. Style → Vaults includes separate controls for Vault key loops, Vault light trails, and Vault lock sounds. The gate slides open on a chamber filled with gold and ore. The Divan’s Fragment, Jaderald, Gemstone Mixture, Flawless Ruby and Precious Pearl on the blocks and cart use the original Hypixel server-pack textures. The fragment uses the pack’s animation frames. Minecraft provides the lantern, pickaxe and block textures. Briefcase slots uses six independent item reels, three on either side of a brass lock. After the sixth match the latch clicks, the lid folds back over the black poker mat, and the reward lifts out of the tray. Pair either game with its Auto ending to see the full sequence. The final reveal uses the original pink-gold Divan's Alloy. **Cool trial vault accents** changes the Trial vault trim from KCA pink to lavender and ice blue. Timing groups Opening speed, Game speed, Final reveal speed and the quick-spin hotkey. Press the bound key during the game to advance to the last second of its motion. The vault key sequences take 4.2 seconds and the briefcase takes three seconds at normal speed, with a themed finale of up to 4.8 seconds. Opening sequence can be disabled. Titles lets you edit the roll verdicts and win banners. The former Legendary Win tier defaults to RARE DROP!. Guide covers the reveal and how to add a game or ending in the source.

### Extending CN Rewards in the source

1. Start in `src/main/java/com/nucleus/client/JackpotDetector.java`. Its real-drop path selects the `DropType` from received loot. The preview picker enters the same animation through `JackpotAnimation.startPreview`.
2. Add a game to `NucleusConfig.Game`. In `JackpotAnimation.start`, choose the duration and any per-run random values once. Render the game in the `Stage.WHEEL` switch in `JackpotHud.draw`. `BriefcaseHud` shows how the progress value drives the reels at any frame rate. Place sound cues in the tick path and call `playJackpot` once when each cue is crossed.
3. Add a finale to `NucleusConfig.Ending` and supply its Auto pairing in `JackpotAnimation.start`. Draw the surroundings in `JackpotHud.drawMaxWin`. The reward comes from `fireTotem`, the coin value from `WinRollup`, and the title from `NucleusConfig.rewardTitle`. `VaultHud.eject` draws the top shutter and loot. The themed Alloy burst is in `VaultHud.alloyBurst`.
4. Build with `build.ps1` and Java 25. In a test profile, select a fixed Preview drop and try the Classic, Trial vault, Crystal vault and Briefcase slots endings. Check a low-value reward, Alloy and Jade Dye, then repeat with Opening sequence off. Test both with your resource pack and with Minecraft's base textures.

## Export selected branches

Double-click **Export KCA.cmd** in the project folder. Check Nucleus, General, Dungeons, Chat commands, or Kuudra. General includes its settings, appearance, achievements, and item rarity together.

Choose **Export together** for one installable jar with the selected branches. Choose **Export separately** for one standalone jar per selected branch. Every edition uses the same KCA mod ID. Install one edition per Minecraft instance. To give someone two branches together, send a combined export.

In PowerShell, `./build.ps1 -Branches Nucleus,General` creates that combination under `build`. You can also supply `-Destination` with a full jar path. Running `./build.ps1` produces the full edition.

### Reward reveals, menus and clocks

Open Nucleus → CN Rewards → Animation. Pick a preview drop and use **Test animation** to compare the same reward with these settings.

- **Classic** shows the item at the original reveal. **Loot ladder** climbs from the bundle to the earned prize, with a partial glimpse of the next tier when near misses are enabled. Each change lands on a break in the music. The last two holds are the longest. **Uncover item** plays on every bundle. A mossy shell breaks apart through six win titles. With Near misses enabled, the last piece can expose a decoy such as Quick Claw or, rarely, Alloy. It slides away as the actual drop appears. A loss falls to Max Lose. Both alternate reveals hand off to the full reward at the final lock.
- **Near misses** pulls the next prize into view on the loot ladder and enables Uncover decoys. Legacy wheel, Prism wheel and Briefcase Slots skip near misses by default. Their switches under Effects control wheel teases and matching pairs on ordinary misses. The server determines the actual reward.
- With **Legacy 3D reward** enabled, X, Y and Z offset the model's rotation in degrees. Zero uses the original pose. Click a slider’s displayed value, type a number and press Enter. Escape cancels the edit.
- **Win sound** and **Loss sound** accept local PCM WAV, MP3 and Ogg Vorbis files. The clip plays on the final lock at the final reveal volume. **Default** restores the stock cue.

Choose **Branches** for the diagram or **Browse** for rounded branch tabs and a searchable settings list. KCA remembers the layout. Drag the KCA home window by its title bar and resize it from the lower-right grip. Branch settings open inside the window. HUD placement uses the full Minecraft screen so the preview matches gameplay.

Open **Credits → Fan art folder** to edit the gallery for this Minecraft instance. Add PNG or JPEG images or remove any of the starter pictures. Reopen the KCA menu to pick from the updated folder. The files named kuudra.png and party_chat.png control those branch icons. An empty folder stays empty.

Open **General → Timer** to start or cancel a countdown, start or pause the stopwatch, or toggle the clock HUD. Use `/kca timer 15` to start a 15-minute countdown, `/kca timer` to check it and `/kca timer cancel` to clear it. Use `/kca stopwatch start`, `pause`, `resume`, `status` or `reset` for elapsed time. Active clocks start in the upper-right corner and follow the position you choose in the HUD editor. General → Settings → **Ubik reminder** tracks a separate two-hour cooldown when you open Split or Steal. A server cooldown message corrects its deadline. KCA saves this reminder per Minecraft account across restarts.

In 1.15.1, use **Browse** at the top of the home window for rounded branch tabs. In a Crystal Hollows lobby, type /kca set mines_of_divan here (or /kca set mines of divan here) to pin your current block. Explicit coordinates and /kca map set still work.

**Trial vault** opens with the five crystal keys and ejects its reward through the lid. Briefcase slots settles six reels from left to right with longer gaps between stops. Adjust standard spins under **CN Rewards → Timing → Briefcase reel speed**. A red latch stays shut until the actual payout appears. Selecting Briefcase as the game or ending skips Loot ladder and Uncover for that spin. In CN Rewards, preview **Loss (loot bundle)** with the Crystal vault ending and either Loot ladder or Uncover item. Near misses can be switched off.
