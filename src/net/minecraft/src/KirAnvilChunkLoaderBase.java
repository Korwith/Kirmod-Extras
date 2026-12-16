package net.minecraft.src;

//#if MC < b1.0
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * The chunk loader KirCatchUpChunkLoader extends, for Alpha. There are no region files before Beta 1.3: Alpha keeps
 * each chunk in its own file (c.X.Z.dat in two levels of folders named after X and Z in base 36) and writes it straight
 * away, with ChunkLoader, whose folder and file lookup are private. So this is a copy of ChunkLoader's loading and
 * saving with the two hooks the 1.3 one has over AnvilChunkLoader: checkedReadChunkFromNBT turns a chunk's tag into the
 * chunk (vanilla's checks), and beforeSave gets a chunk's tag right before it is written. Chunks are read and written
 * exactly as vanilla does; anything else (entities, tile entities) is still ChunkLoader's.
 */
public class KirAnvilChunkLoaderBase extends ChunkLoader
{
    private final File saveLocation;

    public KirAnvilChunkLoaderBase(File saveLocation)
    {
        super(saveLocation, true);
        this.saveLocation = saveLocation;
    }

    /** ChunkLoader's file for chunk x, z (making its folders, as the world's own loader does), as vanilla names it. */
    private File chunkFile(int x, int z)
    {
        File var3 = new File(new File(this.saveLocation, Integer.toString(x & 63, 36)), Integer.toString(z & 63, 36));
        var3.mkdirs();
        return new File(var3, "c." + Integer.toString(x, 36) + "." + Integer.toString(z, 36) + ".dat");
    }

    /** The saved tag of chunk x, z (root, with the chunk in "Level"), or null if it was never saved. */
    public NBTTagCompound readSavedTag(int x, int z) throws IOException
    {
        File var3 = this.chunkFile(x, z);

        if (!var3.exists())
        {
            return null;
        }

        FileInputStream var4 = new FileInputStream(var3);

        try
        {
            return CompressedStreamTools.func_1138_a(var4);
        }
        finally
        {
            var4.close();
        }
    }

    public Chunk loadChunk(World par1World, int par2, int par3)
    {
        try
        {
            NBTTagCompound var4 = this.readSavedTag(par2, par3);
            return var4 != null ? this.checkedReadChunkFromNBT(par1World, par2, par3, var4) : null;
        }
        catch (Exception var5)
        {
            var5.printStackTrace();
            return null;
        }
    }

    /** Makes the chunk at x, z from its saved tag (root, with the chunk in "Level"), or null if the tag has none. */
    protected Chunk checkedReadChunkFromNBT(World par1World, int par2, int par3, NBTTagCompound par4NBTTagCompound)
    {
        if (!par4NBTTagCompound.hasKey("Level"))
        {
            System.out.println("Chunk file at " + par2 + "," + par3 + " is missing level data, skipping");
            return null;
        }

        if (!par4NBTTagCompound.getCompoundTag("Level").hasKey("Blocks"))
        {
            System.out.println("Chunk file at " + par2 + "," + par3 + " is missing block data, skipping");
            return null;
        }

        Chunk var5 = ChunkLoader.loadChunkIntoWorldFromCompound(par1World, par4NBTTagCompound.getCompoundTag("Level"));

        if (!var5.isAtLocation(par2, par3))
        {
            System.out.println("Chunk file at " + par2 + "," + par3 + " is in the wrong location; relocating. (Expected " + par2 + ", " + par3 + ", got " + var5.xPosition + ", " + var5.zPosition + ")");
            par4NBTTagCompound.setInteger("xPos", par2);
            par4NBTTagCompound.setInteger("zPos", par3);
            var5 = ChunkLoader.loadChunkIntoWorldFromCompound(par1World, par4NBTTagCompound.getCompoundTag("Level"));
        }

        return var5;
    }

    public void saveChunk(World par1World, Chunk par2Chunk)
    {
        par1World.checkSessionLock();
        File var3 = this.chunkFile(par2Chunk.xPosition, par2Chunk.zPosition);

        if (var3.exists())
        {
            par1World.sizeOnDisk -= var3.length();
        }

        try
        {
            File var4 = new File(this.saveLocation, "tmp_chunk.dat");
            FileOutputStream var5 = new FileOutputStream(var4);
            NBTTagCompound var6 = new NBTTagCompound();
            NBTTagCompound var7 = new NBTTagCompound();
            var6.setTag("Level", var7);
            this.storeChunkInCompound(par2Chunk, par1World, var7);
            this.beforeSave(new ChunkCoordIntPair(par2Chunk.xPosition, par2Chunk.zPosition), var6);
            CompressedStreamTools.writeGzippedCompoundToOutputStream(var6, var5);
            var5.close();

            if (var3.exists())
            {
                var3.delete();
            }

            var4.renameTo(var3);
            par1World.sizeOnDisk += var3.length();
        }
        catch (Exception var8)
        {
            var8.printStackTrace();
        }
    }

    /** Called with a chunk's tag (root, with the chunk in "Level") right before it is written. */
    protected void beforeSave(ChunkCoordIntPair chunk, NBTTagCompound tag)
    {
    }
}
//#elif MC < 1.0
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;

/**
 * The chunk loader KirCatchUpChunkLoader extends, for Beta 1.7.3. There is no Anvil before 1.2: Beta 1.7.3
 * loads and saves chunks with McRegionChunkLoader (region files, written straight away). This is a copy of it with the
 * two hooks the 1.3 one has over AnvilChunkLoader: checkedReadChunkFromNBT turns a chunk's tag into the chunk
 * (vanilla's checks), and beforeSave gets a chunk's tag right before it is written. Chunks are read and written exactly
 * as vanilla does.
 */
public class KirAnvilChunkLoaderBase extends McRegionChunkLoader
{
    private final File saveLocation;

    public KirAnvilChunkLoaderBase(File saveLocation)
    {
        super(saveLocation);
        this.saveLocation = saveLocation;
    }

    public Chunk loadChunk(World par1World, int par2, int par3) throws IOException
    {
        DataInputStream var4 = RegionFileCache.getChunkInputStream(this.saveLocation, par2, par3);
        return var4 != null ? this.checkedReadChunkFromNBT(par1World, par2, par3, CompressedStreamTools.func_1141_a(var4)) : null;
    }

    /** Makes the chunk at x, z from its saved tag (root, with the chunk in "Level"), or null if the tag has none. */
    protected Chunk checkedReadChunkFromNBT(World par1World, int par2, int par3, NBTTagCompound par4NBTTagCompound)
    {
        if (!par4NBTTagCompound.hasKey("Level"))
        {
            System.out.println("Chunk file at " + par2 + "," + par3 + " is missing level data, skipping");
            return null;
        }

        if (!par4NBTTagCompound.getCompoundTag("Level").hasKey("Blocks"))
        {
            System.out.println("Chunk file at " + par2 + "," + par3 + " is missing block data, skipping");
            return null;
        }

        Chunk var5 = ChunkLoader.loadChunkIntoWorldFromCompound(par1World, par4NBTTagCompound.getCompoundTag("Level"));

        if (!var5.isAtLocation(par2, par3))
        {
            System.out.println("Chunk file at " + par2 + "," + par3 + " is in the wrong location; relocating. (Expected " + par2 + ", " + par3 + ", got " + var5.xPosition + ", " + var5.zPosition + ")");
            par4NBTTagCompound.setInteger("xPos", par2);
            par4NBTTagCompound.setInteger("zPos", par3);
            var5 = ChunkLoader.loadChunkIntoWorldFromCompound(par1World, par4NBTTagCompound.getCompoundTag("Level"));
        }

        var5.func_25124_i();
        return var5;
    }

    public void saveChunk(World par1World, Chunk par2Chunk) throws IOException
    {
        par1World.checkSessionLock();

        try
        {
            NBTTagCompound var3 = new NBTTagCompound();
            NBTTagCompound var4 = new NBTTagCompound();
            var3.setTag("Level", var4);
            ChunkLoader.storeChunkInCompound(par2Chunk, par1World, var4);
            this.beforeSave(new ChunkCoordIntPair(par2Chunk.xPosition, par2Chunk.zPosition), var3);
            DataOutputStream var5 = RegionFileCache.getChunkOutputStream(this.saveLocation, par2Chunk.xPosition, par2Chunk.zPosition);
            CompressedStreamTools.func_1139_a(var3, var5);
            var5.close();
            WorldInfo var6 = par1World.getWorldInfo();
            var6.setSizeOnDisk(var6.getSizeOnDisk() + (long)RegionFileCache.getSizeDelta(this.saveLocation, par2Chunk.xPosition, par2Chunk.zPosition));
        }
        catch (Exception var7)
        {
            var7.printStackTrace();
        }
    }

    /** Called with a chunk's tag (root, with the chunk in "Level") right before it is written. */
    protected void beforeSave(ChunkCoordIntPair chunk, NBTTagCompound tag)
    {
    }
}
//#elif MC < 1.2
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The chunk loader KirCatchUpChunkLoader extends, for 1.0 and 1.1. There is no Anvil before 1.2: these versions'
 * worlds load and save chunks with ThreadedChunkLoader (region files, written on the file IO thread), which keeps its
 * save queue private. So this is a copy of it, with its own queue, and the two hooks the 1.3 one has over
 * AnvilChunkLoader: checkedReadChunkFromNBT turns a chunk's tag into the chunk (vanilla's checks), and beforeSave gets a
 * chunk's tag right before it is queued to be written. Chunks are read and written exactly as vanilla does.
 */
public class KirAnvilChunkLoaderBase implements IChunkLoader, IThreadedFileIO
{
    private final List queue = new ArrayList();
    private final Set queued = new HashSet();
    private final Object lock = new Object();
    private final File saveLocation;

    public KirAnvilChunkLoaderBase(File saveLocation)
    {
        this.saveLocation = saveLocation;
    }

    public Chunk loadChunk(World par1World, int par2, int par3) throws IOException
    {
        NBTTagCompound var4 = null;
        ChunkCoordIntPair var5 = new ChunkCoordIntPair(par2, par3);

        synchronized (this.lock)
        {
            if (this.queued.contains(var5))
            {
                for (int var7 = 0; var7 < this.queue.size(); ++var7)
                {
                    Pending var8 = (Pending)this.queue.get(var7);

                    if (var8.coords.equals(var5))
                    {
                        var4 = var8.tag;
                        break;
                    }
                }
            }
        }

        if (var4 == null)
        {
            DataInputStream var6 = RegionFileCache.getChunkInputStream(this.saveLocation, par2, par3);

            if (var6 == null)
            {
                return null;
            }

//#if MC < 1.1
            var4 = CompressedStreamTools.func_1141_a(var6);
//#else
            var4 = CompressedStreamTools.read(var6);
//#endif
        }

        return this.checkedReadChunkFromNBT(par1World, par2, par3, var4);
    }

    /** Makes the chunk at x, z from its saved tag (root, with the chunk in "Level"), or null if the tag has none. */
    protected Chunk checkedReadChunkFromNBT(World par1World, int par2, int par3, NBTTagCompound par4NBTTagCompound)
    {
        if (!par4NBTTagCompound.hasKey("Level"))
        {
            System.out.println("Chunk file at " + par2 + "," + par3 + " is missing level data, skipping");
            return null;
        }

        if (!par4NBTTagCompound.getCompoundTag("Level").hasKey("Blocks"))
        {
            System.out.println("Chunk file at " + par2 + "," + par3 + " is missing block data, skipping");
            return null;
        }

        Chunk var5 = ChunkLoader.loadChunkIntoWorldFromCompound(par1World, par4NBTTagCompound.getCompoundTag("Level"));

        if (!var5.isAtLocation(par2, par3))
        {
            System.out.println("Chunk file at " + par2 + "," + par3 + " is in the wrong location; relocating. (Expected " + par2 + ", " + par3 + ", got " + var5.xPosition + ", " + var5.zPosition + ")");
            par4NBTTagCompound.setInteger("xPos", par2);
            par4NBTTagCompound.setInteger("zPos", par3);
            var5 = ChunkLoader.loadChunkIntoWorldFromCompound(par1World, par4NBTTagCompound.getCompoundTag("Level"));
        }

//#if MC < 1.1
        var5.func_25124_i();
//#else
        var5.removeUnknownBlocks();
//#endif
        return var5;
    }

    public void saveChunk(World par1World, Chunk par2Chunk)
    {
        par1World.checkSessionLock();

        try
        {
            NBTTagCompound var3 = new NBTTagCompound();
            NBTTagCompound var4 = new NBTTagCompound();
            var3.setTag("Level", var4);
            ChunkLoader.storeChunkInCompound(par2Chunk, par1World, var4);
//#if MC < 1.1
            ChunkCoordIntPair var5 = par2Chunk.func_40740_k();
//#else
            ChunkCoordIntPair var5 = par2Chunk.getChunkCoordIntPair();
//#endif
            this.beforeSave(var5, var3);
            this.queue(var5, var3);
        }
        catch (Exception var6)
        {
            var6.printStackTrace();
        }
    }

    /** Called with a chunk's tag (root, with the chunk in "Level") right before it is queued to be written. */
    protected void beforeSave(ChunkCoordIntPair chunk, NBTTagCompound tag)
    {
    }

    private void queue(ChunkCoordIntPair coords, NBTTagCompound tag)
    {
        synchronized (this.lock)
        {
            if (this.queued.contains(coords))
            {
                for (int var4 = 0; var4 < this.queue.size(); ++var4)
                {
                    if (((Pending)this.queue.get(var4)).coords.equals(coords))
                    {
                        this.queue.set(var4, new Pending(coords, tag));
                        return;
                    }
                }
            }

            this.queue.add(new Pending(coords, tag));
            this.queued.add(coords);
//#if MC < 1.1
            ThreadedFileIOBase.field_40573_a.func_40567_a(this);
//#else
            ThreadedFileIOBase.threadedIOInstance.queueIO(this);
//#endif
        }
    }

    /** Writes the next queued chunk; false once there are none (IThreadedFileIO, on the file IO thread). */
//#if MC < 1.1
    public boolean func_40550_A_()
//#else
    public boolean writeNextIO()
//#endif
    {
        Pending var1;

        synchronized (this.lock)
        {
            if (this.queue.isEmpty())
            {
                return false;
            }

            var1 = (Pending)this.queue.remove(0);
            this.queued.remove(var1.coords);
        }

        try
        {
            DataOutputStream var2 = RegionFileCache.getChunkOutputStream(this.saveLocation, var1.coords.chunkXPos, var1.coords.chunkZPos);
            CompressedStreamTools.writeTo(var1.tag, var2);
            var2.close();
        }
        catch (Exception var4)
        {
            var4.printStackTrace();
        }

        return true;
    }

    public void saveExtraChunkData(World par1World, Chunk par2Chunk)
    {
    }

    public void func_814_a()
    {
    }

    public void saveExtraData()
    {
    }

    private static class Pending
    {
        final ChunkCoordIntPair coords;
        final NBTTagCompound tag;

        Pending(ChunkCoordIntPair coords, NBTTagCompound tag)
        {
            this.coords = coords;
            this.tag = tag;
        }
    }
}
//#else
import java.io.File;

/**
 * AnvilChunkLoader for KirCatchUpChunkLoader: the method that queues a chunk's NBT to be written (func_48446_a in 1.2.5,
 * func_75824_a in 1.3 and 1.4, addChunkToPending from 1.5) hands it to beforeSave first. In 1.2.5 the method that turns
 * a chunk's tag into the chunk (func_48443_a) is checkedReadChunkFromNBT, as 1.3 names it.
 */
public class KirAnvilChunkLoaderBase extends AnvilChunkLoader
{
    public KirAnvilChunkLoaderBase(File saveLocation)
    {
        super(saveLocation);
    }

//#if MC < 1.3
    protected Chunk func_48443_a(World par1World, int par2, int par3, NBTTagCompound par4NBTTagCompound)
//#elif MC < 1.5
    protected void func_75824_a(ChunkCoordIntPair par1ChunkCoordIntPair, NBTTagCompound par2NBTTagCompound)
//#else
    protected void addChunkToPending(ChunkCoordIntPair par1ChunkCoordIntPair, NBTTagCompound par2NBTTagCompound)
//#endif
    {
//#if MC < 1.3
        return this.checkedReadChunkFromNBT(par1World, par2, par3, par4NBTTagCompound);
//#else
        this.beforeSave(par1ChunkCoordIntPair, par2NBTTagCompound);
//#endif
//#if MC >= 1.3 && MC < 1.5
        super.func_75824_a(par1ChunkCoordIntPair, par2NBTTagCompound);
//#elif MC >= 1.5
        super.addChunkToPending(par1ChunkCoordIntPair, par2NBTTagCompound);
//#endif
    }

//#if MC < 1.3
    /** Makes the chunk at x, z from its saved tag (root, with the chunk in "Level"), or null: vanilla's. */
    protected Chunk checkedReadChunkFromNBT(World par1World, int par2, int par3, NBTTagCompound par4NBTTagCompound)
    {
        return super.func_48443_a(par1World, par2, par3, par4NBTTagCompound);
    }

    protected void func_48446_a(ChunkCoordIntPair par1ChunkCoordIntPair, NBTTagCompound par2NBTTagCompound)
    {
        this.beforeSave(par1ChunkCoordIntPair, par2NBTTagCompound);
        super.func_48446_a(par1ChunkCoordIntPair, par2NBTTagCompound);
    }

    /** Called with a chunk's tag (root, with the chunk in "Level") right before it is queued to be written. */
//#else
    /** Called with a chunk's NBT right before it is queued to be written. */
//#endif
    protected void beforeSave(ChunkCoordIntPair chunk, NBTTagCompound tag)
    {
    }
}
//#endif
