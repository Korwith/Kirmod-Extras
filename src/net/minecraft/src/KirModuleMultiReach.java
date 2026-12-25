package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Multi-Directional Reach: "On" measures the block reach from the whole body instead of from the eyes, so it goes as far
 * below the feet as ahead. KirReach does the work, on the client and on the integrated server.
 */
public class KirModuleMultiReach extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleMultiReach()
    {
        super("multiReach", "Multi-Directional Reach", "Multi Reach", 0, "multireach");
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Lets you reach blocks as far below and above you as in front of you.",
            describeValue("Off", "vanilla, the reach is measured from your eyes, so it ends less than 3 blocks below your feet."),
            describeValue("On", "the reach is measured from your whole body: the same distance down from your feet, up from your head and to every side. Looking straight ahead it doesn't change."),
            note("How far that is, is up to Block Reach."),
            note("Works in singleplayer, where the server checks the distance too, and on a LAN world you host. Other servers decide the reach themselves, so it stays vanilla there.")
        };
    }

    public boolean isOn()
    {
        return this.isEnabled() && this.getValue() == 1;
    }

    public String getCategory()
    {
        return CATEGORY_GAMEPLAY;
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
        return KirReach.isAvailable();
    }

    public void update(Minecraft mc)
    {
        KirReach.update(mc);
    }

    /** Gives the host player Kirmod's server-side hooks, where the server's own check is changed (KirReachServer). */
    public boolean hasServerPlayerTick()
    {
        return this.getValue() > 0;
    }

    public void onServerPlayerTick(EntityPlayer player)
    {
        KirReach.tickServer(player);
    }
}
