package net.minecraft.src;

/**
 * BlockLog (Minecraft 1.6.4 copy) for KirModuleVerticalLogs.KirBlockLog: vanilla's onBlockPlacedBy, whose arguments
 * change between versions, asks onPlaced first and is vanilla's only where that returns false.
 */
public class KirBlockLogBase extends BlockLog
{
    public KirBlockLogBase(int id)
    {
        super(id);
    }

    public void onBlockPlacedBy(World par1World, int par2, int par3, int par4, EntityLivingBase par5EntityLivingBase, ItemStack par6ItemStack)
    {
        if (!this.onPlaced(par1World, par2, par3, par4, par5EntityLivingBase))
        {
            super.onBlockPlacedBy(par1World, par2, par3, par4, par5EntityLivingBase, par6ItemStack);
        }
    }

    /** A log was placed by entity at x, y, z; true if this placed it, false for vanilla's placement. */
    protected boolean onPlaced(World world, int x, int y, int z, Entity entity)
    {
        return false;
    }
}
