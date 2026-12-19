package net.minecraft.src;

import java.io.File;
import java.util.HashMap;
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
 * Both run on the server thread; the maps are synchronized anyway because saves are handed to the file
 * IO thread right after.
 */
public class KirCatchUpChunkLoader extends KirAnvilChunkLoaderBase
{
    /** The tag of a chunk's Level compound with the time its furnaces were last run. */
    static final String FURNACE_TIME = "KirFurnaceUpdate";

    /** Chunk key (key(x, z)) to the world time it was last saved at, for chunks whose crops still have to catch up. */
    final Map pending = new HashMap();

    /**
     * Chunk key to {the time its furnaces were last run, the time it was loaded} (KirExtrasCompat.chunkClock), for
     * chunks whose furnaces still have to catch up.
     */
    final Map furnaces = new HashMap();

    /** False while Crop Catch-Up is Off: no crop times are noted, and LastUpdate is saved as vanilla saves it. */
    volatile boolean recording = true;

    /** False while Furnace Catch-Up is Off: no furnace times are noted. */
    volatile boolean recordingFurnaces = false;

    final File saveLocation;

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
                this.note(var5.xPosition, var5.zPosition, var6.getLong("LastUpdate"));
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
            Long var5;
            long[] var6;

            synchronized (this.pending)
            {
                var5 = this.recording ? (Long)this.pending.get(var4) : null;
            }

            synchronized (this.furnaces)
            {
                var6 = this.recordingFurnaces ? (long[])this.furnaces.get(var4) : null;
            }

            // Vanilla's LastUpdate is the current time; the furnaces have run up to it unless they still have to catch up.
            var3.setLong(FURNACE_TIME, var6 != null ? var6[0] : var3.getLong("LastUpdate"));

            if (var5 != null)
            {
                var3.setLong("LastUpdate", var5.longValue());
            }
        }
    }

    void note(int chunkX, int chunkZ, long lastUpdate)
    {
        synchronized (this.pending)
        {
            this.pending.put(Long.valueOf(key(chunkX, chunkZ)), Long.valueOf(lastUpdate));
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
            this.furnaces.put(Long.valueOf(key(chunkX, chunkZ)), new long[] {var6, loadedAt});
        }
    }

    /** A chunk's key in pending: x in the low 32 bits, z in the high ones (1.3's ChunkCoordIntPair.chunkXZ2Int; Beta 1.7.3's packs them otherwise). */
    static long key(int chunkX, int chunkZ)
    {
        return (long)chunkX & 4294967295L | ((long)chunkZ & 4294967295L) << 32;
    }
}
