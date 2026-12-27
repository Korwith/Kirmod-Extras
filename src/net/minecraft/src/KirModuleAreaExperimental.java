package net.minecraft.src;

/**
 * Experimental Area Sizes: lets the Area Planting, Bone Meal, Tilling and Harvesting sliders go up to 100x100 instead of 10x10.
 * Switching it off puts any that is above 10x10 back to 10x10 (also one read from Kirmod.cfg while this is off: see
 * KirModuleAreaUse.findValue). Registered before them, so that its value is read first.
 */
public class KirModuleAreaExperimental extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleAreaExperimental()
    {
        super("areaExperimental", "Experimental Area Sizes", "Big Areas", 0, "areaexperimental");
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_FARMING;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Experimental: lets Area Planting, Area Bone Meal, Area Tilling and Area Harvesting go up to 100x100.",
            describeValue("Off", "up to 10x10. A bigger size goes back to 10x10."),
            describeValue("On", "up to 100x100, done over a few seconds. Holding another item or setting the slider to Off stops it."),
            note("A big harvest drops thousands of items and can slow the game down. On other people's servers their reach limit still applies.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    /** Whether the big sizes are allowed. */
    public boolean isOn()
    {
        return this.enabled && this.getValue() == 1;
    }

    protected void onValueChanged()
    {
        mod_KirmodExtras.AREA_PLANTING.limitSize();
        mod_KirmodExtras.AREA_BONE_MEAL.limitSize();
        mod_KirmodExtras.AREA_TILLING.limitSize();
        mod_KirmodExtras.AREA_HARVESTING.limitSize();
    }
}
