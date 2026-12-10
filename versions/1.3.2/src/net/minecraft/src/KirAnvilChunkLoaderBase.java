package net.minecraft.src;

import java.io.File;

/**
 * AnvilChunkLoader (Minecraft 1.3.2 copy) for KirCatchUpChunkLoader: the method that queues a chunk's NBT to be
 * written (func_75824_a in this version) hands it to beforeSave first.
 */
public class KirAnvilChunkLoaderBase extends AnvilChunkLoader
{
    public KirAnvilChunkLoaderBase(File saveLocation)
    {
        super(saveLocation);
    }

    protected void func_75824_a(ChunkCoordIntPair par1ChunkCoordIntPair, NBTTagCompound par2NBTTagCompound)
    {
        this.beforeSave(par1ChunkCoordIntPair, par2NBTTagCompound);
        super.func_75824_a(par1ChunkCoordIntPair, par2NBTTagCompound);
    }

    /** Called with a chunk's NBT right before it is queued to be written. */
    protected void beforeSave(ChunkCoordIntPair chunk, NBTTagCompound tag)
    {
    }
}
