//#if MC >= 1.3
package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;

/**
 * Freecam Chunk Loading's work, on the server thread.
 *
 * The integrated server keeps a square of chunks around each player: PlayerManager has a watcher (PlayerInstance) for
 * each chunk, which loads or generates it, queues it to be sent to the players on its list and unloads it when that list
 * is empty. This puts the host on the lists of the chunks around Freecam's camera as well, a few a tick, nearest first,
 * and takes them off again once the camera is gone. The square around the player is left alone, so their body keeps the
 * ground under it.
 *
 * A chunk can be in both: one inside the player's own square is never taken off here, as vanilla counts on it.
 * Before 1.7 vanilla's manager throws if it adds a player to a list they are on already (the player is pushed towards the
 * camera), and it drops queued chunks outside the square whenever the player moves. Kirmod's KirPlayerManager (OptiFine
 * Render Fix's) does neither, and sends the same as vanilla while that is off, so it is put in first. From 1.7 adding
 * twice is only logged, and the dropped chunks are queued again here.
 * From 1.7 a chunk is only sent once it has been ticked, which vanilla only does near players: tickQueued does it.
 *
 * With Kirmod's Integrated Server Off (before 1.7) there is no player manager: the world is the client's, and
 * KirLocalServer loads the chunks around the player and unloads the rest. There tickLocal loads the camera's, and keeps
 * them from being unloaded (KeepSet).
 */
final class KirFreecamChunks
{
//#if MC < 1.8
    private static final Method methodGetWatcher = KirExtrasUtil.findMethod(PlayerManager.class, "getOrCreateChunkWatcher", new Class[] {Integer.TYPE, Integer.TYPE, Boolean.TYPE});
//#else
    private static final Method methodGetWatcher = KirExtrasUtil.findMethod(PlayerManager.class, "getPlayerInstance", new Class[] {Integer.TYPE, Integer.TYPE, Boolean.TYPE});
//#endif
//#if MC < 1.4
    private static final Field fieldRadius = KirExtrasUtil.findField(PlayerManager.class, "playerViewDistance");
//#else
    private static final Field fieldRadius = KirExtrasUtil.findField(PlayerManager.class, "playerViewRadius");
//#endif
//#if MC < 1.7
    private static final Field fieldUnloading = KirExtrasUtil.findField(ChunkProviderServer.class, "chunksToUnload");
//#else
    /** The watcher's class is private to its package from 1.7: its members under their MCP, obfuscated and searge names. */
    private static final Class watcherClass = methodGetWatcher != null ? methodGetWatcher.getReturnType() : null;
    private static final Field fieldWatching = watcherField(new String[] {"playersWatchingChunk", "b", "field_73263_b"});
    private static final Method methodAdd = watcherMethod(new String[] {"addPlayer", "a", "func_73255_a"});
    private static final Method methodRemove = watcherMethod(new String[] {"removePlayer", "b", "func_73252_b"});
//#endif

    /** Chunks added per tick, at most: the server sends about as many. */
    private static final int ADD_PER_TICK = 5;

    /** No more chunks are added in a tick after this long, in ns: a new one can take a while to generate. */
    private static final long ADD_TIME = 15000000L;

    private static boolean failed = false;

    /** Who was put on the lists below, and in which world; null while there are none. */
    private static EntityPlayerMP player;
    private static WorldServer playerWorld;

    /** The chunks the player was put on the list of here. */
    private static final Set added = new HashSet();

    /** The ones of those that were still to be sent at the end of the last tick. */
    private static final Set queued = new HashSet();

    /** What was around the camera when every chunk there was last seen to be watched. */
    private static long doneCamera;
    private static long donePlayer;
    private static int doneRadius = -1;
    private static int ticks = 0;

    /** Chunk offsets within offsetsRadius, nearest first. */
    private static int[][] offsets;
    private static int offsetsRadius = -1;

    private KirFreecamChunks()
    {
    }

    static boolean isAvailable()
    {
//#if MC < 1.7
        return !failed && methodGetWatcher != null && fieldRadius != null && fieldUnloading != null;
//#else
        return !failed && methodGetWatcher != null && fieldRadius != null && fieldWatching != null && methodAdd != null && methodRemove != null;
//#endif
    }

    /** Once a tick for each of the server's worlds, before its entities tick (and the players are sent chunks). */
    static void tick(World world)
    {
        if (!(world instanceof WorldServer) || !isAvailable())
        {
            return;
        }

        try
        {
//#if MC < 1.7
            if (KirLocalGame.isLocal(ModLoader.getMinecraftInstance()))
            {
                tickLocal(ModLoader.getMinecraftInstance(), (WorldServer)world);
                return;
            }

//#endif
            tickServer((WorldServer)world);
        }
        catch (Exception var2)
        {
            failed = true;
            KirUtil.log("Could not load chunks around Freecam's camera", var2);
        }
    }

    /* ------------------------------------------------------------------ Integrated server */

    private static void tickServer(WorldServer world) throws Exception
    {
        if (player != null && KirCompat.worldServers(MinecraftServer.getServer()) != null && !isServerWorld(playerWorld))
        {
            // The world was left; its server and everything in it is gone.
            forget();
        }

        if (player != null && !isIn(player, playerWorld))
        {
            // Died or changed dimension: this player is no longer there, and vanilla only cleared their own square.
            replace(host(playerWorld));
        }

        EntityPlayerMP var1 = host(world);

        if (var1 == null)
        {
            return;
        }

        KirFreecam.Spot var2 = mod_KirmodExtras.FREECAM_CHUNKS.isOn() ? KirFreecam.getSpot() : null;

        if (var2 == null || var2.server != MinecraftServer.getServer() || var2.dimension != var1.dimension)
        {
            if (player == var1)
            {
                release(0, 0, -1);

                if (added.isEmpty())
                {
                    forget();
                }
            }

            return;
        }

//#if MC < 1.7
        if (!(world.getPlayerManager() instanceof KirPlayerManager))
        {
            KirPlayerManager.update(world, fieldRadius.getInt(world.getPlayerManager()) + 1);

            if (!(world.getPlayerManager() instanceof KirPlayerManager))
            {
                failed = true;
                KirUtil.log("The chunk sender is already changed by another mod, Freecam Chunk Loading is unavailable", (Throwable)null);
                return;
            }
        }

//#endif
        player = var1;
        playerWorld = world;
        int var3 = MathHelper.floor_double(var2.x) >> 4;
        int var4 = MathHelper.floor_double(var2.z) >> 4;
        int var5 = fieldRadius.getInt(world.getPlayerManager());
        long var6 = key(var3, var4);
        long var8 = key(managedX(var1), managedZ(var1));
//#if MC >= 1.7

        if (var8 != donePlayer)
        {
            requeue();
        }
//#endif

        // Once everything is there, it is only looked over again when something moved, and once a second.
        if (var6 != doneCamera || var8 != donePlayer || var5 != doneRadius || ++ticks % 20 == 0)
        {
            doneRadius = -1;
            // One further than what is loaded, so flying along a chunk's edge doesn't load and unload.
            release(var3, var4, var5 + 1);

            if (add(var3, var4, var5))
            {
                doneCamera = var6;
                doneRadius = var5;
            }

            donePlayer = var8;
        }

//#if MC >= 1.7
        tickQueued();
//#endif
    }

    /** Puts the player on the lists of the chunks within radius they aren't on, as many as a tick takes. Returns whether that was all. */
    private static boolean add(int x, int z, int radius) throws Exception
    {
        long var3 = System.nanoTime();
        int[][] var5 = getOffsets(radius);
        int var6 = 0;

        for (int var7 = 0; var7 < var5.length; ++var7)
        {
            int var8 = x + var5[var7][0];
            int var9 = z + var5[var7][1];

            if (isWatching(player, var8, var9))
            {
                continue;
            }

            if (var6 >= ADD_PER_TICK || var6 > 0 && System.nanoTime() - var3 > ADD_TIME)
            {
                return false;
            }

            watch(player, var8, var9);
            added.add(Long.valueOf(key(var8, var9)));
            ++var6;
        }

        return true;
    }

    /** Takes the player off the lists of the chunks added here further than radius from x, z (-1: all), but for those in their own square. */
    private static void release(int x, int z, int radius) throws Exception
    {
        Iterator var3 = added.iterator();

        while (var3.hasNext())
        {
            long var4 = ((Long)var3.next()).longValue();
            int var6 = keyX(var4);
            int var7 = keyZ(var4);

            if ((Math.abs(var6 - x) > radius || Math.abs(var7 - z) > radius) && !isInSquare(player, var6, var7))
            {
                var3.remove();
                unwatch(player, var6, var7);
            }
        }
    }

    /**
     * Takes a player who is gone off every list. If they died and came back in this world as next, vanilla took next to be
     * on the lists already (players are equal by their entity ID): those in their own square are put on again, to be sent.
     */
    private static void replace(EntityPlayerMP next) throws Exception
    {
        Iterator var1 = added.iterator();

        while (var1.hasNext())
        {
            long var2 = ((Long)var1.next()).longValue();
            unwatch(player, keyX(var2), keyZ(var2));

            if (next != null && isInSquare(next, keyX(var2), keyZ(var2)))
            {
                watch(next, keyX(var2), keyZ(var2));
            }
        }

        forget();
    }

    private static void forget()
    {
        player = null;
        playerWorld = null;
        added.clear();
        queued.clear();
        doneRadius = -1;
    }

    private static boolean isServerWorld(World world)
    {
        WorldServer[] var1 = KirCompat.worldServers(MinecraftServer.getServer());

        for (int var2 = 0; var2 < var1.length; ++var2)
        {
            if (var1[var2] == world)
            {
                return true;
            }
        }

        return false;
    }

    /** By identity: a player who came back from death equals the one who died. */
    private static boolean isIn(EntityPlayerMP who, World world)
    {
        for (int var2 = 0; var2 < world.playerEntities.size(); ++var2)
        {
            if (world.playerEntities.get(var2) == who)
            {
                return true;
            }
        }

        return false;
    }

    private static EntityPlayerMP host(World world)
    {
        for (int var1 = 0; var1 < world.playerEntities.size(); ++var1)
        {
            Object var2 = world.playerEntities.get(var1);

            if (var2 instanceof EntityPlayerMP && KirInteraction.isHost((EntityPlayerMP)var2))
            {
                return (EntityPlayerMP)var2;
            }
        }

        return null;
    }

    /** The chunk the player's own square is around (they may have moved a little since). */
    private static int managedX(EntityPlayerMP who)
    {
//#if MC < 1.4
        return (int)who.field_71131_d >> 4;
//#else
        return (int)who.managedPosX >> 4;
//#endif
    }

    private static int managedZ(EntityPlayerMP who)
    {
//#if MC < 1.4
        return (int)who.field_71132_e >> 4;
//#else
        return (int)who.managedPosZ >> 4;
//#endif
    }

    private static boolean isInSquare(EntityPlayerMP who, int x, int z) throws Exception
    {
        int var3 = fieldRadius.getInt(playerWorld.getPlayerManager());
        return Math.abs(x - managedX(who)) <= var3 && Math.abs(z - managedZ(who)) <= var3;
    }

    /* ------------------------------------------------------------------ The watchers */

    private static Object watcher(int x, int z, boolean create) throws Exception
    {
        return methodGetWatcher.invoke(playerWorld.getPlayerManager(), new Object[] {Integer.valueOf(x), Integer.valueOf(z), Boolean.valueOf(create)});
    }

    private static boolean isWatching(EntityPlayerMP who, int x, int z) throws Exception
    {
        Object var3 = watcher(x, z, false);
//#if MC < 1.7
        return var3 != null && PlayerInstance.getPlayersInChunk((PlayerInstance)var3).contains(who);
//#else
        return var3 != null && ((List)fieldWatching.get(var3)).contains(who);
//#endif
    }

    /** Loads or generates the chunk and queues it to be sent. */
    private static void watch(EntityPlayerMP who, int x, int z) throws Exception
    {
        if (!isWatching(who, x, z))
        {
//#if MC < 1.6
            ((PlayerInstance)watcher(x, z, true)).addPlayerToChunkWatchingList(who);
//#elif MC < 1.7
            ((PlayerInstance)watcher(x, z, true)).addPlayer(who);
//#else
            methodAdd.invoke(watcher(x, z, true), new Object[] {who});
//#endif
        }
    }

    /** Has the client unload the chunk, and the server too if nobody else is near it. */
    private static void unwatch(EntityPlayerMP who, int x, int z) throws Exception
    {
        Object var3 = watcher(x, z, false);

        if (var3 != null)
        {
//#if MC < 1.6
            ((PlayerInstance)var3).sendThisChunkToPlayer(who);
//#elif MC < 1.7
            ((PlayerInstance)var3).removePlayer(who);
//#else
            methodRemove.invoke(var3, new Object[] {who});
//#endif
        }
    }

//#if MC >= 1.7
    /** Queues the chunks again that vanilla dropped from the queue because the player moved. */
    private static void requeue() throws Exception
    {
        Iterator var0 = queued.iterator();

        while (var0.hasNext())
        {
            long var1 = ((Long)var0.next()).longValue();
            ChunkCoordIntPair var3 = new ChunkCoordIntPair(keyX(var1), keyZ(var1));

            if (added.contains(Long.valueOf(var1)) && !player.loadedChunks.contains(var3) && isWatching(player, keyX(var1), keyZ(var1)))
            {
                player.loadedChunks.add(var3);
            }
        }
    }

    /** Ticks the chunks waiting to be sent, as WorldServer does for those near a player: they aren't sent before that. */
    private static void tickQueued()
    {
        queued.clear();
        Iterator var0 = new ArrayList(player.loadedChunks).iterator();

        while (var0.hasNext())
        {
            ChunkCoordIntPair var1 = (ChunkCoordIntPair)var0.next();
            Long var2 = Long.valueOf(key(var1.chunkXPos, var1.chunkZPos));

            if (added.contains(var2))
            {
                queued.add(var2);

                if (playerWorld.theChunkProviderServer.chunkExists(var1.chunkXPos, var1.chunkZPos))
                {
                    playerWorld.getChunkFromChunkCoords(var1.chunkXPos, var1.chunkZPos).func_150804_b(false);
                }
            }
        }
    }

    private static Field watcherField(String[] names)
    {
        for (int var1 = 0; watcherClass != null && var1 < names.length; ++var1)
        {
            try
            {
                Field var2 = watcherClass.getDeclaredField(names[var1]);

                if (var2.getType() == List.class)
                {
                    var2.setAccessible(true);
                    return var2;
                }
            }
            catch (NoSuchFieldException var3)
            {
                ;
            }
        }

        return null;
    }

    private static Method watcherMethod(String[] names)
    {
        for (int var1 = 0; watcherClass != null && var1 < names.length; ++var1)
        {
            try
            {
                Method var2 = watcherClass.getDeclaredMethod(names[var1], new Class[] {EntityPlayerMP.class});
                var2.setAccessible(true);
                return var2;
            }
            catch (NoSuchMethodException var3)
            {
                ;
            }
        }

        return null;
    }
//#endif

//#if MC < 1.7
    /* ------------------------------------------------------------------ Integrated Server Off */

    private static void tickLocal(Minecraft mc, WorldServer world) throws Exception
    {
        KirFreecam.Spot var2 = KirFreecam.getSpot();

        if (!isAround(mc, world, var2))
        {
            return;
        }

        Set var3 = (Set)fieldUnloading.get(world.theChunkProviderServer);

        if (!(var3 instanceof KeepSet))
        {
            fieldUnloading.set(world.theChunkProviderServer, new KeepSet(mc, world, var3));
        }

        int var4 = MathHelper.floor_double(var2.x) >> 4;
        int var5 = MathHelper.floor_double(var2.z) >> 4;
        int[][] var6 = getOffsets(localRadius(mc));
        long var7 = System.nanoTime();
        int var9 = 0;

        for (int var10 = 0; var10 < var6.length; ++var10)
        {
            int var11 = var4 + var6[var10][0];
            int var12 = var5 + var6[var10][1];

            if (!world.theChunkProviderServer.chunkExists(var11, var12))
            {
                if (var9 >= ADD_PER_TICK || var9 > 0 && System.nanoTime() - var7 > ADD_TIME)
                {
                    return;
                }

                world.theChunkProviderServer.loadChunk(var11, var12);
                KirCompat.markBlocksForRenderUpdate(world, var11 * 16 - 1, 0, var12 * 16 - 1, var11 * 16 + 16, 255, var12 * 16 + 16);
                ++var9;
            }
        }
    }

    /** Whether the camera is in world, and its chunks are to be loaded. */
    private static boolean isAround(Minecraft mc, WorldServer world, KirFreecam.Spot spot)
    {
        return spot != null && mod_KirmodExtras.FREECAM_CHUNKS.isOn() && spot.server == mc.getIntegratedServer() && spot.dimension == KirCompat.dimension(world.provider);
    }

    /** The renderer's reach in chunks, as KirLocalServer has it. */
    private static int localRadius(Minecraft mc)
    {
        return (Math.min(400, KirCompat.renderDistanceBlocks(mc.gameSettings) * 2) / 16 + 1) / 2 + 1;
    }

    /** The chunks a world is about to unload, which never takes in the ones around the camera. */
    private static final class KeepSet extends HashSet
    {
        private final Minecraft mc;
        private final WorldServer world;

        KeepSet(Minecraft mc, WorldServer world, Set from)
        {
            this.mc = mc;
            this.world = world;
            this.addAll(from);
        }

        public boolean add(Object chunk)
        {
            KirFreecam.Spot var2 = KirFreecam.getSpot();

            if (isAround(this.mc, this.world, var2))
            {
                // ChunkCoordIntPair.chunkXZ2Int: x in the low half, z in the high one.
                long var3 = ((Long)chunk).longValue();
                int var5 = localRadius(this.mc) + 1;

                if (Math.abs((int)var3 - (MathHelper.floor_double(var2.x) >> 4)) <= var5 && Math.abs((int)(var3 >> 32) - (MathHelper.floor_double(var2.z) >> 4)) <= var5)
                {
                    return false;
                }
            }

            return super.add(chunk);
        }
    }

//#endif
    /* ------------------------------------------------------------------ Chunk positions */

    private static long key(int x, int z)
    {
        return (long)x & 4294967295L | (long)z << 32;
    }

    private static int keyX(long key)
    {
        return (int)key;
    }

    private static int keyZ(long key)
    {
        return (int)(key >> 32);
    }

    private static int[][] getOffsets(int radius)
    {
        if (radius != offsetsRadius)
        {
            int var1 = radius * 2 + 1;
            int[][] var2 = new int[var1 * var1][];

            for (int var3 = 0; var3 < var2.length; ++var3)
            {
                var2[var3] = new int[] {var3 % var1 - radius, var3 / var1 - radius};
            }

            Arrays.sort(var2, new Comparator()
            {
                public int compare(Object a, Object b)
                {
                    return distance((int[])a) - distance((int[])b);
                }
                private int distance(int[] offset)
                {
                    return offset[0] * offset[0] + offset[1] * offset[1];
                }
            });
            offsets = var2;
            offsetsRadius = radius;
        }

        return offsets;
    }
}
//#endif
