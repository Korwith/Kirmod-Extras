//#if MC >= b1.0
package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * One crafting recipe as the recipe book sees it: its result and, per grid position, the items that may go
 * there. Read by reflection (by field type, so it works obfuscated, on every version and under Forge) from
 * vanilla's ShapedRecipes / ShapelessRecipes and from any recipe built the same way, such as Forge's
 * ore-dictionary recipes, whose positions may list several items. Items are named by id (KirCompat), as their
 * fields are renamed between versions.
 */
public class KirRecipe
{
    public static final int TAB_ALL = 0;
    public static final int TAB_TOOLS = 1;
    public static final int TAB_BUILDING = 2;
    public static final int TAB_MISC = 3;
    public static final int TAB_REDSTONE = 4;

    /** Blocks and items that go to the Redstone tab (ids: creative tabs only came with 1.3, and not every version has them). */
    private static final int[] REDSTONE_IDS = new int[] {23, 25, 27, 28, 29, 33, 46, 64, 66, 69, 70, 71, 72, 75, 76, 77, 93, 94, 96, 107, 123, 124, 131, 324, 328, 330, 331, 342, 343, 356};

    /** Items that go to the Tools tab besides tools, weapons and armour: arrow, compass, clock, map. */
    private static final int[] TOOL_IDS = new int[] {262, 345, 347, 358};

    public final IRecipe recipe;
    public final ItemStack output;

    /** Shaped size; 0 x 0 for shapeless recipes. */
    public final int width;
    public final int height;

    /** Per position, the items that may go there (damage -1 = any); null for an empty position. */
    public final ItemStack[][] ingredients;
    public final int tab;

    /** How many times it can be crafted from what the player has right now (see KirRecipeBook). */
    int craftable;

    private KirRecipe(IRecipe recipe, ItemStack output, int width, int height, ItemStack[][] ingredients)
    {
        this.recipe = recipe;
        this.output = output;
        this.width = width;
        this.height = height;
        this.ingredients = ingredients;
        this.tab = tabOf(output);
    }

    /** A one-position shapeless recipe, used to test ingredients one at a time. */
    static KirRecipe single(IRecipe recipe, ItemStack[] alternatives)
    {
        return new KirRecipe(recipe, alternatives[0], 0, 0, new ItemStack[][] {alternatives});
    }

    public boolean isShaped()
    {
        return this.width > 0;
    }

    /** Whether it fits a crafting grid of the given size (2 = inventory, 3 = crafting table). */
    public boolean fits(int gridSize)
    {
        return this.isShaped() ? this.width <= gridSize && this.height <= gridSize : this.ingredients.length <= gridSize * gridSize;
    }

    /** The grid position (row-major in a gridSize-wide grid) of ingredient index i. */
    public int gridIndex(int i, int gridSize)
    {
        return this.isShaped() ? i / this.width * gridSize + i % this.width : i;
    }

    public String getName()
    {
        return displayName(this.output);
    }

    static String displayName(ItemStack stack)
    {
        try
        {
            return KirCompat.itemDisplayName(stack);
        }
        catch (RuntimeException var2)
        {
            return "?";
        }
    }

    /** Whether the stack may go where alternatives says. */
    static boolean matches(ItemStack[] alternatives, ItemStack stack)
    {
        if (alternatives == null || stack == null)
        {
            return false;
        }

        for (int var2 = 0; var2 < alternatives.length; ++var2)
        {
            if (matches(alternatives[var2], stack))
            {
                return true;
            }
        }

        return false;
    }

    static boolean matches(ItemStack wanted, ItemStack stack)
    {
        return KirCompat.itemId(wanted) == KirCompat.itemId(stack) && (isWildcard(wanted) || wanted.getItemDamage() == stack.getItemDamage());
    }

    /** Damage -1 (up to 1.4) or 32767 (from 1.5): any damage, see KirExtrasCompat.ANY_DAMAGE. */
    static boolean isWildcard(ItemStack stack)
    {
        return stack.getItemDamage() == -1 || stack.getItemDamage() == 32767;
    }

    /** A copy for drawing: wildcard damage drawn as 0. */
    static ItemStack forDisplay(ItemStack stack)
    {
        ItemStack var1 = stack.copy();
        var1.stackSize = 1;

        if (isWildcard(var1))
        {
            var1.setItemDamage(0);
        }

        return var1;
    }

    /** Reads a recipe, or returns null for recipes the book can't show (special ones, broken ones). */
    static KirRecipe read(IRecipe recipe)
    {
        ItemStack var1;

        try
        {
            var1 = recipe.getRecipeOutput();
        }
        catch (RuntimeException var14)
        {
            return null;
        }

        if (var1 == null || var1.getItem() == null)
        {
            return null;
        }

        List var2 = new ArrayList();
        Object var3 = null;
        List var4 = null;

        for (Class var5 = recipe.getClass(); var5 != null && var5 != Object.class; var5 = var5.getSuperclass())
        {
            Field[] var6 = var5.getDeclaredFields();

            for (int var7 = 0; var7 < var6.length; ++var7)
            {
                Field var8 = var6[var7];

                if (Modifier.isStatic(var8.getModifiers()))
                {
                    continue;
                }

                try
                {
                    var8.setAccessible(true);
                    Class var9 = var8.getType();

                    if (var9 == Integer.TYPE)
                    {
                        var2.add(Integer.valueOf(var8.getInt(recipe)));
                    }
                    else if (var9.isArray() && !var9.getComponentType().isPrimitive() && var3 == null)
                    {
                        var3 = var8.get(recipe);
                    }
                    else if (List.class.isAssignableFrom(var9) && var4 == null)
                    {
                        var4 = (List)var8.get(recipe);
                    }
                }
                catch (Exception var13)
                {
                    ;
                }
            }
        }

        try
        {
            if (var3 != null && var2.size() >= 2)
            {
                Object[] var15 = (Object[])var3;
                int var16 = ((Integer)var2.get(0)).intValue();
                int var17 = ((Integer)var2.get(1)).intValue();

                if (var16 > 0 && var17 > 0 && var16 <= 3 && var17 <= 3 && var16 * var17 == var15.length)
                {
                    ItemStack[][] var18 = new ItemStack[var15.length][];
                    boolean var19 = false;

                    for (int var10 = 0; var10 < var15.length; ++var10)
                    {
                        var18[var10] = toAlternatives(var15[var10]);

                        if (var15[var10] != null && var18[var10] == null)
                        {
                            return null;
                        }

                        var19 |= var18[var10] != null;
                    }

                    return var19 ? new KirRecipe(recipe, var1, var16, var17, var18) : null;
                }
            }

            List var20 = var4;

            if (var20 == null && var3 != null)
            {
                var20 = java.util.Arrays.asList((Object[])var3);
            }

            if (var20 != null && !var20.isEmpty() && var20.size() <= 9)
            {
                ItemStack[][] var21 = new ItemStack[var20.size()][];

                for (int var22 = 0; var22 < var21.length; ++var22)
                {
                    var21[var22] = toAlternatives(var20.get(var22));

                    if (var21[var22] == null)
                    {
                        return null;
                    }
                }

                return new KirRecipe(recipe, var1, 0, 0, var21);
            }
        }
        catch (RuntimeException var12)
        {
            ;
        }

        return null;
    }

    /** An ingredient: an ItemStack, or a list of them (Forge ore dictionary); null if it is neither. */
    private static ItemStack[] toAlternatives(Object o)
    {
        if (o instanceof ItemStack)
        {
            return ((ItemStack)o).getItem() != null ? new ItemStack[] {(ItemStack)o} : null;
        }

        if (o instanceof List)
        {
            List var1 = (List)o;
            List var2 = new ArrayList();

            for (int var3 = 0; var3 < var1.size(); ++var3)
            {
                Object var4 = var1.get(var3);

                if (var4 instanceof ItemStack && ((ItemStack)var4).getItem() != null)
                {
                    var2.add(var4);
                }
            }

            return var2.isEmpty() ? null : (ItemStack[])var2.toArray(new ItemStack[var2.size()]);
        }

        return null;
    }

    private static int tabOf(ItemStack stack)
    {
        int var1 = KirCompat.itemId(stack);

        for (int var2 = 0; var2 < REDSTONE_IDS.length; ++var2)
        {
            if (REDSTONE_IDS[var2] == var1)
            {
                return TAB_REDSTONE;
            }
        }

        for (int var2 = 0; var2 < TOOL_IDS.length; ++var2)
        {
            if (TOOL_IDS[var2] == var1)
            {
                return TAB_TOOLS;
            }
        }

        Item var3 = stack.getItem();

//#if MC < b1.7
        // No shears before Beta 1.7.
        if (var3 instanceof ItemTool || var3 instanceof ItemSword || var3 instanceof ItemHoe || var3 instanceof ItemBow || var3 instanceof ItemArmor || var3 instanceof ItemFlintAndSteel || var3 instanceof ItemFishingRod)
//#else
        if (var3 instanceof ItemTool || var3 instanceof ItemSword || var3 instanceof ItemHoe || var3 instanceof ItemBow || var3 instanceof ItemArmor || var3 instanceof ItemShears || var3 instanceof ItemFlintAndSteel || var3 instanceof ItemFishingRod)
//#endif
        {
            return TAB_TOOLS;
        }

        if (var1 < 256 && var1 > 0 && KirCompat.block(var1) != null)
        {
            return TAB_BUILDING;
        }

        return TAB_MISC;
    }
}
//#endif
