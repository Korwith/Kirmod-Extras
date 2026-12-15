//#if MC >= b1.0
package net.minecraft.src;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * The recipe book's data: every recipe of the CraftingManager, how often each can be crafted from what the
 * player carries, and putting a recipe's ingredients into a crafting grid with ordinary inventory clicks
 * (so it works on servers too).
 */
public class KirRecipeBook
{
    /**
     * Kirmod's inventory click past the modules' click hooks (package-private, so looked up; Kirmod isn't
     * obfuscated). Without it Drag Click would hold back the book's clicks while the mouse button is down.
     */
    private static final Method methodWindowClickDirect = findWindowClickDirect();

    private static List recipes = new ArrayList();
    private static List readFrom;
    private static int readSize = -1;

    /** Inventory contents the craftable counts were worked out for (see refresh). */
    private static long availabilitySignature = Long.MIN_VALUE;
    private static int availabilityVersion;

    /** Every recipe that can be shown, in the CraftingManager's order. */
    static List getRecipes()
    {
        List var0 = CraftingManager.getInstance().getRecipeList();

        if (var0 != readFrom || var0.size() != readSize)
        {
            readFrom = var0;
            readSize = var0.size();
            recipes = new ArrayList();

            for (int var1 = 0; var1 < var0.size(); ++var1)
            {
                Object var2 = var0.get(var1);

                if (var2 instanceof IRecipe)
                {
                    KirRecipe var3 = KirRecipe.read((IRecipe)var2);

                    if (var3 != null)
                    {
                        recipes.add(var3);
                    }
                }
            }

            availabilitySignature = Long.MIN_VALUE;
        }

        return recipes;
    }

    /** Bumped whenever the craftable counts change, so screens know to filter again. */
    static int getAvailabilityVersion()
    {
        return availabilityVersion;
    }

    /** Works the craftable counts out again if the player's main inventory or crafting grid changed. */
    static void refresh(EntityPlayer player, Container container)
    {
        List var2 = getRecipes();
        List var3 = getAvailableStacks(player, container);
        long var4 = 17L;

        for (int var6 = 0; var6 < var3.size(); ++var6)
        {
            ItemStack var7 = (ItemStack)var3.get(var6);
            var4 = var4 * 31L + (long)KirCompat.itemId(var7);
            var4 = var4 * 31L + (long)var7.getItemDamage();
            var4 = var4 * 31L + (long)var7.stackSize;
        }

        var4 = var4 * 31L + (long)var2.size();

        if (var4 == availabilitySignature)
        {
            return;
        }

        availabilitySignature = var4;
        ++availabilityVersion;
        Map var8 = countItems(var3);

        for (int var9 = 0; var9 < var2.size(); ++var9)
        {
            KirRecipe var10 = (KirRecipe)var2.get(var9);
            var10.craftable = maxCrafts(var10, var8, 64);
        }
    }

    /** What counts as the player's: the 36 main inventory slots plus whatever is in the crafting grid. */
    private static List getAvailableStacks(EntityPlayer player, Container container)
    {
        List var2 = new ArrayList();
        ItemStack[] var3 = player.inventory.mainInventory;

        for (int var4 = 0; var4 < var3.length; ++var4)
        {
            if (var3[var4] != null)
            {
                var2.add(var3[var4]);
            }
        }

        List var6 = getGridSlots(container);

        for (int var5 = 0; var5 < var6.size(); ++var5)
        {
            ItemStack var7 = ((Slot)var6.get(var5)).getStack();

            if (var7 != null)
            {
                var2.add(var7);
            }
        }

        return var2;
    }

    private static Map countItems(List stacks)
    {
        Map var1 = new HashMap();

        for (int var2 = 0; var2 < stacks.size(); ++var2)
        {
            ItemStack var3 = (ItemStack)stacks.get(var2);
            Long var4 = key(KirCompat.itemId(var3), var3.getItemDamage());
            Integer var5 = (Integer)var1.get(var4);
            var1.put(var4, Integer.valueOf((var5 == null ? 0 : var5.intValue()) + var3.stackSize));
        }

        return var1;
    }

    private static Long key(int id, int damage)
    {
        return Long.valueOf((long)id << 32 | (long)damage & 4294967295L);
    }

    /** How many times (up to limit) the recipe can be made from the counted items. */
    static int maxCrafts(KirRecipe recipe, Map counts, int limit)
    {
        int var3 = 0;

        while (var3 < limit && canCraft(recipe, counts, var3 + 1))
        {
            ++var3;
        }

        return var3;
    }

    /**
     * Whether the counted items make the recipe the given number of times. Positions with one exact item
     * take first, so wildcard positions (any planks...) take what is left.
     */
    private static boolean canCraft(KirRecipe recipe, Map counts, int times)
    {
        Map var3 = new HashMap(counts);
        ItemStack[][] var4 = sortedIngredients(recipe);

        for (int var5 = 0; var5 < var4.length; ++var5)
        {
            ItemStack[] var6 = var4[var5];
            int var7 = times;

            for (int var8 = 0; var8 < var6.length && var7 > 0; ++var8)
            {
                ItemStack var9 = var6[var8];

                if (KirRecipe.isWildcard(var9))
                {
                    Object[] var10 = var3.keySet().toArray();
                    Arrays.sort(var10);

                    for (int var11 = 0; var11 < var10.length && var7 > 0; ++var11)
                    {
                        Long var12 = (Long)var10[var11];

                        if ((int)(var12.longValue() >> 32) == KirCompat.itemId(var9))
                        {
                            var7 = take(var3, var12, var7);
                        }
                    }
                }
                else
                {
                    var7 = take(var3, key(KirCompat.itemId(var9), var9.getItemDamage()), var7);
                }
            }

            if (var7 > 0)
            {
                return false;
            }
        }

        return true;
    }

    private static int take(Map counts, Long key, int wanted)
    {
        Integer var3 = (Integer)counts.get(key);

        if (var3 == null || var3.intValue() <= 0)
        {
            return wanted;
        }

        int var4 = Math.min(var3.intValue(), wanted);
        counts.put(key, Integer.valueOf(var3.intValue() - var4));
        return wanted - var4;
    }

    private static ItemStack[][] sortedIngredients(KirRecipe recipe)
    {
        List var1 = new ArrayList();

        for (int var2 = 0; var2 < recipe.ingredients.length; ++var2)
        {
            if (recipe.ingredients[var2] != null)
            {
                var1.add(recipe.ingredients[var2]);
            }
        }

        ItemStack[][] var3 = (ItemStack[][])var1.toArray(new ItemStack[var1.size()][]);
        Arrays.sort(var3, new Comparator()
        {
            public int compare(Object a, Object b)
            {
                return flexibility((ItemStack[])a) - flexibility((ItemStack[])b);
            }
        });
        return var3;
    }

    private static int flexibility(ItemStack[] alternatives)
    {
        int var1 = alternatives.length;

        for (int var2 = 0; var2 < alternatives.length; ++var2)
        {
            if (KirRecipe.isWildcard(alternatives[var2]))
            {
                var1 += 16;
            }
        }

        return var1;
    }

    /** Whether the player has none of the items that may go at this position (drawn red in the ghost). */
    static boolean hasNone(EntityPlayer player, Container container, ItemStack[] alternatives)
    {
        List var3 = getAvailableStacks(player, container);

        for (int var4 = 0; var4 < var3.size(); ++var4)
        {
            if (KirRecipe.matches(alternatives, (ItemStack)var3.get(var4)))
            {
                return false;
            }
        }

        return true;
    }

    /** Names of the ingredients the player is short of for one craft, for the tooltip. */
    static List getMissing(EntityPlayer player, Container container, KirRecipe recipe)
    {
        Map var3 = countItems(getAvailableStacks(player, container));
        List var4 = new ArrayList();
        ItemStack[][] var5 = sortedIngredients(recipe);

        for (int var6 = 0; var6 < var5.length; ++var6)
        {
            KirRecipe var7 = KirRecipe.single(recipe.recipe, var5[var6]);

            if (!canCraft(var7, var3, 1))
            {
                String var8 = KirRecipe.displayName(KirRecipe.forDisplay(var5[var6][0]));

                if (!var4.contains(var8))
                {
                    var4.add(var8);
                }
            }
            else
            {
                canCraftTake(var7, var3);
            }
        }

        return var4;
    }

    private static void canCraftTake(KirRecipe single, Map counts)
    {
        ItemStack[] var2 = single.ingredients[0];

        for (int var3 = 0; var3 < var2.length; ++var3)
        {
            ItemStack var4 = var2[var3];

            if (KirRecipe.isWildcard(var4))
            {
                Object[] var5 = counts.keySet().toArray();
                Arrays.sort(var5);

                for (int var6 = 0; var6 < var5.length; ++var6)
                {
                    Long var7 = (Long)var5[var6];

                    if ((int)(var7.longValue() >> 32) == KirCompat.itemId(var4) && take(counts, var7, 1) == 0)
                    {
                        return;
                    }
                }
            }
            else if (take(counts, key(KirCompat.itemId(var4), var4.getItemDamage()), 1) == 0)
            {
                return;
            }
        }
    }

    /** The crafting grid's slots, in grid order. */
    static List getGridSlots(Container container)
    {
        List var1 = new ArrayList();
        List var4 = KirCompat.slots(container);

        for (int var2 = 0; var2 < var4.size(); ++var2)
        {
            Slot var3 = (Slot)var4.get(var2);

            if (KirCompat.slotInventory(var3) instanceof InventoryCrafting)
            {
                var1.add(var3);
            }
        }

        return var1;
    }

    static Slot getResultSlot(Container container)
    {
        List var3 = KirCompat.slots(container);

        for (int var1 = 0; var1 < var3.size(); ++var1)
        {
            Slot var2 = (Slot)var3.get(var1);

            if (var2 instanceof SlotCrafting)
            {
                return var2;
            }
        }

        return null;
    }

    static int getGridSize(Container container)
    {
        int var1 = getGridSlots(container).size();
        return var1 >= 9 ? 3 : (var1 >= 4 ? 2 : 0);
    }

    /**
     * Puts the recipe's ingredients into the grid: one more set per click, or as many as possible (up to a
     * stack) when max is set, as in later versions. If the grid holds something else it is emptied into the
     * inventory first. Returns false if nothing could be placed (the caller then shows a ghost recipe).
     */
    static boolean place(Minecraft mc, Container container, KirRecipe recipe, boolean max)
    {
        EntityPlayer var4 = mc.thePlayer;

        if (var4 == null || var4.inventory.getItemStack() != null)
        {
            return false;
        }

        List var5 = getGridSlots(container);
        int var6 = getGridSize(container);

        if (var6 == 0 || !recipe.fits(var6))
        {
            return false;
        }

        Map var7 = countItems(getAvailableStacks(var4, container));
        int var8 = maxCrafts(recipe, var7, 64);

        if (var8 <= 0)
        {
            return false;
        }

        int var9 = stackLimit(recipe);
        int var10 = layoutCount(recipe, var5, var6);

        if (var10 < 0)
        {
            // Something else is in the grid: shift-click it all back into the inventory.
            for (int var11 = 0; var11 < var5.size(); ++var11)
            {
                Slot var12 = (Slot)var5.get(var11);

                if (var12.getHasStack())
                {
                    click(mc, container, var12.slotNumber, 0, true);
                }
            }

            for (int var11 = 0; var11 < var5.size(); ++var11)
            {
                if (((Slot)var5.get(var11)).getHasStack())
                {
                    return true;
                }
            }

            var10 = 0;
        }

        int var13 = Math.min(Math.min(var8, var9), max ? 64 : var10 + 1);

        if (var13 <= var10)
        {
            return true;
        }

        for (int var14 = 0; var14 < recipe.ingredients.length; ++var14)
        {
            ItemStack[] var15 = recipe.ingredients[var14];

            if (var15 != null)
            {
                Slot var16 = (Slot)var5.get(recipe.gridIndex(var14, var6));
                fillSlot(mc, container, var4, var16, var15, var13);
            }
        }

        return true;
    }

    /**
     * If the grid holds exactly this recipe's layout (and nothing else), the number of sets in it (the
     * smallest stack); 0 if the grid is empty; -1 if it holds anything else.
     */
    private static int layoutCount(KirRecipe recipe, List grid, int gridSize)
    {
        ItemStack[][] var3 = new ItemStack[grid.size()][];

        for (int var4 = 0; var4 < recipe.ingredients.length; ++var4)
        {
            var3[recipe.gridIndex(var4, gridSize)] = recipe.ingredients[var4];
        }

        int var5 = Integer.MAX_VALUE;
        boolean var6 = true;

        for (int var7 = 0; var7 < grid.size(); ++var7)
        {
            ItemStack var8 = ((Slot)grid.get(var7)).getStack();

            if (var8 != null)
            {
                var6 = false;

                if (var3[var7] == null || !KirRecipe.matches(var3[var7], var8))
                {
                    return -1;
                }

                var5 = Math.min(var5, var8.stackSize);
            }
            else if (var3[var7] != null)
            {
                var5 = 0;
            }
        }

        return var6 ? 0 : (var5 == Integer.MAX_VALUE ? 0 : var5);
    }

    private static int stackLimit(KirRecipe recipe)
    {
        int var1 = 64;

        for (int var2 = 0; var2 < recipe.ingredients.length; ++var2)
        {
            if (recipe.ingredients[var2] != null)
            {
                ItemStack var3 = recipe.ingredients[var2][0];

                if (var3.getItem() != null)
                {
                    var1 = Math.min(var1, Math.max(1, var3.getMaxStackSize()));
                }
            }
        }

        return var1;
    }

    /** Fills one grid slot up to target items, from the inventory's matching stacks. */
    private static void fillSlot(Minecraft mc, Container container, EntityPlayer player, Slot target, ItemStack[] alternatives, int targetCount)
    {
        for (int var6 = 0; var6 < 40; ++var6)
        {
            ItemStack var7 = target.getStack();
            int var8 = targetCount - (var7 == null ? 0 : var7.stackSize);

            if (var8 <= 0)
            {
                return;
            }

            Slot var9 = findSource(container, player, var7 != null ? new ItemStack[] {var7} : alternatives, var7 != null);

            if (var9 == null)
            {
                return;
            }

            click(mc, container, var9.slotNumber, 0, false);
            ItemStack var10 = player.inventory.getItemStack();

            if (var10 == null)
            {
                return;
            }

            if (var10.stackSize <= var8)
            {
                click(mc, container, target.slotNumber, 0, false);
            }
            else
            {
                for (int var11 = 0; var11 < var8; ++var11)
                {
                    click(mc, container, target.slotNumber, 1, false);
                }
            }

            if (player.inventory.getItemStack() != null)
            {
                click(mc, container, var9.slotNumber, 0, false);

                if (player.inventory.getItemStack() != null)
                {
                    return;
                }
            }
        }
    }

    /** A player-inventory slot holding a stack that may go here; exact means same item and damage. */
    private static Slot findSource(Container container, EntityPlayer player, ItemStack[] alternatives, boolean exact)
    {
        Slot var4 = null;
        List var9 = KirCompat.slots(container);

        for (int var5 = 0; var5 < var9.size(); ++var5)
        {
            Slot var6 = (Slot)var9.get(var5);

            if (KirCompat.slotInventory(var6) == player.inventory && var6.getHasStack())
            {
                ItemStack var7 = var6.getStack();
                boolean var8 = exact ? KirCompat.itemId(var7) == KirCompat.itemId(alternatives[0]) && var7.getItemDamage() == alternatives[0].getItemDamage() : KirRecipe.matches(alternatives, var7);

                // Smallest matching stack first, so partly used stacks get used up.
                if (var8 && (var4 == null || var7.stackSize < var4.getStack().stackSize))
                {
                    var4 = var6;
                }
            }
        }

        return var4;
    }

    /**
     * An inventory click as the player makes it (mc.playerController.windowClick: the client predicts it and a
     * server gets a normal click packet), but past Kirmod's modules' click hooks.
     */
    static void click(Minecraft mc, Container container, int slot, int button, boolean shift)
    {
        int var5 = shift ? KirCompat.CLICK_SHIFT : KirCompat.CLICK_PICKUP;

        if (methodWindowClickDirect != null)
        {
            try
            {
                methodWindowClickDirect.invoke((Object)null, new Object[] {mc, Integer.valueOf(container.windowId), Integer.valueOf(slot), Integer.valueOf(button), Integer.valueOf(var5), mc.thePlayer});
                return;
            }
            catch (Exception var7)
            {
                ;
            }
        }

        KirCompat.windowClick(mc.playerController, container.windowId, slot, button, var5, mc.thePlayer);
    }

    private static Method findWindowClickDirect()
    {
        try
        {
            Method var0 = mod_Kirmod.class.getDeclaredMethod("windowClickDirect", new Class[] {Minecraft.class, Integer.TYPE, Integer.TYPE, Integer.TYPE, Integer.TYPE, EntityPlayer.class});
            var0.setAccessible(true);
            return var0;
        }
        catch (Exception var1)
        {
            return null;
        }
    }
}
//#endif
