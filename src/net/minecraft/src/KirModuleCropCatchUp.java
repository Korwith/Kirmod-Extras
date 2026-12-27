package net.minecraft.src;

import java.io.DataInputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;

/**
 * Crop Catch-Up: crops in chunks that were unloaded grow, when the chunk loads again, as much as they
 * would have grown if it had stayed loaded next to the player.
 *
 * The time comes from the chunk itself: vanilla saves the world time into every chunk ("LastUpdate") and
 * never reads it. KirCatchUpChunkLoader notes it when a chunk loads. Once that chunk and its eight
 * neighbours are loaded (as around the player, where vanilla random-ticks blocks), every crop in it gets
 * the random ticks it missed: vanilla gives each block of a chunk section a 3 in 4096 chance per tick, so
 * a block that was away N ticks gets a Poisson(N * 3 / 4096) number of them, each through the block's own
 * updateTick, so farmland water, light and neighbouring crops count as in vanilla. For the light, each
 * missed tick is given a random time of day from the gap: crops under the open sky do not grow at night.
 *
 * Values: Off (vanilla), Crops (wheat, melon and pumpkin stems and their fruit, nether wart, cocoa
 * beans), All Plants (also sugar cane, cactus and saplings). It uses the in-game time, so time only
 * counts while the world is open. In 1.3.2 the chunks keep the time of day, so /time set back gives nothing and a
 * skipped night counts; from 1.4 they keep the total world time, which neither changes. Works on the
 * integrated server only (singleplayer, a LAN world you host).
 */
public class KirModuleCropCatchUp extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "Crops", "All Plants"};

    /** Vanilla's random ticks: 3 per chunk section (16x16x16 blocks) per tick. */
    private static final double RANDOM_TICK_CHANCE = 3.0D / 4096.0D;

    /** Gaps shorter than this are ignored (chunks loading and unloading at the view distance). */
    private static final long MIN_GAP = 20L;

    /** At most this many missed random ticks per block; a crop needs far fewer to grow up. */
    private static final int MAX_TICKS_PER_BLOCK = 1024;

    /** Time spent catching up per world tick, so loading many chunks at once spreads over a few ticks. */
    private static final long BUDGET_NANOS = 4000000L;

    /** A world first seen this many server ticks after the server started was made in game (see backfill). */
    private static final int NEW_WORLD_AFTER_TICKS = 200;

    private static final int KIND_NONE = 0;
    private static final int KIND_CROPS = 1;
    private static final int KIND_STEM = 2;
    private static final int KIND_NETHER_WART = 3;
    private static final int KIND_COCOA = 4;
    private static final int KIND_COLUMN = 5;
    private static final int KIND_SAPLING = 6;

//#if MC < 1.8
    private static final Field fieldChunkLoader = KirExtrasUtil.findField(ChunkProviderServer.class, "currentChunkLoader");
//#else
    private static final Field fieldChunkLoader = KirExtrasUtil.findField(ChunkProviderServer.class, "chunkLoader");
//#endif
    private static final Field fieldSaveLocation = KirExtrasUtil.findField(AnvilChunkLoader.class, "chunkSaveLocation");
    private static final Field fieldLoadedChunks = KirExtrasUtil.findField(ChunkProviderServer.class, "loadedChunks");

    /** Worlds seen so far (any value), and those whose chunk loader is someone else's. Server thread only. */
    private final Map seenWorlds = new WeakHashMap();
    private final Random rand = new Random();

    /** Total chunks and blocks caught up, for the log and tests. */
    public volatile int chunksCaughtUp;
    public volatile int blocksGrown;

    /** Total furnaces caught up (Furnace Catch-Up), for the log and tests. */
    public volatile int furnacesCaughtUp;

    public KirModuleCropCatchUp()
    {
        super("cropCatchUp", "Crop Catch-Up", "Crop Catch-Up", 0, "cropcatchup", "catchup");
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_CATCH_UP;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Whether crops in chunks you were away from grow for the time you were away. In vanilla, crops only grow while their chunk is loaded near you.",
            describeValue("Off", "vanilla."),
            describeValue("Crops", "wheat, melon and pumpkin stems, nether wart and cocoa beans catch up when their chunk loads again, as if you had stayed nearby."),
            describeValue("All Plants", "sugar cane, cactus and saplings too."),
            note("Uses the in-game time saved in each chunk, so it counts only while the world is open, unless Offline Catch-Up is on. Light, water and nearby crops count as in vanilla. Works in singleplayer and on a LAN world you host.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
        return KirWorldHook.isAvailable() && fieldChunkLoader != null && fieldSaveLocation != null && fieldLoadedChunks != null;
    }

    public void update(Minecraft mc)
    {
        if (this.getValue() != 0)
        {
            KirWorldHook.installAll(mc);
        }
    }

    /** Called on the server thread right before a server world ticks its entities. */
    public void onServerWorldTick(World world)
    {
        this.tickCatchUp(world);
    }

    /**
     * Crop Catch-Up's and Furnace Catch-Up's work for one tick of a server world: both share the chunk loader that
     * notes when each chunk was saved. From this module's world tick, or from Furnace Catch-Up's while this module is
     * switched off with its "enabled" switch.
     */
    void tickCatchUp(World world)
    {
        if (!(world instanceof WorldServer))
        {
            return;
        }

        WorldServer var2 = (WorldServer)world;
        Object var3 = this.seenWorlds.get(var2);

        if (var3 == null)
        {
            // A world made while the server was already running (Forge loads dimensions on demand, and
            // vanilla's Nether and End first tick here when a player arrives) loaded its first chunks
            // before this hook ran; those are read from disk once below so they catch up too.
            MinecraftServer var4 = MinecraftServer.getServer();
            var3 = var4 != null && var4.getTickCounter() > NEW_WORLD_AFTER_TICKS ? "new" : "old";
            this.seenWorlds.put(var2, var3);
        }

        if ("unsupported".equals(var3))
        {
            return;
        }

        Object var5 = getLoader(var2);
        KirOfflineTime.tick(var2, loaderDir(var5));
        boolean var8 = this.isEnabled() && this.getValue() != 0;
        boolean var9 = mod_KirmodExtras.FURNACE_CATCH_UP.isOn();

        if (var5 instanceof KirCatchUpChunkLoader)
        {
            setRecording((KirCatchUpChunkLoader)var5, var8, var9);

            if (((KirCatchUpChunkLoader)var5).needsSettling())
            {
                ((KirCatchUpChunkLoader)var5).settle(loadedChunks(var2), KirExtrasCompat.chunkClock(var2));
            }
        }

        if (!var8 && !var9)
        {
            this.seenWorlds.put(var2, "old");
            return;
        }

        KirCatchUpChunkLoader var7;

        if (var5 instanceof KirCatchUpChunkLoader)
        {
            var7 = (KirCatchUpChunkLoader)var5;
        }
        else
        {
            var7 = this.install(var2, var5);

            if (var7 == null)
            {
                this.seenWorlds.put(var2, "unsupported");
                return;
            }

            setRecording(var7, var8, var9);

            if ("new".equals(var3))
            {
                this.backfill(var2, var7, false);
            }
            else if (KirOfflineTime.owesAny())
            {
                // The chunks loaded as the server started: they missed nothing but the time the world was closed.
                this.backfill(var2, var7, true);
            }

            this.seenWorlds.put(var2, "old");
        }

        this.catchUp(var2, var7);
    }

    /** Turns noting crop and furnace times on or off, forgetting what a setting that is off still had waiting. */
    private static void setRecording(KirCatchUpChunkLoader loader, boolean crops, boolean furnaces)
    {
        loader.recording = crops;
        loader.recordingFurnaces = furnaces;

        if (!crops)
        {
            synchronized (loader.pending)
            {
                loader.pending.clear();
            }
        }

        if (!furnaces)
        {
            synchronized (loader.furnaces)
            {
                loader.furnaces.clear();
            }
        }
    }

    /** Where a chunk loader saves, or null if it isn't vanilla's (or ours, which extends it). */
    private static java.io.File loaderDir(Object loader)
    {
        try
        {
            return loader instanceof AnvilChunkLoader ? (java.io.File)fieldSaveLocation.get(loader) : null;
        }
        catch (IllegalAccessException var2)
        {
            return null;
        }
    }

    private static Object getLoader(WorldServer world)
    {
        try
        {
            return world.theChunkProviderServer != null ? fieldChunkLoader.get(world.theChunkProviderServer) : null;
        }
        catch (IllegalAccessException var2)
        {
            return null;
        }
    }

    /** Puts a KirCatchUpChunkLoader in place of the world's vanilla AnvilChunkLoader. */
    private KirCatchUpChunkLoader install(WorldServer world, Object loader)
    {
        if (loader == null || loader.getClass() != AnvilChunkLoader.class)
        {
            KirUtil.log("Crop and Furnace Catch-Up: the chunk loader of dimension " + KirCompat.dimension(world.provider) + " is " + (loader == null ? "missing" : loader.getClass().getName()) + ", leaving it alone", (Throwable)null);
            return null;
        }

        try
        {
            KirCatchUpChunkLoader var3 = new KirCatchUpChunkLoader((java.io.File)fieldSaveLocation.get(loader));

            // Chunks the old loader is still writing must be on disk before this one reads them.
//#if MC < 1.8
            ThreadedFileIOBase.threadedIOInstance.waitForFinish();
//#else
            ThreadedFileIOBase.getThreadedIOInstance().waitForFinish();
//#endif
            fieldChunkLoader.set(world.theChunkProviderServer, var3);
            return var3;
        }
        catch (Exception var4)
        {
            KirUtil.log("Crop and Furnace Catch-Up could not hook into chunk loading", var4);
            return null;
        }
    }

    /** The chunks the world has loaded now; none if they can't be read. */
    private static List loadedChunks(WorldServer world)
    {
        try
        {
            return new ArrayList((List)fieldLoadedChunks.get(world.theChunkProviderServer));
        }
        catch (Exception var5)
        {
            return new ArrayList();
        }
    }

    /**
     * Notes the save time of every chunk the world loaded before its loader was swapped, from disk; with offlineOnly,
     * only the time the world was closed (KirOfflineTime).
     */
    private void backfill(WorldServer world, KirCatchUpChunkLoader loader, boolean offlineOnly)
    {
        List var3 = loadedChunks(world);

        for (int var4 = 0; var4 < var3.size(); ++var4)
        {
            Chunk var5 = (Chunk)var3.get(var4);

            try
            {
                DataInputStream var6 = RegionFileCache.getChunkInputStream(loader.saveLocation, var5.xPosition, var5.zPosition);

                if (var6 != null)
                {
                    NBTTagCompound var7 = CompressedStreamTools.read(var6).getCompoundTag("Level");
                    var6.close();

                    if (offlineOnly)
                    {
                        loader.noteOffline(var5.xPosition, var5.zPosition, var7, KirExtrasCompat.chunkClock(world));
                        continue;
                    }

                    if (loader.recording && var7.hasKey("LastUpdate"))
                    {
                        loader.note(var5.xPosition, var5.zPosition, var7.getLong("LastUpdate"), KirOfflineTime.savedTotal(var7, KirCatchUpChunkLoader.CROP_OFFLINE));
                    }

                    if (loader.recordingFurnaces)
                    {
                        loader.noteFurnaces(var5.xPosition, var5.zPosition, var7, KirExtrasCompat.chunkClock(world));
                    }
                }
            }
            catch (Exception var8)
            {
                ;
            }
        }
    }

    /** Catches up the furnaces of the chunks just loaded, then the crops of those whose neighbours are loaded, within the time budget. */
    private void catchUp(WorldServer world, KirCatchUpChunkLoader loader)
    {
        long var5 = System.nanoTime();
        this.catchUpFurnaces(world, loader, var5);
        List var3;

        synchronized (loader.pending)
        {
            if (loader.pending.isEmpty())
            {
                return;
            }

            var3 = new ArrayList(loader.pending.entrySet());
        }

        ChunkProviderServer var4 = world.theChunkProviderServer;
        // The clock vanilla saves LastUpdate with: from 1.4 the total world time, which sleeping and /time set leave
        // alone, so the gap is the time that really passed. The light of each missed tick needs the time of day, which
        // is that time moved by what sleeping and /time set have added since the world began.
        long var7 = KirExtrasCompat.chunkClock(world);
        long var18 = world.getWorldTime() - var7;
        int var9 = this.getValue();

        for (int var10 = 0; var10 < var3.size(); ++var10)
        {
            Map.Entry var11 = (Map.Entry)var3.get(var10);
            long var12 = ((Long)var11.getKey()).longValue();
            int var14 = (int)var12;
            int var15 = (int)(var12 >> 32);

            if (!var4.chunkExists(var14, var15))
            {
                // Unloaded again before catching up; its save kept the old time.
                this.remove(loader, var11.getKey(), var11.getValue());
                continue;
            }

            if (System.nanoTime() - var5 > BUDGET_NANOS || !neighboursLoaded(var4, var14, var15))
            {
                continue;
            }

            long[] var17 = (long[])var11.getValue();
            long var16 = var17[0];
            // A clock set back (/time set, before 1.4) gives nothing; the time the world was closed counts all the same.
            long var20 = Math.max(0L, var7 - var16) + KirOfflineTime.owed(var17[1]);
            this.remove(loader, var11.getKey(), var11.getValue());

            if (var20 >= MIN_GAP)
            {
                this.catchUpChunk(world, var4.provideChunk(var14, var15), var16 + var18, var20, var9);
            }
        }
    }

    /**
     * Runs the furnaces of the chunks loaded since the last tick for the time they were away (from when they last ran to
     * when the chunk loaded: they have run normally since), within the time budget. Unlike crops, furnaces need no
     * neighbours: vanilla runs every loaded chunk's tile entities.
     */
    private void catchUpFurnaces(WorldServer world, KirCatchUpChunkLoader loader, long start)
    {
        List var5;

        synchronized (loader.furnaces)
        {
            if (loader.furnaces.isEmpty())
            {
                return;
            }

            var5 = new ArrayList(loader.furnaces.entrySet());
        }

        ChunkProviderServer var6 = world.theChunkProviderServer;

        for (int var7 = 0; var7 < var5.size() && System.nanoTime() - start <= BUDGET_NANOS; ++var7)
        {
            Map.Entry var8 = (Map.Entry)var5.get(var7);
            long var9 = ((Long)var8.getKey()).longValue();
            long[] var11 = (long[])var8.getValue();
            removeFurnaces(loader, var8.getKey(), var11);

            long var12 = Math.max(0L, var11[1] - var11[0]) + KirOfflineTime.owed(var11[2]);

            if (var6.chunkExists((int)var9, (int)(var9 >> 32)) && var12 >= MIN_GAP)
            {
                this.furnacesCaughtUp += KirFurnaceCatchUp.catchUpChunk(world, var6.provideChunk((int)var9, (int)(var9 >> 32)), var12);
            }
        }
    }

    private static void removeFurnaces(KirCatchUpChunkLoader loader, Object key, long[] value)
    {
        synchronized (loader.furnaces)
        {
            // Only if it was not loaded (and noted) again meanwhile.
            if (loader.furnaces.get(key) == value)
            {
                loader.furnaces.remove(key);
            }
        }
    }

    private void remove(KirCatchUpChunkLoader loader, Object key, Object value)
    {
        synchronized (loader.pending)
        {
            // Only if it was not loaded (and noted) again meanwhile.
            if (loader.pending.get(key) == value)
            {
                loader.pending.remove(key);
            }
        }
    }

    private static boolean neighboursLoaded(ChunkProviderServer provider, int chunkX, int chunkZ)
    {
        for (int var3 = -1; var3 <= 1; ++var3)
        {
            for (int var4 = -1; var4 <= 1; ++var4)
            {
                if (!provider.chunkExists(chunkX + var3, chunkZ + var4))
                {
                    return false;
                }
            }
        }

        return true;
    }

    /** Gives every crop in the chunk the random ticks it missed in the gap of the given ticks starting at from (a time of day). */
    public void catchUpChunk(World world, Chunk chunk, long from, long gap, int value)
    {
        ExtendedBlockStorage[] var7 = chunk.getBlockStorageArray();
        List var8 = new ArrayList();

        // Collected first: growing places blocks (fruit, sugar cane, trees) in the sections being read.
        for (int var9 = 0; var9 < var7.length; ++var9)
        {
            ExtendedBlockStorage var10 = var7[var9];

            if (var10 == null || var10.isEmpty() || !var10.getNeedsRandomTick())
            {
                continue;
            }

            for (int var11 = 0; var11 < 16; ++var11)
            {
                for (int var12 = 0; var12 < 16; ++var12)
                {
                    for (int var13 = 0; var13 < 16; ++var13)
                    {
                        int var14 = KirExtrasCompat.blockIdIn(var10, var13, var11, var12);

                        if (var14 > 0 && kindOf(KirCompat.block(var14), value) != KIND_NONE)
                        {
                            var8.add(new int[] {(chunk.xPosition << 4) + var13, var10.getYLocation() + var11, (chunk.zPosition << 4) + var12});
                        }
                    }
                }
            }
        }

        if (var8.isEmpty())
        {
            return;
        }

        int var15 = KirExtrasCompat.skylightSubtracted(world);
        double var16 = (double)gap * RANDOM_TICK_CHANCE;
        int var18 = 0;

        try
        {
            for (int var19 = 0; var19 < var8.size(); ++var19)
            {
                int[] var20 = (int[])var8.get(var19);

                if (this.catchUpBlock(world, var20[0], var20[1], var20[2], this.poisson(var16), from, gap, value))
                {
                    ++var18;
                }
            }
        }
        finally
        {
            KirExtrasCompat.setSkylightSubtracted(world, var15);
        }

        ++this.chunksCaughtUp;
        this.blocksGrown += var18;
    }

    /** Runs a block's missed random ticks; returns whether it changed. */
    private boolean catchUpBlock(World world, int x, int y, int z, int ticks, long from, long gap, int value)
    {
        int var10 = KirCompat.blockIdAt(world, x, y, z);
        int var11 = KirExtrasCompat.blockMeta(world, x, y, z);
        Block var12 = KirCompat.block(var10);
        int var13 = kindOf(var12, value);
        boolean var14 = false;
        ticks = Math.min(ticks, MAX_TICKS_PER_BLOCK);

        if (var13 == KIND_COLUMN && KirCompat.blockIdAt(world, x, y - 1, z) == var10)
        {
            // A sugar cane or cactus column is caught up once, from its bottom block (only the top grows).
            return false;
        }

        for (int var15 = 0; var15 < ticks; ++var15)
        {
            if (KirCompat.blockIdAt(world, x, y, z) != var10)
            {
                break;
            }

            if (var13 == KIND_COLUMN)
            {
                // Follow the top as it grows, up to vanilla's three blocks.
                while (KirCompat.blockIdAt(world, x, y + 1, z) == var10 && y < 255)
                {
                    ++y;
                }

                int var16;

                for (var16 = 1; KirCompat.blockIdAt(world, x, y - var16, z) == var10; ++var16)
                {
                    ;
                }

                if (var16 >= 3)
                {
                    break;
                }
            }
            else if (isGrown(world, var13, x, y, z))
            {
                break;
            }

            KirExtrasCompat.setSkylightSubtracted(world, skylightSubtractedAt(world, from + (long)(this.rand.nextDouble() * (double)gap)));
            KirExtrasCompat.updateTick(var12, world, x, y, z, this.rand);
            var14 = true;
        }

        return var14 && (KirCompat.blockIdAt(world, x, y, z) != var10 || KirExtrasCompat.blockMeta(world, x, y, z) != var11 || var13 == KIND_COLUMN);
    }

    private static boolean isGrown(World world, int kind, int x, int y, int z)
    {
        int var5 = KirExtrasCompat.blockMeta(world, x, y, z);

        switch (kind)
        {
            case KIND_CROPS:
                return var5 >= 7;

            case KIND_NETHER_WART:
                return var5 >= 3;

            case KIND_COCOA:
                return KirExtrasCompat.cocoaAge(var5) >= 2;

            case KIND_STEM:
                return var5 >= 7 && (isFruit(KirCompat.blockIdAt(world, x - 1, y, z)) || isFruit(KirCompat.blockIdAt(world, x + 1, y, z)) || isFruit(KirCompat.blockIdAt(world, x, y, z - 1)) || isFruit(KirCompat.blockIdAt(world, x, y, z + 1)));

            default:
                return false;
        }
    }

    private static boolean isFruit(int blockId)
    {
        return blockId == 103 || blockId == 86;
    }

    private static int kindOf(Block block, int value)
    {
        if (block == null)
        {
            return KIND_NONE;
        }
        else if (block instanceof BlockCrops)
        {
            return KIND_CROPS;
        }
        else if (block instanceof BlockStem)
        {
            return KIND_STEM;
        }
        else if (KirExtrasCompat.isNetherWart(block))
        {
            return KIND_NETHER_WART;
        }
        else if (KirExtrasCompat.isCocoa(block))
        {
            return KIND_COCOA;
        }
        else if (value < 2)
        {
            return KIND_NONE;
        }
        else if (block instanceof BlockReed || block instanceof BlockCactus)
        {
            return KIND_COLUMN;
        }
        else
        {
            return block instanceof BlockSapling ? KIND_SAPLING : KIND_NONE;
        }
    }

    /** World.calculateSkylightSubtracted for another time of day, in clear weather. */
    private static int skylightSubtractedAt(World world, long time)
    {
        float var3 = world.provider.calculateCelestialAngle(time, 1.0F);
        float var4 = 1.0F - (MathHelper.cos(var3 * (float)Math.PI * 2.0F) * 2.0F + 0.5F);

        if (var4 < 0.0F)
        {
            var4 = 0.0F;
        }

        if (var4 > 1.0F)
        {
            var4 = 1.0F;
        }

        return (int)(var4 * 11.0F);
    }

    private int poisson(double mean)
    {
        if (mean > 50.0D)
        {
            return Math.max(0, (int)Math.round(mean + Math.sqrt(mean) * this.rand.nextGaussian()));
        }

        double var3 = Math.exp(-mean);
        double var5 = this.rand.nextDouble();
        int var7 = 0;

        while (var5 > var3)
        {
            ++var7;
            var5 *= this.rand.nextDouble();
        }

        return var7;
    }
}
