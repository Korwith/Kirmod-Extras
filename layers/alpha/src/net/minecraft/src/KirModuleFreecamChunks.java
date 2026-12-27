package net.minecraft.src;

/**
 * Freecam Chunk Loading (copy for Alpha): unavailable, as Alpha has no Freecam. Kept so its key stays in Kirmod.cfg, and so it is listed
 * (grayed out, with the reason) while Kirmod's Show Unsupported Features is on, like the other unavailable modules.
 */
public class KirModuleFreecamChunks extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleFreecamChunks()
    {
        super("freecamChunks", "Freecam Chunk Loading", "Freecam Chunks", 0, "freecamchunks", "fcchunks");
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
            "Loads the world around the Freecam camera, wherever it flies."
        };
    }

    public boolean isOn()
    {
        return false;
    }
}
