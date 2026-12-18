package net.minecraft.src;

/**
 * Freecam (copy for Alpha): unavailable. Alpha always draws the world from the player: there is no renderViewEntity to move. Kept so its key stays in Kirmod.cfg, and so it is listed
 * (grayed out, with the reason) while Kirmod's Show Unsupported Features is on, like the other unavailable modules.
 */
public class KirModuleFreecam extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleFreecam()
    {
        super("freecam", "Freecam", "Freecam", 0, "freecam", "fc");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " always draws the world from the player (there is no camera entity to move), so this is off.");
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
            "Lets the camera fly away from you: through blocks, under the ground, up into the sky."
        };
    }
}
