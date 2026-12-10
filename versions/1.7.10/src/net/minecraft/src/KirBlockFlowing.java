package net.minecraft.src;

import java.util.Random;

/**
 * Flowing water and lava for Lava Decay and Infinite Water (from the LavaDecay mod, which replaced
 * BlockFlowing itself). flowing water and lava (ids 8 and 10) are swapped for these with
 * KirUtil.replaceBlock the first time either module is installed.
 *
 * While both settings are vanilla, updateTick is vanilla's (super), so the blocks behave exactly as
 * before, Forge or not. Otherwise it is a copy of vanilla's with two changes:
 * - Lava Decay "Fast": lava that is drying up (its level dropping) does so every tick, like water,
 *   instead of skipping 3 ticks in 4. Lava left behind by a removed source drains quickly.
 * - Infinite Water "Off": flowing water between two sources no longer becomes a source.
 *
 * The helpers vanilla keeps private are copied here, with their own flow arrays. This is the copy of 1.7's
 * BlockDynamicLiquid (blocks are objects; its MCP names the helpers func_149804_e and the like): layers/liquids-1.3 has
 * 1.3's and 1.4's BlockFlowing, layers/liquids-1.5 1.5's and 1.6's.
 */
public class KirBlockFlowing extends BlockDynamicLiquid
{
    private int adjacentSources = 0;
    private final boolean[] optimalFlow = new boolean[4];
    private final int[] flowCosts = new int[4];

    public KirBlockFlowing(Material par2Material)
    {
        super(par2Material);
    }

    /** Swaps flowing water and lava (ids 8 and 10) for KirBlockFlowings; once, for both modules. */
    static void installAll()
    {
        if (isInstalled())
        {
            return;
        }

        replace(8, "flowing water");
        replace(10, "flowing lava");
    }

    private static void replace(int id, String name)
    {
        Block var2 = KirCompat.block(id);

        if (var2 == null)
        {
            return;
        }

        try
        {
            KirUtil.replaceBlock(var2, new KirBlockFlowing(KirExtrasCompat.material(var2)));
        }
        catch (Exception var4)
        {
            KirCompat.putBlock(var2, var2);
            KirUtil.log("Could not replace " + name, var4);
        }
    }

    public static boolean isInstalled()
    {
        return KirCompat.block(8) instanceof KirBlockFlowing || KirCompat.block(10) instanceof KirBlockFlowing;
    }

    private static boolean fastLava()
    {
        return mod_KirmodExtras.LAVA_DECAY.isEnabled() && mod_KirmodExtras.LAVA_DECAY.getValue() == 1;
    }

    private static boolean infiniteWater()
    {
        return !mod_KirmodExtras.INFINITE_WATER.isEnabled() || mod_KirmodExtras.INFINITE_WATER.getValue() == 0;
    }

    public void updateTick(World par1World, int par2, int par3, int par4, Random par5Random)
    {
        boolean var6 = this.blockMaterial == Material.lava;

        if (var6 ? !fastLava() : infiniteWater())
        {
            super.updateTick(par1World, par2, par3, par4, par5Random);
            return;
        }

        // Only reached with Lava Decay Fast (lava) or Infinite Water Off (water): vanilla's lava slow-down, which
        // waits 4 times longer for 3 drying steps in 4, never applies here, nor does water's source forming.
        int var7 = this.func_149804_e(par1World, par2, par3, par4);
        byte var8 = 1;

        if (var6 && !par1World.provider.isHellWorld)
        {
            var8 = 2;
        }

        int var10;

        if (var7 > 0)
        {
            this.adjacentSources = 0;
            int var11 = this.smallestFlowDecay(par1World, par2 - 1, par3, par4, -100);
            var11 = this.smallestFlowDecay(par1World, par2 + 1, par3, par4, var11);
            var11 = this.smallestFlowDecay(par1World, par2, par3, par4 - 1, var11);
            var11 = this.smallestFlowDecay(par1World, par2, par3, par4 + 1, var11);
            var10 = var11 + var8;

            if (var10 >= 8 || var11 < 0)
            {
                var10 = -1;
            }

            if (this.func_149804_e(par1World, par2, par3 + 1, par4) >= 0)
            {
                int var12 = this.func_149804_e(par1World, par2, par3 + 1, par4);
                var10 = var12 >= 8 ? var12 : var12 + 8;
            }

            if (var10 == var7)
            {
                this.makeStill(par1World, par2, par3, par4);
            }
            else
            {
                var7 = var10;

                if (var10 < 0)
                {
                    par1World.setBlockToAir(par2, par3, par4);
                }
                else
                {
                    par1World.setBlockMetadataWithNotify(par2, par3, par4, var10, 2);
                    par1World.scheduleBlockUpdate(par2, par3, par4, this, this.func_149738_a(par1World));
                    par1World.notifyBlocksOfNeighborChange(par2, par3, par4, this);
                }
            }
        }
        else
        {
            this.makeStill(par1World, par2, par3, par4);
        }

        if (this.canDisplace(par1World, par2, par3 - 1, par4))
        {
            if (var6 && par1World.getBlock(par2, par3 - 1, par4).getMaterial() == Material.water)
            {
                par1World.setBlock(par2, par3 - 1, par4, KirCompat.block(1));
                this.func_149799_m(par1World, par2, par3 - 1, par4);
                return;
            }

            this.flowInto(par1World, par2, par3 - 1, par4, var7 >= 8 ? var7 : var7 + 8);
        }
        else if (var7 >= 0 && (var7 == 0 || this.blocksFlow(par1World, par2, par3 - 1, par4)))
        {
            boolean[] var13 = this.optimalDirections(par1World, par2, par3, par4);
            var10 = var7 >= 8 ? 1 : var7 + var8;

            if (var10 >= 8)
            {
                return;
            }

            if (var13[0])
            {
                this.flowInto(par1World, par2 - 1, par3, par4, var10);
            }

            if (var13[1])
            {
                this.flowInto(par1World, par2 + 1, par3, par4, var10);
            }

            if (var13[2])
            {
                this.flowInto(par1World, par2, par3, par4 - 1, var10);
            }

            if (var13[3])
            {
                this.flowInto(par1World, par2, par3, par4 + 1, var10);
            }
        }
    }

    /** Vanilla's func_149811_n: turns this block into the still liquid (the next block ID). */
    private void makeStill(World world, int x, int y, int z)
    {
        int var5 = world.getBlockMetadata(x, y, z);
        world.setBlock(x, y, z, Block.getBlockById(Block.getIdFromBlock(this) + 1), var5, 2);
    }

    private void flowInto(World world, int x, int y, int z, int level)
    {
        if (this.canDisplace(world, x, y, z))
        {
            Block var6 = world.getBlock(x, y, z);

            if (this.blockMaterial == Material.lava)
            {
                this.func_149799_m(world, x, y, z);
            }
            else
            {
                var6.dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
            }

            world.setBlock(x, y, z, this, level, 3);
        }
    }

    private int flowCost(World world, int x, int y, int z, int depth, int from)
    {
        int var7 = 1000;

        for (int var8 = 0; var8 < 4; ++var8)
        {
            if ((var8 != 0 || from != 1) && (var8 != 1 || from != 0) && (var8 != 2 || from != 3) && (var8 != 3 || from != 2))
            {
                int var9 = x + (var8 == 0 ? -1 : (var8 == 1 ? 1 : 0));
                int var10 = z + (var8 == 2 ? -1 : (var8 == 3 ? 1 : 0));

                if (!this.blocksFlow(world, var9, y, var10) && (world.getBlock(var9, y, var10).getMaterial() != this.blockMaterial || world.getBlockMetadata(var9, y, var10) != 0))
                {
                    if (!this.blocksFlow(world, var9, y - 1, var10))
                    {
                        return depth;
                    }

                    if (depth < 4)
                    {
                        int var11 = this.flowCost(world, var9, y, var10, depth + 1, var8);

                        if (var11 < var7)
                        {
                            var7 = var11;
                        }
                    }
                }
            }
        }

        return var7;
    }

    private boolean[] optimalDirections(World world, int x, int y, int z)
    {
        for (int var5 = 0; var5 < 4; ++var5)
        {
            this.flowCosts[var5] = 1000;
            int var6 = x + (var5 == 0 ? -1 : (var5 == 1 ? 1 : 0));
            int var7 = z + (var5 == 2 ? -1 : (var5 == 3 ? 1 : 0));

            if (!this.blocksFlow(world, var6, y, var7) && (world.getBlock(var6, y, var7).getMaterial() != this.blockMaterial || world.getBlockMetadata(var6, y, var7) != 0))
            {
                this.flowCosts[var5] = this.blocksFlow(world, var6, y - 1, var7) ? this.flowCost(world, var6, y, var7, 1, var5) : 0;
            }
        }

        int var8 = this.flowCosts[0];

        for (int var9 = 1; var9 < 4; ++var9)
        {
            if (this.flowCosts[var9] < var8)
            {
                var8 = this.flowCosts[var9];
            }
        }

        for (int var10 = 0; var10 < 4; ++var10)
        {
            this.optimalFlow[var10] = this.flowCosts[var10] == var8;
        }

        return this.optimalFlow;
    }

    /** Wooden and iron doors, standing signs, ladders and sugar cane stop liquids; so does whatever blocks movement. */
    private boolean blocksFlow(World world, int x, int y, int z)
    {
        Block var5 = world.getBlock(x, y, z);
        int var6 = Block.getIdFromBlock(var5);

        if (var6 == 64 || var6 == 71 || var6 == 63 || var6 == 65 || var6 == 83)
        {
            return true;
        }

        Material var7 = var5.getMaterial();
        return var7 == Material.Portal ? true : var7.blocksMovement();
    }

    private int smallestFlowDecay(World world, int x, int y, int z, int smallest)
    {
        int var6 = this.func_149804_e(world, x, y, z);

        if (var6 < 0)
        {
            return smallest;
        }

        if (var6 == 0)
        {
            ++this.adjacentSources;
        }

        if (var6 >= 8)
        {
            var6 = 0;
        }

        return smallest >= 0 && var6 >= smallest ? smallest : var6;
    }

    private boolean canDisplace(World world, int x, int y, int z)
    {
        Material var5 = world.getBlock(x, y, z).getMaterial();
        return var5 == this.blockMaterial ? false : (var5 == Material.lava ? false : !this.blocksFlow(world, x, y, z));
    }
}
