//#if MC >= b1.0
package net.minecraft.src;

/**
 * Tripwire Transmutation (copy for the versions before 1.3): unavailable. Tripwire hooks and string came with
 * Minecraft 1.3 (the bug is from its snapshots 12w22a to 12w26a). Kept so its key stays in Kirmod.cfg.
 */
public class KirModuleTripwireTransmutation extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleTripwireTransmutation()
    {
        super("tripwireTransmutation", "Tripwire Transmutation", "Tripwire Bug", 0, "tripwirebug", "transmutation");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no tripwire (it came with 1.3), so this is off.");
    }

    public String getCategory()
    {
        return CATEGORY_WORLD;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Brings back the tripwire hook transmutation bug of snapshots 12w22a to 12w26a, which set the block between two tripwire hooks to data value 4-7.",
            describeValue("Off", "tripwires work as in 1.3.2."),
            describeValue("On", "the snapshots' bug.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isOn()
    {
        return false;
    }
}
//#endif
