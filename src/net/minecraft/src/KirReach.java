package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * What Block Reach and Multi-Directional Reach share: how far the player can reach blocks, for the crosshair on the
 * client and for the integrated server's own check.
 *
 * Vanilla measures the reach from the eyes, 1.62 blocks up: 4.5 blocks (4 before 1.3, 5 in creative) are as many ahead,
 * but less than 3 below the feet. Multi-Directional Reach measures it from the nearest point of the body instead, the
 * line from the feet to the top of the head, so it is the same distance below the feet, above the head and to every side.
 * Straight ahead that changes nothing.
 *
 * Client: mc.playerController is swapped for a KirReachControllers one, whose getBlockReachDistance gives the length of
 * the crosshair's ray (EntityRenderer.getMouseOver) in the direction the player looks. Entities keep vanilla's reach.
 *
 * Server: vanilla's refuses clicks past fixed limits, so the integrated server's host gets a KirReachServer handler,
 * which checks those against these settings from the server's own copy of the player. The client only reaches further
 * once that is there. Before 1.3, and with Integrated Server Off, the clicks act on the world itself and there is no
 * server to ask. On someone else's server, whose limits can't be changed, the reach stays vanilla.
 *
 * Freecam Reach uses the server's half too: there the distance is measured from Freecam's camera (KirFreecam).
 */
public final class KirReach
{
    private static final double EYES = 1.62D;
    private static final double HEIGHT = 1.8D;

    /** What the server allows on top: its player is a little behind the client's, by a tick or two of movement. */
    private static final double SLACK = 1.0D;

    private KirReach()
    {
    }

    /** Whether either setting changes the reach. */
    public static boolean isExtended()
    {
        return mod_KirmodExtras.BLOCK_REACH.getReach() > 0.0D || mod_KirmodExtras.MULTI_REACH.isOn();
    }

    /** Whether the hooks both modules need can be there. */
    static boolean isAvailable()
    {
//#if MC < 1.3
        return KirInteraction.isClientAvailable();
//#else
        return KirInteraction.isClientAvailable() && KirWorldHook.isAvailable() && KirReachServer.isAvailable();
//#endif
    }

    /** Whether the server must take clicks vanilla's refuses: for either setting, or Freecam Reach. */
    private static boolean needsServer()
    {
        return isExtended() || mod_KirmodExtras.FREECAM_REACH.isOn();
    }

    /** Client thread, every frame (each module's update). */
    static void update(Minecraft mc)
    {
        if (needsServer())
        {
            KirWorldHook.installAll(mc);
        }

        if (isExtended())
        {
            KirInteraction.installClient(mc);
            KirReachControllers.install(mc);
        }
    }

    /** Server thread, every tick of each world (each module's onServerWorldTick): gives the host KirReachServer. */
    static void tickServer(World world)
    {
//#if MC >= 1.3
        if (!needsServer())
        {
            return;
        }

        for (int var1 = 0; var1 < world.playerEntities.size(); ++var1)
        {
            Object var2 = world.playerEntities.get(var1);

            if (var2 instanceof EntityPlayerMP && KirInteraction.isHost((EntityPlayerMP)var2))
            {
                KirReachServer.install((EntityPlayerMP)var2);
            }
        }
//#endif
    }

    /** Whether the world this client plays in takes clicks from further away. */
    static boolean worldAllows(Minecraft mc)
    {
//#if MC < 1.3
        return KirExtrasCompat.clicksActOnWorld(mc);
//#else
        return KirExtrasCompat.clicksActOnWorld(mc) || KirInteraction.isOnIntegratedServer(mc) && KirReachServer.isReady();
//#endif
    }

    /** The player's reach in blocks on the client, as the settings and the world they play in have it. */
    static double clientReach(Minecraft mc)
    {
//#if MC < 1.3
        double var1 = KirExtrasCompat.isCreative(mc.thePlayer) ? 5.0D : 4.0D;
//#else
        double var1 = KirExtrasCompat.isCreative(mc.thePlayer) ? 5.0D : 4.5D;
//#endif
        return isExtended() && worldAllows(mc) ? Math.max(var1, mod_KirmodExtras.BLOCK_REACH.getReach()) : var1;
    }

//#if MC >= b1.0
    /** Whether the player can reach the block at x, y, z from where they stand, whichever way they look (Freecam's camera points at it). */
    static boolean bodyReaches(Minecraft mc, int x, int y, int z)
    {
        double var4 = KirCompat.boundingBox(mc.thePlayer).minY;
        boolean var6 = mod_KirmodExtras.MULTI_REACH.isOn() && worldAllows(mc);
        return isWithin(mc.thePlayer.posX, var6 ? var4 : var4 + EYES, var6 ? var4 + HEIGHT : var4 + EYES, mc.thePlayer.posZ, clientReach(mc), x, y, z);
    }

//#endif
    /** The length of the crosshair's ray from the eyes; vanilla is what the game's own controller says. */
    static float rayLength(Minecraft mc, float vanilla)
    {
        if (!isExtended() || mc.thePlayer == null || !worldAllows(mc))
        {
            return vanilla;
        }

        double var2 = Math.max((double)vanilla, mod_KirmodExtras.BLOCK_REACH.getReach());
        return (float)(mod_KirmodExtras.MULTI_REACH.isOn() ? rayLengthFromBody(var2, (double)mc.thePlayer.rotationPitch) : var2);
    }

    /**
     * How far a ray from the eyes at pitch (degrees, 90 is straight down) goes until it is reach blocks away from the
     * body's line: where it leaves a cylinder around it, or, past the feet or the head, the ball around that end.
     */
    static double rayLengthFromBody(double reach, double pitch)
    {
        double var4 = Math.abs(Math.sin(Math.toRadians(pitch)));
        double var6 = Math.cos(Math.toRadians(pitch));
        double var8 = pitch > 0.0D ? EYES : HEIGHT - EYES;

        if (reach * var4 <= var8 * var6)
        {
            return reach / var6;
        }

        return var8 * var4 + Math.sqrt(var8 * var8 * var4 * var4 + reach * reach - var8 * var8);
    }

    /**
     * Whether a player whose feet are at px, py, pz may reach the block at x, y, z: the distance from the eyes, or from the
     * body's line with Multi-Directional Reach, to the nearest point of the block. vanilla is the game mode's own reach.
     */
    static boolean allows(double px, double py, double pz, double vanilla, int x, int y, int z)
    {
        boolean var12 = mod_KirmodExtras.MULTI_REACH.isOn();
        double var13 = Math.max(vanilla, mod_KirmodExtras.BLOCK_REACH.getReach()) + SLACK;
        return isWithin(px, var12 ? py : py + EYES, var12 ? py + HEIGHT : py + EYES, pz, var13, x, y, z);
    }

    /** Whether the nearest point of the block at x, y, z is within reach of the upright line at px, pz from low to high. */
    static boolean isWithin(double px, double low, double high, double pz, double reach, int x, int y, int z)
    {
        double var14 = gap(px, px, (double)x);
        double var16 = gap(low, high, (double)y);
        double var18 = gap(pz, pz, (double)z);
        return var14 * var14 + var16 * var16 + var18 * var18 <= reach * reach;
    }

    /** The distance between low to high and the block from block to block + 1, on one axis. */
    private static double gap(double low, double high, double block)
    {
        return Math.max(0.0D, Math.max(block - high, low - (block + 1.0D)));
    }

    /** Whether the host may click the block at x, y, z on the server only because of these settings. */
    static boolean allowsHost(EntityPlayer player, int x, int y, int z)
    {
//#if MC < 1.3
        // The clicks act on the world itself: what the crosshair reached is right.
        return needsServer();
//#else
        return needsServer() && KirInteraction.isHost(player) && (isExtended() && allows(player.posX, KirCompat.boundingBox(player).minY, player.posZ, vanillaReach(player), x, y, z) || KirFreecam.reaches(player, x, y, z));
//#endif
    }
//#if MC >= 1.3

    private static double vanillaReach(EntityPlayer player)
    {
        return KirExtrasCompat.isCreative(player) ? 5.0D : 4.5D;
    }

    /** The host's reach in blocks on the server, without any slack. */
    static double hostReach(EntityPlayer player)
    {
        return Math.max(vanillaReach(player), mod_KirmodExtras.BLOCK_REACH.getReach());
    }
//#endif
}
