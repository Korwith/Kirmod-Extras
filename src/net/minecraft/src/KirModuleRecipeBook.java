//#if MC >= b1.0
package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Recipe Book: swaps the vanilla inventory and crafting table screens for subclasses that have the recipe book
 * (GuiKirRecipeInventory / GuiKirRecipeCrafting). Only screens of exactly those vanilla classes are swapped, so
 * another mod's replacement screen is left alone. The swap keeps the open container and its window id.
 */
public class KirModuleRecipeBook extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleRecipeBook()
    {
        super("recipeBook", "Recipe Book", "Recipe Book", 1, "recipebook");
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_RECIPE_BOOK;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "A recipe book in the inventory and the crafting table, as in later versions. Click the green book button to open it.",
            "Tabs sort the recipes; the search box finds them by name. The crafting-table switch shows every recipe (red x) or only what you can craft right now (green).",
            "Click a recipe to put its ingredients in the grid, once more per click; shift-click for as many as possible. A red recipe is missing ingredients: clicking it shows it faded in the grid.",
            describeValue("Off", "the vanilla screens."),
            note("Works on servers: the ingredients are moved with normal inventory clicks.")
        };
    }

    public void update(Minecraft mc)
    {
        GuiScreen var2 = mc.currentScreen;

        if (this.getValue() != 1 || var2 == null || mc.thePlayer == null)
        {
            return;
        }

        GuiScreen var3 = null;

        if (var2.getClass() == GuiInventory.class && !KirExtrasCompat.isCreative(mc.thePlayer))
        {
            var3 = new GuiKirRecipeInventory(mc.thePlayer);
        }
        else if (var2.getClass() == GuiCrafting.class)
        {
            var3 = new GuiKirRecipeCrafting(mc.thePlayer, KirCompat.containerOf((GuiContainer)var2));
        }

        if (var3 != null)
        {
            // Not displayGuiScreen: that would close the old screen, which drops the crafting grid.
            mc.currentScreen = var3;
            var3.setWorldAndResolution(mc, var2.width, var2.height);
        }
    }
}
//#endif
