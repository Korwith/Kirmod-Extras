//#if MC >= b1.0
package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * One screen's Auto Crafter (see KirModuleAutoCrafter): crafts a recipe over and over until the inventory runs out
 * of its ingredients or of room. Every tick it fills the grid with as many sets as fit (up to a stack each) and
 * shift-clicks the result, all with ordinary inventory clicks, so it works on servers too.
 *
 * Each batch is worked out on a copy of the inventory first (plan), so the grid only ever gets what can be crafted
 * with room for the result: vanilla drops or loses what doesn't fit.
 */
public class KirAutoCrafter
{
    private static final String LAST_RECIPE = "autoCrafter.recipe";

    /** How long the outcome stays on screen. */
    private static final long MESSAGE_MS = 5000L;

    private final KirRecipeBookHost host;
    private final int gridSize;

    /** The recipes still being crafted, the chosen one first; null while not running. */
    private List recipes;
    private ItemStack output;
    private int made;

    private String message;
    private long messageUntil;

    /** Set by plan: there were ingredients, but no room for what they make. */
    private boolean noRoom;

    public KirAutoCrafter(KirRecipeBookHost host, int gridSize)
    {
        this.host = host;
        this.gridSize = gridSize;
    }

    public boolean isRunning()
    {
        return this.recipes != null;
    }

    /** What to show above the screen, or null. */
    String getMessage()
    {
        if (this.isRunning())
        {
            return "Crafting " + KirRecipe.displayName(this.output) + "... " + this.made;
        }

        return this.message != null && System.currentTimeMillis() < this.messageUntil ? this.message : null;
    }

    /** Starts crafting everything into this recipe's result, and remembers it for the Auto Craft key. */
    public void start(KirRecipe recipe)
    {
        mod_Kirmod.setSetting(LAST_RECIPE, outputKey(recipe.output));
        this.recipes = new ArrayList();
        this.recipes.add(recipe);
        this.output = recipe.output;
        this.made = 0;

        // Other recipes for the same thing from the same ingredients use up what the first leaves: Extra Recipes'
        // 9 sugar canes for 9 paper, then vanilla's 3 for 3.
        List var2 = KirRecipeBook.getRecipes();

        for (int var3 = 0; var3 < var2.size(); ++var3)
        {
            KirRecipe var4 = (KirRecipe)var2.get(var3);

            if (var4 != recipe && var4.fits(this.gridSize) && same(var4.output, recipe.output) && usesOnlyIngredientsOf(var4, recipe))
            {
                this.recipes.add(var4);
            }
        }
    }

    /** The Auto Craft key: the last auto-crafted recipe again, or stop if it is running. */
    void startLast()
    {
        if (this.isRunning())
        {
            this.finish("Stopped.");
            return;
        }

        String var1 = mod_Kirmod.getSetting(LAST_RECIPE, "");
        Minecraft var2 = this.host.getMinecraft();
        KirRecipeBook.refresh(var2.thePlayer, KirCompat.containerOf(this.host.getScreen()));
        List var3 = KirRecipeBook.getRecipes();
        KirRecipe var4 = null;
        KirRecipe var5 = null;

        for (int var6 = 0; var6 < var3.size(); ++var6)
        {
            KirRecipe var7 = (KirRecipe)var3.get(var6);

            if (outputKey(var7.output).equals(var1))
            {
                var5 = var7;

                if (var7.fits(this.gridSize) && (var4 == null || var4.craftable <= 0 && var7.craftable > 0))
                {
                    var4 = var7;
                }
            }
        }

        if (var4 != null)
        {
            this.start(var4);
        }
        else
        {
            this.made = 0;
            this.finish(var5 != null ? var5.getName() + " needs a crafting table." : "Ctrl-click a recipe in the recipe book first.");
        }
    }

    private void finish(String reason)
    {
        this.message = this.made > 0 ? "Crafted " + this.made + " " + KirRecipe.displayName(this.output) + "." + (reason == null ? "" : " " + reason) : (reason == null ? "Not enough ingredients." : reason);
        this.messageUntil = System.currentTimeMillis() + MESSAGE_MS;
        this.recipes = null;
    }

    /** One batch, every tick while the screen is open. */
    void tick()
    {
        if (!this.isRunning())
        {
            return;
        }

        Minecraft var1 = this.host.getMinecraft();
        Container var2 = KirCompat.containerOf(this.host.getScreen());

        if (var1.thePlayer == null || !mod_KirmodExtras.AUTO_CRAFTER.isOn())
        {
            this.finish("Stopped.");
            return;
        }

        if (var1.thePlayer.inventory.getItemStack() != null)
        {
            this.finish("Put down the item on your cursor first.");
            return;
        }

        if (!emptyGrid(var1, var2))
        {
            this.finish("No room to empty the crafting grid.");
            return;
        }

        List var3 = inventorySlots(var2, var1.thePlayer);
        this.noRoom = false;

        for (int var4 = 0; var4 < this.recipes.size(); ++var4)
        {
            KirRecipe var5 = (KirRecipe)this.recipes.get(var4);
            List var6 = this.plan(var5, var3);

            if (var6 != null)
            {
                this.craft(var1, var2, var5, var3, var6);
                return;
            }
        }

        this.finish(this.noRoom ? "No room for more." : null);
    }

    private void craft(Minecraft mc, Container container, KirRecipe recipe, List inventory, List moves)
    {
        List var6 = KirRecipeBook.getGridSlots(container);

        for (int var7 = 0; var7 < moves.size(); ++var7)
        {
            int[] var8 = (int[])moves.get(var7);
            Slot var9 = (Slot)var6.get(recipe.gridIndex(var8[0], this.gridSize));

            if (!move(mc, container, (Slot)inventory.get(var8[1]), var9, var8[2]))
            {
                this.finish("Couldn't fill the crafting grid.");
                return;
            }
        }

        Slot var12 = KirRecipeBook.getResultSlot(container);
        int var13 = countOutput(inventory, recipe.output);
        int var10 = var13;

        // Later versions craft the whole grid with one shift-click, older ones (Beta 1.7.3) once per click.
        for (int var11 = 0; var11 < 64 && var12 != null && same(var12.getStack(), recipe.output); ++var11)
        {
            KirRecipeBook.click(mc, container, var12.slotNumber, 0, true);
            int var14 = countOutput(inventory, recipe.output);

            if (var14 <= var10)
            {
                break;
            }

            var10 = var14;
        }

        this.made += var10 - var13;

        if (var10 == var13)
        {
            emptyGrid(mc, container);
            this.finish("Couldn't take the crafted item.");
        }
    }

    /**
     * The biggest batch that can be crafted with room for the result, as moves of {ingredient index, inventory
     * index, count}; null if not even one can.
     */
    private List plan(KirRecipe recipe, List inventory)
    {
        for (int var3 = 64; var3 > 0; --var3)
        {
            int[] var4 = new int[inventory.size()];

            for (int var5 = 0; var5 < var4.length; ++var5)
            {
                ItemStack var6 = ((Slot)inventory.get(var5)).getStack();
                var4[var5] = var6 == null ? 0 : var6.stackSize;
            }

            List var7 = planIngredients(recipe, inventory, var4, var3);

            if (var7 != null)
            {
                if (hasRoom(recipe.output, inventory, var4, var3 * recipe.output.stackSize))
                {
                    return var7;
                }

                this.noRoom = true;
            }
        }

        return null;
    }

    /** The moves that put the given number of sets in the grid, taken off counts; null if there aren't that many. */
    private static List planIngredients(KirRecipe recipe, List inventory, int[] counts, int sets)
    {
        List var4 = new ArrayList();
        boolean[] var5 = new boolean[recipe.ingredients.length];

        while (true)
        {
            // Positions that take one exact item first, so those that take any (any planks...) use what is left.
            int var6 = -1;

            for (int var7 = 0; var7 < var5.length; ++var7)
            {
                if (!var5[var7] && recipe.ingredients[var7] != null && (var6 < 0 || KirRecipeBook.flexibility(recipe.ingredients[var7]) < KirRecipeBook.flexibility(recipe.ingredients[var6])))
                {
                    var6 = var7;
                }
            }

            if (var6 < 0)
            {
                return var4;
            }

            var5[var6] = true;
            ItemStack var12 = null;
            int var8 = sets;

            while (var8 > 0)
            {
                // Biggest stack first: whole stacks take the fewest clicks. One grid slot only holds one kind.
                int var9 = -1;

                for (int var10 = 0; var10 < counts.length; ++var10)
                {
                    if (counts[var10] > 0 && (var9 < 0 || counts[var10] > counts[var9]))
                    {
                        ItemStack var11 = ((Slot)inventory.get(var10)).getStack();

                        if (isIngredient(var11, recipe) && (var12 == null ? KirRecipe.matches(recipe.ingredients[var6], var11) : same(var12, var11)))
                        {
                            var9 = var10;
                        }
                    }
                }

                if (var9 < 0)
                {
                    return null;
                }

                var12 = ((Slot)inventory.get(var9)).getStack();

                if (sets > var12.getMaxStackSize())
                {
                    return null;
                }

                int var13 = Math.min(var8, counts[var9]);
                var4.add(new int[] {var6, var9, var13});
                counts[var9] -= var13;
                var8 -= var13;
            }
        }
    }

    /**
     * Not enchanted or renamed items, which crafting would destroy, nor what the recipe itself makes (dyeing any
     * wool red would go on with the red wool).
     */
    private static boolean isIngredient(ItemStack stack, KirRecipe recipe)
    {
        return !KirCompat.hasTag(stack) && !same(stack, recipe.output);
    }

    /** Whether the inventory, with counts left in its slots, has room for this many of the output. */
    private static boolean hasRoom(ItemStack output, List inventory, int[] counts, int wanted)
    {
        int var4 = 0;

        for (int var5 = 0; var5 < counts.length && var4 < wanted; ++var5)
        {
            if (counts[var5] <= 0)
            {
                var4 += output.getMaxStackSize();
            }
            else
            {
                ItemStack var6 = ((Slot)inventory.get(var5)).getStack();

                if (same(var6, output) && KirCompat.stackTagsEqual(var6, output))
                {
                    var4 += Math.max(0, output.getMaxStackSize() - counts[var5]);
                }
            }
        }

        return var4 >= wanted;
    }

    /** Moves count items from an inventory slot to a grid slot, in as few clicks as it can. */
    private static boolean move(Minecraft mc, Container container, Slot from, Slot to, int count)
    {
        int var5 = count;

        while (var5 > 0)
        {
            ItemStack var6 = from.getStack();

            if (var6 == null)
            {
                return false;
            }

            int var7 = var6.stackSize;
            int var8 = (var7 + 1) / 2;

            if (var7 <= var5 || var8 <= var5)
            {
                // The whole stack, or half of it (right-click).
                KirRecipeBook.click(mc, container, from.slotNumber, var7 <= var5 ? 0 : 1, false);
                KirRecipeBook.click(mc, container, to.slotNumber, 0, false);
                var5 -= var7 <= var5 ? var7 : var8;
            }
            else
            {
                KirRecipeBook.click(mc, container, from.slotNumber, 0, false);

                for (; var5 > 0; --var5)
                {
                    KirRecipeBook.click(mc, container, to.slotNumber, 1, false);
                }

                KirRecipeBook.click(mc, container, from.slotNumber, 0, false);
            }

            if (mc.thePlayer.inventory.getItemStack() != null)
            {
                return false;
            }
        }

        return true;
    }

    /** Shift-clicks what is in the grid back into the inventory; false if some of it stays. */
    private static boolean emptyGrid(Minecraft mc, Container container)
    {
        List var2 = KirRecipeBook.getGridSlots(container);
        boolean var3 = true;

        for (int var4 = 0; var4 < var2.size(); ++var4)
        {
            Slot var5 = (Slot)var2.get(var4);

            if (var5.getHasStack())
            {
                KirRecipeBook.click(mc, container, var5.slotNumber, 0, true);
                var3 &= !var5.getHasStack();
            }
        }

        return var3;
    }

    /** The 36 main inventory slots: the container's last ones (the inventory screen has the armor's before them). */
    private static List inventorySlots(Container container, EntityPlayer player)
    {
        List var2 = new ArrayList();
        List var3 = KirCompat.slots(container);

        for (int var4 = 0; var4 < var3.size(); ++var4)
        {
            Slot var5 = (Slot)var3.get(var4);

            if (KirCompat.slotInventory(var5) == player.inventory)
            {
                var2.add(var5);
            }
        }

        return var2.subList(Math.max(0, var2.size() - 36), var2.size());
    }

    private static int countOutput(List inventory, ItemStack output)
    {
        int var2 = 0;

        for (int var3 = 0; var3 < inventory.size(); ++var3)
        {
            ItemStack var4 = ((Slot)inventory.get(var3)).getStack();

            if (same(var4, output))
            {
                var2 += var4.stackSize;
            }
        }

        return var2;
    }

    /** Whether everything recipe a takes could also go into recipe b. */
    private static boolean usesOnlyIngredientsOf(KirRecipe a, KirRecipe b)
    {
        for (int var2 = 0; var2 < a.ingredients.length; ++var2)
        {
            for (int var3 = 0; a.ingredients[var2] != null && var3 < a.ingredients[var2].length; ++var3)
            {
                boolean var4 = false;

                for (int var5 = 0; var5 < b.ingredients.length && !var4; ++var5)
                {
                    var4 = KirRecipe.matches(b.ingredients[var5], a.ingredients[var2][var3]);
                }

                if (!var4)
                {
                    return false;
                }
            }
        }

        return true;
    }

    private static boolean same(ItemStack a, ItemStack b)
    {
        return a != null && b != null && KirCompat.itemId(a) == KirCompat.itemId(b) && a.getItemDamage() == b.getItemDamage();
    }

    private static String outputKey(ItemStack stack)
    {
        return KirCompat.itemId(stack) + ":" + stack.getItemDamage();
    }
}
//#endif
