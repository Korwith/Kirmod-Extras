//#if MC >= b1.0
package net.minecraft.src;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Extra Recipes: the recipes of PaperMaster, MoreCraftables and PotionMaster, plus wool dyeing in any
 * color, switched on and off at runtime.
 *
 * The IRecipe objects are made once and added to or removed from CraftingManager.getRecipeList(); the
 * furnace recipes are put into or taken out of FurnaceRecipes' map (KirExtrasCompat.addSmelting). Both are shared with the integrated
 * server, so this works in singleplayer and on a LAN world you host; a remote server only crafts its own
 * recipes.
 */
public class KirModuleExtraRecipes extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    private final List recipes = new ArrayList();

    /** Furnace input block/item ID to output, for the smelting recipes. */
    private final Map smelting = new HashMap();

    /** Furnace output to the experience it gives (from 1.3; KirExtrasCompat.setSmeltingXp), for the smelting recipes that set one. */
    private final Map smeltingXp = new HashMap();

    /** The outputs apply() set the experience of, to take it back when switched off. */
    private final List xpSet = new ArrayList();

    private boolean added = false;

    public KirModuleExtraRecipes()
    {
        super("extraRecipes", "Extra Recipes", "Extra Recipes", 0, "extrarecipes");
    }

    public String getCategory()
    {
        return CATEGORY_ITEMS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Adds the crafting recipes of PaperMaster, MoreCraftables and PotionMaster.",
            describeValue("Off", "vanilla recipes only."),
            describeValue("On", "9 sugar canes make 9 paper; seeds on dirt make grass; planks on a sticky piston unsticks it; mossy stone bricks from vines; nether bricks from netherrack; two slabs make their full block (and wooden slabs give planks back); stone bricks smelt to cracked ones, double stone slabs to smooth stone and clay blocks to bricks (4 XP from 1.3); potions can be brewed in the crafting grid."),
            describeValue("On", "wool: any color + a dye re-dyes it (bone meal turns it white again), and any color of wool gives 4 string."),
            note("Recipes for blocks and items your Minecraft version doesn't have yet (stone bricks, nether bricks, wooden slabs, potions...) are left out."),
            note("Works in singleplayer and on a LAN world you host.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public void install()
    {
        this.makeRecipes();
        this.apply();
    }

    protected void onValueChanged()
    {
        this.apply();
    }

    private void apply()
    {
        boolean var1 = this.getValue() == 1;

        if (var1 == this.added)
        {
            return;
        }

        List var2 = CraftingManager.getInstance().getRecipeList();

        if (var1)
        {
            var2.addAll(this.recipes);
            Iterator var4 = this.smelting.entrySet().iterator();

            while (var4.hasNext())
            {
                Map.Entry var5 = (Map.Entry)var4.next();
                int var6 = ((Integer)var5.getKey()).intValue();

                // Never replace a furnace recipe another mod (or a later vanilla) already has.
                if (!KirExtrasCompat.hasSmelting(var6))
                {
                    KirExtrasCompat.addSmelting(var6, (ItemStack)var5.getValue());

                    if (this.smeltingXp.containsKey(var5.getValue()))
                    {
                        KirExtrasCompat.setSmeltingXp((ItemStack)var5.getValue(), ((Float)this.smeltingXp.get(var5.getValue())).floatValue());
                        this.xpSet.add(var5.getValue());
                    }
                }
            }
        }
        else
        {
            var2.removeAll(this.recipes);
            Iterator var7 = this.smelting.entrySet().iterator();

            while (var7.hasNext())
            {
                Map.Entry var8 = (Map.Entry)var7.next();
                KirExtrasCompat.removeSmelting(((Integer)var8.getKey()).intValue(), (ItemStack)var8.getValue());
            }

            // Only the experience apply() set: a recipe another mod or vanilla had was left alone, and so is its experience.
            Iterator var9 = this.xpSet.iterator();

            while (var9.hasNext())
            {
                KirExtrasCompat.removeSmeltingXp((ItemStack)var9.next());
            }

            this.xpSet.clear();
        }

        this.added = var1;
    }

    // Vanilla's blocks and items, by id: their fields are renamed from version to version (and objects from 1.7).
    private static final int GRASS = 2, DIRT = 3, COBBLESTONE = 4, PLANKS = 5, SANDSTONE = 24, STICKY_PISTON = 29,
        PISTON = 33, WOOL = 35, DOUBLE_STONE_SLAB = 43, STONE_SLAB = 44, BRICKS = 45, CLAY = 82, NETHERRACK = 87, STONE_BRICKS = 98,
        VINE = 106, NETHER_BRICKS = 112, WOODEN_SLAB = 126;
    private static final int STRING = 287, GUNPOWDER = 289, SEEDS = 295, REDSTONE = 331, SUGAR_CANE = 338, PAPER = 339,
        GLOWSTONE_DUST = 348, DYE = 351, SUGAR = 353, GHAST_TEAR = 370, NETHER_WART = 372, POTION = 373, SPIDER_EYE = 375,
        BLAZE_POWDER = 377, MAGMA_CREAM = 378, GLISTERING_MELON = 382;

    private static ItemStack stack(int id, int count, int damage)
    {
        return KirCompat.stack(id, count, damage);
    }

    private void makeRecipes()
    {
        // PaperMaster: a full grid of sugar canes gives 9 paper (vanilla's row of 3 gives 3).
        this.shaped(stack(PAPER, 9, 0), "###", "###", "###", '#', SUGAR_CANE);

        // MoreCraftables.
        this.shaped(stack(GRASS, 1, 0), "S", "D", 'S', SEEDS, 'D', DIRT);
        this.shaped(stack(PISTON, 1, 0), "W", "P", 'W', PLANKS, 'P', STICKY_PISTON);
        this.shapeless(stack(STONE_BRICKS, 1, 1), stack(STONE_BRICKS, 1, 0), VINE);
        this.shaped(stack(NETHER_BRICKS, 1, 0), "NN", "NN", 'N', NETHERRACK);
        this.smelt(STONE_BRICKS, stack(STONE_BRICKS, 1, 2));
        this.smelt(DOUBLE_STONE_SLAB, stack(DOUBLE_STONE_SLAB, 1, 6));
        // A clay block is 4 clay balls, so it smelts straight into a block of bricks (4 bricks), for 4 XP. From 1.6
        // vanilla smelts it into hardened clay, which apply() keeps.
        this.smelt(CLAY, stack(BRICKS, 1, 0), 4.0F);
        int[] var1 = new int[] {0, 1, 3, 4, 5, 6};

        for (int var2 = 0; var2 < var1.length; ++var2)
        {
            this.shaped(stack(STONE_SLAB, 2, 2), "W", "S", 'W', stack(WOODEN_SLAB, 1, 0), 'S', stack(STONE_SLAB, 1, var1[var2]));
        }

        this.shaped(stack(DOUBLE_STONE_SLAB, 1, 2), "S", "S", 'S', stack(STONE_SLAB, 1, 2));
        this.shaped(stack(DOUBLE_STONE_SLAB, 1, 6), "S", "S", 'S', stack(STONE_SLAB, 1, 6));
        this.shaped(stack(DOUBLE_STONE_SLAB, 1, 0), "S", "S", 'S', stack(STONE_SLAB, 1, 0));
        this.shaped(stack(SANDSTONE, 1, 0), "S", "S", 'S', stack(STONE_SLAB, 1, 1));
        this.shaped(stack(COBBLESTONE, 1, 0), "S", "S", 'S', stack(STONE_SLAB, 1, 3));
        this.shaped(stack(BRICKS, 1, 0), "S", "S", 'S', stack(STONE_SLAB, 1, 4));
        this.shaped(stack(STONE_BRICKS, 1, 0), "S", "S", 'S', stack(STONE_SLAB, 1, 5));
        this.shapeless(stack(STONE_SLAB, 2, 6), stack(DOUBLE_STONE_SLAB, 1, 6));

        for (int var3 = 0; var3 < 4; ++var3)
        {
            this.shaped(stack(PLANKS, 1, var3), "W", "W", 'W', stack(WOODEN_SLAB, 1, var3));
        }

        // Wool, in every color: MoreCraftables only did white wool to string and wool + bone meal.
        ItemStack var4 = stack(WOOL, 1, KirExtrasCompat.ANY_DAMAGE);
        this.shapeless(stack(STRING, 4, 0), var4);

        for (int var5 = 0; var5 < 16; ++var5)
        {
            // Dye damage d gives wool damage 15 - d; bone meal (15) gives white (0), like vanilla's dyeing
            // of white wool, which this extends to wool of any color.
            this.shapeless(stack(WOOL, 1, 15 - var5), var4, stack(DYE, 1, var5));
        }

        // PotionMaster: brewing in the crafting grid.
        ItemStack var6 = stack(POTION, 1, 0);
        ItemStack var7 = stack(POTION, 1, 16);
        ItemStack var8 = stack(POTION, 1, 32);
        ItemStack var9 = stack(POTION, 1, 64);
        ItemStack var10 = stack(POTION, 1, 8195);
        ItemStack var11 = stack(POTION, 1, 8193);
        ItemStack var12 = stack(POTION, 1, 8194);
        ItemStack var13 = stack(POTION, 1, 8201);
        ItemStack var14 = stack(POTION, 1, 8199);
        ItemStack var15 = stack(POTION, 1, 8196);
        this.shapeless(var7, var6, NETHER_WART);
        this.shapeless(var8, var6, GLOWSTONE_DUST);
        this.shapeless(var9, var6, SPIDER_EYE);
        this.shapeless(var9, var6, GLISTERING_MELON);
        this.shapeless(var9, var6, BLAZE_POWDER);
        this.shapeless(var9, var6, REDSTONE);
        this.shapeless(var9, var6, SUGAR);
        this.shapeless(var10, var7, MAGMA_CREAM);
        this.shapeless(var11, var7, GLISTERING_MELON);
        this.shapeless(var12, var7, GHAST_TEAR);
        this.shapeless(var13, var7, BLAZE_POWDER);
        this.shapeless(var14, var7, SUGAR);
        this.shapeless(var15, var7, SPIDER_EYE);
        this.shapeless(stack(POTION, 1, 16387), var10, GUNPOWDER);
        this.shapeless(stack(POTION, 1, 16385), var11, GUNPOWDER);
        this.shapeless(stack(POTION, 1, 16386), var12, GUNPOWDER);
        this.shapeless(stack(POTION, 1, 16393), var13, GUNPOWDER);
        this.shapeless(stack(POTION, 1, 16391), var14, GUNPOWDER);
        this.shapeless(stack(POTION, 1, 16388), var15, GUNPOWDER);
    }

    /** Whether the game has everything in a recipe (an ID, or a stack): older versions lack some (KirExtrasCompat.hasStack). */
    private static boolean exists(Object o)
    {
        if (o instanceof ItemStack)
        {
            ItemStack var1 = (ItemStack)o;
            return KirExtrasCompat.hasStack(KirCompat.itemId(var1), var1.getItemDamage() == KirExtrasCompat.ANY_DAMAGE ? 0 : var1.getItemDamage());
        }

        return !(o instanceof Integer) || KirExtrasCompat.hasStack(((Integer)o).intValue(), 0);
    }

    /** A furnace recipe for an ID (any damage), if the game has both. */
    private void smelt(int id, ItemStack output)
    {
        if (exists(Integer.valueOf(id)) && exists(output))
        {
            this.smelting.put(Integer.valueOf(id), output);
        }
    }

    /** A furnace recipe for an ID (any damage) giving xp experience per item (from 1.3), if the game has both. */
    private void smelt(int id, ItemStack output, float xp)
    {
        this.smelt(id, output);

        if (this.smelting.get(Integer.valueOf(id)) == output)
        {
            this.smeltingXp.put(output, Float.valueOf(xp));
        }
    }

    /** An ingredient the way CraftingManager reads one: an ID; a block's (below 256) in a shaped recipe means any damage. */
    private static ItemStack ingredient(Object o, boolean shaped)
    {
        if (o instanceof ItemStack)
        {
            return ((ItemStack)o).copy();
        }
        else if (o instanceof Integer)
        {
            int var2 = ((Integer)o).intValue();
            return stack(var2, 1, shaped && var2 < 256 ? KirExtrasCompat.ANY_DAMAGE : 0);
        }

        throw new IllegalArgumentException("Not an ingredient: " + o);
    }

    /** Like CraftingManager.addRecipe: pattern rows, then pairs of character and ingredient. Left out if the game lacks any of it. */
    private void shaped(ItemStack output, Object ... args)
    {
        if (!exists(output))
        {
            return;
        }

        for (int var12 = 0; var12 < args.length; ++var12)
        {
            if (!(args[var12] instanceof String) && !(args[var12] instanceof Character) && !exists(args[var12]))
            {
                return;
            }
        }

        StringBuilder var3 = new StringBuilder();
        int var4 = 0;
        int var5 = 0;
        int var6;

        for (var6 = 0; args[var6] instanceof String; ++var6)
        {
            String var7 = (String)args[var6];
            var4 = var7.length();
            ++var5;
            var3.append(var7);
        }

        HashMap var8 = new HashMap();

        for (; var6 < args.length; var6 += 2)
        {
            var8.put(args[var6], ingredient(args[var6 + 1], true));
        }

        ItemStack[] var9 = new ItemStack[var4 * var5];

        for (int var10 = 0; var10 < var9.length; ++var10)
        {
            ItemStack var11 = (ItemStack)var8.get(Character.valueOf(var3.charAt(var10)));
            var9[var10] = var11 != null ? var11.copy() : null;
        }

        this.recipes.add(new ShapedRecipes(var4, var5, var9, output));
    }

    /** Like CraftingManager.addShapelessRecipe. Left out if the game lacks any of it. */
    private void shapeless(ItemStack output, Object ... args)
    {
        if (!exists(output))
        {
            return;
        }

        for (int var5 = 0; var5 < args.length; ++var5)
        {
            if (!exists(args[var5]))
            {
                return;
            }
        }

        ArrayList var3 = new ArrayList();

        for (int var4 = 0; var4 < args.length; ++var4)
        {
            var3.add(ingredient(args[var4], false));
        }

        this.recipes.add(new ShapelessRecipes(output, var3));
    }
}
//#endif
