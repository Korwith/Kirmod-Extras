package net.minecraft.src;

/**
 * Freecam Speed (copy for Alpha): unavailable. It only sets Freecam's speed, and Alpha has no Freecam. Kept so its key stays in Kirmod.cfg, and so it is listed
 * (grayed out, with the reason) while Kirmod's Show Unsupported Features is on, like the other unavailable modules.
 */
public class KirModuleFreecamSpeed extends KirModule
{
    public static final int MIN_SPEED = 1;
    public static final int MAX_SPEED = 30;
    public static final int DEFAULT_SPEED = 10;
    private static final String[] VALUES = new String[MAX_SPEED - MIN_SPEED + 1];

    static
    {
        for (int var0 = 0; var0 < VALUES.length; ++var0)
        {
            VALUES[var0] = String.valueOf(MIN_SPEED + var0);
        }
    }

    public KirModuleFreecamSpeed()
    {
        super("freecamSpeed", "Freecam Speed", "Freecam Speed", DEFAULT_SPEED - MIN_SPEED, "freecamspeed", "fcspeed");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no Freecam (it always draws the world from the player), so this is off.");
    }

    public String getCategory()
    {
        return KirModuleIsometric.CATEGORY_CAMERA;
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isSlider()
    {
        return true;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "How fast the Freecam camera flies."
        };
    }
}
