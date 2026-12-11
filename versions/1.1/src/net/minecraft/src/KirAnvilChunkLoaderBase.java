package net.minecraft.src;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The chunk loader KirCatchUpChunkLoader extends (Minecraft 1.1 copy). There is no Anvil before 1.2: this version's
 * worlds load and save chunks with ThreadedChunkLoader (region files, written on the file IO thread), which keeps its
 * save queue private. So this is a copy of it, with its own queue, and the two hooks the 1.3 copy has over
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

            var4 = CompressedStreamTools.read(var6);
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

        var5.removeUnknownBlocks();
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
            ChunkCoordIntPair var5 = par2Chunk.getChunkCoordIntPair();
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
            ThreadedFileIOBase.threadedIOInstance.queueIO(this);
        }
    }

    /** Writes the next queued chunk; false once there are none (IThreadedFileIO, on the file IO thread). */
    public boolean writeNextIO()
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
