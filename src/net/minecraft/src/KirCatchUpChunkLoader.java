package net.minecraft.src;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The chunk loader Crop Catch-Up and Furnace Catch-Up put on each server world (see KirModuleCropCatchUp, which
 * drives both). It is vanilla's AnvilChunkLoader with two additions, so chunks are read and written exactly as before:
 *
 *   - Loading: vanilla already writes the world time into every saved chunk ("LastUpdate" in the Level
 *     compound) but never reads it back. This loader notes it for each chunk it loads, as the time the
 *     chunk has to catch up from.
 *   - Saving: a chunk that is saved before its crops have caught up (it is waiting for its neighbours to load)
 *     keeps its old LastUpdate instead of the current time, so the growth it is owed is not lost.
 *
 * Furnaces catch up as soon as their chunk loads, so a chunk can be saved with its crops still owed time and its
 * furnaces not. The furnaces' own time goes in "KirFurnaceUpdate" next to LastUpdate (the current time, or the old one
 * if they have not caught up yet), and is read instead of LastUpdate when it is there. Vanilla writes a chunk's tag
 * afresh, so a chunk saved without this loader has no KirFurnaceUpdate, and LastUpdate is right again.
 *
 * With Offline Catch-Up, "KirCropOffline" and "KirFurnaceOffline" hold how long the world had been closed or paused for in all
 * when the chunk's crops and furnaces last ran (KirOfflineTime), kept in the same way.
 *
 * Both run on the server thread; the maps are synchronized anyway because saves are handed to the file
 * IO thread right after.
 */
public class KirCatchUpChunkLoader extends KirAnvilChunkLoaderBase
{
    /** The tag of a chunk's Level compound with the time its furnaces were last run. */
    static final String FURNACE_TIME = "KirFurnaceUpdate";

    static final String CROP_OFFLINE = "KirCropOffline";
    static final String FURNACE_OFFLINE = "KirFurnaceOffline";

    /**
     * Chunk key (key(x, z)) to {the world time it was last saved at, its KirOfflineTime total}, for chunks whose crops
     * still have to catch up.
     */
    final Map pending = new HashMap();

    /**
     * Chunk key to {the time its furnaces were last run, the time it was loaded (KirExtrasCompat.chunkClock), its
     * KirOfflineTime total}, for chunks whose furnaces still have to catch up.
     */
    final Map furnaces = new HashMap();

    /** False while Crop Catch-Up is Off: no crop times are noted, and LastUpdate is saved as vanilla saves it. */
    volatile boolean recording = true;

    /** False while Furnace Catch-Up is Off: no furnace times are noted. */
    volatile boolean recordingFurnaces = false;

    final File saveLocation;

    /**
     * The KirOfflineTime total the loaded chunks have caught up to, or are noted in pending and furnaces as owed from
     * (see settle). Chunks are saved with this, not the current total: a pause is added to that before this loader's
     * world has noted its chunks.
     */
    private volatile long settled = KirOfflineTime.total();

    public KirCatchUpChunkLoader(File saveLocation)
    {
        super(saveLocation);
        this.saveLocation = saveLocation;
    }

    protected Chunk checkedReadChunkFromNBT(World par1World, int par2, int par3, NBTTagCompound par4NBTTagCompound)
    {
        Chunk var5 = super.checkedReadChunkFromNBT(par1World, par2, par3, par4NBTTagCompound);

        if (var5 != null)
        {
            NBTTagCompound var6 = par4NBTTagCompound.getCompoundTag("Level");

            if (this.recording && var6.hasKey("LastUpdate"))
            {
                this.note(var5.xPosition, var5.zPosition, var6.getLong("LastUpdate"), KirOfflineTime.savedTotal(var6, CROP_OFFLINE));
            }

            if (this.recordingFurnaces)
            {
                this.noteFurnaces(var5.xPosition, var5.zPosition, var6, KirExtrasCompat.chunkClock(par1World));
            }
        }

        return var5;
    }

    protected void beforeSave(ChunkCoordIntPair par1ChunkCoordIntPair, NBTTagCompound par2NBTTagCompound)
    {
        if (this.recording || this.recordingFurnaces)
        {
            NBTTagCompound var3 = par2NBTTagCompound.getCompoundTag("Level");
            Long var4 = Long.valueOf(key(par1ChunkCoordIntPair.chunkXPos, par1ChunkCoordIntPair.chunkZPos));
            long[] var5;
            long[] var6;

            synchronized (this.pending)
            {
                var5 = this.recording ? (long[])this.pending.get(var4) : null;
            }

            synchronized (this.furnaces)
            {
                var6 = this.recordingFurnaces ? (long[])this.furnaces.get(var4) : null;
            }

            // Vanilla's LastUpdate is the current time; the furnaces have run up to it unless they still have to catch up.
            var3.setLong(FURNACE_TIME, var6 != null ? var6[0] : var3.getLong("LastUpdate"));

            if (var5 != null)
            {
                var3.setLong("LastUpdate", var5[0]);
            }

            if (KirOfflineTime.isStarted())
            {
                var3.setLong(CROP_OFFLINE, var5 != null ? var5[1] : this.settled);
                var3.setLong(FURNACE_OFFLINE, var6 != null ? var6[2] : this.settled);
            }
        }
    }

    void note(int chunkX, int chunkZ, long lastUpdate, long offline)
    {
        synchronized (this.pending)
        {
            this.pending.put(Long.valueOf(key(chunkX, chunkZ)), new long[] {lastUpdate, offline});
        }
    }

    /** Notes when a chunk's furnaces last ran, from its saved Level compound, and that it was loaded at loadedAt. */
    void noteFurnaces(int chunkX, int chunkZ, NBTTagCompound level, long loadedAt)
    {
        long var6;

        if (level.hasKey(FURNACE_TIME))
        {
            var6 = level.getLong(FURNACE_TIME);
        }
        else if (level.hasKey("LastUpdate"))
        {
            var6 = level.getLong("LastUpdate");
        }
        else
        {
            return;
        }

        synchronized (this.furnaces)
        {
            this.furnaces.put(Long.valueOf(key(chunkX, chunkZ)), new long[] {var6, loadedAt, KirOfflineTime.savedTotal(level, FURNACE_OFFLINE)});
        }
    }

    /**
     * Notes a chunk that was already loaded when this loader came, if the world was closed since its crops or furnaces
     * last ran: only that time, as they have run since the world was opened.
     */
    void noteOffline(int chunkX, int chunkZ, NBTTagCompound level, long now)
    {
        Long var6 = Long.valueOf(key(chunkX, chunkZ));
        long var7 = KirOfflineTime.savedTotal(level, CROP_OFFLINE);
        long var9 = KirOfflineTime.savedTotal(level, FURNACE_OFFLINE);

        if (this.recording && KirOfflineTime.owed(var7) > 0L)
        {
            this.note(chunkX, chunkZ, now, var7);
        }

        if (this.recordingFurnaces && KirOfflineTime.owed(var9) > 0L)
        {
            synchronized (this.furnaces)
            {
                this.furnaces.put(var6, new long[] {now, now, var9});
            }
        }
    }

    /** Whether the game was paused since the loaded chunks were last settled. */
    boolean needsSettling()
    {
        return this.settled != KirOfflineTime.total();
    }

    /**
     * After a pause: notes the loaded chunks as owed the time of it. Those still waiting to catch up are owed it
     * already, as what they are owed goes by the total they were noted with.
     */
    void settle(List chunks, long now)
    {
        long var4 = this.settled;

        if (KirOfflineTime.owed(var4) > 0L)
        {
            for (int var6 = 0; var6 < chunks.size(); ++var6)
            {
                Chunk var7 = (Chunk)chunks.get(var6);
                Long var8 = Long.valueOf(key(var7.xPosition, var7.zPosition));

                synchronized (this.pending)
                {
                    if (this.recording && !this.pending.containsKey(var8))
                    {
                        this.pending.put(var8, new long[] {now, var4});
                    }
                }

                synchronized (this.furnaces)
                {
                    if (this.recordingFurnaces && !this.furnaces.containsKey(var8))
                    {
                        this.furnaces.put(var8, new long[] {now, now, var4});
                    }
                }
            }
        }

        this.settled = KirOfflineTime.total();
    }

    /** A chunk's key in pending: x in the low 32 bits, z in the high ones (1.3's ChunkCoordIntPair.chunkXZ2Int; Beta 1.7.3's packs them otherwise). */
    static long key(int chunkX, int chunkZ)
    {
        return (long)chunkX & 4294967295L | ((long)chunkZ & 4294967295L) << 32;
    }
}
