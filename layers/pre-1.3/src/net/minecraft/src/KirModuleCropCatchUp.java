package net.minecraft.src;

//#if MC >= b1.0
import java.io.DataInputStream;
//#endif
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;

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
 * counts while the world is open, /time set back gives nothing, and a skipped night counts. Works on the
 * integrated server only (singleplayer, a LAN world you host).
 *
 * Copy for the versions before 1.3, where a singleplayer world is the client's own: its chunk provider
 * (ChunkProvider) loads chunks through the save handler's loader, which is swapped for a KirCatchUpChunkLoader the
 * same way (KirAnvilChunkLoaderBase is that version's loader with the two hooks: McRegion before 1.0, the threaded
 * McRegion loader in 1.0 and 1.1, Anvil from 1.2). Every world is new to the hook (each dimension is a new World,
 * whose first chunks load before it ticks), so those are read from disk once. Chunks are scanned block by block
 * (there are no 16-block sections before 1.2), and only the plants the version has count: no nether wart before
 * 1.0, no melon and pumpkin stems before Beta 1.8, no cocoa pods before 1.3.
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

    private static final int KIND_NONE = 0;
    private static final int KIND_CROPS = 1;
    private static final int KIND_STEM = 2;
    private static final int KIND_NETHER_WART = 3;
    private static final int KIND_COCOA = 4;
    private static final int KIND_COLUMN = 5;
    private static final int KIND_SAPLING = 6;

//#if MC < b1.0
    // Alpha's provider keeps its loaded chunks in a 32 x 32 cache (chunks), not a list.
    private static final Field fieldChunkLoader = KirExtrasUtil.findField(ChunkProviderLoadOrGenerate.class, "chunkLoader");
    private static final Field fieldLoadedChunks = KirExtrasUtil.findField(ChunkProviderLoadOrGenerate.class, "chunks");
//#else
    private static final Field fieldChunkLoader = KirExtrasUtil.findField(ChunkProvider.class, "chunkLoader");
    private static final Field fieldLoadedChunks = KirExtrasUtil.findField(ChunkProvider.class, "chunkList");
//#endif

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
            note("Uses the in-game time saved in each chunk, so it counts only while the world is open, unless Offline Catch-Up is on. Light, water and nearby crops count as in vanilla. Works in singleplayer."),
            note("Only the plants Minecraft " + KirEdition.MC_VERSION + " has count: nether wart came with 1.0, melon and pumpkin stems with Beta 1.8, cocoa beans with 1.3.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
        return KirWorldHook.isAvailable() && fieldChunkLoader != null && fieldLoadedChunks != null;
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
     * Crop Catch-Up's and Furnace Catch-Up's work for one tick of the world: both share the chunk loader that notes when
     * each chunk was saved. From this module's world tick, or from Furnace Catch-Up's while this module is switched off
     * with its "enabled" switch.
     */
    void tickCatchUp(World world)
    {
//#if MC < b1.0
        if (!KirExtrasCompat.isServerWorld(world) || !(provider(world) instanceof ChunkProviderLoadOrGenerate))
//#else
        if (!KirExtrasCompat.isServerWorld(world) || !(provider(world) instanceof ChunkProvider))
//#endif
        {
            return;
        }

        World var2 = world;
        Object var3 = this.seenWorlds.get(var2);

        if (var3 == null)
        {
            // Every world loaded its first chunks before this hook ran (the spawn area, or the area around the
            // portal): those are read from disk once below so they catch up too.
            var3 = "new";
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

    /** Where a chunk loader saves, or null if it is neither vanilla's nor ours. */
    private static java.io.File loaderDir(Object loader)
    {
        return loader instanceof KirCatchUpChunkLoader ? ((KirCatchUpChunkLoader)loader).saveLocation : KirExtrasCompat.chunkLoaderDir(loader);
    }

    private static Object getLoader(World world)
    {
        try
        {
            return fieldChunkLoader.get(provider(world));
        }
        catch (IllegalAccessException var2)
        {
            return null;
        }
    }

    /** Puts a KirCatchUpChunkLoader in place of the world's vanilla chunk loader. */
    private KirCatchUpChunkLoader install(World world, Object loader)
    {
        java.io.File var3 = KirExtrasCompat.chunkLoaderDir(loader);

        if (var3 == null)
        {
            KirUtil.log("Crop and Furnace Catch-Up: the chunk loader of dimension " + KirExtrasCompat.dimension(world) + " is " + (loader == null ? "missing" : loader.getClass().getName()) + ", leaving it alone", (Throwable)null);
            return null;
        }

        try
        {
            KirCatchUpChunkLoader var4 = new KirCatchUpChunkLoader(var3);

            // Chunks the old loader is still writing must be on disk before this one reads them.
            KirExtrasCompat.waitForChunkWrites();
            fieldChunkLoader.set(provider(world), var4);
            return var4;
        }
        catch (Exception var4)
        {
            KirUtil.log("Crop and Furnace Catch-Up could not hook into chunk loading", var4);
            return null;
        }
    }

    /** The chunks the world has loaded now; none if they can't be read. */
    private static List loadedChunks(World world)
    {
        try
        {
//#if MC < b1.0
            List var1 = new ArrayList();
            Chunk[] var2 = (Chunk[])fieldLoadedChunks.get(provider(world));

            for (int var3 = 0; var2 != null && var3 < var2.length; ++var3)
            {
                if (var2[var3] != null)
                {
                    var1.add(var2[var3]);
                }
            }

            return var1;
//#else
            return new ArrayList((List)fieldLoadedChunks.get(provider(world)));
//#endif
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
    private void backfill(World world, KirCatchUpChunkLoader loader, boolean offlineOnly)
    {
        List var3 = loadedChunks(world);

        for (int var4 = 0; var4 < var3.size(); ++var4)
        {
            Chunk var5 = (Chunk)var3.get(var4);

            try
            {
//#if MC < b1.0
                NBTTagCompound var6 = loader.readSavedTag(var5.xPosition, var5.zPosition);

                if (var6 != null)
                {
                    NBTTagCompound var7 = var6.getCompoundTag("Level");
//#else
                DataInputStream var6 = RegionFileCache.getChunkInputStream(loader.saveLocation, var5.xPosition, var5.zPosition);

                if (var6 != null)
                {
                    NBTTagCompound var7 = KirExtrasCompat.readChunkTag(var6).getCompoundTag("Level");
                    var6.close();
//#endif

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
    private void catchUp(World world, KirCatchUpChunkLoader loader)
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

        IChunkProvider var4 = provider(world);
        long var7 = KirCompat.worldTime(world);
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
                this.catchUpChunk(world, var4.provideChunk(var14, var15), var16, var20, var9);
            }
        }
    }

    /**
     * Runs the furnaces of the chunks loaded since the last tick for the time they were away (from when they last ran to
     * when the chunk loaded: they have run normally since), within the time budget. Unlike crops, furnaces need no
     * neighbours: vanilla runs every loaded chunk's tile entities.
     */
    private void catchUpFurnaces(World world, KirCatchUpChunkLoader loader, long start)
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

        IChunkProvider var6 = provider(world);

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

    /** The world's chunk provider (World.chunkProvider, private in Alpha). */
    private static IChunkProvider provider(World world)
    {
//#if MC < b1.0
        return KirExtrasCompat.chunkProvider(world);
//#else
        return world.chunkProvider;
//#endif
    }

    private static boolean neighboursLoaded(IChunkProvider provider, int chunkX, int chunkZ)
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

    /** Gives every crop in the chunk the random ticks it missed in the gap of the given ticks starting at from. */
    public void catchUpChunk(World world, Chunk chunk, long from, long gap, int value)
    {
        List var8 = new ArrayList();
        int var7 = KirExtrasCompat.worldHeight(world);

        // Collected first: growing places blocks (fruit, sugar cane, trees) in the chunk being read.
        for (int var9 = 0; var9 < 16; ++var9)
        {
            for (int var10 = 0; var10 < 16; ++var10)
            {
                for (int var11 = 0; var11 < var7; ++var11)
                {
                    int var14 = chunk.getBlockID(var9, var11, var10);

                    if (var14 > 0 && kindOf(KirCompat.block(var14), value) != KIND_NONE)
                    {
                        var8.add(new int[] {(chunk.xPosition << 4) + var9, var11, (chunk.zPosition << 4) + var10});
                    }
                }
            }
        }

        if (var8.isEmpty())
        {
            return;
        }

        int var15 = world.skylightSubtracted;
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
            world.skylightSubtracted = var15;
        }

        ++this.chunksCaughtUp;
        this.blocksGrown += var18;
    }

    /** Runs a block's missed random ticks; returns whether it changed. */
    private boolean catchUpBlock(World world, int x, int y, int z, int ticks, long from, long gap, int value)
    {
        int var10 = KirCompat.blockIdAt(world, x, y, z);
        int var11 = world.getBlockMetadata(x, y, z);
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
                while (KirCompat.blockIdAt(world, x, y + 1, z) == var10 && y < KirExtrasCompat.worldHeight(world) - 1)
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

            world.skylightSubtracted = skylightSubtractedAt(world, from + (long)(this.rand.nextDouble() * (double)gap));
            var12.updateTick(world, x, y, z, this.rand);
            var14 = true;
        }

        return var14 && (KirCompat.blockIdAt(world, x, y, z) != var10 || world.getBlockMetadata(x, y, z) != var11 || var13 == KIND_COLUMN);
    }

    private static boolean isGrown(World world, int kind, int x, int y, int z)
    {
        int var5 = world.getBlockMetadata(x, y, z);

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
        else if (KirExtrasCompat.isStem(block))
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
        float var3 = KirExtrasCompat.celestialAngle(world, time);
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
