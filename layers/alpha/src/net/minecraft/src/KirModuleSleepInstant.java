package net.minecraft.src;

/**
 * Sleep Instant (copy for Alpha): unavailable. Alpha has no beds.
 */
public class KirModuleSleepInstant extends KirModule
{
    public static final int BUTTON = 0;
    public static final int ALWAYS = 1;
    public static final int OFF = 2;

    private static final String[] VALUES = new String[] {"Button", "Always", "Off"};

    public KirModuleSleepInstant()
    {
        super("sleepInstant", "Sleep Instant", "Sleep Instant", 0, "sleepinstant", "sleep");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no beds (they came with Beta 1.3).");
    }

    public String getCategory()
    {
        return CATEGORY_GAMEPLAY;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Skips the bed animation delay. In singleplayer there is no reason to wait.",
            describeValue("Button", "while in bed, press Space to skip the night immediately."),
            describeValue("Always", "the night is skipped the moment you get into bed."),
            describeValue("Off", "vanilla bed animation delay.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean hasServerPlayerTick()
    {
        return false;
    }
}
