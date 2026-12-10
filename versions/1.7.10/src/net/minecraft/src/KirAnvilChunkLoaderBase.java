package net.minecraft.src;

import java.io.File;

/**
 * AnvilChunkLoader (Minecraft 1.7.10 copy) for KirCatchUpChunkLoader: the method that queues a chunk's NBT to be
 * written (addChunkToPending in this version) hands it to beforeSave first.
 */
public class KirAnvilChunkLoaderBase extends AnvilChunkLoader
{
    public KirAnvilChunkLoaderBase(File saveLocation)
    {
        super(saveLocation);
    }

    protected void addChunkToPending(ChunkCoordIntPair par1ChunkCoordIntPair, NBTTagCompound par2NBTTagCompound)
    {
        this.beforeSave(par1ChunkCoordIntPair, par2NBTTagCompound);
        super.addChunkToPending(par1ChunkCoordIntPair, par2NBTTagCompound);
    }

    /** Called with a chunk's NBT right before it is queued to be written. */
    protected void beforeSave(ChunkCoordIntPair chunk, NBTTagCompound tag)
    {
    }
}
