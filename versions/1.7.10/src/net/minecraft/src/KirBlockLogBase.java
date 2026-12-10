package net.minecraft.src;

/**
 * The log (Minecraft 1.7.10 copy) for KirModuleVerticalLogs.KirBlockLog: from 1.7 BlockOldLog, the oak, spruce, birch
 * and jungle logs (id 17; acacia and dark oak are BlockNewLog, 162, and stay vanilla). 1.7 turns a log by the face it
 * is placed against (onBlockPlaced); onBlockPlacedBy, which comes after it, asks onPlaced, which may make it upright.
 */
public class KirBlockLogBase extends BlockOldLog
{
    /** id: the block's id, which 1.7's constructors no longer take. */
    public KirBlockLogBase(int id)
    {
        super();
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
