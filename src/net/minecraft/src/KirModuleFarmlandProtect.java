package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * Farmland Trample Prevention: prevents farmland from turning back to dirt when jumped on.
 *
 * Uses per-tick tracking on the server side: each tick, it records farmland blocks near the player.
 * Next tick, any that turned to dirt (block 3) are reverted back to farmland (block 60) with their
 * original metadata. This handles the trample that happens when a player or mob lands on farmland.
 */
public class KirModuleFarmlandProtect extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    private final List trackedFarmland = new ArrayList();

    public KirModuleFarmlandProtect()
    {
        super("farmlandProtect", "Farmland Protect", "Farmland Protect", 0, "farmlandprotect", "farmland");
    }

    public String getCategory()
    {
        return KirModule.CATEGORY_WORLD;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Prevents farmland from turning back to dirt when jumped on.",
            describeValue("Off", "vanilla farmland trampling."),
            describeValue("On", "farmland stays tilled when jumped on.")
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

    public void onServerPlayerTick(EntityPlayer player, World world)
    {
        if (this.getValue() == 0 || !KirExtrasCompat.isServerWorld(world))
        {
            this.trackedFarmland.clear();
            return;
        }

        for (int var3 = 0; var3 < this.trackedFarmland.size(); ++var3)
        {
            int[] var4 = (int[])this.trackedFarmland.get(var3);
            int var5 = KirCompat.blockIdAt(world, var4[0], var4[1], var4[2]);

            if (var5 == 3)
            {
//#if MC < 1.5
                KirCompat.setBlockIdAndMeta(world, var4[0], var4[1], var4[2], 60, var4[3]);
//#elif MC < 1.8
                world.setBlock(var4[0], var4[1], var4[2], KirCompat.block(60), var4[3], 3);
//#else
                world.setBlockState(new BlockPos(var4[0], var4[1], var4[2]), KirCompat.block(60).getStateFromMeta(var4[3]), 3);
//#endif
            }
        }

        this.trackedFarmland.clear();

        int var6 = MathHelper.floor_double(player.posX);
        int var7 = MathHelper.floor_double(player.posY);
        int var8 = MathHelper.floor_double(player.posZ);

        for (int var9 = -4; var9 <= 4; ++var9)
        {
            for (int var10 = -2; var10 <= 2; ++var10)
            {
                for (int var11 = -4; var11 <= 4; ++var11)
                {
                    int var12 = var6 + var9;
                    int var13 = var7 + var10;
                    int var14 = var8 + var11;

                    if (KirCompat.blockIdAt(world, var12, var13, var14) == 60)
                    {
                        this.trackedFarmland.add(new int[] {var12, var13, var14, KirExtrasCompat.blockMeta(world, var12, var13, var14)});
                    }
                }
            }
        }
    }
}
