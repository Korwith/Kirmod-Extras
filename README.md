# Kirmod-Extras
A plugin for the vanilla enhancement mod (Kirmod) for Minecraft Beta 1.7.3, 1.0, 1.1, 1.2.5, 1.3.2, 1.4.7, 1.5.2, 1.6.4
and 1.7.10.

## Installing

Install Kirmod for your Minecraft version first (see Kirmod's README), then put
`mod_KirmodExtras-<version>-mc<minecraft>.zip` for the same Minecraft version in `.minecraft/mods/` (Beta 1.7.3's file
is `...-mcb1.7.3.zip`).

Kirmod Extras 1.5 includes the **Recipe Book**, which used to be its own plugin (`mod_KirmodRecipeBook-*.zip`). Take
that zip out of `mods/` when you install Extras 1.5 or later: the two have the same classes. The Recipe Book's settings
keep their keys in `config/Kirmod.cfg` (`recipeBook`, `recipeBookFilter`, `recipeBook.open`), so nothing is lost.

## Recipe Book

The later versions' recipe book in the inventory and the crafting table, on every Minecraft version Extras supports.
Its settings are on the **Recipe Book** tab of Extras' section.

A green book button sits under the inventory's crafting grid, and left of the crafting table's grid. Click it to open
the book on the left; the screen moves right to make room (in a window under 379 GUI pixels wide the book covers the
screen instead). Whether it is open is remembered.

- **Tabs**: All, Tools & Combat, Building Blocks, Food & Miscellaneous, Redstone. A **search** box finds recipes by
  name (right-click clears it; E types an e while it has focus).
- **Craftable switch** (crafting table, top right): red x = every recipe, green check = only what you can craft now.
  Same as the **Recipe Book Shows** setting (All / Craftable).
- **Recipe buttons**, 5 x 4 a page, craftable ones first. Red ones are missing ingredients (the tooltip says which).
- **Click** a craftable recipe: its ingredients go into the grid, one more set per click; **shift-click**: as many as
  possible, up to a stack. Anything else in the grid goes back to the inventory first. **Click** a red recipe: it is
  shown faded in the grid until something is put there.

The inventory lists only recipes that fit 2 x 2. "Craftable" counts the 36 inventory slots plus the grid. Ingredients
are moved with ordinary inventory clicks (past Kirmod's click hooks, so Drag Click doesn't hold them back), so it works
on servers. Recipes are read from `CraftingManager` by field type, so mods' recipes built like vanilla's (Forge's
ore-dictionary ones too) are listed. Only screens of exactly the vanilla `GuiInventory` / `GuiCrafting` class are
swapped, so other mods' replacements are left alone. It follows Kirmod's Dark Theme.

| Setting | Default | What it does |
|---|---|---|
| Recipe Book (`recipeBook`, `/recipebook`) | On | Off = the vanilla screens. |
| Recipe Book Shows (`recipeBookFilter`, `/recipebookfilter`) | All | All / Craftable; the switch in the book changes it too. |

## Interface

Three settings on the **Interface** tab of Extras' section change the HUD above the hotbar. Only the look changes:
you still get hungry, armor still protects you, and the world's mode stays what it is.

| Setting | Default | What it does |
|---|---|---|
| HUD Bars (`hudBars`, `/hudbars`) | Default | Default / Hide Hunger / Hide Armor / Hide Both. With Hide Hunger the armor bar moves into the hunger bar's place, right of the hearts. The hearts always stay. |
| Heart Color (`heartColor`, `/heartcolor`) | Red | Red / Blue / Green / Pink / Purple / Orange / Black / White. The arrow at the left of the row opens a heart of each color, like Kirmod's Global Grass Color; click one to pick it. |
| Hardcore Hearts (`hardcoreHearts`, `/hardcorehearts`) | Off | On = the hearts of a hardcore world, in any world (Heart Color recolors them too). |

Every version from Beta 1.7.3 to 1.7.10 draws the hearts, armor and food as 9 x 9 cells of the icons texture at the
same places in it, so `KirExtrasHud`, a subclass of the vanilla `GuiIngame` put in its place (with its fields copied
over, so the chat is kept), changes only its `drawTexturedModalRect`: it leaves out food or armor cells, moves the armor
cells, draws hearts from the hardcore row, and draws the red hearts from a copy of the icons texture with their red
pixels given the new color's hue (made from the texture pack's own icons, again when the pack changes). Only a HUD of
exactly the vanilla class is replaced, so with another mod's HUD in place (Forge's `GuiIngameForge` on 1.6.4 and
1.7.10) these settings do nothing. In 1.6 and later the armor bar stays above the hearts while you ride a horse or
pig, whose health then takes the hunger bar's place.

## Building

Every push is built by GitHub Actions with [MCPCommit](https://github.com/Korwith/MCPCommit): one build per Minecraft
version in `versions/`, each giving `mod_KirmodExtras-<version>-mc<minecraft>.zip` in the run's artifacts. Pushing a tag
like `v1.5` also publishes all of them as a GitHub release.

Kirmod Extras compiles against Kirmod, laid out for the same Minecraft version. `ci/layout.py <minecraft>` does both
layouts in `build/<minecraft>/` (Kirmod's with Kirmod's own `ci/layout.py`, from a Kirmod checkout in `kirmod/` or
`../Kirmod`, or `$KIRMOD_DIR`), and MCPCommit builds it:

```bash
python3 ci/layout.py 1.4.7 && python3 ../MCPCommit/backend/build_mod.py all --config build/1.4.7/omnimcp.json --out dist
```

(Python 3.8+, JDK 8; Beta 1.7.3 to 1.2.5 decompile with JAD through wine, as Kirmod's do. `python3 ci/layout.py --list`
lists the versions. Every version needs a Kirmod checkout that has it.)

### How the sources are laid out

The same scheme as Kirmod's:

| Path | What it is |
| --- | --- |
| `src/` | The code every version shares: nearly all of Kirmod Extras. |
| `layers/liquids-pre-1.3/`, `layers/liquids-1.3/`, `layers/liquids-1.5/` | `KirBlockFlowing` (Lava Decay, Infinite Water), a copy of vanilla's flowing liquid: 1.0's to 1.2.5's, 1.3's and 1.4's, and 1.5's and 1.6's. Listed in the versions' `layers.txt`. |
| `layers/pre-1.3/` | What the versions before the integrated server (Beta 1.7.3, 1.0, 1.1, 1.2.5) share: stand-ins for the modules of what came with 1.3 (see The Minecraft versions), the copy of Crop Catch-Up that hooks the singleplayer world's own chunk loading, and `KirExtrasHostSave`, which saves what the modules add to the player into level.dat (Kirmod only does that from 1.3). |
| `versions/<minecraft>/src/` | That version's own files: `KirExtrasCompat`, small `Kir*Base` classes, and its copies of the classes that differ too much to share (1.7.10: `KirBlockFlowing`, the tripwire block, Fishing Loot; Beta 1.7.3: `KirBlockFlowing` and the stand-ins of the modules it has no use for). Before 1.3 `KirAnvilChunkLoaderBase` is that version's chunk loader with Crop Catch-Up's two hooks: a copy of McRegionChunkLoader (Beta 1.7.3) or ThreadedChunkLoader (1.0, 1.1), and AnvilChunkLoader in 1.2.5. |
| `versions/<minecraft>/src/.../KirGuiInventoryBase.java`, `KirGuiCraftingBase.java` | The Recipe Book's inventory and crafting table extend these: they give GuiContainer's position (`getGuiLeft`/`setGuiLeft`, `getGuiTop`, `getXSize`, `getYSize`) and its two layers (`drawBackgroundLayer`, `drawForegroundLayer`) the same names on every version. Beta 1.7.3 has no `guiLeft`, so its copies move the screen by widening `width` while vanilla's drawing and clicks run. |
| `resources/` | Packed into every zip as it is (`kirrecipebook/book.png`, the Recipe Book's button icon). |
| `versions/<minecraft>/renames.txt` | Vanilla classes the shared sources name as later versions do: before 1.2 the sign's model is `SignModel`, and Beta 1.7.3's fishing hook is `EntityFish`. Applied after Kirmod's own `renames.txt` (`Vec3 Vec3D` before 1.3). |
| `versions/<minecraft>/omnimcp.json` | Overrides for that version's build (usually none). |
| `omnimcp.json` | The mod's name, version and file name. The MCP pack, ModLoader, patches and `exclude` come from Kirmod's `versions/<minecraft>/omnimcp.json`. |

The layout copies `src/`, then each layer, then the version's folder over it (a file replaces the one of the same
path), renames the vanilla classes Kirmod's and this repository's `renames.txt` list, corrects the imports for the
version's vanilla packages (as Kirmod's does), and generates `KirExtrasNames.java`. Kirmod's laid-out `src/` is the build's `libraries`: compiled, never shipped. Kirmod's patches
are applied for compiling, and every class they touch (`Tessellator`, from 1.6 `Main`) is excluded, so the zip only
ever holds Extras' own classes.

### Writing code that works on every version

- Write against 1.3.2's MCP names in `src/`. Where a vanilla name or call differs, use Kirmod's `KirCompat` if it has
  it (`KirCompat.itemID`, `KirCompat.block(id)`, `KirCompat.blockIdAt`, `KirCompat.isRemote`, `KirCompat.buttons`...);
  otherwise add a method to **every** `versions/*/src/net/minecraft/src/KirExtrasCompat.java` and call that
  (`KirExtrasCompat.signText(sign)`, `KirExtrasCompat.setBlockMetadataWithNotify(...)`...).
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
  ships in Extras' zip. It extends `BaseMod`, and before 1.2 (`versions/b1.7.3`, `1.0`, `1.1`, no FML) `KirBaseMod`,
  which passes ModLoader's capitalized hooks on. Register keys with `KirBaseMod.registerKey`.
- Before 1.3 there is no integrated server: a singleplayer world is the client's own, and the modules' world-side work
  (`onServerWorldTick`, `onServerPlayerTick`) runs on it, from Kirmod's world hook, which comes right *after* the
  world's entities have ticked (`KirExtrasCompat.WORLD_TICK_AFTER_ENTITIES`). Check the world with
  `KirExtrasCompat.isServerWorld(world)`, not `instanceof WorldServer`, and use `KirExtrasCompat.gameSession(world)` and
  `hostPlayerTag(world)` for what 1.3's code gets from `MinecraftServer`.
- A module for something a version doesn't have stays registered (its key stays in Kirmod.cfg) and is a stand-in that
  calls `unavailableBecause(reason)`: it shows as unavailable with that reason and never runs. Put it in
  `layers/pre-1.3/` (or the version's folder) under the module's own class name.
- `ci/layout.py --lenient-names` only warns about reflected names a version lacks, for porting to a new version.

### The Minecraft versions

Every module works on every version, except these, which change something a version doesn't have (they keep their
settings and show as unavailable, with the reason):

| Module | Unavailable on | Why |
| --- | --- | --- |
| Auto Trader | Beta 1.7.3, 1.0, 1.1, 1.2.5 | Villagers only trade from 1.3. |
| Tripwire Transmutation | Beta 1.7.3, 1.0, 1.1, 1.2.5 | Tripwire hooks and string came with 1.3. |
| Vertical Logs | Beta 1.7.3, 1.0, 1.1, 1.2.5 | Logs only face the way they are placed from 1.3; before, every log is upright already. |
| XP Pickup | Beta 1.7.3 | No experience before Beta 1.8. |
| Jump Delay | Beta 1.7.3 | No jump delay before Beta 1.8: holding jump already jumps again on landing. |
| Beta Mob Wandering | Beta 1.7.3 | It brings back Beta 1.7.3's own behaviour (far mobs stop moving since Beta 1.8). |
| Passive Spawning, Passive Spawn Ground | Beta 1.7.3 | Beta 1.7.3 already spawns animals every tick, like hostile mobs, and they despawn; the 20-second pass with a full cap came with Beta 1.8. |
| Fishing Loot | 1.7.10 | Vanilla 1.7 fishing already catches treasure and junk. |
| Hardcore Hearts | Beta 1.7.3 | Hardcore mode and its hearts came with 1.0. |

And these work with what the version has:

- **Vertical Logs** on 1.7.10 covers oak, spruce, birch and jungle logs; acacia and dark oak (1.7's second log block)
  are placed as vanilla places them.
- **HUD Bars** on Beta 1.7.3 can hide the armor bar only: there is no hunger bar yet, and the armor bar is right of
  the hearts already.
- **Mob Griefing** on Beta 1.7.3 changes creepers and ghasts only (endermen came with Beta 1.8).
- **Fishing Loot**, **Stack Sizes** and **Extra Recipes** leave out the items, blocks and recipes a version doesn't have
  yet (before 1.3: tripwire hooks, wooden slabs; before 1.0: potions, nether bricks; Beta 1.7.3: stone bricks, vines,
  lily pads, glass bottles, rotten flesh, ender pearls, and slabs other than stone, sandstone, wooden and cobblestone).
- **Crop Catch-Up** grows the plants a version has (nether wart from 1.0, stems from Beta 1.8, cocoa from 1.3).
- **Sign Item Display** before 1.3 lists each item's subtypes as damage 0 to 15 (there are no creative tabs), and Beta
  1.7.3 draws blocks on signs without the inventory's tint.
- Before 1.3 the world-side modules work in singleplayer only (there is no LAN), and **Sign Editing** writes the sign
  directly, as the singleplayer world is the client's own.
