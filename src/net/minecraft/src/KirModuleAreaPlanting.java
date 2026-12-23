package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Area Planting: right-clicking farmland with wheat seeds (or carrots or potatoes, or nether wart on soul sand)
 * plants a square around the clicked block, 2x2 to 10x10, instead of one block. "Off" (the default) is vanilla.
 */
public class KirModuleAreaPlanting extends KirModuleAreaUse
{
    private static final int FARMLAND = 60;
    private static final int SOUL_SAND = 88;

    public KirModuleAreaPlanting()
    {
        super("areaPlanting", "Area Planting", "areaplanting", "plantarea");
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Plants a whole square of farmland with one right-click, around the block you click.",
            describeValue("Off", "vanilla, one seed per click."),
            describeValue("2x2 to 10x10", "right-click farmland with wheat seeds, carrots or potatoes (or soul sand with nether wart) to plant every free block in a square that size."),
            note("Uses one seed per block from the stack in your hand, on level ground only. Even sizes reach one block further away from you. On other people's servers, only within 8 blocks of you.")
        };
    }

    public boolean onRightClickBlock(Minecraft mc, EntityPlayer player, World world, ItemStack stack, int x, int y, int z, int side)
    {
        if (!this.isReady(stack))
        {
            return false;
        }

        int var9 = soilFor(KirCompat.itemId(stack));

        if (var9 == 0)
        {
            return false;
        }

        if (isCrop(KirCompat.blockIdAt(world, x, y, z)))
        {
            // Pointing at a crop: plant around the soil it stands on, so a half-planted field can be filled in.
            --y;
        }
        else if (side != 1)
        {
            return false;
        }

        return KirCompat.blockIdAt(world, x, y, z) == var9 && this.useOnSquare(mc, player, world, stack, x, y, z);
    }

    protected boolean canUseOn(World world, ItemStack stack, int x, int y, int z)
    {
        return KirCompat.blockIdAt(world, x, y, z) == soilFor(KirCompat.itemId(stack)) && KirCompat.blockIdAt(world, x, y + 1, z) == 0;
    }

    /** The block an item is planted on, or 0 if it isn't planted in squares (melon and pumpkin seeds need room to fruit). */
    private static int soilFor(int itemId)
    {
        // Wheat seeds, carrots, potatoes.
        return itemId == 295 || itemId == 391 || itemId == 392 ? FARMLAND : (itemId == 372 ? SOUL_SAND : 0);
    }
}
