package net.minecraft.src;

/**
 * Kirmod Extras: the first Kirmod plugin (see KirPlugin). Gameplay features that used to be part of
 * Kirmod itself, in their own "Kirmod Extras" section of the settings screen's sidebar:
 *
 * The Gameplay tab: Jump Delay, Mining Delay, Sleep Instant, Fullbright, then a labelled group each for
 *   - Building: Vertical Logs, Sneak Place, Bridge Assist, Block Reach, Multi-Directional Reach, Painting Picker;
 *     Signs: Sign Editing, Sign Item Display
 *   - Farming: Shears Harvesting, Farmland Protect and the Area settings; Catch-Up: Crop, Furnace and Offline Catch-Up
 *   - Item Magnet: Item Magnet, its range and what it ignores
 *   - XP: XP Pickup, XP Limit
 *   - Items & Trading: Stack Sizes, Extra Recipes, Fishing Loot, Auto Trader and its speed, Crafting Grid Storage
 *   - World: Lava Decay, Infinite Water, Tripwire Transmutation; Dropped Items: Item Despawn Time, Counter, Warning
 *   - Mobs: Mob Griefing, Beta Mob Wandering; Mob Spawning: Passive Spawning, Passive Mob Cap, Passive Spawn Ground
 * The other tabs:
 *   - Minecarts: Minecart Speed, Minecart Speed Limit
 *   - Camera: Freecam, Freecam Speed, Freecam Chunk Loading, Freecam Block Selection, Freecam Reach
 *   - Recipe Book: the later versions' recipe book in the inventory and the crafting table (until Extras 1.5 its
 *     own plugin, Kirmod Recipe Book; its settings keep their keys), and Auto Crafter
 *
 * The HUD settings (HUD Bars, Heart Color, Mob Health...) moved to Kirmod's own Interface tab in Kirmod 1.41, with their
 * keys. Needs Kirmod 1.41 or later, built for the same Minecraft version (Alpha 1.1.2_01, Alpha 1.2.6, Beta 1.6.6, Beta 1.7.3,
 * 1.0, 1.1, 1.2.3, 1.2.5, 1.3.2, 1.4.7, 1.5.2, 1.6.4, 1.7.10, 1.8.8 or 1.8.9; see versions/ and ci/layout.py). It extends KirExtrasBaseMod, its own BaseMod in its own zip
 * (so Forge's FML finds it), which before 1.2 extends Kirmod's KirBaseMod for ModLoader's capitalized hooks. A module for something a version
 * doesn't have stays registered on every version, Alpha included (its key stays in Kirmod.cfg): it is unavailable, with
 * the reason, so Kirmod's settings screen hides it unless Show Unsupported Features is on (see docs/development.md,
 * The Minecraft versions). The settings keep their Kirmod.cfg keys, commands and keys (Freecam Y,
 * Fullbright U, Item Magnet L), so moving from Kirmod 1.25 keeps every value. Without this mod those
 * features are simply missing, and their values stay in Kirmod.cfg for when it comes back.
 */
public class mod_KirmodExtras extends KirExtrasBaseMod
{
    /**
     * A tab of its own, like Gameplay, Camera and Recipe Book. The other categories are labelled groups in the Gameplay
     * tab (see getParentCategory below), as Kirmod's Performance and Visuals are in General.
     */
    public static final String CATEGORY_MINECARTS = "Minecarts";

    /** Placing blocks and how far you reach. */
    public static final String CATEGORY_BUILDING = "Building";

    /** Planting, bone mealing, tilling and harvesting. */
    public static final String CATEGORY_FARMING = "Farming";

    /** Under Farming: crops and furnaces going on while you are away. */
    public static final String CATEGORY_CATCH_UP = "Catch-Up";

    public static final String CATEGORY_ITEM_MAGNET = "Item Magnet";

    /** Experience orbs. */
    public static final String CATEGORY_XP = "XP";

    /** What mobs do. */
    public static final String CATEGORY_MOBS = "Mobs";

    /** Under Mobs: how animals spawn. */
    public static final String CATEGORY_MOB_SPAWNING = "Mob Spawning";

    /** Under World: items lying on the ground. */
    public static final String CATEGORY_DROPPED_ITEMS = "Dropped Items";

    /** Under Building: editing signs and the items they show. */
    public static final String CATEGORY_SIGNS = "Signs";

    /** The recipe book and what it shows (the Kirmod Recipe Book plugin's tab before Extras 1.5). */
    public static final String CATEGORY_RECIPE_BOOK = "Recipe Book";

    /** Each category, then what it is for (its tooltip). */
    private static final String[] CATEGORY_DESCRIPTIONS = new String[] {
        KirModule.CATEGORY_GAMEPLAY, "How you move, mine and see, then building, farming, the item magnet, XP, items, the world and mobs.",
        CATEGORY_BUILDING, "Placing blocks, how far you reach, paintings and signs.",
        CATEGORY_SIGNS, "Editing placed signs, and signs that show the item they name.",
        CATEGORY_FARMING, "Planting, bone mealing, tilling and harvesting whole squares, protecting farmland, and crops and furnaces catching up on the time you were away.",
        CATEGORY_CATCH_UP, "Crops growing and furnaces smelting for the time you were away, or out of the game.",
        CATEGORY_ITEM_MAGNET, "Pulling dropped items to you: how far, and which ones.",
        CATEGORY_XP, "Picking up experience orbs: all at once, or only up to a level.",
        KirModule.CATEGORY_ITEMS, "Recipes, stack sizes, fishing, the crafting grid and trading.",
        KirModule.CATEGORY_WORLD, "World rules: lava, water, the tripwire bug and items on the ground.",
        CATEGORY_DROPPED_ITEMS, "How long items lie on the ground, and how many there are.",
//#if MC < b1.0
        CATEGORY_MOBS, "What mobs break, and how many animals may spawn.",
        CATEGORY_MOB_SPAWNING, "How many animals may spawn.",
//#else
        CATEGORY_MOBS, "What mobs break, Beta's far mob wandering, and how animals spawn.",
        CATEGORY_MOB_SPAWNING, "How animals spawn: like hostile mobs, at any light level, with a higher cap.",
//#endif
        CATEGORY_MINECARTS, "Faster minecarts on rails.",
        KirModuleIsometric.CATEGORY_CAMERA, "Freecam: fly the camera away from the player.",
        CATEGORY_RECIPE_BOOK, "The recipe book, what it shows, and crafting your whole inventory into one item."
    };

//#if MC < b1.0
    public static final KirPlugin PLUGIN = new KirPlugin("Kirmod Extras", "1.7", "Gameplay extras for Kirmod: Item Magnet, Mining Delay, Fullbright, Mob Griefing, Crop and Furnace Catch-Up, Minecart Speed, Sign Editing and Sign Item Display.", 266)
//#else
    public static final KirPlugin PLUGIN = new KirPlugin("Kirmod Extras", "1.7", "Gameplay extras for Kirmod: Item Magnet, Mining Delay, Fullbright, Tripwire Transmutation, Beta Mob Wandering, Crop and Furnace Catch-Up, Passive Spawning, Minecart Speed, Freecam and the Recipe Book.", 266)
//#endif
    {
        public String getCategoryDescription(String category)
        {
            for (int var2 = 0; var2 < CATEGORY_DESCRIPTIONS.length; var2 += 2)
            {
                if (CATEGORY_DESCRIPTIONS[var2].equals(category))
                {
                    return CATEGORY_DESCRIPTIONS[var2 + 1];
                }
            }

            return null;
        }

        public String getParentCategory(String category)
        {
            if (CATEGORY_CATCH_UP.equals(category))
            {
                return CATEGORY_FARMING;
            }

            if (CATEGORY_MOB_SPAWNING.equals(category))
            {
                return CATEGORY_MOBS;
            }

            if (CATEGORY_DROPPED_ITEMS.equals(category))
            {
                return KirModule.CATEGORY_WORLD;
            }

            if (CATEGORY_SIGNS.equals(category))
            {
                return CATEGORY_BUILDING;
            }

            if (CATEGORY_BUILDING.equals(category) || CATEGORY_FARMING.equals(category) || CATEGORY_ITEM_MAGNET.equals(category) || CATEGORY_XP.equals(category) || CATEGORY_MOBS.equals(category))
            {
                return KirModule.CATEGORY_GAMEPLAY;
            }

            // World and Items & Trading are under Gameplay in Kirmod too.
            return super.getParentCategory(category);
        }
    };

    public static final KirModuleJumpDelay JUMP_DELAY = new KirModuleJumpDelay();
    public static final KirModuleVerticalLogs VERTICAL_LOGS = new KirModuleVerticalLogs();
    public static final KirModuleSneakPlace SNEAK_PLACE = new KirModuleSneakPlace();
    public static final KirModuleBridgeAssist BRIDGE_ASSIST = new KirModuleBridgeAssist();
    public static final KirModuleXpPickup XP_PICKUP = new KirModuleXpPickup();
    public static final KirModuleXpLimit XP_LIMIT = new KirModuleXpLimit();
    public static final KirModuleMobGriefing MOB_GRIEFING = new KirModuleMobGriefing();
    public static final KirModuleStackSizes STACK_SIZES = new KirModuleStackSizes();
    public static final KirModuleExtraRecipes EXTRA_RECIPES = new KirModuleExtraRecipes();
    public static final KirModuleFishing FISHING = new KirModuleFishing();
    public static final KirModuleAutoTrader AUTO_TRADER = new KirModuleAutoTrader();
    public static final KirModuleAutoTraderSpeed AUTO_TRADER_SPEED = new KirModuleAutoTraderSpeed();
    public static final KirModulePaintingPicker PAINTING_PICKER = new KirModulePaintingPicker();
    public static final KirModuleSignEditing SIGN_EDITING = new KirModuleSignEditing();
    public static final KirModuleSignItems SIGN_ITEMS = new KirModuleSignItems();
    public static final KirModuleCraftingGridStorage CRAFTING_GRID_STORAGE = new KirModuleCraftingGridStorage();
    public static final KirModuleItemDespawn ITEM_DESPAWN = new KirModuleItemDespawn();
    public static final KirModuleItemCounter ITEM_COUNTER = new KirModuleItemCounter();
    public static final KirModuleItemWarning ITEM_WARNING = new KirModuleItemWarning();
    public static final KirModuleLavaDecay LAVA_DECAY = new KirModuleLavaDecay();
    public static final KirModuleInfiniteWater INFINITE_WATER = new KirModuleInfiniteWater();
    public static final KirModuleItemMagnet ITEM_MAGNET = new KirModuleItemMagnet();
    public static final KirModuleItemMagnetRange ITEM_MAGNET_RANGE = new KirModuleItemMagnetRange();
    public static final KirModuleItemMagnetIgnore ITEM_MAGNET_IGNORE = new KirModuleItemMagnetIgnore();
    public static final KirModuleMiningDelay MINING_DELAY = new KirModuleMiningDelay();
    public static final KirModuleBlockReach BLOCK_REACH = new KirModuleBlockReach();
    public static final KirModuleMultiReach MULTI_REACH = new KirModuleMultiReach();
    public static final KirModuleFullbright FULLBRIGHT = new KirModuleFullbright();
    public static final KirModuleTripwireTransmutation TRIPWIRE_TRANSMUTATION = new KirModuleTripwireTransmutation();
    public static final KirModuleBetaMobWandering BETA_MOB_WANDERING = new KirModuleBetaMobWandering();
    public static final KirModuleCropCatchUp CROP_CATCH_UP = new KirModuleCropCatchUp();
    public static final KirModuleFurnaceCatchUp FURNACE_CATCH_UP = new KirModuleFurnaceCatchUp();
    public static final KirModuleOfflineCatchUp OFFLINE_CATCH_UP = new KirModuleOfflineCatchUp();
    public static final KirModulePassiveSpawning PASSIVE_SPAWNING = new KirModulePassiveSpawning();
    public static final KirModulePassiveMobCap PASSIVE_MOB_CAP = new KirModulePassiveMobCap();
    public static final KirModulePassiveSpawnGround PASSIVE_SPAWN_GROUND = new KirModulePassiveSpawnGround();
    public static final KirModuleMinecartSpeed MINECART_SPEED = new KirModuleMinecartSpeed();
    public static final KirModuleMinecartSpeedLimit MINECART_SPEED_LIMIT = new KirModuleMinecartSpeedLimit();
    public static final KirModuleFreecam FREECAM = new KirModuleFreecam();
    public static final KirModuleFreecamSpeed FREECAM_SPEED = new KirModuleFreecamSpeed();
    public static final KirModuleFreecamChunks FREECAM_CHUNKS = new KirModuleFreecamChunks();
    public static final KirModuleFreecamSelect FREECAM_SELECT = new KirModuleFreecamSelect();
    public static final KirModuleFreecamReach FREECAM_REACH = new KirModuleFreecamReach();
    public static final KirModuleRecipeBook RECIPE_BOOK = new KirModuleRecipeBook();
    public static final KirModuleRecipeBookFilter RECIPE_BOOK_FILTER = new KirModuleRecipeBookFilter();
    public static final KirModuleAutoCrafter AUTO_CRAFTER = new KirModuleAutoCrafter();
    public static final KirModuleSleepInstant SLEEP_INSTANT = new KirModuleSleepInstant();
    public static final KirModuleShearsHarvest SHEARS_HARVEST = new KirModuleShearsHarvest();
    public static final KirModuleFarmlandProtect FARMLAND_PROTECT = new KirModuleFarmlandProtect();
    public static final KirModuleAreaExperimental AREA_EXPERIMENTAL = new KirModuleAreaExperimental();
    public static final KirModuleAreaPlants AREA_PLANTS = new KirModuleAreaPlants();
    public static final KirModuleAreaInventory AREA_INVENTORY = new KirModuleAreaInventory();
    public static final KirModuleAreaPlanting AREA_PLANTING = new KirModuleAreaPlanting();
    public static final KirModuleAreaBoneMeal AREA_BONE_MEAL = new KirModuleAreaBoneMeal();
    public static final KirModuleAreaTilling AREA_TILLING = new KirModuleAreaTilling();
    public static final KirModuleAreaHarvesting AREA_HARVESTING = new KirModuleAreaHarvesting();

    public String getVersion()
    {
        return PLUGIN.getVersion() + " for " + KirEdition.MC_VERSION;
    }

    public String getPriorities()
    {
        return "after:mod_Kirmod";
    }

    public void load()
    {
        // Registration order is the order of the tabs and rows.
        mod_Kirmod.registerPlugin(PLUGIN);
        mod_Kirmod.registerModule(PLUGIN, JUMP_DELAY);
        mod_Kirmod.registerModule(PLUGIN, MINING_DELAY);
        mod_Kirmod.registerModule(PLUGIN, SLEEP_INSTANT);
        mod_Kirmod.registerModule(PLUGIN, FULLBRIGHT);

        mod_Kirmod.registerModule(PLUGIN, VERTICAL_LOGS);
        mod_Kirmod.registerModule(PLUGIN, SNEAK_PLACE);
        mod_Kirmod.registerModule(PLUGIN, BRIDGE_ASSIST);
        mod_Kirmod.registerModule(PLUGIN, BLOCK_REACH);
        mod_Kirmod.registerModule(PLUGIN, MULTI_REACH);

        mod_Kirmod.registerModule(PLUGIN, SHEARS_HARVEST);
        mod_Kirmod.registerModule(PLUGIN, FARMLAND_PROTECT);
        // Before the sizes it limits: settings are read in this order.
        mod_Kirmod.registerModule(PLUGIN, AREA_EXPERIMENTAL);
        mod_Kirmod.registerModule(PLUGIN, AREA_PLANTS);
        mod_Kirmod.registerModule(PLUGIN, AREA_PLANTING);
        mod_Kirmod.registerModule(PLUGIN, AREA_BONE_MEAL);
        mod_Kirmod.registerModule(PLUGIN, AREA_INVENTORY);
        mod_Kirmod.registerModule(PLUGIN, AREA_TILLING);
        mod_Kirmod.registerModule(PLUGIN, AREA_HARVESTING);
        mod_Kirmod.registerModule(PLUGIN, CROP_CATCH_UP);
        mod_Kirmod.registerModule(PLUGIN, FURNACE_CATCH_UP);
        mod_Kirmod.registerModule(PLUGIN, OFFLINE_CATCH_UP);

        mod_Kirmod.registerModule(PLUGIN, PAINTING_PICKER);
        mod_Kirmod.registerModule(PLUGIN, SIGN_EDITING);
        mod_Kirmod.registerModule(PLUGIN, SIGN_ITEMS);

        mod_Kirmod.registerModule(PLUGIN, ITEM_MAGNET);
        mod_Kirmod.registerModule(PLUGIN, ITEM_MAGNET_RANGE);
        mod_Kirmod.registerModule(PLUGIN, ITEM_MAGNET_IGNORE);

        mod_Kirmod.registerModule(PLUGIN, XP_PICKUP);
        // After XP Pickup, which lets the next orb in at the end of its tick.
        mod_Kirmod.registerModule(PLUGIN, XP_LIMIT);

        mod_Kirmod.registerModule(PLUGIN, STACK_SIZES);
        mod_Kirmod.registerModule(PLUGIN, EXTRA_RECIPES);
        mod_Kirmod.registerModule(PLUGIN, FISHING);
        mod_Kirmod.registerModule(PLUGIN, AUTO_TRADER);
        mod_Kirmod.registerModule(PLUGIN, AUTO_TRADER_SPEED);
        mod_Kirmod.registerModule(PLUGIN, CRAFTING_GRID_STORAGE);

        mod_Kirmod.registerModule(PLUGIN, LAVA_DECAY);
        mod_Kirmod.registerModule(PLUGIN, INFINITE_WATER);
        mod_Kirmod.registerModule(PLUGIN, TRIPWIRE_TRANSMUTATION);
        mod_Kirmod.registerModule(PLUGIN, ITEM_DESPAWN);
        mod_Kirmod.registerModule(PLUGIN, ITEM_COUNTER);
        mod_Kirmod.registerModule(PLUGIN, ITEM_WARNING);

        mod_Kirmod.registerModule(PLUGIN, MOB_GRIEFING);
        mod_Kirmod.registerModule(PLUGIN, BETA_MOB_WANDERING);
        mod_Kirmod.registerModule(PLUGIN, PASSIVE_SPAWNING);
        mod_Kirmod.registerModule(PLUGIN, PASSIVE_MOB_CAP);
        mod_Kirmod.registerModule(PLUGIN, PASSIVE_SPAWN_GROUND);

        mod_Kirmod.registerModule(PLUGIN, MINECART_SPEED);
        mod_Kirmod.registerModule(PLUGIN, MINECART_SPEED_LIMIT);

        mod_Kirmod.registerModule(PLUGIN, FREECAM);
        mod_Kirmod.registerModule(PLUGIN, FREECAM_SPEED);
        mod_Kirmod.registerModule(PLUGIN, FREECAM_CHUNKS);
        mod_Kirmod.registerModule(PLUGIN, FREECAM_SELECT);
        mod_Kirmod.registerModule(PLUGIN, FREECAM_REACH);

        mod_Kirmod.registerModule(PLUGIN, RECIPE_BOOK);
        mod_Kirmod.registerModule(PLUGIN, RECIPE_BOOK_FILTER);
        mod_Kirmod.registerModule(PLUGIN, AUTO_CRAFTER);
        registerModuleKey("Freecam", 21, FREECAM);
        registerModuleKey("Fullbright", 22, FULLBRIGHT);
        registerModuleKey("Item Magnet", 38, ITEM_MAGNET);
        registerModuleKey("Instant XP Pickup", 37, XP_PICKUP);

        if (AUTO_TRADER.isEnabled() && AUTO_TRADER.isAvailable())
        {
            // Read by Auto Trader in the trading screen, not through keyboardEvent.
            KirBaseMod.registerKey(this, KirModuleAutoTrader.KEY, false);
            mod_Kirmod.registerPluginKey(PLUGIN, (String)null, KirModuleAutoTrader.KEY, "In a villager's trading screen, makes the trade shown as many times as your items allow.");
        }

        if (AUTO_CRAFTER.isEnabled() && AUTO_CRAFTER.isAvailable())
        {
            // Read by the recipe book's screens, not through keyboardEvent.
            KirBaseMod.registerKey(this, KirModuleAutoCrafter.KEY, false);
            mod_Kirmod.registerPluginKey(PLUGIN, (String)null, KirModuleAutoCrafter.KEY, "In the inventory or the crafting table, crafts everything you carry into the item you last Ctrl-clicked in the recipe book.");
        }
    }

    /**
     * Registers a module's key (listed in Controls), unless this Minecraft version can't have the module
     * (KirModule.unavailableBecause): like the module itself, which Kirmod's settings screen hides then unless Show
     * Unsupported Features is on, its key would do nothing.
     */
    private static void registerModuleKey(String name, int key, KirModule module)
    {
        if (module.getMissingReason() == null)
        {
            mod_Kirmod.registerModuleKey(KirCompat.newKeyBinding(name, key), module);
        }
    }
}
