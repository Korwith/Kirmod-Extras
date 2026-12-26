package net.minecraft.src;

/**
 * XP Limit (copy for Beta 1.7.3 and Alpha): unavailable. Experience came with Beta 1.8. Its values are the real module's, so its key stays in Kirmod.cfg.
 */
public class KirModuleXpLimit extends KirModule
{
    public static final int MAX_LEVEL = 100;

    private static final String[] VALUES = new String[MAX_LEVEL + 1];

    static
    {
        VALUES[0] = "Off";

        for (int var0 = 1; var0 < VALUES.length; ++var0)
        {
            VALUES[var0] = String.valueOf(var0);
        }
    }

    public KirModuleXpLimit()
    {
        super("xpLimit", "XP Limit", "XP Limit", 0, "xplimit", "xpcap");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no experience (it came with Beta 1.8), so this is off.");
    }

    public boolean isSlider()
    {
        return true;
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_XP;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Stops you absorbing experience orbs once you reach a level.",
            describeValue("Off", "vanilla, no limit."),
            describeValue("1 to " + MAX_LEVEL, "at that level or above, orbs are left alone until you spend levels.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }
}
