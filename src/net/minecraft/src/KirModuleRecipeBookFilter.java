//#if MC >= b1.0
package net.minecraft.src;

/** The recipe book's switch between all recipes and craftable ones only; the switch in the book sets it too. */
public class KirModuleRecipeBookFilter extends KirModule
{
    private static final String[] VALUES = new String[] {"All", "Craftable"};

    public KirModuleRecipeBookFilter()
    {
        super("recipeBookFilter", "Recipe Book Shows", "Recipes Shown", 0, "recipebookfilter");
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
            "Which recipes the recipe book lists. The crafting-table switch at the top of the book changes this too.",
            describeValue("All", "every recipe; the ones you can't make yet are red (the switch shows a red x)."),
            describeValue("Craftable", "only what you can make from your inventory right now (the switch is green).")
        };
    }
}
//#endif
