//#if MC >= 1.3
package net.minecraft.src;

import java.lang.reflect.Field;
//#if MC < 1.7
import java.util.List;
//#endif
import net.minecraft.server.MinecraftServer;

/**
 * The integrated server's side of Block Reach and Multi-Directional Reach (see KirReach).
 *
 * Vanilla's packet handler refuses digging further than 6 blocks from the player and right-clicks further than 8 (6 with
 * Forge). The host's is swapped for this subclass, which does the clicks past that itself, as vanilla does the ones
 * within, if the server's own copy of the player can reach the block with the host's settings (KirReach.allowsHost).
 * Everything else, a click that is too far included, is vanilla's to handle. Other LAN players keep vanilla's handler.
 */
//#if MC < 1.7
public class KirReachServer extends NetServerHandler
//#else
public class KirReachServer extends NetHandlerPlayServer
//#endif
{
    /** Up to this far (squared) vanilla's handler, and Forge's, take a click themselves. */
    private static final double VANILLA_SQ = 36.0D;

    /** False from a teleport until the client has confirmed it; right-clicks are ignored meanwhile. */
//#if MC < 1.4
    private static final Field fieldHasMoved = KirExtrasUtil.findField(NetServerHandler.class, "field_72587_r");
//#elif MC < 1.7
    private static final Field fieldHasMoved = KirExtrasUtil.findField(NetServerHandler.class, "hasMoved");
//#else
    private static final Field fieldHasMoved = KirExtrasUtil.findField(NetHandlerPlayServer.class, "hasMoved");
//#endif
//#if MC < 1.7
    /** The handlers the server ticks (from 1.7 it goes through the connections instead). */
    private static final Field fieldConnections = KirExtrasUtil.findField(NetworkListenThread.class, "connections");
//#endif

    private static volatile boolean failed = false;

    /** Whether the host has this handler; written by the server thread, read by the client's. */
    private static volatile boolean ready = false;

//#if MC < 1.4
    private KirReachServer(NetServerHandler parent, EntityPlayerMP player)
    {
        super(MinecraftServer.getServer(), parent.theNetworkManager, player);
//#elif MC < 1.7
    private KirReachServer(NetServerHandler parent, EntityPlayerMP player)
    {
        super(MinecraftServer.getServer(), parent.netManager, player);
//#else
    private KirReachServer(NetHandlerPlayServer parent, EntityPlayerMP player)
    {
        super(MinecraftServer.getServer(), parent.netManager, player);
//#endif
    }

    static boolean isAvailable()
    {
//#if MC < 1.7
        return !failed && fieldHasMoved != null && fieldConnections != null;
//#else
        return !failed && fieldHasMoved != null;
//#endif
    }

    static boolean isReady()
    {
        return ready;
    }

    /** Gives the host this handler, if vanilla's is still there. Server thread, every tick. */
    static void install(EntityPlayerMP player)
    {
//#if MC < 1.7
        NetServerHandler var1 = KirCompat.netHandler(player);
//#else
        NetHandlerPlayServer var1 = KirCompat.netHandler(player);
//#endif

        if (var1 instanceof KirReachServer)
        {
            ready = true;
            return;
        }

        ready = false;

        if (var1 == null || !isAvailable())
        {
            return;
        }

//#if MC < 1.7
        if (var1.getClass() != NetServerHandler.class)
//#else
        if (var1.getClass() != NetHandlerPlayServer.class)
//#endif
        {
            failed = true;
            KirUtil.log("The server's packet handler is already changed by another mod (" + var1.getClass().getName() + "), Block Reach and Multi-Directional Reach are unavailable", (Throwable)null);
            return;
        }

        try
        {
//#if MC < 1.7
            List var2 = (List)fieldConnections.get(MinecraftServer.getServer().getNetworkThread());
            int var3 = var2.indexOf(var1);

            if (var3 < 0)
            {
                // Not ticked yet, or gone: nothing to stand in for.
                return;
            }

//#endif
            // Its constructor makes it the connection's and the player's handler.
            KirReachServer var4 = new KirReachServer(var1, player);
            KirUtil.copyFields(var1, var4);
//#if MC < 1.7
            var2.set(var3, var4);
//#endif
            ready = true;
        }
        catch (Exception var5)
        {
            failed = true;
            KirUtil.log("Could not change the server's block reach", var5);
        }
    }

    private EntityPlayerMP player()
    {
//#if MC < 1.4
        return this.getPlayer();
//#else
        return this.playerEntity;
//#endif
    }

    /** Whether a click on the block is past what vanilla takes (from fromFeet above the feet), but the settings allow it. */
    private boolean isOurs(int x, int y, int z, double fromFeet)
    {
        EntityPlayerMP var6 = this.player();
        double var7 = var6.posX - ((double)x + 0.5D);
        double var9 = var6.posY + fromFeet - ((double)y + 0.5D);
        double var11 = var6.posZ - ((double)z + 0.5D);
        return var7 * var7 + var9 * var9 + var11 * var11 >= VANILLA_SQ && KirReach.allowsHost(var6, x, y, z);
    }

    private static int buildLimit()
    {
        return MinecraftServer.getServer().getBuildLimit();
    }

    /* ------------------------------------------------------------------ Digging */

//#if MC < 1.7
    public void handleBlockDig(Packet14BlockDig par1)
    {
        if (!this.dig(par1.status, par1.xPosition, par1.yPosition, par1.zPosition, par1.face))
        {
            super.handleBlockDig(par1);
        }
    }
//#elif MC < 1.8
    public void processPlayerDigging(C07PacketPlayerDigging par1)
    {
        if (!this.dig(par1.func_149506_g(), par1.func_149505_c(), par1.func_149503_d(), par1.func_149502_e(), par1.func_149501_f()))
        {
            super.processPlayerDigging(par1);
        }
    }
//#else
    public void processPlayerDigging(C07PacketPlayerDigging par1)
    {
        // On the connection's thread this queues the packet for the server's, and throws.
        PacketThreadUtil.checkThreadAndEnqueue(par1, this, this.playerEntity.getServerForPlayer());
        C07PacketPlayerDigging.Action var2 = par1.getStatus();
        int var3 = var2 == C07PacketPlayerDigging.Action.START_DESTROY_BLOCK ? 0 : (var2 == C07PacketPlayerDigging.Action.ABORT_DESTROY_BLOCK ? 1 : (var2 == C07PacketPlayerDigging.Action.STOP_DESTROY_BLOCK ? 2 : -1));

        if (var3 < 0 || !this.dig(var3, par1.getPosition().getX(), par1.getPosition().getY(), par1.getPosition().getZ(), par1.getFacing().getIndex()))
        {
            super.processPlayerDigging(par1);
        }
    }
//#endif

    /** Does what vanilla's handler does with a dig it accepts, if it is one only the settings allow; status 0 starts, 1 stops, 2 is dug through. */
    private boolean dig(int status, int x, int y, int z, int side)
    {
//#if MC < 1.4
        // Vanilla has no limit for stopping here.
        if (status != 0 && status != 2 || y >= buildLimit() || !this.isOurs(x, y, z, 1.5D))
//#else
        if (status < 0 || status > 2 || y >= buildLimit() || !this.isOurs(x, y, z, 1.5D))
//#endif
        {
            return false;
        }

        ItemInWorldManager var6 = this.player().theItemInWorldManager;
        World var7 = this.player().worldObj;
//#if MC >= 1.8
        BlockPos var8 = new BlockPos(x, y, z);

        if (status == 0 && !var7.getWorldBorder().contains(var8))
        {
            this.sendBlock(var7, x, y, z);
            return true;
        }

//#endif

        if (status == 0)
        {
//#if MC < 1.8
            var6.onBlockClicked(x, y, z, side);
//#else
            var6.onBlockClicked(var8, EnumFacing.getFront(side));
//#endif
            return true;
        }

        if (status == 2)
        {
//#if MC < 1.8
            var6.uncheckedTryHarvestBlock(x, y, z);
//#else
            var6.blockRemoving(var8);
//#endif
        }
//#if MC >= 1.4
        else
        {
//#if MC < 1.8
            var6.cancelDestroyingBlock(x, y, z);
//#else
            var6.cancelDestroyingBlock();
//#endif
        }
//#endif

        if (KirCompat.blockIdAt(var7, x, y, z) != 0)
        {
            this.sendBlock(var7, x, y, z);
        }

        return true;
    }

    /** Sends the player the block as it is on the server. */
    private void sendBlock(World world, int x, int y, int z)
    {
//#if MC < 1.7
        this.sendPacketToPlayer(new Packet53BlockChange(x, y, z, world));
//#elif MC < 1.8
        this.sendPacket(new S23PacketBlockChange(x, y, z, world));
//#else
        this.sendPacket(new S23PacketBlockChange(world, new BlockPos(x, y, z)));
//#endif
    }

    /* ------------------------------------------------------------------ Right-clicks */

//#if MC < 1.7
    public void handlePlace(Packet15Place par1)
    {
        boolean var2 = this.place(par1.getXPosition(), par1.getYPosition(), par1.getZPosition(), par1.getDirection(), par1.getXOffset(), par1.getYOffset(), par1.getZOffset());

        try
        {
            super.handlePlace(par1);
        }
        finally
        {
            this.placed(var2);
        }
    }
//#elif MC < 1.8
    public void processPlayerBlockPlacement(C08PacketPlayerBlockPlacement par1)
    {
        boolean var2 = this.place(par1.func_149576_c(), par1.func_149571_d(), par1.func_149570_e(), par1.func_149568_f(), par1.func_149573_h(), par1.func_149569_i(), par1.func_149575_j());

        try
        {
            super.processPlayerBlockPlacement(par1);
        }
        finally
        {
            this.placed(var2);
        }
    }
//#else
    public void processPlayerBlockPlacement(C08PacketPlayerBlockPlacement par1)
    {
        PacketThreadUtil.checkThreadAndEnqueue(par1, this, this.playerEntity.getServerForPlayer());
        boolean var2 = this.place(par1.getPosition().getX(), par1.getPosition().getY(), par1.getPosition().getZ(), par1.getPlacedBlockDirection(), par1.getPlacedBlockOffsetX(), par1.getPlacedBlockOffsetY(), par1.getPlacedBlockOffsetZ());

        try
        {
            super.processPlayerBlockPlacement(par1);
        }
        finally
        {
            this.placed(var2);
        }
    }
//#endif

    /**
     * Does the click on the block if it is one only the settings allow. Vanilla's handler must still run after it, for the
     * rest (sending the client the blocks and the stack as they are now), without clicking too: hasMoved is false until
     * placed() is called. Returns whether it did.
     */
    private boolean place(int x, int y, int z, int side, float hitX, float hitY, float hitZ)
    {
        // 255 is using the held item without a block; at the build limit vanilla refuses with a message.
        if (side < 0 || side > 5 || y >= buildLimit() - (side == 1 ? 1 : 0) || !this.isOurs(x, y, z, 0.0D))
        {
            return false;
        }

        EntityPlayerMP var8 = this.player();

        // While the client has yet to confirm where the server put the player, clicks from the player don't count. Those
        // from Freecam's camera do: where the body is doesn't matter to them (it may be pushed about, or falling).
        if (!this.hasMoved() && !KirFreecam.reaches(var8, x, y, z))
        {
            return false;
        }

        ItemStack var9 = var8.inventory.getCurrentItem();
//#if MC < 1.8
        var8.theItemInWorldManager.activateBlockOrUseItem(var8, var8.worldObj, var9, x, y, z, side, hitX, hitY, hitZ);
//#else
        BlockPos var10 = new BlockPos(x, y, z);

        if (var8.worldObj.getWorldBorder().contains(var10))
        {
            var8.theItemInWorldManager.activateBlockOrUseItem(var8, var8.worldObj, var9, var10, EnumFacing.getFront(side), hitX, hitY, hitZ);
        }

//#endif
        // The click may have moved the player (a bed, another mod's block), which waits for the client itself, or it was
        // waiting already: vanilla's handler won't click then.
        if (!this.hasMoved())
        {
            return false;
        }

        this.setHasMoved(false);
        return true;
    }

    private void placed(boolean ours)
    {
        if (ours)
        {
            this.setHasMoved(true);
        }
    }

    private boolean hasMoved()
    {
        try
        {
            return fieldHasMoved.getBoolean(this);
        }
        catch (IllegalAccessException var2)
        {
            return false;
        }
    }

    private void setHasMoved(boolean moved)
    {
        try
        {
            fieldHasMoved.setBoolean(this, moved);
        }
        catch (IllegalAccessException var3)
        {
            ;
        }
    }
}
//#endif
