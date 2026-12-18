package net.minecraft.src;

/**
 * Extra Recipes (copy for Alpha): unavailable. Alpha's furnace recipes are hard-coded and its crafting recipes are item IDs only; nearly all of the recipes are for things Alpha lacks. Kept so its key stays in Kirmod.cfg, and so it is listed
 * (grayed out, with the reason) while Kirmod's Show Unsupported Features is on, like the other unavailable modules.
 */
public class KirModuleExtraRecipes extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleExtraRecipes()
    {
        super("extraRecipes", "Extra Recipes", "Extra Recipes", 0, "extrarecipes");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + "'s recipes can't be added to (its furnace recipes are hard-coded), and nearly all of them are for things it doesn't have, so this is off.");
    }

    public String getCategory()
    {
        return CATEGORY_ITEMS;
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Adds the crafting recipes of PaperMaster, MoreCraftables and PotionMaster."
        };
    }
}
