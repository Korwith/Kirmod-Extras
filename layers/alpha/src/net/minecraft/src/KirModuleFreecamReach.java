package net.minecraft.src;

/**
 * Freecam Reach (copy for Alpha): unavailable, as Alpha has no Freecam. Kept so its key stays in Kirmod.cfg, and so it is listed
 * (grayed out, with the reason) while Kirmod's Show Unsupported Features is on, like the other unavailable modules.
 */
public class KirModuleFreecamReach extends KirModule
{
    private static final String[] VALUES = new String[] {"Player", "Camera", "Loaded Chunks"};

    public KirModuleFreecamReach()
    {
        super("freecamReach", "Freecam Reach", "Freecam Reach", 0, "freecamreach", "fcreach");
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

    public String[] getTooltip()
    {
        return new String[] {
            "How far Freecam Block Selection reaches."
        };
    }

    public boolean isOn()
    {
        return false;
    }
}
