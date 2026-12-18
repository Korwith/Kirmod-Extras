package net.minecraft.src;

/**
 * Recipe Book Shows (copy for Alpha): unavailable. It only sets what the Recipe Book lists, and Alpha has no Recipe Book. Kept so its key stays in Kirmod.cfg, and so it is listed
 * (grayed out, with the reason) while Kirmod's Show Unsupported Features is on, like the other unavailable modules.
 */
public class KirModuleRecipeBookFilter extends KirModule
{
    private static final String[] VALUES = new String[] {"All", "Craftable"};

    public KirModuleRecipeBookFilter()
    {
        super("recipeBookFilter", "Recipe Book Shows", "Recipes Shown", 0, "recipebookfilter");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no Recipe Book (its crafting has no recipe objects to list), so this is off.");
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_RECIPE_BOOK;
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Which recipes the recipe book lists."
        };
    }
}
