package net.minecraft.src;

/**
 * Recipe Book (copy for Alpha): unavailable. Alpha's crafting has no recipe objects or containers to list: its screens move the stacks themselves. Kept so its key stays in Kirmod.cfg, and so it is listed
 * (grayed out, with the reason) while Kirmod's Show Unsupported Features is on, like the other unavailable modules.
 */
public class KirModuleRecipeBook extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleRecipeBook()
    {
        super("recipeBook", "Recipe Book", "Recipe Book", 1, "recipebook");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + "'s crafting has no recipe objects to list (its screens move the stacks themselves), so this is off.");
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
            "A recipe book in the inventory and the crafting table, as in later versions."
        };
    }
}
