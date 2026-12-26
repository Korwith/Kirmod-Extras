package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * Farmland Trample Prevention: prevents farmland from turning back to dirt when jumped on, and keeps what grows on it.
 *
 * Uses per-tick tracking on the server side: each tick, it records farmland blocks near the player.
 * Next tick, any that turned to dirt (block 3) are reverted back to farmland (block 60) with their
 * original metadata. This handles the trample that happens when a player or mob lands on farmland.
 *
 * Vanilla pops the plant off the moment its farmland turns to dirt, so the plant is recorded too, put back at the same
 * growth stage, and what it just dropped is taken away again.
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
        return mod_KirmodExtras.CATEGORY_FARMING;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Prevents farmland from turning back to dirt when jumped on, and keeps the crops on it.",
            describeValue("Off", "vanilla farmland trampling."),
            describeValue("On", "farmland stays tilled when jumped on, and what is planted on it keeps growing.")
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
            this.trackedFarmland.clear();
            return;
        }

        for (int var3 = 0; var3 < this.trackedFarmland.size(); ++var3)
        {
            int[] var4 = (int[])this.trackedFarmland.get(var3);
            int var5 = KirCompat.blockIdAt(world, var4[0], var4[1], var4[2]);

            if (var5 == 3)
            {
                KirExtrasCompat.setBlockAndMeta(world, var4[0], var4[1], var4[2], 60, var4[3]);

                if (var4[4] != 0 && KirCompat.blockIdAt(world, var4[0], var4[1] + 1, var4[2]) == 0)
                {
                    removeFreshDrops(world, var4[0], var4[1] + 1, var4[2]);
                    KirExtrasCompat.setBlockAndMeta(world, var4[0], var4[1] + 1, var4[2], var4[4], var4[5]);
                }
            }
        }

        this.trackedFarmland.clear();

        int var6 = MathHelper.floor_double(player.posX);
        int var7 = MathHelper.floor_double(player.posY);
        int var8 = MathHelper.floor_double(player.posZ);

        for (int var9 = -4; var9 <= 4; ++var9)
        {
            for (int var10 = -5; var10 <= 2; ++var10)
            {
                for (int var11 = -4; var11 <= 4; ++var11)
                {
                    int var12 = var6 + var9;
                    int var13 = var7 + var10;
                    int var14 = var8 + var11;

                    if (KirCompat.blockIdAt(world, var12, var13, var14) == 60)
                    {
                        int var15 = KirCompat.blockIdAt(world, var12, var13 + 1, var14);
                        boolean var16 = isPlant(var15);
                        this.trackedFarmland.add(new int[] {var12, var13, var14, KirExtrasCompat.blockMeta(world, var12, var13, var14), var16 ? var15 : 0, var16 ? KirExtrasCompat.blockMeta(world, var12, var13 + 1, var14) : 0});
                    }
                }
            }
        }
    }

    /** What grows on farmland: wheat, pumpkin and melon stems, carrots, potatoes, and tall grass and the like. */
    private static boolean isPlant(int blockId)
    {
        return blockId == 59 || blockId == 104 || blockId == 105 || blockId == 141 || blockId == 142 || KirExtrasCompat.isFoliageBlock(blockId);
    }

    /** Takes away what a plant dropped within the last two ticks: only items a plant drops, and only right where it was. */
    private static void removeFreshDrops(World world, int x, int y, int z)
    {
        List var4 = KirExtrasCompat.entitiesInBox(world, EntityItem.class, KirExtrasCompat.boundingBox((double)x - 0.25D, (double)y - 0.25D, (double)z - 0.25D, (double)x + 1.25D, (double)y + 1.25D, (double)z + 1.25D));

        for (int var5 = 0; var5 < var4.size(); ++var5)
        {
            EntityItem var6 = (EntityItem)var4.get(var5);

            ItemStack var7 = KirExtrasCompat.droppedStack(var6);

            if (KirExtrasCompat.itemAge(var6) <= 2 && var7 != null && isPlantDrop(KirCompat.itemId(var7)))
            {
                KirExtrasCompat.setDead(var6);
            }
        }
    }

    /** Wheat seeds, wheat, pumpkin and melon seeds, carrots, potatoes, poisonous potatoes. */
    private static boolean isPlantDrop(int itemId)
    {
        return itemId == 295 || itemId == 296 || itemId == 361 || itemId == 362 || itemId == 391 || itemId == 392 || itemId == 394;
    }
}
