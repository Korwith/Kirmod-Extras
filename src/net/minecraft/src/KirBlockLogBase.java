//#if MC >= 1.3
package net.minecraft.src;

/**
 * The log for KirModuleVerticalLogs.KirBlockLog: vanilla's onBlockPlacedBy, whose arguments change between versions,
 * asks onPlaced first and is vanilla's only where that returns false. From 1.7 the log is BlockOldLog, the oak, spruce,
 * birch and jungle logs (id 17; acacia and dark oak are BlockNewLog, 162, and stay vanilla); 1.7 turns a log by the
 * face it is placed against (onBlockPlaced), and onBlockPlacedBy, which comes after it, asks onPlaced, which may make it
 * upright. 1.8 does the same with block states (onBlockPlacedBy takes the position and the state placed).
 */
//#if MC < 1.7
public class KirBlockLogBase extends BlockLog
//#else
public class KirBlockLogBase extends BlockOldLog
//#endif
{
    /** id: the block's id, which 1.7's constructors no longer take. */
    public KirBlockLogBase(int id)
    {
//#if MC < 1.7
        super(id);
//#else
        super();
//#endif
    }

//#if MC < 1.5
    public void onBlockPlacedBy(World par1World, int par2, int par3, int par4, EntityLiving par5EntityLiving)
//#elif MC < 1.6
    public void onBlockPlacedBy(World par1World, int par2, int par3, int par4, EntityLiving par5EntityLiving, ItemStack par6ItemStack)
//#elif MC < 1.8
    public void onBlockPlacedBy(World par1World, int par2, int par3, int par4, EntityLivingBase par5EntityLivingBase, ItemStack par6ItemStack)
//#else
    public void onBlockPlacedBy(World par1World, BlockPos pos, IBlockState state, EntityLivingBase par5EntityLivingBase, ItemStack par6ItemStack)
//#endif
    {
//#if MC >= 1.8
        int par2 = pos.getX();
        int par3 = pos.getY();
        int par4 = pos.getZ();
//#endif
//#if MC < 1.6
        if (!this.onPlaced(par1World, par2, par3, par4, par5EntityLiving))
//#else
        if (!this.onPlaced(par1World, par2, par3, par4, par5EntityLivingBase))
//#endif
        {
//#if MC < 1.5
            super.onBlockPlacedBy(par1World, par2, par3, par4, par5EntityLiving);
//#elif MC < 1.6
            super.onBlockPlacedBy(par1World, par2, par3, par4, par5EntityLiving, par6ItemStack);
//#elif MC < 1.8
            super.onBlockPlacedBy(par1World, par2, par3, par4, par5EntityLivingBase, par6ItemStack);
//#else
            super.onBlockPlacedBy(par1World, pos, state, par5EntityLivingBase, par6ItemStack);
//#endif
        }
    }

    /** A log was placed by entity at x, y, z; true if this placed it, false for vanilla's placement. */
    protected boolean onPlaced(World world, int x, int y, int z, Entity entity)
    {
        return false;
    }
}
//#endif
