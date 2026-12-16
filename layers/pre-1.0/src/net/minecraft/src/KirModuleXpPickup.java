//#if MC >= b1.0
package net.minecraft.src;

/**
 * XP Pickup (copy for Beta 1.7.3 and Alpha): unavailable. Experience came with Beta 1.8: Beta 1.7.3 has no experience orbs to pick up. Kept so its key stays in Kirmod.cfg and the Instant XP Pickup key keeps its place in Controls.
 */
public class KirModuleXpPickup extends KirModule
{
    private static final String[] VALUES = new String[] {"Default", "Instant"};

    public KirModuleXpPickup()
    {
        super("xpPickup", "XP Pickup", "XP Pickup", 0, "xppickup", "xp");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no experience (it came with Beta 1.8), so this is off.");
    }

    public String getCategory()
    {
        return CATEGORY_GAMEPLAY;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "How fast you absorb experience orbs.",
            describeValue("Default", "vanilla, one orb every tenth of a second."),
            describeValue("Instant", "every orb touching you is absorbed at once.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }
}
//#endif
