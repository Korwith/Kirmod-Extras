package net.minecraft.src;

/**
 * Freecam Chunk Loading (copy for the versions before 1.3): unavailable, as there is nothing to do. Before the integrated
 * server the world is the client's own, and drawing a chunk that isn't there loads or generates it (ChunkCache,
 * World.getChunkFromChunkCoords), so Freecam's camera already does wherever it flies. Kept so its key stays in Kirmod.cfg, and so it is listed
 * (grayed out, with the reason) while Kirmod's Show Unsupported Features is on, like the other unavailable modules.
 */
public class KirModuleFreecamChunks extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleFreecamChunks()
    {
        super("freecamChunks", "Freecam Chunk Loading", "Freecam Chunks", 0, "freecamchunks", "fcchunks");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " already loads and generates the world wherever the Freecam camera flies in singleplayer, so this has nothing to do.");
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
