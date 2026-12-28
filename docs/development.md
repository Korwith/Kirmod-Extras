# Developing Kirmod Extras

Every push is built by GitHub Actions with [MCPCommit](https://github.com/Korwith/MCPCommit): one build per Minecraft
version in `versions/`, each giving `mod_KirmodExtras-<version>-mc<minecraft>.zip` in the run's artifacts. Pushing a tag
like `v1.5` also publishes all of them as a GitHub release.

Kirmod Extras compiles against Kirmod, laid out for the same Minecraft version. `ci/layout.py <minecraft>` does both
layouts in `build/<minecraft>/` (Kirmod's with Kirmod's own `ci/layout.py`, from a Kirmod checkout in `kirmod/` or
`../Kirmod`, or `$KIRMOD_DIR`), and MCPCommit builds it:

```bash
python3 ci/layout.py 1.4.7 && python3 ../MCPCommit/backend/build_mod.py all --config build/1.4.7/omnimcp.json --out dist
```

(Python 3.8+, JDK 8; Alpha to 1.2.5 decompile with JAD through wine, as Kirmod's do. `python3 ci/layout.py --list`
lists the versions. Every version needs a Kirmod checkout that has it.)

## How the sources are laid out

The same scheme as Kirmod's:

| Path | What it is |
| --- | --- |
| `src/` | The code every version shares: nearly all of Kirmod Extras, `KirExtrasCompat` and the `Kir*Base` classes included. Where versions differ, a class holds each version's lines between `//#if MC` lines, as in Kirmod (see Kirmod's development.md, One source for every version); a class only some versions have is wrapped in one `//#if` (`KirBlockLogBase`, `KirGuiMerchantBase`: `MC >= 1.3`). `KirBlockFlowing` (Lava Decay, Infinite Water) is each version's copy of vanilla's flowing liquid in one file. |
| `layers/alpha/`, `layers/pre-1.0/` | What Alpha (Alpha 1.1.2_01, Alpha 1.2.6) and the versions before 1.0 (those, Beta 1.6.6 and Beta 1.7.3) share: stand-ins for what came later (see The Minecraft versions), Alpha's stand-ins for what it can't have (Recipe Book, Extra Recipes, Freecam...), and Alpha's `KirExtrasHostSave`. |
| `layers/pre-1.3/` | What the versions before the integrated server (Alpha, Beta 1.6.6, Beta 1.7.3, 1.0, 1.1, 1.2.3, 1.2.5) share: stand-ins for the modules of what came with 1.3 (see The Minecraft versions), the copy of Crop Catch-Up that hooks the singleplayer world's own chunk loading (and drives Furnace Catch-Up too), and `KirExtrasHostSave`, which saves what the modules add to the player into level.dat (Kirmod only does that from 1.3). |
| `layers/from-1.7/`, `layers/1.8/` | What 1.7.10, 1.8.8 and 1.8.9 share (Fishing Loot's stand-in: vanilla fishing catches treasure from 1.7), and what 1.8.8 and 1.8.9 share (Tripwire Transmutation's stand-in). |
| `versions/<minecraft>/src/` | What only that version has: stand-ins that replace a shared module whole (Alpha 1.1.2_01: Fishing Loot and Passive Mob Cap). A version's own way of making a call goes in the shared class under `//#if MC`, never in a copy here. |
| `src/.../KirGuiInventoryBase.java`, `KirGuiCraftingBase.java` | The Recipe Book's inventory and crafting table extend these: they give GuiContainer's position (`getGuiLeft`/`setGuiLeft`, `getGuiTop`, `getXSize`, `getYSize`) and its two layers (`drawBackgroundLayer`, `drawForegroundLayer`) the same names on every version. Beta 1.7.3 has no `guiLeft`, so there the screen is moved by widening `width` while vanilla's drawing and clicks run. |
| `src/.../KirAnvilChunkLoaderBase.java` | Each version's chunk loader with the two hooks Crop Catch-Up and Furnace Catch-Up share: before 1.2 a copy of ChunkLoader (Alpha: a file a chunk), McRegionChunkLoader (Beta 1.7.3) or ThreadedChunkLoader (1.0, 1.1), from 1.2 AnvilChunkLoader. |
| `resources/` | Packed into every zip as it is (`kirrecipebook/book.png`, the Recipe Book's button icon). |
| `versions/<minecraft>/renames.txt` | Vanilla classes the shared sources name as later versions do: before 1.2 the sign's model is `SignModel`, Beta 1.7.3's and Alpha 1.2.6's fishing hook is `EntityFish`, and Alpha 1.1.2_01's chunk position is `xPos`/`zPos`. A line `member <name> <new name>` renames one field or method the sources use everywhere for that one member (Beta 1.6.6: `member inGround field_4091_h`, a member MCP 4.1 leaves under its searge name). Applied after Kirmod's own `renames.txt` (`Vec3 Vec3D` before 1.3; on Alpha, `members b1.7.3`, which renames the members the sources name as Beta 1.7.3's MCP does to Alpha's names by searge number; 1.8: `GL11 KirGL`, `Tessellator KirTess` and `member fontRenderer fontRendererObj`). |
| `versions/<minecraft>/remove.txt` | Paths of the build left out for that version (`src/...` or `resources/...`; Alpha: the Recipe Book's icon). |
| `versions/<minecraft>/disabled.txt` | Leaves the version out of `ci/layout.py --list`, and so out of CI, the release and Modrinth, while it is being ported (it can still be laid out by name). |
| `versions/<minecraft>/omnimcp.json` | Overrides for that version's build (usually none). |
| `omnimcp.json` | The mod's name, version and file name. The MCP pack, ModLoader, patches and `exclude` come from Kirmod's `versions/<minecraft>/omnimcp.json`. |

The layout copies `src/`, then each layer, then the version's folder over it (a file replaces the one of the same
path), keeps each source's lines for the version (`//#if MC`), renames the vanilla classes Kirmod's and this repository's `renames.txt` list, corrects the imports for the
version's vanilla packages (as Kirmod's does), and generates `KirExtrasNames.java`. Kirmod's laid-out `src/` is the build's `libraries`: compiled, never shipped. Kirmod's patches
are applied for compiling, and every class they touch (`Tessellator`, from 1.6 `Main`) is excluded, so the zip only
ever holds Extras' own classes.

## Writing code that works on every version

- Write against 1.3.2's MCP names in `src/`. Where a vanilla name or call differs, use Kirmod's `KirCompat` if it has
  it (`KirCompat.itemID`, `KirCompat.block(id)`, `KirCompat.blockIdAt`, `KirCompat.isRemote`, `KirCompat.buttons`...);
  otherwise add a method to `KirExtrasCompat`, with each version's call under `//#if MC` where they differ, and call
  that (`KirExtrasCompat.signText(sign)`, `KirExtrasCompat.setBlockMetadataWithNotify(...)`...).
- Where a vanilla method you override changed its name or signature, extend the version's base class instead
  (`KirBlockLogBase.onPlaced`, `KirContainerPlayerBase.onClosed`, `KirAnvilChunkLoaderBase.beforeSave`,
  `KirGuiMerchantBase`, `KirFireballBase`), or add one the same way. Sources have no `@Override`, so a vanilla
  signature that changes in a new version silently stops being overridden: compare which methods override vanilla
  ones in each version's build when porting.
- Name vanilla's blocks and items by id (`KirCompat.block(63)`, `KirCompat.stack(351, 1, 4)`): their fields are
  renamed between versions, and are registry objects from 1.7. A recipe ingredient that matches any damage is
  `KirExtrasCompat.ANY_DAMAGE` (-1 up to 1.4, 32767 from 1.5).
- Reflection: `KirExtrasUtil.findField(EntityCreeper.class, "timeSinceIgnited")` and `findMethod` take the MCP name only,
  as a string literal. The layout looks each one up in the version's mappings and writes the obfuscated names into
  `KirExtrasNames` (Kirmod's `KirNames` only has Kirmod's own); a name the version doesn't have fails the layout (and
  so CI). Where the member moved (1.6's `EntityLivingBase`), put the lookup in `KirExtrasCompat`.
- `KirEdition.MC_VERSION` is the version being built, as players know it ("Beta 1.7.3").
- `mod_KirmodExtras` extends `KirExtrasBaseMod`, never Kirmod's `KirBaseMod` directly: Forge's FML only loads a
  `mod_` class from a mods/ zip whose superclass is `BaseMod` or a subclass in the *same* zip, so the mod's base class
  ships in Extras' zip. It extends `BaseMod`, and before 1.2 (Beta 1.7.3, 1.0, 1.1, no FML; `//#if MC < 1.2`) `KirBaseMod`,
  which passes ModLoader's capitalized hooks on. Register keys with `KirBaseMod.registerKey`.
- Before 1.3 there is no integrated server: a singleplayer world is the client's own, and the modules' world-side work
  (`onServerWorldTick`, `onServerPlayerTick`) runs on it, from Kirmod's world hook, which comes right *after* the
  world's entities have ticked (`KirExtrasCompat.WORLD_TICK_AFTER_ENTITIES`). Check the world with
  `KirExtrasCompat.isServerWorld(world)`, not `instanceof WorldServer`, and use `KirExtrasCompat.gameSession(world)` and
  `hostPlayerTag(world)` for what 1.3's code gets from `MinecraftServer`.
- A module for something a version doesn't have stays registered on every version, Alpha included (its key stays in
  Kirmod.cfg), and is a stand-in that calls `unavailableBecause(reason)`: it never runs, and Kirmod's settings screen
  hides it unless **Show Unsupported Features** is on, when it is listed grayed out with the reason in its tooltip
  (`mod_Kirmod.isShown`). Its key (`mod_KirmodExtras.registerModuleKey`) isn't registered either. Put it in a layer
  (`layers/pre-1.3/`, `layers/1.8/`...) or the version's folder under the module's own class name.
- 1.8: Kirmod renames `GL11` to its `KirGL`, which keeps GlStateManager's cache right but only has the calls Kirmod
  uses. For a call it lacks that touches no cached state (`glGetTexImage`, `glNormal3f`, `glMultMatrix`), write
  `org.lwjgl.opengl.GL11` in full: the layout leaves a fully qualified `GL11` alone. 1.8's GuiScreen input methods
  (`mouseClicked`, `keyTyped`, `handleMouseInput`, `actionPerformed`) throw IOException; an override says so under
  `//#if MC >= 1.8`.
- `ci/layout.py --lenient-names` only warns about reflected names a version lacks, for porting to a new version.

## The Minecraft versions

Every module works on every version, except these, which change something a version doesn't have. They keep their
settings, and like Kirmod's own unsupported features they are hidden unless Kirmod's **Interface > Show Unsupported
Features** is on, when they are listed grayed out with the reason in their tooltip:

| Module | Unavailable on | Why |
| --- | --- | --- |
| Auto Trader, Auto Trade Speed | Alpha, Beta 1.6.6, Beta 1.7.3, 1.0, 1.1, 1.2.3, 1.2.5 | Villagers only trade from 1.3. |
| Tripwire Transmutation | Alpha, Beta 1.6.6, Beta 1.7.3, 1.0, 1.1, 1.2.3, 1.2.5, 1.8.8, 1.8.9 | Tripwire hooks and string came with 1.3; from 1.8 blocks are block states and the hooks only ever change tripwire, so the snapshots' data-value bug can't happen. |
| Freecam Chunk Loading | Alpha, Beta 1.6.6, Beta 1.7.3, 1.0, 1.1, 1.2.3, 1.2.5 | Before 1.3 the singleplayer world is the client's own, and drawing a chunk loads or generates it, so Freecam already does that wherever it flies (Alpha has no Freecam). |
| Vertical Logs | Alpha, Beta 1.6.6, Beta 1.7.3, 1.0, 1.1, 1.2.3, 1.2.5 | Logs only face the way they are placed from 1.3; before, every log is upright already. |
| XP Pickup, XP Limit | Alpha, Beta 1.6.6, Beta 1.7.3 | No experience before Beta 1.8. |
| Jump Delay | Alpha, Beta 1.6.6, Beta 1.7.3 | No jump delay before Beta 1.8: holding jump already jumps again on landing. |
| Beta Mob Wandering | Alpha, Beta 1.6.6, Beta 1.7.3 | It brings back Beta 1.7.3's own behaviour (far mobs stop moving since Beta 1.8). |
| Passive Spawning, Passive Spawn Ground | Alpha, Beta 1.6.6, Beta 1.7.3 | Beta 1.7.3 already spawns animals every tick, like hostile mobs, and they despawn; the 20-second pass with a full cap came with Beta 1.8. |
| Fishing Loot | Alpha 1.1.2_01, 1.7.10, 1.8.8, 1.8.9 | No fishing rods before Alpha 1.2; vanilla fishing catches treasure and junk from 1.7. |

And these work with what the version has:

- **Vertical Logs** on 1.7.10 covers oak, spruce, birch and jungle logs; acacia and dark oak (1.7's second log block)
  are placed as vanilla places them.
- **Mob Griefing** on Beta 1.7.3 changes creepers and ghasts only (endermen came with Beta 1.8).
- **Fishing Loot**, **Stack Sizes** and **Extra Recipes** leave out the items, blocks and recipes a version doesn't have
  yet (before 1.3: tripwire hooks, wooden slabs; before 1.0: potions, nether bricks; Beta 1.7.3: stone bricks, vines,
  lily pads, glass bottles, rotten flesh, ender pearls, and slabs other than stone, sandstone, wooden and cobblestone).
- **Crop Catch-Up** grows the plants a version has (nether wart from 1.0, stems from Beta 1.8, cocoa from 1.3).
- **Furnace Catch-Up** rides on Crop Catch-Up's chunk loader (`KirModuleCropCatchUp` drives both; its own time goes in
  each chunk's `KirFurnaceUpdate`, as crops may still be owed time when furnaces are not). Both measure with the clock
  vanilla writes into `LastUpdate` (`KirExtrasCompat.chunkClock`: the time of day up to 1.3, the total world time from
  1.4, so there sleeping and /time set don't change how long a chunk was away; crops' night light still uses the time
  of day). Furnaces are run in steps through Kirmod's `KirFurnaceBase` (Efficient Furnaces makes every furnace one), on every
  version the same; another furnace gets its own update tick by tick while it burns. Hoppers (from 1.5) aren't run.
- **Offline Catch-Up** (`KirOfflineTime`) adds the real time the world was closed or the game was paused to both. `kirmod_offline.txt` in the
  world's folder keeps when the world was last seen open and the total ticks it has been closed or paused for; each chunk is saved
  with that total (`KirCropOffline`, `KirFurnaceOffline`), and is owed the difference. The world's clock isn't used for it,
  as /time set can move that back before 1.4. A pause is added on the first world tick after it (a gap between ticks
  in which the client was paused), and each world's loaded chunks are then noted as owed it
  (`KirCatchUpChunkLoader.settle`). During the pause the file's last seen time stays at its start, so quitting from the
  pause menu counts it as time closed.
- **Area Bone Meal** leaves its whole square to the world's own thread (`KirModuleAreaUse.onlyFromWork`) in your own
  worlds, 16 uses a tick: one bone meal on grass covers the blocks around too, at once, so each block is looked at again
  right before its turn and skipped if something grew there. Clicks sent from the client couldn't know that yet. On
  other people's servers it therefore only does crops, one click each.
- **Use Whole Inventory** moves stacks on the server's thread (`KirModuleAreaUse.refill`). Vanilla's click handling
  swallows slot changes made meanwhile, so the client is sent its whole inventory for a few ticks after each move, and
  Kirmod's Auto-Refill is held back while a square is being done (`KirExtrasCompat.cancelAutoRefill`).
- **Sign Item Display** before 1.3 lists each item's subtypes as damage 0 to 15 (there are no creative tabs), and Beta
  1.7.3 draws blocks on signs without the inventory's tint.
- **Block Reach**, **Multi-Directional Reach** (`KirReach`): the client's half is a subclass of each of Kirmod's player
  controllers (`KirReachControllers`: `getBlockReachDistance` gives the length of the crosshair's ray). From 1.3 the
  integrated server's packet handler refuses digging past 6 blocks and right-clicks past 8, so the host's is swapped for
  `KirReachServer`, which checks a click past that against the settings itself, from the server's own copy of the player,
  and leaves every other one to vanilla. The client only reaches further once that handler is in place. Before 1.3, and
  with Integrated Server Off, the clicks act on the world itself.
- **Freecam Block Selection**, **Freecam Reach** (`KirFreecam`): Kirmod's camera (`KirCamera.Camera`) never points at a
  block, so once Freecam has started it is swapped for a `KirFreecamCamera`, whose `rayTrace` gives the block to select;
  the game outlines and clicks it with the player as usual. The ray starts outside the blocks the camera is in. Blocks near
  the camera but out of the player's reach go through `KirReachServer` (above), which asks `KirFreecam.reaches`: near
  the camera, or with "Loaded Chunks" in a chunk the server has loaded and sent to the host (`isPlayerWatchingChunk`). The
  camera also no longer finds the player's own body under the crosshair when Freecam starts inside it.
- **Freecam Chunk Loading** (`KirFreecamChunks`, from 1.3) puts the host on the integrated server's lists of who is sent
  each chunk around the camera (PlayerManager's PlayerInstance), 5 a tick, nearest first, next to the player's own square.
  Before 1.7 it puts in Kirmod's `KirPlayerManager`, as vanilla's throws if a player is added to a list twice. From 1.7
  chunks are only sent once ticked, which vanilla does near players only (`Chunk.func_150804_b`). With Integrated
  Server Off it loads them into the world itself and keeps `KirLocalServer` from unloading them. Entities are still
  tracked from the player, so mobs and items near a far camera aren't shown.
- Before 1.3 the world-side modules work in singleplayer only (there is no LAN), and **Sign Editing** writes the sign
  directly, as the singleplayer world is the client's own.
- **Passive Mob Cap**'s vanilla value is 10 on 1.8 (15 from Beta 1.8, 20 in Alpha).

### Alpha

Alpha 1.1.2_01 and Alpha 1.2.6 build against Kirmod's Alpha builds (see Kirmod's docs/porting-alpha.md). What Alpha
can't have is registered as on every other version, as a stand-in that is unavailable with its reason (`layers/alpha/`,
`layers/pre-1.0/`, `layers/pre-1.3/`; Alpha 1.1.2_01's own in its version folder), so it is hidden in Alpha's settings
unless Show Unsupported Features is on. The real modules' classes stay wrapped whole in `//#if MC >= b1.0`.
The shared code names members as Beta 1.7.3's MCP does, and the layout renames them to Alpha's by searge number; a name
the renaming skips (it names other classes' members too: `inGround`, `offsetX`, the portal material, the explosion's
block set) gets its own `//#if MC < b1.0` line with Alpha's name. RevEng's names in Alpha 1.1.2_01 (`itemDmg`,
`ySize_ee`, a tile entity's `world`) get `//#if MC < a1.2` lines, as in Kirmod.

| Unavailable on Alpha | Why |
| --- | --- |
| Recipe Book, Recipe Book Filter, Auto Crafter, Crafting Grid Storage | Alpha's crafting has no recipe objects or containers to list or keep: its screens move stacks themselves. |
| Extra Recipes | Alpha's furnace recipes are hard-coded in TileEntityFurnace, its crafting recipes are shaped item IDs only, and nearly all of the recipes are for things Alpha lacks (dyes, potions, stone bricks, nether bricks, vines). |
| Freecam, Freecam Speed, Freecam Chunk Loading, Freecam Block Selection, Freecam Reach | The game always draws from the player (no `renderViewEntity`), as in Kirmod's Alpha builds, which leave out KirCamera. |
| Auto Trader, Auto Trade Speed, Tripwire Transmutation, Vertical Logs, XP Pickup, XP Limit, Jump Delay, Beta Mob Wandering, Passive Spawning, Passive Spawn Ground | Unavailable before 1.3 or Beta 1.8 / 1.0 anyway (see above): nothing to show. |
| Area Bone Meal | Alpha has no bone meal (dyes came with Beta 1.2). |
| Fishing Loot, ghasts in Mob Griefing (Alpha 1.1.2_01) | No fishing rods and no Nether before Alpha 1.2. |
| Passive Mob Cap (Alpha 1.1.2_01) | Its animal cap is the player controller's SpawnerAnimals, counted over the whole world, not a creature type's cap. |

What is kept works with what Alpha has:

- **Mob Griefing**: creepers (and on Alpha 1.2.6 ghasts). Alpha's creeper has a private `creeperState`; there are no
  charged creepers. Alpha's ghast fireball explodes inside its own tick, so `KirFireballBase` makes vanilla's hit test
  first and gives that tick to `onImpact`. Alpha 1.2.6 lights an explosion's fires before its block list can be emptied,
  so Off explodes without fire there; Alpha 1.1.2_01's explosion is one method, so Off plays its sound and hurts and
  pushes as it would, with no blocks.
- **Crop Catch-Up**: Alpha saves each chunk in its own file and writes LastUpdate like the later versions, so it works
  through Alpha's ChunkLoader (the provider's loaded chunks are a 32 x 32 cache there). Alpha 1.1.2_01 has no
  `getCelestialAngle(time)`: the time of day uses its formula.
- **Passive Mob Cap** (Alpha 1.2.6): vanilla's cap is 20 there, not 15.
- **Fullbright**: Alpha 1.1.2_01 has one static light table (on World) instead of one per WorldProvider.
- **Fishing Loot** (Alpha 1.2.6), **Stack Sizes**, **Sign Item Display**, **Sneak Place** leave out what Alpha lacks
  (no item damage methods or subtypes, no beds, no stats, no rain).

**Checked:** strict layout, MCPCommit recompile, reobfuscation and packaging; an override check of the compiled classes
(every method meant to override vanilla does, on both Alpha versions); and a link check of the reobfuscated zips: every
reference to a game class, field and method resolves in that version's game jar (0 problems on each; an a1.2.6 zip
checked against the a1.1.2_01 jar gives 310). Not yet run in game.

### Beta 1.6.6

Built against Kirmod's Beta 1.6.6 build (MCP 4.1, with Risugami's ModLoader b1.6.6). It shares Beta 1.7.3's layers and
renames, and works as Beta 1.7.3 does, less what came with Beta 1.7: shears (`KirRecipe`, `MC < b1.7`) and pistons
(Extra Recipes' sticky piston recipe is left out, as the block is missing); `RenderBlocks.renderBlockOnInventory` takes
no brightness yet. MCP 4.1 leaves some members Beta 1.7.3's MCP 4.3 names under their searge names: Kirmod's
`members b1.7.3` renames them by searge number, except names other classes' members have too, which Extras'
`versions/b1.6.6/renames.txt` renames itself (`member chunkLoader field_28069_d`, `member inGround field_4091_h`).

**Checked:** strict layout, MCPCommit recompile, reobfuscation and packaging; and an override comparison with Beta 1.7.3's
compiled classes (the same methods override vanilla on both). Not yet run in game.

### 1.8.8 and 1.8.9

Built against Kirmod's 1.8 builds (MCP 9.18; Kirmod's own ModLoader, as 1.7.10). 1.8 addresses blocks by `BlockPos` and
`IBlockState`; `KirExtrasCompat` (`blockMeta`, `blockExists`, `setBlockMetadataWithNotify`, `updateTick`,
`newPainting`...) and Kirmod's `KirCompat` (`blockIdAt`, `boundingBox`...) keep the shared code on x, y, z. 1.8's MCP
names GuiContainer's members as before 1.7 again (`guiLeft`, `drawGuiContainerBackgroundLayer`), so the 1.7-only lines
are `MC < 1.7 || MC >= 1.8`. What differs:

- **Lava Decay, Infinite Water**: `KirBlockFlowing` has a copy of 1.8's BlockDynamicLiquid (levels in the block state's
  `LEVEL`), with the same two changes.
- **Sign Item Display** draws the item with 1.8's item models (RenderItem's GUI drawing in the sign's text space),
  pressed flat as before; **Sign Editing** sets the lines as chat components (`KirExtrasCompat.setSignText`).
- **Mob Griefing**: Harmless keeps ghasts from firing by clearing their target (1.8's ghast fires from an AI task that
  only runs with one), and endermen's carriable blocks are a set of blocks.
- **Painting Picker**: 1.8 places a painting in the block in front of the wall, facing the clicked side.
- **Tripwire Transmutation** is unavailable (`layers/1.8/`), and **Fishing Loot** as on 1.7.10 (`layers/from-1.7/`).

**Checked:** strict layout, MCPCommit recompile, reobfuscation and packaging of both; and an override comparison with
1.7.10's compiled classes (every method that overrides vanilla on 1.7.10 does on 1.8, except the GUI bases' 1.7 names,
replaced by 1.8's, and Tripwire Transmutation's block). Not yet run in game.
