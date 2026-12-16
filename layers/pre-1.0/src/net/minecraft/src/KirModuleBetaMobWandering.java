//#if MC >= b1.0
package net.minecraft.src;

/**
 * Beta Mob Wandering (copy for Beta 1.7.3 and Alpha): unavailable. It brings back how Beta 1.7.3 itself moves mobs far from the player: there is nothing to change. Kept so its key stays in Kirmod.cfg.
 */
public class KirModuleBetaMobWandering extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleBetaMobWandering()
    {
        super("betaMobWandering", "Beta Mob Wandering", "Beta Mob Wandering", 0, "mobwandering", "betamobs");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " already keeps far mobs moving (they stop since Beta 1.8), so this has nothing to do.");
    }

    public String getCategory()
    {
        return CATEGORY_WORLD;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Whether mobs more than 32 blocks from you keep moving, like Beta 1.7.3.",
            describeValue("Off", "vanilla: far mobs stop moving."),
            describeValue("On", "like Beta 1.7.3: every mob in loaded chunks keeps moving.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }
}
//#endif
