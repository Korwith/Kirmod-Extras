package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Area Planting: right-clicking farmland with wheat seeds (or another plant switched on in Area Plants, on what it grows
 * on) plants a square around the clicked block, 2x2 to 10x10, instead of one block. "Off" (the default) is vanilla.
 *
 * Pumpkin and melon stems need a free block beside them for the fruit, so their seeds go in every other row (north to
 * south, always, so that squares planted later leave the same rows free). Sugar cane goes where vanilla allows it: beside
 * water.
 */
public class KirModuleAreaPlanting extends KirModuleAreaUse
{
    private static final int FARMLAND = 60;
    private static final int SOUL_SAND = 88;

    /** 1 if the clicked row is one to leave free for fruit, so the rows beside it are planted; else 0. */
    private int rowShift = 0;

    public KirModuleAreaPlanting()
    {
        super("areaPlanting", "Area Planting", "areaplanting", "plantarea");
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Plants a whole square of farmland with one right-click, around the block you click.",
            describeValue("Off", "vanilla, one seed per click."),
            describeValue("2x2 to 10x10", "right-click the ground with the seeds of a plant switched on in Area Plants to plant every free block in a square that size (every other row for pumpkins and melons)."),
            note("Uses one seed per block from the stack in your hand, on level ground only. Even sizes reach one block further away from you. On other people's servers, only within 8 blocks of you.")
        };
    }

    public boolean onRightClickBlock(Minecraft mc, EntityPlayer player, World world, ItemStack stack, int x, int y, int z, int side)
    {
        if (!this.isReady(stack))
        {
            return false;
        }

        int var9 = KirModuleAreaPlants.ofSeeds(KirCompat.itemId(stack));

        if (!mod_KirmodExtras.AREA_PLANTS.isOn(var9))
        {
            return false;
        }

        boolean var10 = KirModuleAreaPlants.isGourd(var9);
        int var11 = KirCompat.blockIdAt(world, x, y, z);

        if (isCrop(var11) || var10 && isStem(var11))
        {
            // Pointing at a crop: plant around the soil it stands on, so a half-planted field can be filled in.
            --y;
        }
        else if (side != 1)
        {
            return false;
        }

        if (!isSoilFor(var9, KirCompat.blockIdAt(world, x, y, z)))
        {
            return false;
        }

        this.rowShift = var10 && hasStemBeside(world, x, y + 1, z) ? 1 : 0;

        // A row left free stays free: without the true, vanilla would plant the clicked block.
        return this.useOnSquare(mc, player, world, stack, x, y, z) || this.rowShift == 1;
    }

    protected boolean usesWholeInventory()
    {
        return mod_KirmodExtras.AREA_INVENTORY.isOn();
    }

    protected boolean leavesOut(ItemStack stack, int dx, int dz)
    {
        return KirModuleAreaPlants.isGourd(KirModuleAreaPlants.ofSeeds(KirCompat.itemId(stack))) && (dx + this.rowShift & 1) != 0;
    }

    protected boolean canUseOn(World world, ItemStack stack, int x, int y, int z)
    {
        int var6 = KirModuleAreaPlants.ofSeeds(KirCompat.itemId(stack));

        if (var6 < 0 || !isSoilFor(var6, KirCompat.blockIdAt(world, x, y, z)) || KirCompat.blockIdAt(world, x, y + 1, z) != 0)
        {
            return false;
        }

        // Water: still or flowing.
        return var6 == KirModuleAreaPlants.SUGAR_CANE ? isNextTo(world, x, y, z, 9) || isNextTo(world, x, y, z, 8) : !KirModuleAreaPlants.isGourd(var6) || !hasStemBeside(world, x, y + 1, z);
    }

    /** Whether a stem stands in the row to the west or east. */
    private static boolean hasStemBeside(World world, int x, int y, int z)
    {
        return isStem(KirCompat.blockIdAt(world, x - 1, y, z)) || isStem(KirCompat.blockIdAt(world, x + 1, y, z));
    }

    /** Pumpkin and melon stems. */
    private static boolean isStem(int blockId)
    {
        return blockId == 104 || blockId == 105;
    }

    /** Whether a plant grows on a block: sugar cane on grass, dirt or sand, nether wart on soul sand, the others on farmland. */
    private static boolean isSoilFor(int plant, int blockId)
    {
        return plant == KirModuleAreaPlants.SUGAR_CANE ? blockId == 2 || blockId == 3 || blockId == 12 : blockId == (plant == KirModuleAreaPlants.NETHER_WART ? SOUL_SAND : FARMLAND);
    }
}
