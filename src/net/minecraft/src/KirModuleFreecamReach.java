//#if MC >= b1.0
package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Freecam Reach: "On" lets Freecam Block Selection select the blocks near the camera too, instead of only the ones the
 * player could reach. The integrated server has to accept those clicks: KirReach gives the host its KirReachServer.
 */
public class KirModuleFreecamReach extends KirModule
{
    private static final String[] VALUES = new String[] {"Player", "Camera"};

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
            note("Chests and other screens close by themselves more than 8 blocks away from your body, and items fall where the block was."),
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

    /** Whether blocks near the camera are to be reached: Freecam Block Selection has to be on for that. */
    public boolean isOn()
    {
        return this.isEnabled() && this.getValue() == 1 && mod_KirmodExtras.FREECAM_SELECT.isOn();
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
