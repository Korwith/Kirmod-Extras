package net.minecraft.src;

/**
 * Tripwire Transmutation (copy for 1.8.8 and 1.8.9): unavailable. The bug of snapshots 12w22a to 12w26a was a tripwire
 * hook writing a string's data value (4 to 7) into the block next to it. 1.8 stores blocks as block states, and its
 * tripwire hooks were rewritten for them: they only ever change tripwire, so there is no data value left for the bug to
 * write. Kept so its key stays in Kirmod.cfg; listed, grayed out, while Kirmod's Show Unsupported Features is on.
 */
public class KirModuleTripwireTransmutation extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleTripwireTransmutation()
    {
        super("tripwireTransmutation", "Tripwire Transmutation", "Tripwire Bug", 0, "tripwirebug", "transmutation");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " stores blocks as block states and its tripwire hooks only ever change tripwire (since 1.8), so the snapshots' data-value bug can't happen.");
    }

    public String getCategory()
    {
        return CATEGORY_WORLD;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Brings back the tripwire hook transmutation bug of snapshots 12w22a to 12w26a, which set the block between two tripwire hooks to data value 4-7.",
            describeValue("Off", "tripwires work as in vanilla."),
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
