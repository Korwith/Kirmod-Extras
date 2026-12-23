package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Area Tilling: right-clicking dirt or grass with a hoe tills a square around the clicked block, 2x2 to 10x10, instead
 * of one block. "Off" (the default) is vanilla.
 */
public class KirModuleAreaTilling extends KirModuleAreaUse
{
    private static final int GRASS = 2;
    private static final int DIRT = 3;
    private static final int FARMLAND = 60;

    public KirModuleAreaTilling()
    {
        super("areaTilling", "Area Tilling", "areatilling", "tillarea");
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Tills a whole square of dirt or grass with one right-click of a hoe, around the block you click.",
            describeValue("Off", "vanilla, one block per click."),
            describeValue("2x2 to 10x10", "right-click dirt, grass or farmland with a hoe to till every block in a square that size that has nothing on top."),
            note("Wears the hoe once per block, on level ground only. Even sizes reach one block further away from you. On other people's servers, only within 8 blocks of you.")
        };
    }

    public boolean onRightClickBlock(Minecraft mc, EntityPlayer player, World world, ItemStack stack, int x, int y, int z, int side)
    {
        // Like vanilla, any side but the bottom. Farmland counts too, so a half-tilled field can be filled in.
        if (!this.isReady(stack) || !isHoe(KirCompat.itemId(stack)) || side == 0)
        {
            return false;
        }

        int var9 = KirCompat.blockIdAt(world, x, y, z);
        return (isTillable(var9) || var9 == FARMLAND) && this.useOnSquare(mc, player, world, stack, x, y, z);
    }

    protected boolean canUseOn(World world, ItemStack stack, int x, int y, int z)
    {
        return isTillable(KirCompat.blockIdAt(world, x, y, z)) && KirCompat.blockIdAt(world, x, y + 1, z) == 0;
    }

    private static boolean isTillable(int blockId)
    {
        return blockId == GRASS || blockId == DIRT;
    }

    /** Wooden, stone, iron, diamond and golden hoes. */
    private static boolean isHoe(int itemId)
    {
        return itemId >= 290 && itemId <= 294;
    }
}
