package net.minecraft.src;

import java.util.Random;

/**
 * Flowing water and lava for Lava Decay and Infinite Water (from the LavaDecay mod, which replaced BlockFlowing
 * itself). Flowing water and lava (Block.waterMoving and Block.lavaMoving, ids 8 and 10) are swapped for these with
 * KirUtil.replaceBlock the first time either module is installed.
 *
 * While both settings are vanilla, updateTick is vanilla's (super), so the blocks behave exactly as
 * before, Forge or not. Otherwise it is a copy of vanilla's with two changes:
 * - Lava Decay "Fast": lava that is drying up (its level dropping) does so every tick, like water,
 *   instead of skipping 3 ticks in 4. Lava left behind by a removed source drains quickly.
 * - Infinite Water "Off": flowing water between two sources no longer becomes a source.
 *
 * The helpers vanilla keeps private are copied here, with their own flow arrays, as each version has them: before 1.3
 * BlockFlowing is 1.3's under older names (Beta 1.7.3's but for lava flowing down onto water, which only makes stone
 * from 1.0); 1.5 and 1.6 update blocks with flags and take tickRate(World); 1.7's is BlockDynamicLiquid (blocks are
 * objects; its MCP names the helpers func_149804_e and the like); 1.8's works on block positions and states (LEVEL).
 */
//#if MC < 1.7
public class KirBlockFlowing extends BlockFlowing
//#else
public class KirBlockFlowing extends BlockDynamicLiquid
//#endif
{
    private int adjacentSources = 0;
    private final boolean[] optimalFlow = new boolean[4];
    private final int[] flowCosts = new int[4];

//#if MC < 1.7
    public KirBlockFlowing(int par1, Material par2Material)
//#else
    public KirBlockFlowing(Material par2Material)
//#endif
    {
//#if MC < 1.7
        super(KirUtil.constructSlot(par1), par2Material);
//#else
        super(par2Material);
//#endif
    }

    /** Swaps flowing water and lava (ids 8 and 10) for KirBlockFlowings; once, for both modules. */
    static void installAll()
    {
//#if MC < 1.7
        if (Block.waterMoving instanceof KirBlockFlowing || Block.lavaMoving instanceof KirBlockFlowing)
//#else
        if (isInstalled())
//#endif
        {
            return;
        }

//#if MC < 1.3
        replace(Block.waterMoving, "waterMoving");
        replace(Block.lavaMoving, "lavaMoving");
//#elif MC < 1.7
        replace(Block.waterMoving, "waterMoving", "A");
        replace(Block.lavaMoving, "lavaMoving", "C");
//#else
        replace(8, "flowing water");
        replace(10, "flowing lava");
//#endif
    }

//#if MC < 1.3
    private static void replace(Block original, String name)
//#elif MC < 1.7
    private static void replace(Block original, String mcpName, String obfName)
//#else
    private static void replace(int id, String name)
//#endif
    {
//#if MC >= 1.7
        Block var2 = KirCompat.block(id);

        if (var2 == null)
        {
            return;
        }

//#endif
        try
        {
//#if MC < 1.3
            KirUtil.replaceBlock(original, new KirBlockFlowing(original.blockID, original.blockMaterial));
//#elif MC < 1.7
            KirUtil.replaceBlock(original, new KirBlockFlowing(original.blockID, original.blockMaterial), mcpName, obfName);
//#else
            KirUtil.replaceBlock(var2, new KirBlockFlowing(KirExtrasCompat.material(var2)));
//#endif
        }
        catch (Exception var4)
        {
//#if MC < 1.7
            Block.blocksList[original.blockID] = original;
//#endif
//#if MC < 1.3
            KirUtil.log("Could not replace " + name, var4);
//#elif MC < 1.7
            KirUtil.log("Could not replace " + mcpName, var4);
//#else
            KirCompat.putBlock(var2, var2);
            KirUtil.log("Could not replace " + name, var4);
//#endif
        }
    }

    public static boolean isInstalled()
    {
//#if MC < 1.7
        return Block.blocksList[Block.waterMoving.blockID] instanceof KirBlockFlowing || Block.blocksList[Block.lavaMoving.blockID] instanceof KirBlockFlowing;
//#else
        return KirCompat.block(8) instanceof KirBlockFlowing || KirCompat.block(10) instanceof KirBlockFlowing;
//#endif
    }

    private static boolean fastLava()
    {
        return mod_KirmodExtras.LAVA_DECAY.isEnabled() && mod_KirmodExtras.LAVA_DECAY.getValue() == 1;
    }

    private static boolean infiniteWater()
    {
        return !mod_KirmodExtras.INFINITE_WATER.isEnabled() || mod_KirmodExtras.INFINITE_WATER.getValue() == 0;
    }

//#if MC < 1.8
    public void updateTick(World par1World, int par2, int par3, int par4, Random par5Random)
    {
        boolean var6 = this.blockMaterial == Material.lava;

        if (var6 ? !fastLava() : infiniteWater())
        {
            super.updateTick(par1World, par2, par3, par4, par5Random);
            return;
        }

        // Only reached with Lava Decay Fast (lava) or Infinite Water Off (water): vanilla's lava slow-down, which
        // skips 3 drying steps in 4, never applies here, nor does water's source forming.
//#if MC < 1.7
        int var7 = this.getFlowDecay(par1World, par2, par3, par4);
//#else
        // waits 4 times longer for 3 drying steps in 4, never applies here, nor does water's source forming.
        int var7 = this.func_149804_e(par1World, par2, par3, par4);
//#endif
        byte var8 = 1;

        if (var6 && !KirExtrasCompat.isHellWorld(par1World))
        {
            var8 = 2;
        }

//#if MC < 1.5
        boolean var9 = true;
//#endif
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

//#if MC < 1.7
            if (this.getFlowDecay(par1World, par2, par3 + 1, par4) >= 0)
//#else
            if (this.func_149804_e(par1World, par2, par3 + 1, par4) >= 0)
//#endif
            {
//#if MC < 1.7
                int var12 = this.getFlowDecay(par1World, par2, par3 + 1, par4);
//#else
                int var12 = this.func_149804_e(par1World, par2, par3 + 1, par4);
//#endif
                var10 = var12 >= 8 ? var12 : var12 + 8;
            }

//#if MC < 1.5
            if (this.adjacentSources >= 2 && this.blockMaterial == Material.water && infiniteWater())
            {
                if (par1World.getBlockMaterial(par2, par3 - 1, par4).isSolid())
                {
                    var10 = 0;
                }
                else if (par1World.getBlockMaterial(par2, par3 - 1, par4) == this.blockMaterial && par1World.getBlockMetadata(par2, par3, par4) == 0)
                {
                    var10 = 0;
                }
            }

            if (var6 && !fastLava() && var7 < 8 && var10 < 8 && var10 > var7 && par5Random.nextInt(4) != 0)
            {
                var10 = var7;
                var9 = false;
            }

//#endif
            if (var10 == var7)
            {
//#if MC < 1.5
                if (var9)
                {
                    this.makeStill(par1World, par2, par3, par4);
                }
//#else
                this.makeStill(par1World, par2, par3, par4);
//#endif
            }
            else
            {
                var7 = var10;

                if (var10 < 0)
                {
//#if MC < 1.5
                    par1World.setBlockWithNotify(par2, par3, par4, 0);
//#else
                    par1World.setBlockToAir(par2, par3, par4);
//#endif
                }
                else
                {
//#if MC < 1.5
                    par1World.setBlockMetadataWithNotify(par2, par3, par4, var10);
//#if MC < b1.0
                    par1World.scheduleBlockUpdate(par2, par3, par4, this.blockID);
//#else
                    par1World.scheduleBlockUpdate(par2, par3, par4, this.blockID, this.tickRate());
//#endif
//#else
                    par1World.setBlockMetadataWithNotify(par2, par3, par4, var10, 2);
//#endif
//#if MC >= 1.5 && MC < 1.7
                    par1World.scheduleBlockUpdate(par2, par3, par4, this.blockID, this.tickRate(par1World));
//#endif
//#if MC < 1.7
                    par1World.notifyBlocksOfNeighborChange(par2, par3, par4, this.blockID);
//#else
                    par1World.scheduleBlockUpdate(par2, par3, par4, this, this.func_149738_a(par1World));
                    par1World.notifyBlocksOfNeighborChange(par2, par3, par4, this);
//#endif
                }
            }
        }
        else
        {
            this.makeStill(par1World, par2, par3, par4);
        }

        if (this.canDisplace(par1World, par2, par3 - 1, par4))
        {
//#if MC >= 1.0 && MC < 1.7
            if (var6 && par1World.getBlockMaterial(par2, par3 - 1, par4) == Material.water)
//#elif MC >= 1.7
            if (var6 && par1World.getBlock(par2, par3 - 1, par4).getMaterial() == Material.water)
//#endif
//#if MC >= 1.0
            {
//#endif
//#if MC >= 1.0 && MC < 1.5
                par1World.setBlockWithNotify(par2, par3 - 1, par4, Block.stone.blockID);
//#elif MC >= 1.5 && MC < 1.7
                par1World.setBlock(par2, par3 - 1, par4, Block.stone.blockID);
//#endif
//#if MC >= 1.0 && MC < 1.7
                this.triggerLavaMixEffects(par1World, par2, par3 - 1, par4);
//#elif MC >= 1.7
                par1World.setBlock(par2, par3 - 1, par4, KirCompat.block(1));
                this.func_149799_m(par1World, par2, par3 - 1, par4);
//#endif
//#if MC >= 1.0
                return;
            }

//#endif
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
//#if MC < 1.5
        world.setBlockAndMetadata(x, y, z, this.blockID + 1, var5);
        KirCompat.markBlocksForRenderUpdate(world, x, y, z, x, y, z);
//#elif MC < 1.7
        world.setBlock(x, y, z, this.blockID + 1, var5, 2);
//#else
        world.setBlock(x, y, z, Block.getBlockById(Block.getIdFromBlock(this) + 1), var5, 2);
//#endif
    }

    private void flowInto(World world, int x, int y, int z, int level)
    {
        if (this.canDisplace(world, x, y, z))
        {
//#if MC < 1.7
            int var6 = world.getBlockId(x, y, z);
//#else
            Block var6 = world.getBlock(x, y, z);
//#endif

//#if MC < 1.7
            if (var6 > 0)
//#else
            if (this.blockMaterial == Material.lava)
//#endif
            {
//#if MC < 1.7
                if (this.blockMaterial == Material.lava)
                {
                    this.triggerLavaMixEffects(world, x, y, z);
                }
                else
                {
//#endif
//#if MC < 1.0
                    Block.blocksList[var6].dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z));
//#elif MC < 1.7
                    Block.blocksList[var6].dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
//#endif
//#if MC < 1.7
                }
//#else
                this.func_149799_m(world, x, y, z);
            }
            else
            {
                var6.dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
//#endif
            }

//#if MC < 1.5
            world.setBlockAndMetadataWithNotify(x, y, z, this.blockID, level);
//#elif MC < 1.7
            world.setBlock(x, y, z, this.blockID, level, 3);
//#else
            world.setBlock(x, y, z, this, level, 3);
//#endif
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

//#if MC < 1.7
                if (!this.blocksFlow(world, var9, y, var10) && (world.getBlockMaterial(var9, y, var10) != this.blockMaterial || world.getBlockMetadata(var9, y, var10) != 0))
//#else
                if (!this.blocksFlow(world, var9, y, var10) && (world.getBlock(var9, y, var10).getMaterial() != this.blockMaterial || world.getBlockMetadata(var9, y, var10) != 0))
//#endif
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

//#if MC < 1.7
            if (!this.blocksFlow(world, var6, y, var7) && (world.getBlockMaterial(var6, y, var7) != this.blockMaterial || world.getBlockMetadata(var6, y, var7) != 0))
//#else
            if (!this.blocksFlow(world, var6, y, var7) && (world.getBlock(var6, y, var7).getMaterial() != this.blockMaterial || world.getBlockMetadata(var6, y, var7) != 0))
//#endif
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
//#if MC < 1.7
        int var5 = world.getBlockId(x, y, z);
//#else
        Block var5 = world.getBlock(x, y, z);
        int var6 = Block.getIdFromBlock(var5);
//#endif

//#if MC < 1.5
        if (var5 != Block.doorWood.blockID && var5 != Block.doorSteel.blockID && var5 != Block.signPost.blockID && var5 != Block.ladder.blockID && var5 != Block.reed.blockID)
//#elif MC < 1.7
        if (var5 != Block.doorWood.blockID && var5 != Block.doorIron.blockID && var5 != Block.signPost.blockID && var5 != Block.ladder.blockID && var5 != Block.reed.blockID)
//#else
        if (var6 == 64 || var6 == 71 || var6 == 63 || var6 == 65 || var6 == 83)
//#endif
        {
//#if MC < 1.7
            if (var5 == 0 || Block.blocksList[var5] == null)
            {
                return false;
            }

            Material var6 = Block.blocksList[var5].blockMaterial;
//#endif
//#if MC < a1.2
            // No portals before Alpha 1.2.
            return KirExtrasCompat.blocksMovement(var6);
//#elif MC < b1.0
            // Alpha's MCP leaves the portal material unnamed.
            return var6 == Material.field_4260_x ? true : KirExtrasCompat.blocksMovement(var6);
//#elif MC < 1.3
            return var6 == Material.portal ? true : KirExtrasCompat.blocksMovement(var6);
//#elif MC < 1.7
            return var6 == Material.portal ? true : var6.blocksMovement();
//#else
            return true;
//#endif
        }

//#if MC < 1.7
        return true;
//#else
        Material var7 = var5.getMaterial();
        return var7 == Material.Portal ? true : var7.blocksMovement();
//#endif
    }

    private int smallestFlowDecay(World world, int x, int y, int z, int smallest)
    {
//#if MC < 1.7
        int var6 = this.getFlowDecay(world, x, y, z);
//#else
        int var6 = this.func_149804_e(world, x, y, z);
//#endif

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
//#if MC < 1.7
        Material var5 = world.getBlockMaterial(x, y, z);
//#else
        Material var5 = world.getBlock(x, y, z).getMaterial();
//#endif
        return var5 == this.blockMaterial ? false : (var5 == Material.lava ? false : !this.blocksFlow(world, x, y, z));
    }
//#else
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        boolean var5 = this.blockMaterial == Material.lava;

        if (var5 ? !fastLava() : infiniteWater())
        {
            super.updateTick(worldIn, pos, state, rand);
            return;
        }

        // Only reached with Lava Decay Fast (lava) or Infinite Water Off (water): 1.8's BlockDynamicLiquid.updateTick
        // without its lava slow-down (4 times longer for 3 drying steps in 4) and without water's source forming.
        int var6 = ((Integer)state.getValue(LEVEL)).intValue();
        int var7 = 1;

        if (var5 && !KirExtrasCompat.isHellWorld(worldIn))
        {
            var7 = 2;
        }

        int var8 = this.tickRate(worldIn);

        if (var6 > 0)
        {
            int var9 = -100;
            this.adjacentSources = 0;

            for (int var10 = 0; var10 < 4; ++var10)
            {
                var9 = this.smallestFlowDecay(worldIn, pos.offset(EnumFacing.getHorizontal(var10)), var9);
            }

            int var11 = var9 + var7;

            if (var11 >= 8 || var9 < 0)
            {
                var11 = -1;
            }

            if (this.getLevel(worldIn, pos.up()) >= 0)
            {
                int var12 = this.getLevel(worldIn, pos.up());
                var11 = var12 >= 8 ? var12 : var12 + 8;
            }

            if (var11 == var6)
            {
                worldIn.setBlockState(pos, getStaticBlock(this.blockMaterial).getDefaultState().withProperty(LEVEL, state.getValue(LEVEL)), 2);
            }
            else
            {
                var6 = var11;

                if (var11 < 0)
                {
                    worldIn.setBlockToAir(pos);
                }
                else
                {
                    state = state.withProperty(LEVEL, Integer.valueOf(var11));
                    worldIn.setBlockState(pos, state, 2);
                    worldIn.scheduleUpdate(pos, this, var8);
                    worldIn.notifyNeighborsOfStateChange(pos, this);
                }
            }
        }
        else
        {
            worldIn.setBlockState(pos, getStaticBlock(this.blockMaterial).getDefaultState().withProperty(LEVEL, state.getValue(LEVEL)), 2);
        }

        IBlockState var13 = worldIn.getBlockState(pos.down());

        if (this.canDisplace(worldIn, pos.down(), var13))
        {
            if (var5 && var13.getBlock().getMaterial() == Material.water)
            {
                worldIn.setBlockState(pos.down(), KirCompat.block(1).getDefaultState());
                this.triggerMixEffects(worldIn, pos.down());
                return;
            }

            this.flowInto(worldIn, pos.down(), var13, var6 >= 8 ? var6 : var6 + 8);
        }
        else if (var6 >= 0 && (var6 == 0 || this.blocksFlow(worldIn, pos.down())))
        {
            boolean[] var14 = this.optimalDirections(worldIn, pos);
            int var15 = var6 >= 8 ? 1 : var6 + var7;

            if (var15 >= 8)
            {
                return;
            }

            for (int var16 = 0; var16 < 4; ++var16)
            {
                if (var14[var16])
                {
                    BlockPos var17 = pos.offset(EnumFacing.getHorizontal(var16));
                    this.flowInto(worldIn, var17, worldIn.getBlockState(var17), var15);
                }
            }
        }
    }

    private void flowInto(World world, BlockPos pos, IBlockState state, int level)
    {
        if (this.canDisplace(world, pos, state))
        {
            if (state.getBlock().getMaterial() != Material.air)
            {
                if (this.blockMaterial == Material.lava)
                {
                    this.triggerMixEffects(world, pos);
                }
                else
                {
                    state.getBlock().dropBlockAsItem(world, pos, state, 0);
                }
            }

            world.setBlockState(pos, this.getDefaultState().withProperty(LEVEL, Integer.valueOf(level)), 3);
        }
    }

    /** Whether liquid can spread into pos: nothing blocks it and it is not a source of this liquid. */
    private boolean opensAt(World world, BlockPos pos)
    {
        IBlockState var3 = world.getBlockState(pos);
        return !this.blocksFlow(world, pos) && (var3.getBlock().getMaterial() != this.blockMaterial || ((Integer)var3.getValue(LEVEL)).intValue() > 0);
    }

    private int flowCost(World world, BlockPos pos, int depth, int from)
    {
        int var5 = 1000;

        for (int var6 = 0; var6 < 4; ++var6)
        {
            EnumFacing var7 = EnumFacing.getHorizontal(var6);

            if (from >= 0 && var7 == EnumFacing.getHorizontal(from).getOpposite())
            {
                continue;
            }

            BlockPos var8 = pos.offset(var7);

            if (this.opensAt(world, var8))
            {
                if (!this.blocksFlow(world, var8.down()))
                {
                    return depth;
                }

                if (depth < 4)
                {
                    int var9 = this.flowCost(world, var8, depth + 1, var6);

                    if (var9 < var5)
                    {
                        var5 = var9;
                    }
                }
            }
        }

        return var5;
    }

    private boolean[] optimalDirections(World world, BlockPos pos)
    {
        for (int var3 = 0; var3 < 4; ++var3)
        {
            this.flowCosts[var3] = 1000;
            BlockPos var4 = pos.offset(EnumFacing.getHorizontal(var3));

            if (this.opensAt(world, var4))
            {
                this.flowCosts[var3] = this.blocksFlow(world, var4.down()) ? this.flowCost(world, var4, 1, var3) : 0;
            }
        }

        int var5 = this.flowCosts[0];

        for (int var6 = 1; var6 < 4; ++var6)
        {
            if (this.flowCosts[var6] < var5)
            {
                var5 = this.flowCosts[var6];
            }
        }

        for (int var7 = 0; var7 < 4; ++var7)
        {
            this.optimalFlow[var7] = this.flowCosts[var7] == var5;
        }

        return this.optimalFlow;
    }

    /** Doors, standing signs, ladders and sugar cane stop liquids; so does whatever blocks movement. */
    private boolean blocksFlow(World world, BlockPos pos)
    {
        Block var3 = world.getBlockState(pos).getBlock();
        int var4 = Block.getIdFromBlock(var3);

        if (var3 instanceof BlockDoor || var4 == 63 || var4 == 65 || var4 == 83)
        {
            return true;
        }

        Material var5 = var3.getMaterial();
        return var5 == Material.portal ? true : var5.blocksMovement();
    }

    private int smallestFlowDecay(World world, BlockPos pos, int smallest)
    {
        int var4 = this.getLevel(world, pos);

        if (var4 < 0)
        {
            return smallest;
        }

        if (var4 == 0)
        {
            ++this.adjacentSources;
        }

        if (var4 >= 8)
        {
            var4 = 0;
        }

        return smallest >= 0 && var4 >= smallest ? smallest : var4;
    }

    private boolean canDisplace(World world, BlockPos pos, IBlockState state)
    {
        Material var4 = state.getBlock().getMaterial();
        return var4 != this.blockMaterial && var4 != Material.lava && !this.blocksFlow(world, pos);
    }
//#endif
}
