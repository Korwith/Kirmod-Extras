package net.minecraft.src;

/**
 * Fishing Loot (from Fishing++), Minecraft 1.7.10 copy: unavailable. From 1.7 vanilla fishing itself catches treasure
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
    }

    public String getCategory()
    {
        return CATEGORY_ITEMS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "What fishing catches, like the Fishing++ mod.",
            note("Unavailable from Minecraft 1.7: vanilla fishing already catches treasure and junk (with Luck of the Sea and Lure).")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
        return false;
    }
}
