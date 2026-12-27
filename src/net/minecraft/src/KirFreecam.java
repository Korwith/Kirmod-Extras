//#if MC >= b1.0
package net.minecraft.src;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
//#if MC >= 1.3
import net.minecraft.server.MinecraftServer;
//#endif

/**
 * What Extras adds to Freecam's camera (Kirmod's KirCamera): Freecam Block Selection, Freecam Reach and, from 1.3, the
 * camera's place for Freecam Chunk Loading (KirFreecamChunks).
 *
 * KirCamera's camera never points at a block. Once Freecam has started it is swapped for a KirFreecamCamera, which gives
 * the game (EntityRenderer.getMouseOver) the block it looks at. The game then outlines that block and clicks it with the
 * player, as it does with any block under the crosshair.
 *
 * Which blocks: the ones the player could reach from where they stand (KirReach, Block Reach included), and with Freecam
 * Reach also the ones as close to the camera as the player's reach, or any the camera sees in a loaded chunk. The
 * integrated server refuses those, so KirReachServer asks reaches() here, which checks against the camera's place as the
 * client last noted it, or that the block's chunk is one the server has loaded and sent to the host.
 */
final class KirFreecam
{
    /** KirCamera's own camera; swapped for a KirFreecamCamera. */
    private static final Field fieldCamera = KirUtil.findField(KirCamera.class, "freecam");

    private static boolean failed = false;

    /** Where the camera is, or null while Freecam is off. Written by the client thread, read by the server's. */
    private static volatile Spot spot;

    /** Where it last was, and when Freecam went off: clicks made just before that are still on their way. */
    private static volatile Spot lastSpot;
    private static volatile long endTime;

    /** How long after Freecam went off its clicks still count, in ms. */
    private static final long GRACE = 1000L;

    /** What the server allows on top of the reach: the camera flies up to 30 blocks a second, and clicks arrive a tick or two late. */
    private static final double SLACK = 4.0D;

    /** Loaded Chunks: how far the camera's crosshair goes at most, the longest render distance (32 chunks). */
    private static final double MAX_DISTANCE = 512.0D;

    /** The crosshair's ray is followed this far at a time: up to where chunks are loaded, and vanilla gives up on a ray after 200 blocks. */
    private static final double RAY_STEP = 8.0D;

    /** One place of the camera (its eyes). */
    static final class Spot
    {
        final double x;
        final double y;
        final double z;
        final int dimension;
//#if MC >= 1.3
        final MinecraftServer server;
//#endif

        Spot(Minecraft mc, Entity camera)
        {
            this.x = camera.posX;
            this.y = eyeHeight(camera);
            this.z = camera.posZ;
            this.dimension = mc.thePlayer.dimension;
//#if MC >= 1.3
            this.server = mc.getIntegratedServer();
//#endif
        }
    }

    private KirFreecam()
    {
    }

    /** Client thread, every frame, after Freecam has been started or stopped. */
    static void update(Minecraft mc)
    {
        if (!KirCamera.isFreecamOn() || mc.thePlayer == null)
        {
            if (spot != null)
            {
                lastSpot = spot;
                endTime = System.currentTimeMillis();
                spot = null;
            }

            return;
        }

        Entity var1 = camera(mc);

        if (var1 != null)
        {
            spot = new Spot(mc, var1);
        }
    }

    /** Freecam's camera, swapped for a KirFreecamCamera the first time; null if it can't be reached. */
    private static Entity camera(Minecraft mc)
    {
        if (failed || fieldCamera == null)
        {
            return null;
        }

        try
        {
            KirCamera.Camera var1 = (KirCamera.Camera)fieldCamera.get((Object)null);

            // An isometric screenshot may have the view for now: it gives it back to the camera it took it from.
            if (var1 != null && !(var1 instanceof KirFreecamCamera) && KirCompat.viewEntity(mc) == var1)
            {
                KirFreecamCamera var2 = new KirFreecamCamera(mc);
                var2.moveTo(var1.posX, var1.posY, var1.posZ, var1.rotationYaw, var1.rotationPitch);
                var2.playerYaw = var1.playerYaw;
                var2.playerPitch = var1.playerPitch;
                fieldCamera.set((Object)null, var2);
                KirCompat.setViewEntity(mc, var2);
                return var2;
            }

            return var1;
        }
        catch (Exception var3)
        {
            failed = true;
            KirUtil.log("Could not change Freecam's camera, it can't select blocks or load chunks", var3);
            return null;
        }
    }

    static boolean isAvailable()
    {
        return !failed && fieldCamera != null;
    }

    static Spot getSpot()
    {
        return spot;
    }

    /** The height of the camera's eyes: before 1.8 the position of the client's own player is its eyes. */
    static double eyeHeight(Entity camera)
    {
//#if MC < 1.8
        return camera.posY;
//#else
        return camera.posY + (double)camera.getEyeHeight();
//#endif
    }

    /* ------------------------------------------------------------------ Selecting (client) */

    /** The block the camera looks at, if the settings let the player click it, or null. */
    static MovingObjectPosition select(Minecraft mc, Entity camera)
    {
        if (!mod_KirmodExtras.FREECAM_SELECT.isOn() || mc.thePlayer == null || mc.theWorld == null)
        {
            return null;
        }

        double var2 = camera.posX;
        double var4 = eyeHeight(camera);
        double var6 = camera.posZ;
        double var8 = Math.toRadians((double)camera.rotationYaw);
        double var10 = Math.toRadians((double)camera.rotationPitch);
        double var12 = -Math.sin(var8) * Math.cos(var10);
        double var14 = -Math.sin(var10);
        double var16 = Math.cos(var8) * Math.cos(var10);
        double var18 = KirReach.clientReach(mc);
        double var20 = mod_KirmodExtras.FREECAM_REACH.isOn() && KirReach.worldAllows(mc) ? var18 : 0.0D;
        boolean var41 = var20 > 0.0D && mod_KirmodExtras.FREECAM_REACH.isEverywhere();

        // As far as the furthest block the player could reach from where they stand.
        double var22 = var2 - mc.thePlayer.posX;
        double var24 = var4 - mc.thePlayer.posY;
        double var26 = var6 - mc.thePlayer.posZ;
        double var28 = Math.sqrt(var22 * var22 + var24 * var24 + var26 * var26) + var18 + 3.0D;

        if (var41)
        {
            var28 = MAX_DISTANCE;
        }

        // The camera flies through blocks and sees out of the ones it is in, so they are not in the way.
        double var30 = 0.0D;

        while (var30 < var28 && KirExtrasCompat.isNormalCube(mc.theWorld, MathHelper.floor_double(var2 + var12 * var30), MathHelper.floor_double(var4 + var14 * var30), MathHelper.floor_double(var6 + var16 * var30)))
        {
            var30 += 0.1D;
        }

        if (var30 >= var28)
        {
            return null;
        }

        MovingObjectPosition var34 = null;

        while (var34 == null && var30 < var28)
        {
            double var42 = Math.min(var28, var30 + RAY_STEP);
            Vec3 var32 = KirCompat.vec3(mc.theWorld, var2 + var12 * var30, var4 + var14 * var30, var6 + var16 * var30);
            Vec3 var33 = KirCompat.vec3(mc.theWorld, var2 + var12 * var42, var4 + var14 * var42, var6 + var16 * var42);

            // Before 1.3 looking into a chunk that isn't there would generate it. Above and below the world there is nothing to hit.
            if (!isLoaded(mc.theWorld, var2 + var12 * var30, var6 + var16 * var30) || !isLoaded(mc.theWorld, var2 + var12 * var42, var6 + var16 * var42) || var14 >= 0.0D && var4 + var14 * var30 > 256.0D || var14 <= 0.0D && var4 + var14 * var30 < 0.0D)
            {
                return null;
            }

            var34 = KirExtrasCompat.rayTrace(mc.theWorld, var32, var33);
            var30 = var42;
        }

        if (var34 == null || var41)
        {
            return var34;
        }

        double var35 = var34.hitVec.xCoord - var2;
        double var37 = var34.hitVec.yCoord - var4;
        double var39 = var34.hitVec.zCoord - var6;

        if (var20 > 0.0D && var35 * var35 + var37 * var37 + var39 * var39 <= var20 * var20)
        {
            return var34;
        }

//#if MC < 1.8
        return KirReach.bodyReaches(mc, var34.blockX, var34.blockY, var34.blockZ) ? var34 : null;
//#else
        return KirReach.bodyReaches(mc, var34.getBlockPos().getX(), var34.getBlockPos().getY(), var34.getBlockPos().getZ()) ? var34 : null;
//#endif
    }

    private static boolean isLoaded(World world, double x, double z)
    {
        return KirExtrasCompat.blockExists(world, MathHelper.floor_double(x), 64, MathHelper.floor_double(z));
    }

//#if MC >= 1.3
    /* ------------------------------------------------------------------ Reaching (server) */

    /** Whether the host may click the block at x, y, z with Freecam's camera, from where the server has it. Server thread. */
    static boolean reaches(EntityPlayer player, int x, int y, int z)
    {
        if (!mod_KirmodExtras.FREECAM_REACH.isOn())
        {
            return false;
        }

        Spot var4 = spot;

        if (var4 == null && System.currentTimeMillis() - endTime < GRACE)
        {
            var4 = lastSpot;
        }

        if (var4 == null || var4.server != MinecraftServer.getServer() || var4.dimension != player.dimension)
        {
            return false;
        }

        if (mod_KirmodExtras.FREECAM_REACH.isEverywhere())
        {
            // The server's own record: the chunk is loaded, and the host has been sent it.
            return player instanceof EntityPlayerMP && player.worldObj instanceof WorldServer && ((WorldServer)player.worldObj).getPlayerManager().isPlayerWatchingChunk((EntityPlayerMP)player, x >> 4, z >> 4);
        }

        return KirReach.isWithin(var4.x, var4.y, var4.y, var4.z, KirReach.hostReach(player) + SLACK, x, y, z);
    }
//#endif
}
//#endif
