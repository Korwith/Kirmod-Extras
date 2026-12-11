package net.minecraft.src;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;

/**
 * The chunk loader KirCatchUpChunkLoader extends (Minecraft Beta 1.7.3 copy). There is no Anvil before 1.2: Beta 1.7.3
 * loads and saves chunks with McRegionChunkLoader (region files, written straight away). This is a copy of it with the
 * two hooks the 1.3 copy has over AnvilChunkLoader: checkedReadChunkFromNBT turns a chunk's tag into the chunk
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
