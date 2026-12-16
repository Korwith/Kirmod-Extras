//#if MC >= b1.0
package net.minecraft.src;

/**
 * Vertical Logs (copy for the versions before 1.3): unavailable. Logs only face the way they are placed from
 * Minecraft 1.3; before that every log stands upright, which is what this module does. Kept so its key stays in
 * Kirmod.cfg.
 */
public class KirModuleVerticalLogs extends KirModule
{
    private static final String[] VALUES = new String[] {"Default", "Sneak", "On"};

    public KirModuleVerticalLogs()
    {
        super("verticalLogs", "Vertical Logs", "Vertical Logs", 0, "verticallogs", "logs");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + "'s logs always stand upright (sideways logs came with 1.3), so this has nothing to do.");
    }

    public String getCategory()
    {
        return CATEGORY_GAMEPLAY;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Places logs standing upright instead of facing the way you look, so you don't have to aim at the ground to build log pillars.",
            describeValue("Default", "vanilla, logs face the way you look."),
            describeValue("Sneak", "logs placed while sneaking are upright."),
            describeValue("On", "logs are always placed upright.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean placesUpright(World world, Entity entity)
    {
        return false;
    }
}
//#endif
