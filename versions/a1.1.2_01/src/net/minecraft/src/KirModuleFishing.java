package net.minecraft.src;

/**
 * Fishing Loot (copy for Alpha 1.1.2_01): unavailable. Fishing rods came with Alpha 1.2. Kept so its key stays in Kirmod.cfg, and so it is listed
 * (grayed out, with the reason) while Kirmod's Show Unsupported Features is on, like the other unavailable modules.
 */
public class KirModuleFishing extends KirModule
{
    private static final String[] VALUES = new String[] {"Vanilla", "Treasure"};

    public KirModuleFishing()
    {
        super("fishingLoot", "Fishing Loot", "Fishing Loot", 0, "fishingloot", "fishing");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no fishing (fishing rods came with Alpha 1.2), so this is off.");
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
            "What fishing catches, like the Fishing++ mod."
        };
    }
}
