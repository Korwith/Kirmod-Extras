package net.minecraft.src;

import java.io.File;

/**
 * AnvilChunkLoader (Minecraft 1.2.5 copy) for KirCatchUpChunkLoader: the method that turns a chunk's tag into the chunk
 * (func_48443_a in this version) is checkedReadChunkFromNBT, as 1.3 names it, and the one that queues a chunk's tag to
 * be written (func_48446_a) hands it to beforeSave first.
 */
public class KirAnvilChunkLoaderBase extends AnvilChunkLoader
{
    public KirAnvilChunkLoaderBase(File saveLocation)
    {
        super(saveLocation);
    }

    protected Chunk func_48443_a(World par1World, int par2, int par3, NBTTagCompound par4NBTTagCompound)
    {
        return this.checkedReadChunkFromNBT(par1World, par2, par3, par4NBTTagCompound);
    }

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
    protected void beforeSave(ChunkCoordIntPair chunk, NBTTagCompound tag)
    {
    }
}
