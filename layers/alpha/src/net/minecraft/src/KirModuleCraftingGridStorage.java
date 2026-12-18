package net.minecraft.src;

/**
 * Crafting Grid Storage (copy for Alpha): unavailable. Alpha's inventory has no container whose crafting grid could keep its items. Kept so its key stays in Kirmod.cfg, and so it is listed
 * (grayed out, with the reason) while Kirmod's Show Unsupported Features is on, like the other unavailable modules.
 */
public class KirModuleCraftingGridStorage extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleCraftingGridStorage()
    {
        super("craftingGridStorage", "Crafting Grid Storage", "Grid Storage", 0, "craftgridstorage", "craftgrid");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + "'s inventory has no container to keep the crafting grid in (its screens move the stacks themselves), so this is off.");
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
            "Makes the inventory's 2x2 crafting grid keep its items, like four extra slots."
        };
    }
}
