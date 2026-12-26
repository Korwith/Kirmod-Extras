package net.minecraft.src;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * Shears Harvesting: lets shears collect foliage blocks (tall grass, dead bush, vines) on versions where
 * they normally can't, adding parity with later Minecraft versions. In many old versions only silk touch
 * can collect these; this module makes shears work too.
 *
 * Uses per-tick tracking on the server side: each tick, it records foliage blocks near the player while
 * the player holds shears. Next tick, any that became air are presumed broken by the player: the vanilla
 * drops nearby are removed and replaced with the block item.
 *
 * Not available before Beta 1.7 (shears were added in Beta 1.7).
 */
public class KirModuleShearsHarvest extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    private final List trackedBlocks = new ArrayList();

    public KirModuleShearsHarvest()
    {
        super("shearsHarvest", "Shears Harvesting", "Shears Harvesting", 0, "shearsharvest", "shears");
//#if MC < b1.7
        this.unavailableBecause("Shears were added in Beta 1.7.");
//#endif
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_FARMING;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Lets shears collect foliage blocks (tall grass, dead bush, vines) as items, like in later Minecraft versions.",
            describeValue("Off", "vanilla shears behaviour."),
            describeValue("On", "shears collect foliage blocks that normally only drop seeds or nothing.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean hasServerPlayerTick()
    {
        return this.getValue() == 1;
    }

    public void update(Minecraft mc)
    {
        KirWorldHook.installAll(mc);
    }

    public void onServerPlayerTick(EntityPlayer player)
    {
        World world = player.worldObj;

        if (this.getValue() == 0 || !KirExtrasCompat.isServerWorld(world))
        {
            this.trackedBlocks.clear();
            return;
        }

        boolean var3 = KirExtrasCompat.isShears(player.inventory.getCurrentItem());

        if (var3)
        {
            for (int var4 = 0; var4 < this.trackedBlocks.size(); ++var4)
            {
                int[] var5 = (int[])this.trackedBlocks.get(var4);
                int var6 = KirCompat.blockIdAt(world, var5[0], var5[1], var5[2]);

                if (var6 == 0)
                {
                    replaceDrops(world, var5[0], var5[1], var5[2], var5[3], var5[4]);
                }
            }
        }

        this.trackedBlocks.clear();

        if (!var3)
        {
            return;
        }

        int var7 = MathHelper.floor_double(player.posX);
        int var8 = MathHelper.floor_double(player.posY);
        int var9 = MathHelper.floor_double(player.posZ);

        for (int var10 = -5; var10 <= 5; ++var10)
        {
            for (int var11 = -3; var11 <= 3; ++var11)
            {
                for (int var12 = -5; var12 <= 5; ++var12)
                {
                    int var13 = var7 + var10;
                    int var14 = var8 + var11;
                    int var15 = var9 + var12;
                    int var16 = KirCompat.blockIdAt(world, var13, var14, var15);

                    if (KirExtrasCompat.isFoliageBlock(var16))
                    {
                        this.trackedBlocks.add(new int[] {var13, var14, var15, var16, KirExtrasCompat.blockMeta(world, var13, var14, var15)});
                    }
                }
            }
        }
    }

    private static void replaceDrops(World world, int x, int y, int z, int blockId, int meta)
    {
        AxisAlignedBB var6 = KirExtrasCompat.boundingBox((double)x - 1.0D, (double)y - 1.0D, (double)z - 1.0D, (double)x + 2.0D, (double)y + 2.0D, (double)z + 2.0D);
        List var7 = KirExtrasCompat.entitiesInBox(world, EntityItem.class, var6);

        for (int var8 = 0; var8 < var7.size(); ++var8)
        {
            EntityItem var9 = (EntityItem)var7.get(var8);

            if (KirExtrasCompat.pickupDelayed(var9))
            {
                KirExtrasCompat.setDead(var9);
            }
        }

        ItemStack var10 = KirExtrasCompat.foliageDrop(blockId, meta);

        if (var10 != null)
        {
            EntityItem var11 = new EntityItem(world, (double)x + 0.5D, (double)y + 0.5D, (double)z + 0.5D, var10);
            KirExtrasCompat.spawnEntity(world, var11);
        }
    }
}
