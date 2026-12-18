# SkyBlock Studio 0.7.0

A Fabric 26.2 editor for creating SkyBlock filming props. Choose an appearance from the catalog, preview the actual item stack, then put a copy in your inventory or place a floating item display in a private world.

[Download SkyBlock Studio 0.7.0 for Fabric 26.2](https://raw.githubusercontent.com/VK-Airk/Kitagwa-CA/main/skyblock-studio/SkyBlockStudio-0.7.0%2B26.2.jar)

![SkyBlock Studio home menu with Create and Manage tools](docs/home.png)

## Home

Press **K** or type **/studio** to open the main menu. Use **Back** or Escape to go up one level. From Home, Escape or the close button returns to the world.

| Create | Manage |
| --- | --- |
| **Items & displays** lets you browse models and dyes, give yourself props or place displays. | **Scene editor** lets you edit or remove nearby holograms, displays and actors. |
| **Mannequins** lets you choose a skin, rank, outfit and pose. | **Player ranks** changes the scoreboard rank of an online player. |
| **Animals** lets you spawn a named animal with a rank. | **Camera & controls** lets you hide the HUD, take screenshots, clear chat and change shortcuts. |

Choose **Home** from the item catalog to visit other tools while keeping your search, selected look and placement settings. Closing the main menu ends that draft. When choosing equipment or a replacement model, **Back** returns to the editor that opened the catalog.

## First shot

1. Add `SkyBlockStudio-0.7.0+26.2.jar` to the mods folder of your Fabric 26.2 instance alongside Fabric API for 26.2. Start Minecraft with Java 25.
2. Open a Creative singleplayer world with commands enabled. For Hypixel Base, put the original Hypixel-SkyBlock-88.zip in resourcepacks before launching. You can leave it disabled in the pack menu.
3. Press **K** or enter **/studio**. Rebind **Open SkyBlock Studio** in Controls if K is already in use.
4. Choose **Items & displays**. Search **Hyperion** and click its result. Enter **minecraft:paper** in **Base item** to give paper the sword's appearance. You can also hold a material and click **Held base**. A blank base uses the catalog material.
5. Click **Give** for a new inventory prop. In **Display**, adjust position, scale and yaw, drag the preview to inspect it, then click **Place**. The default position, `~ ~1 ~`, centers the prop one block above your feet.
6. **Copy give** and **Copy place** copy the corresponding vanilla command. Long profile commands may exceed the chat input limit. Use the buttons directly or paste the exported command into a command block, adjusting position or the give target for that context.

## Screenshots and chat

Open **K → Camera & controls**. All four shortcuts are here. Open Studio defaults to K, Screenshot mode to F6 and Take screenshot to F2. Clear my chat starts unbound. Select a key and press a replacement key or mouse button. Escape cancels, Backspace unbinds and Reset restores that action's default. A red shortcut means another control uses the same key. Hover to see which one. **All key binds** opens Minecraft's controls. Changing the screenshot shortcut changes Minecraft's own binding across the game.

Press **F6** in the world or click **Hide HUD and keep nametags**. Press **F2** to capture. You can also select **Take screenshot** in the menu, which closes Studio before capturing. Toggle screenshot mode again to restore the previous HUD setting. If you used F1 first, press F1 to show the HUD again. Studio keeps normally visible names and respects team visibility and distance limits. Other mods that draw outside Minecraft's GUI may still appear.

Use **Clear my chat** to clear local messages and keep sent-command history.

## Color presets and hex

Click a mannequin's rank, accent or name color or a hologram's text color to see the six rank presets. Choose VIP, VIP+, MVP, MVP+, MVP++ or YOUTUBE for the selected field. This changes only that field's color. For a custom color enter six digits such as `#FF4AAD`, then click **Apply**. **Reset** restores the default for that control. The item catalog keeps the SkyBlock dye list under **Dye colors** and adds **Hex / presets** there. Animal names have a separate color button. **Original** clears an override. Real player teams use the existing scoreboard rank colors.

## Ranks for real players

Open **K → Player ranks**, use the arrows to select a connected player, pick VIP, VIP+, MVP, MVP+, MVP++ or YOUTUBE, and click **Apply rank**. The page shows their current scoreboard team and a preview. MVP++ gives the player a gold name and brackets with red plus signs. YOUTUBE has red brackets, white letters and a red username. These are cosmetic ranks on your own server. The target player can see the effect using an ordinary Minecraft client.

The editor uses the server's team command. Operators can apply or remove a Studio rank. Other players can preview and copy commands. Minecraft supports one scoreboard team per player. If the player already belongs to another team, the editor names it and asks you to confirm the move. Removing the new rank leaves the player teamless. To restore their former team, join it again. **Remove rank** affects one player and keeps the team for everyone else.

To inspect the teams manually, use `/team list` and `/team list sbs_mvp2`. The remaining Studio team IDs are `sbs_vip`, `sbs_vip1`, `sbs_mvp`, `sbs_mvp1` and `sbs_youtube`. Your manually created `mvpplus` team can still be used with `/team join mvpplus PlayerName`. **Copy commands** exports the steps needed for the selected player based on the teams that currently exist. If the clipboard is unavailable, Studio prints clickable command lines in your local chat.

## Choose a model pack

Press **K → Items & displays → Looks** and choose **Hypixel Base**, **Looshy Block** or **Active packs**. Search **Hyperion**, then choose **Give** for an inventory copy or **Place** for a display. Switch presets and place another copy to compare both side by side. Previously placed props keep their model IDs.

- **Hypixel Base** reads 1,411 item definitions from the original Hypixel SkyBlock pack for format 88. Keep the pack ZIP intact, including its LICENSE.
- **Looshy Block** reads 160 item definitions from the v0.5 beta. Keep "looshy" in the ZIP filename.
- **Active packs** uses the full Studio catalog with your normal pack order. For collectible dyes, use this mode and choose the profile, baked head or flat icon below the preview.

Each camera client needs Studio and a copy of each ZIP used by the two dedicated presets in its own resourcepacks folder. Restart after adding a ZIP. Studio caches separate models under .skyblockstudio so both looks can coexist. Neither pack has to be enabled globally for the dedicated presets.

The Looks screen checks for three optional filming tools. Use Flashback to record camera moves, Axiom to adjust displays on supported worlds, and Litematica with MaLiLib to line up sets. Match the mods to Fabric 26.2. Axiom editing on a server may require server support and permission.

## Spawn a ranked animal

Open **K → Animals**. Use the species dropdown or arrows to pick one of 24 animals. Enter a name or leave it blank for the species name. YOUTUBE is selected initially. Open the rank dropdown to choose from VIP, VIP+, MVP, MVP+, MVP++ and YOUTUBE. Check the preview before spawning.

Use the default position to spawn at your feet or aim at a block before opening Studio and select **Target block**. Set yaw to turn the animal. **Still and silent** disables AI and sounds. Click it to allow normal movement and sound. Gravity still applies. Choose **Spawn animal** to summon it or **Copy summon** for a command block.

To change the rank, name, position, direction or movement, open **K → Scene editor → Edit selected**. The species stays fixed when editing. Studio checks the sbs.animal tag before changing or deleting a ranked animal. Use Creative mode with operator commands and one free slot. These controls are outside the Crew 0.3 guest actions.

## Spawn a player

1. Press **K → Mannequins**. Enter the username for the skin and optionally a different name for the nametag. Choose the rank and its colors. MVP++ is preselected. Open the rank dropdown to choose YOUTUBE.
2. In **Outfit**, click any of the six slots, choose a look and click **Equip selected look**. **Copy my equipment** fills all six slots from your player.
3. In **Pose → Poses**, open **Group** to choose Classic, Social, Reactions, Combat, Movement, Props or Dance. Click a pose for a live preview. Click **Mirror** to swap sides on the 72 body poses. Equipment stays in its chosen hand. Click **Done** to return to placement. Adjust position, facing and scale. Drag the preview to turn it. Click **Spawn player**. Sitting places the mannequin on an invisible seat.
4. **Copy summon** exports a command for a command block, including the seat when applicable. Relative coordinates resolve from the block. Account skins use Minecraft's skin service. The Skin tab also accepts texture and cape asset IDs from your installed resource packs.

**Dinnerbone** is under Classic and has a separate toggle on the Animals page. It flips the model while keeping the name and rank. Use **Scene → Edit selected** to change an existing actor. To undo a custom pose, select **Classic → Standing** and apply the changes.

The six original poses work for vanilla viewers. The 72 additional static poses and Dinnerbone require Studio 0.6.0, 0.6.1 or 0.7.0 on every viewing client. They use a zero-value scale modifier and leave size and collision unchanged. Vanilla viewers see a standing mannequin or normal animal. Use operator commands on your filming world. Editing these poses requires attribute permission.

## Set props on a surface

Aim at the top face of the floor, a slab or a table before pressing **K**. For a held barrel, choose **Scene editor → Place held item**. For a SkyBlock item, choose a catalog look, then **Display → Arrange on surface**. The preview measures the model in your active pack and places its bottom slightly above the point you aimed at.

Use **Upright** for the barrel, then **Turn +15** to angle it. Aim beside it and use **Lay flat** for the second item. Set **Scale X** and click **Scale all = X** to resize evenly. Dragging only moves the preview camera. Use yaw, pitch and extra roll for the actual rotation. Typing coordinates releases the snap. **Place prop** creates a display and **Copy place** exports its summon command.

## Edit a scene

Press **K → Scene editor**, select a row by name and coordinates, then **Edit selected**. The list covers loaded item, block and text displays, ranked animals and mannequins whose origins are within 32 blocks. The editor reads the server's current settings. **Apply changes** targets the selected UUID. **Cancel** or **Back** discards the draft.

Use **Model** to swap an item or held block, **Text** for wording and styling, and **Transform** for placement. Use `\n` for a line break. Replacing a multicolored message uses a single style. Moving or scaling the text preserves its existing formatting. Mannequins reopen in the player editor with their current skin, nametag, outfit, pose and position. Sitting uses a Studio seat.

Direct placement and editing require operator commands. Use Creative mode with a free slot for longer edits and custom models. The Crew 0.3 helper supports the original guest actions. The new editor reads entity data with operator permission.

## Delete a hologram

Open **K → Scene editor** within 32 blocks. Select the item display, text display or mannequin by name and coordinates, then click **Delete selected → Confirm delete**. Removing a seated player also removes its Studio seat. Click Refresh to pick up newly spawned entities.

## Appearance controls

- The catalog contains 5,766 visual entries. Head profiles retain their captured textures. Named models use the active resource pack. Entries labeled **Base material** use a vanilla approximation.
- **Display name**, **Base item**, **Model override**, **Tint** and **Glint** edit independent parts of the prop. A model override takes an item definition ID such as `minecraft:diamond_sword`. A camera needs the corresponding resources. The Studio mod uses the player's existing pack order.
- **Dye colors** chooses a named tint from captured NEU dye data. With a multicolor preset, select the frame to use for a still. The model must have a tintable surface for the color to show. A leather chestplate is a useful test.
- For a collectible dye such as **Fossil Dye**, the button above its preview cycles through **Pack / profile**, **Baked head**, and **Flat icon**. Baked and flat appearances have textures bundled with the mod for all 68 collectible dyes. Each camera using those appearances needs the Studio JAR. Pack/profile mode uses the corresponding item model or Minecraft skin texture.
- The Item tab uses Minecraft's inventory render context. The Display tab previews a detached item display in the fixed render context. Dragging changes the inspection angle. The yaw field changes the placed object's rotation. Scale accepts 0.1 to 8. Very large previews are fitted to the panel.
- Every Place creates a new persistent vanilla item display tagged `sbs.prop`. To remove one, stand close to it and use `/kill @e[type=minecraft:item_display,tag=sbs.prop,distance=..2,sort=nearest,limit=1]` with command permission.

## Friends on a Paper or Aternos filming server

Creative operators can use Give and Place directly. For long commands Studio transfers the prop through one empty inventory slot. The server receives only short command references. Operators in other game modes can export long commands for a command block. For Creative collaborators who should be able to place a prop without operator privileges, install **SkyBlockStudio-Crew-0.3.0-26.2.zip** into your filming world's datapacks folder, then restart the server or run **/reload**. On Aternos use the world's datapacks upload option. The 0.3 helper supports props, actor spawning and targeted deletion. Replace the old helper when upgrading. The Fabric JAR provides the editor.

An operator grants each creator access once with `/tag PlayerName add sbs.editor` and gives them Creative mode. The creator needs one free inventory slot. Give sends a new Creative stack to an empty slot. Place stages a copy in an empty slot and the helper consumes it after the server places the display. The server reports **Studio prop placed** in chat. If the helper is missing or access has not been granted, a staged copy can remain in the creator's inventory. Remove the editor tag with `/tag PlayerName remove sbs.editor`.

Guest item placement uses the player's position plus one block. Guest actors spawn at their feet. Guest deletion requires a Studio-tagged prop or actor within 32 blocks. Operators can place at custom coordinates. Each viewer uses their own packs. The filming tools are optional.

## Scope

World displays and mannequins save as ordinary entities. Give each recording client the resource packs used by the shot.

## Build the client

The project includes ready-to-build Java sources, catalog metadata, dye palettes and local dye assets. Install JDK 25 and invoke the PowerShell script with your local 26.2 dependencies. No reference mod JAR is used at compile time.

```powershell
./build.ps1 -ClientJar 'C:/minecraft/26.2/client.jar' -Libraries 'C:/prism/libraries' -FabricApi 'C:/mods/fabric-api-0.161.0+26.2.jar'
```

The libraries directory must contain the Minecraft 26.2 runtime dependencies and Fabric Loader. The build writes the mod JAR into `out`. To regenerate the optional server helper, run `node tools/helper.mjs out/crew`, then zip the contents of `out/crew` with `pack.mcmeta` at the archive root.

The included catalog is derived from the project's captured Hypixel item data and NEU dye records. The optional catalog importer accepts a project directory containing `dist/catalog.json` and `sources/hypixel-items.json` as its argument. The baked and flat textures are derived from the captured dye skins. Hypixel and Looshy pack artwork is resolved through the installed packs.
