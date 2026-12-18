package net.minecraft.src;

/**
 * Fishing Loot (from Fishing++), copy for 1.7.10, 1.8.8 and 1.8.9: unavailable. From 1.7 vanilla fishing itself catches treasure
 * (enchanted books and bows, saddles, name tags, lily pads) and junk besides fish, and the Luck of the Sea and Lure
 * enchantments change the odds and the wait, so there is nothing for Fishing++'s table to add. The setting keeps its
 * value in Kirmod.cfg for the versions before 1.7.
 */
public class KirModuleFishing extends KirModule
{
    private static final String[] VALUES = new String[] {"Vanilla", "Treasure"};

    public KirModuleFishing()
    {
        super("fishingLoot", "Fishing Loot", "Fishing Loot", 0, "fishingloot", "fishing");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + "'s fishing already catches treasure and junk (with Luck of the Sea and Lure, since 1.7), so this has nothing to add.");
    }

    public String getCategory()
    {
        return CATEGORY_ITEMS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "What fishing catches, like the Fishing++ mod."
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }
}
