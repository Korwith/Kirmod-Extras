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

(Python 3.8+, JDK 8; Beta 1.7.3 to 1.2.5 decompile with JAD through wine, as Kirmod's do. `python3 ci/layout.py --list`
lists the versions. Every version needs a Kirmod checkout that has it.)

## How the sources are laid out

The same scheme as Kirmod's:

| Path | What it is |
| --- | --- |
| `src/` | The code every version shares: nearly all of Kirmod Extras, `KirExtrasCompat` and the `Kir*Base` classes included. Where versions differ, a class holds each version's lines between `//#if MC` lines, as in Kirmod (see Kirmod's development.md, One source for every version); a class only some versions have is wrapped in one `//#if` (`KirBlockLogBase`, `KirGuiMerchantBase`: `MC >= 1.3`). `KirBlockFlowing` (Lava Decay, Infinite Water) is each version's copy of vanilla's flowing liquid in one file. |
| `layers/pre-1.3/` | What the versions before the integrated server (Beta 1.7.3, 1.0, 1.1, 1.2.5) share: stand-ins for the modules of what came with 1.3 (see The Minecraft versions), the copy of Crop Catch-Up that hooks the singleplayer world's own chunk loading, and `KirExtrasHostSave`, which saves what the modules add to the player into level.dat (Kirmod only does that from 1.3). |
| `versions/<minecraft>/src/` | What only that version has: stand-ins that replace a shared module whole (Beta 1.7.3: the modules it has no use for; 1.7.10: Fishing Loot). A version's own way of making a call goes in the shared class under `//#if MC`, never in a copy here. |
| `src/.../KirGuiInventoryBase.java`, `KirGuiCraftingBase.java` | The Recipe Book's inventory and crafting table extend these: they give GuiContainer's position (`getGuiLeft`/`setGuiLeft`, `getGuiTop`, `getXSize`, `getYSize`) and its two layers (`drawBackgroundLayer`, `drawForegroundLayer`) the same names on every version. Beta 1.7.3 has no `guiLeft`, so there the screen is moved by widening `width` while vanilla's drawing and clicks run. |
| `src/.../KirAnvilChunkLoaderBase.java` | Each version's chunk loader with Crop Catch-Up's two hooks: before 1.2 a copy of McRegionChunkLoader (Beta 1.7.3) or ThreadedChunkLoader (1.0, 1.1), from 1.2.5 AnvilChunkLoader. |
| `resources/` | Packed into every zip as it is (`kirrecipebook/book.png`, the Recipe Book's button icon). |
| `versions/<minecraft>/renames.txt` | Vanilla classes the shared sources name as later versions do: before 1.2 the sign's model is `SignModel`, and Beta 1.7.3's fishing hook is `EntityFish`. Applied after Kirmod's own `renames.txt` (`Vec3 Vec3D` before 1.3). |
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
- A module for something a version doesn't have stays registered (its key stays in Kirmod.cfg) and is a stand-in that
  calls `unavailableBecause(reason)`: it shows as unavailable with that reason and never runs. Put it in
  `layers/pre-1.3/` (or the version's folder) under the module's own class name.
- `ci/layout.py --lenient-names` only warns about reflected names a version lacks, for porting to a new version.

## The Minecraft versions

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
