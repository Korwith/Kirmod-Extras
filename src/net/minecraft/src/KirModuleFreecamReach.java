//#if MC >= b1.0
package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Freecam Reach: lets Freecam Block Selection select the blocks near the camera too ("Camera"), or every block it sees in
 * the loaded chunks ("Loaded Chunks"), instead of only the ones the player could reach. The integrated server has to accept those clicks: KirReach gives the host its KirReachServer.
 */
public class KirModuleFreecamReach extends KirModule
{
    private static final String[] VALUES = new String[] {"Player", "Camera", "Loaded Chunks"};

    public KirModuleFreecamReach()
    {
        super("freecamReach", "Freecam Reach", "Freecam Reach", 0, "freecamreach", "fcreach");
    }

    public String getCategory()
    {
        return KirModuleIsometric.CATEGORY_CAMERA;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "How far Freecam Block Selection reaches. Does nothing while that is off.",
            describeValue("Player", "only blocks you could reach from where your body stands."),
            describeValue("Camera", "also blocks near the camera, wherever it is. How near is up to Block Reach."),
            describeValue("Loaded Chunks", "any block the camera points at, near or far, in every chunk that is loaded."),
            note("Chests and other screens close by themselves more than 8 blocks away from your body, and items fall where the block was."),
            note("The server checks every click: that the camera is near the block, or that its chunk is loaded and was sent to you."),
            note("Works in singleplayer and on a LAN world you host. Other servers decide the reach themselves, so it stays the player's there.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    /** Takes on and off too, as Freecam's other settings do. */
    public int findValue(String name)
    {
        String var2 = name.trim();
        return var2.equalsIgnoreCase("on") ? 1 : (var2.equalsIgnoreCase("off") ? 0 : super.findValue(name));
    }

    public boolean isAvailable()
    {
        return KirFreecam.isAvailable() && KirReach.isAvailable();
    }

    /** Whether blocks out of the player's reach are to be reached: Freecam Block Selection has to be on for that. */
    public boolean isOn()
    {
        return this.isEnabled() && this.getValue() > 0 && mod_KirmodExtras.FREECAM_SELECT.isOn();
    }

    /** Whether that is any block in the loaded chunks, however far from the camera. */
    public boolean isEverywhere()
    {
        return this.isOn() && this.getValue() == 2;
    }

    public void update(Minecraft mc)
    {
        KirReach.update(mc);
    }

    public void onServerWorldTick(World world)
    {
        KirReach.tickServer(world);
    }
}
//#endif
