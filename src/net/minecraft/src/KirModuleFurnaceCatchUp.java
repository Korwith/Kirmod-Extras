package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Furnace Catch-Up: furnaces in chunks that were unloaded smelt, when the chunk loads again, as much as they would
 * have smelted if it had stayed loaded: fuel burns, items smelt, and a furnace out of fuel or of things to smelt goes
 * out, as in vanilla.
 *
 * It shares Crop Catch-Up's chunk loader (KirCatchUpChunkLoader), which notes the world time each chunk was saved at;
 * KirModuleCropCatchUp drives both (its world tick, or this one's while Crop Catch-Up is switched off with its
 * "enabled" switch). Furnaces catch up on the first world tick after their chunk loads, for the time from when they
 * last ran to when the chunk loaded, without waiting for the neighbouring chunks (vanilla runs every loaded chunk's
 * tile entities); KirFurnaceCatchUp runs them. It uses the in-game time, so time only counts while the world is open (Offline
 * Catch-Up adds the time it was closed).
 * Before 1.3 a singleplayer world is the client's own, and this works there; from 1.3 on the integrated server
 * (singleplayer, a LAN world you host).
 */
public class KirModuleFurnaceCatchUp extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleFurnaceCatchUp()
    {
        super("furnaceCatchUp", "Furnace Catch-Up", "Furnace Catch-Up", 0, "furnacecatchup");
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_CATCH_UP;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Whether furnaces in chunks you were away from keep smelting for the time you were away. In vanilla, furnaces only smelt while their chunk is loaded.",
            describeValue("Off", "vanilla."),
            describeValue("On", "when a chunk loads again, its furnaces burn their fuel and smelt what they hold as if you had stayed nearby, so you come back to finished smelting."),
//#if MC < 1.3
            note("Uses the in-game time saved in each chunk, so it counts only while the world is open, unless Offline Catch-Up is on. Works in singleplayer."),
//#elif MC < 1.5
            note("Uses the in-game time saved in each chunk, so it counts only while the world is open, unless Offline Catch-Up is on. Works in singleplayer and on a LAN world you host."),
//#else
            note("Uses the in-game time saved in each chunk, so it counts only while the world is open, unless Offline Catch-Up is on. Hoppers don't catch up: a furnace smelts what was in it when you left. Works in singleplayer and on a LAN world you host."),
//#endif
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
        return mod_KirmodExtras.CROP_CATCH_UP.isAvailable();
    }

    /** Whether furnaces catch up now. */
    public boolean isOn()
    {
        return this.isEnabled() && this.getValue() == 1 && this.isAvailable();
    }

    public void update(Minecraft mc)
    {
        if (this.getValue() == 1)
        {
            KirWorldHook.installAll(mc);
        }
    }

    /** Called on the server thread with each world tick; Crop Catch-Up does the work if it is switched on at all. */
    public void onServerWorldTick(World world)
    {
        if (!mod_KirmodExtras.CROP_CATCH_UP.isEnabled() && this.isAvailable())
        {
            mod_KirmodExtras.CROP_CATCH_UP.tickCatchUp(world);
        }
    }
}
