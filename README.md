# Kirmod-Extras
A plugin for the vanilla enhancement mod (Kirmod) for Minecraft 1.3.2, 1.4.7, 1.5.2, 1.6.4 and 1.7.10.

## Installing

Install Kirmod for your Minecraft version first (see Kirmod's README), then put
`mod_KirmodExtras-<version>-mc<minecraft>.zip` for the same Minecraft version in `.minecraft/mods/`.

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

(Python 3.8+, JDK 8. `python3 ci/layout.py --list` lists the versions.)

### How the sources are laid out

The same scheme as Kirmod's:

| Path | What it is |
| --- | --- |
| `src/` | The code every version shares: nearly all of Kirmod Extras. |
| `layers/liquids-1.3/`, `layers/liquids-1.5/` | `KirBlockFlowing` (Lava Decay, Infinite Water), a copy of vanilla's flowing liquid: 1.3's and 1.4's, and 1.5's and 1.6's. Listed in the versions' `layers.txt`. |
| `versions/<minecraft>/src/` | That version's own files: `KirExtrasCompat`, small `Kir*Base` classes, and its copies of the classes that differ too much to share (1.7.10: `KirBlockFlowing`, the tripwire block, Fishing Loot). |
| `versions/<minecraft>/omnimcp.json` | Overrides for that version's build (usually none). |
| `omnimcp.json` | The mod's name, version and file name. The MCP pack, ModLoader, patches and `exclude` come from Kirmod's `versions/<minecraft>/omnimcp.json`. |

The layout copies `src/`, then each layer, then the version's folder over it (a file replaces the one of the same
path), corrects the imports for the version's vanilla packages (as Kirmod's does), and generates
`KirExtrasNames.java`. Kirmod's laid-out `src/` is the build's `libraries`: compiled, never shipped. Kirmod's patches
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
- `KirEdition.MC_VERSION` is the version being built.
- `ci/layout.py --lenient-names` only warns about reflected names a version lacks, for porting to a new version.

### The Minecraft versions

Every module works on every version, except:

- **Fishing Loot** is unavailable on 1.7.10: vanilla 1.7 fishing already catches treasure and junk.
- **Vertical Logs** on 1.7.10 covers oak, spruce, birch and jungle logs; acacia and dark oak (1.7's second log block)
  are placed as vanilla places them.
