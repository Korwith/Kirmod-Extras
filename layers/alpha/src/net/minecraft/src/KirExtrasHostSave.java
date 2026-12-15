package net.minecraft.src;

/**
 * The host player's saved data, for Alpha (layers/alpha): a stand-in for layers/pre-1.3's KirExtrasHostSave. Alpha's
 * world writes level.dat itself, with no save handler or WorldInfo to wrap, so what the modules add to the player
 * (Sign Item Display's choices) is kept for the session only. Crafting Grid Storage, the other user, is left out on
 * Alpha.
 */
public final class KirExtrasHostSave
{
    private KirExtrasHostSave()
    {
    }

    /** Nothing to wrap in Alpha. */
    public static void install(World world)
    {
    }

    /** What stands for the game being played (KirExtrasCompat.gameSession): the world itself in Alpha. */
    public static Object saveHandler(World world)
    {
        return world;
    }

    /** No saved tag to read back in Alpha. */
    public static NBTTagCompound savedPlayerTag(World world)
    {
        return null;
    }
}
