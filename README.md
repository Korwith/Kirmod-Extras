<div align="center">

# Kirmod Extras

**Gameplay plugin for [Kirmod](https://github.com/Korwith/Kirmod), from Alpha 1.1.2_01 to 1.8.9.**

[![Version](https://img.shields.io/badge/Kirmod%20Extras-1.6-2ea44f?style=for-the-badge)](#versions)
[![Minecraft](https://img.shields.io/badge/Minecraft-a1.1.2__01%20→%201.8.9-8250df?style=for-the-badge)](#where-each-one-works)
[![Requires](https://img.shields.io/badge/Requires-Kirmod-1f6feb?style=for-the-badge)](https://github.com/Korwith/Kirmod)

[![Download](https://img.shields.io/badge/Download-latest%20builds-2ea44f?style=for-the-badge&logo=github&logoColor=white)](https://github.com/Korwith/Kirmod-Extras/tree/downloads)
[![Releases](https://img.shields.io/badge/Releases-tagged-1f6feb?style=for-the-badge&logo=github&logoColor=white)](https://github.com/Korwith/Kirmod-Extras/releases)

</div>

---

## Install

1. Install [Kirmod](https://github.com/Korwith/Kirmod#install) for your Minecraft version.
2. Drop `mod_KirmodExtras-<version>-mc<minecraft>.zip` for the **same** Minecraft version in `.minecraft/mods/`.
   On **Alpha 1.1.2_01 and Alpha 1.2.6**, add it as a **jar mod** instead, like Kirmod: Alpha's ModLoader only loads
   mods inside the game jar.

Upgrading from before 1.5? Remove `mod_KirmodRecipeBook-*.zip`: the Recipe Book is part of Extras now, and keeps its settings.

---

## Features

Everything is a setting in Extras' section of Kirmod's settings screen (or a `/command`), and every setting explains itself in its tooltip. Everything starts as vanilla except the Recipe Book and Item Warning's chat message, so installing Extras changes little until you turn things on.

A feature your Minecraft version can't use is hidden, as Kirmod's own are: turn on Kirmod's **Interface > Show Unsupported Features** to list them, grayed out, each with the reason in its tooltip.

Extras' section has four tabs: Gameplay, Minecarts, Camera and Recipe Book. Building, Farming, Item Magnet, XP, Items & Trading, World and Mobs are groups in the Gameplay tab.

### Gameplay

| Feature | What it does |
|:--|:--|
| **Mining Delay · Jump Delay** | Shortens vanilla's pause between mining blocks, or between jumps. |
| **Fullbright** | Every block drawn at full light. Key: U. |

#### Building

| Feature | What it does |
|:--|:--|
| **Block Reach** | How far away you can break, place and use blocks: vanilla, or 5 to 8 blocks. |
| **Multi-Directional Reach** | Measures the reach from your whole body instead of your eyes, so you reach as far below your feet as in front of you. |
| **Sneak Place · Bridge Assist** | Sneak to place against chests and other usable blocks; hold right-click at air to bridge. |
| **Vertical Logs** | Places logs upright, always or while sneaking. |
| **Painting Picker** | Choose which painting to hang from the ones that fit. |
| **Sign Editing** | Right-click a placed sign to change its text. |
| **Sign Item Display** | A sign that just names an item shows the item instead. |

#### Farming

| Feature | What it does |
|:--|:--|
| **Area Planting** | Right-click farmland with seeds to plant a whole square at once, 2×2 to 10×10. |
| **Area Bone Meal** | Right-click grass with bone meal to grow grass and flowers on every bare grass block in a square, or right-click a crop to grow the square's crops until they are ripe, 2×2 to 10×10. Skips what has already grown. |
| **Area Tilling** | Right-click dirt or grass with a hoe to till a whole square at once, 2×2 to 10×10. |
| **Area Harvesting** | Breaking a plant breaks every fully grown one in a square with the tool in your hand (Fortune included), 2×2 to 10×10. |
| **Area Plants** | Pick which plants the area features work on (Area Bone Meal: all but nether wart and sugar cane): wheat, carrots, potatoes, nether wart, pumpkins, melons, sugar cane. Stems and the bottom of sugar cane are left to grow back. |
| **Use Whole Inventory** | Area Planting goes on with the other stacks of the same seeds you carry, and Area Bone Meal with the rest of your bone meal, and leaves the next one in your hand. Works together with Kirmod's Auto-Refill. |
| **Experimental Area Sizes** | Lets the four area sliders go up to 100×100. Off puts bigger sizes back to 10×10. |
| **Farmland Protect** | Jumping on farmland leaves it tilled, with the crops on it. |
| **Crop Catch-Up** | Crops (or all plants) grow for the time their chunk was unloaded. |
| **Furnace Catch-Up** | Furnaces keep smelting for the time their chunk was unloaded: come back to finished smelting. |
| **Offline Catch-Up** | Crop and Furnace Catch-Up also count the real time the world was closed or the game was paused, from when you switch this on. |

#### Item Magnet

| Feature | What it does |
|:--|:--|
| **Item Magnet** | Pulls dropped items to you through walls, within a set range. Key: L. |
| **Item Magnet Ignore** | Items the magnet leaves on the ground, such as cactus or eggs, picked from a searchable list. |

#### XP

| Feature | What it does |
|:--|:--|
| **XP Pickup** | Absorbs every touching experience orb at once. Key: K. |
| **XP Limit** | Leaves experience orbs alone once you reach a set level, 1 to 100, such as the 30 (50 before 1.3) the best enchantments take. |

#### Items & Trading

| Feature | What it does |
|:--|:--|
| **Stack Sizes** | Boats, minecarts, doors, signs, saddles, eggs, snowballs and ender pearls stack to 64. |
| **Extra Recipes** | Recipes from PaperMaster, MoreCraftables and PotionMaster, plus wool re-dyeing. |
| **Fishing Loot** | Fishing also catches treasure and junk. |
| **Crafting Grid Storage** | The inventory's 2×2 grid keeps its items. |
| **Auto Trader** | Makes a villager trade many times at once, or hold N to repeat. |
| **Auto Trade Speed** | How fast Auto Trader goes: speeding up as it runs (as before), a fixed 1 to 50 trades per second, or Instant. |

#### World

| Feature | What it does |
|:--|:--|
| **Lava Decay · Infinite Water** | Lava drains as fast as water; water sources can stop multiplying. |
| **Tripwire Transmutation** | Brings back the 12w22a–12w26a tripwire data-value bug. |
| **Item Despawn Time** | How long items lie on the ground: 30 seconds to 2 hours, or never. Vanilla is 5 minutes. |
| **Item Counter · Item Warning** | Shows how many items (a stack counts as one) are on the ground, and says in chat when there are more than a set number, 500 by default. |

#### Mobs

| Feature | What it does |
|:--|:--|
| **Mob Griefing** | Stops creepers, ghasts and endermen breaking blocks, or makes them harmless. |
| **Beta Mob Wandering** | Far mobs keep moving, as in Beta 1.7.3. |
| **Passive Spawning** | Animals spawn like hostile mobs, with their own cap and ground rule. |

### Minecarts

| Feature | What it does |
|:--|:--|
| **Minecart Speed** | Lets carts go faster than vanilla, up to a set limit. |

### Camera

| Feature | What it does |
|:--|:--|
| **Freecam** | Fly the camera away from your body, at a set speed. Key: Y. |
| **Freecam Chunk Loading** | Loads the world around the camera, and generates new chunks wherever it flies. |
| **Freecam Block Selection** | Break, place and use blocks with the camera's crosshair, within your body's reach. |
| **Freecam Reach** | Lets Freecam Block Selection reach the blocks near the camera, or every block you see in the loaded chunks, however far from your body. |

### Recipe Book

| Feature | What it does |
|:--|:--|
| **Recipe Book** | Later versions' recipe book in the inventory and crafting table. Click a recipe to fill the grid. Works on servers. |
| **Auto Crafter** | Ctrl-click a recipe in the book to craft everything you carry into it, such as an inventory of sugar canes into paper to trade. Key: C, in the inventory or crafting table, crafts the last one again. Works on servers. |

The HUD settings (HUD Bars, Heart Color, XP Bar Color, Mob Health, nametags...) are part of [Kirmod](https://github.com/Korwith/Kirmod#interface) itself now, on its Interface tab, and keep their values.

### Where each one works

Most features work on every version. These are the exceptions:

| Feature | a1.1.2_01 | a1.2.6 | b1.6.6 | b1.7.3 | 1.0 | 1.1 | 1.2.3 | 1.2.5 | 1.3.2 | 1.4.7 | 1.5.2 | 1.6.4 | 1.7.10 | 1.8.8 | 1.8.9 |
|:--|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| Auto Trader · Auto Trade Speed | — | — | — | — | — | — | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Tripwire Transmutation | — | — | — | — | — | — | — | — | Yes | Yes | Yes | Yes | Yes | — | — |
| Vertical Logs | — | — | — | — | — | — | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| XP Pickup · XP Limit · Jump Delay | — | — | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Beta Mob Wandering · Passive Spawning | — | — | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Recipe Book · Auto Crafter · Crafting Grid Storage | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Extra Recipes · Freecam | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Freecam Block Selection · Freecam Reach | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Freecam Chunk Loading | — | — | — | — | — | — | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Area Bone Meal | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Passive Mob Cap | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Fishing Loot | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | — | — | — |

**Yes**: works · **—**: not needed or not possible there (vanilla already does it, or the version lacks it); hidden unless Show Unsupported Features is on

**Beta 1.6.6** works like Beta 1.7.3, less what came with Beta 1.7: it has no pistons or shears, so what uses them (like Extra Recipes' sticky piston recipe) is left out.

Things to know:

- **Client or world?** Recipe Book, Auto Crafter, Auto Trader, Bridge Assist, Fullbright and Freecam work anywhere, servers included. Features that change the world (spawning, liquids, loot, stacks, signs, block reach, Freecam Reach and Chunk Loading...) work in singleplayer and on a LAN world you host.
- **Before 1.3** there is no LAN, so world features are singleplayer only.
- Items, blocks and recipes a version doesn't have yet are simply left out.
- **Alpha**: what Alpha can't have is hidden like everywhere else (see [docs/development.md](docs/development.md#alpha)). Mob Griefing there handles creepers (and on Alpha 1.2.6, ghasts).
- **1.8**: Tripwire Transmutation can't happen (1.8's block states leave no data value for the bug), and Fishing Loot is vanilla since 1.7. Passive Mob Cap's vanilla value is 10 there.
- The Recipe Book only replaces the *vanilla* screens, so another mod's replacement wins.

---

## Versions

| Version | Minecraft | Changes |
|:--|:--|:--|
| **1.7** | a1.1.2_01 → 1.8.9 | Alpha 1.1.2_01, Alpha 1.2.6, Beta 1.6.6, 1.8.8 and 1.8.9. Features a version can't use are hidden, as Kirmod's are, unless Show Unsupported Features is on. Furnace Catch-Up. The HUD settings moved to Kirmod: needs Kirmod 1.41 or later. |
| **1.6** | b1.7.3 → 1.7.10 | HUD customization on the new Interface tab: HUD Bars (hide hunger and/or armor), Heart Color, Hardcore Hearts. |
| **1.5** | b1.7.3 → 1.7.10 | Every version from Beta 1.7.3 to 1.7.10. Recipe Book merged in. Sign Editing, Sign Item Display. |
| **1.4** | 1.3.2 | First release: Item Magnet, Mining Delay, Fullbright, Tripwire Transmutation, Beta Mob Wandering, Crop Catch-Up, Passive Spawning, Minecart Speed, Freecam and more. |

---

## Building

Extras compiles against Kirmod laid out for the same Minecraft version, built with [MCPCommit](https://github.com/Korwith/MCPCommit). Every push builds all 15 versions and updates the [downloads branch](https://github.com/Korwith/Kirmod-Extras/tree/downloads); a `v*` tag (`v1.6`, or `v1.6-build2` for a rebuild) publishes a GitHub release and uploads every zip to [Modrinth](https://modrinth.com/mod/kirmod-extras).

Local build (Kirmod and MCPCommit cloned next to this repo, Python 3.8+, JDK 8):

```bash
python3 ci/layout.py 1.4.7 && python3 ../MCPCommit/backend/build_mod.py all --config build/1.4.7/omnimcp.json --out dist
```

More in [docs/development.md](docs/development.md).
