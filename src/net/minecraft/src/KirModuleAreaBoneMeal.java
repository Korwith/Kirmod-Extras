package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Area Bone Meal: right-clicking grass with bone meal uses it on every bare grass block of a square around the clicked
 * one, 2x2 to 10x10; right-clicking a crop switched on in Area Plants grows every one of those in the square until it is
 * ripe. "Off" (the default) is vanilla.
 *
 * One bone meal on grass covers the blocks around the clicked one too. In a world of your own the square is therefore
 * done by the world itself (onlyFromWork), one block after the other: each is looked at again right before its turn,
 * and is skipped if something has grown on it by then, so no bone meal goes on grass that is already covered.
 */
public class KirModuleAreaBoneMeal extends KirModuleAreaUse
{
    private static final int DYE = 351;
    private static final int BONE_MEAL = 15;
    private static final int GRASS = 2;
    private static final int TALL_GRASS = 31;
    private static final int RIPE = 7;

    /** Each use on grass can place over a hundred blocks: fewer a tick than the other squares. */
    private static final int USES_PER_TICK = 16;

    /** Whether the square being clicked is one of grass, not crops. Client thread. */
    private boolean onGrass = false;

    public KirModuleAreaBoneMeal()
    {
        super("areaBoneMeal", "Area Bone Meal", "areabonemeal", "bonemealarea");
//#if MC < b1.0
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no bone meal, so this is off.");
//#endif
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Uses bone meal on a whole square with one right-click, around the block you click.",
            describeValue("Off", "vanilla, one block per click."),
            describeValue("2x2 to 10x10", "right-click grass to grow grass and flowers on every bare grass block in a square that size, also up and down slopes. Right-click a crop switched on in Area Plants to grow every one in the square until it is ripe."),
            note("Uses the stack in your hand, or all you carry with Use Whole Inventory. Skips grass that something already grows on, and ripe crops. Even sizes reach one block further away from you. On other people's servers, crops get one bone meal each within 8 blocks of you, and grass is done one block at a time.")
        };
    }

//#if MC < b1.0
    public boolean isAvailable()
    {
        return false;
    }

//#endif
    public boolean onRightClickBlock(Minecraft mc, EntityPlayer player, World world, ItemStack stack, int x, int y, int z, int side)
    {
        if (!this.isReady(stack) || !isBoneMeal(stack))
        {
            return false;
        }

        boolean var9 = KirExtrasCompat.clicksActOnWorld(mc) || KirInteraction.isOnIntegratedServer(mc);
        int var10 = KirCompat.blockIdAt(world, x, y, z);

        if (isGrowing(var10))
        {
            this.onGrass = false;

            // In your own world, also handled if all are ripe: before 1.3 vanilla would waste one on a ripe crop.
            return this.useOnSquare(mc, player, world, stack, x, y, z) || var9;
        }

        // Pointing at grass that has grown: go on around the block it stands on, so a half-done field can be filled in.
        boolean var11 = var10 == TALL_GRASS && KirCompat.blockIdAt(world, x, y - 1, z) == GRASS;

        if (!var9 || var10 != GRASS && !var11)
        {
            return false;
        }

        this.onGrass = true;

        // Handled too if there is no bare grass left, or vanilla would waste one on the clicked block. Tall grass is left
        // to vanilla then (from 1.7 it grows taller).
        return this.useOnSquare(mc, player, world, stack, x, var11 ? y - 1 : y, z) || !var11;
    }

    protected boolean usesWholeInventory()
    {
        return mod_KirmodExtras.AREA_INVENTORY.isOn();
    }

    protected boolean onlyFromWork()
    {
        return true;
    }

    /** From 1.5 a crop takes several bone meals. Grass gets one: where it is too dark, nothing would ever come up. */
    protected boolean repeatsOn(World world, int x, int y, int z)
    {
        return KirCompat.blockIdAt(world, x, y, z) != GRASS;
    }

    protected int usesPerTick()
    {
        return USES_PER_TICK;
    }

    /** The other dyes have bone meal's item ID. */
    protected boolean isWorkItem(ItemStack stack, int itemId)
    {
        return isBoneMeal(stack) && super.isWorkItem(stack, itemId);
    }

    /** Crops on the clicked one's level; the grass block nearest to that level, up to half the square's size up or down. */
    protected int levelAt(World world, ItemStack stack, int x, int y, int z)
    {
        if (!this.onGrass)
        {
            return isGrowing(KirCompat.blockIdAt(world, x, y, z)) ? y : -1;
        }

        int var6 = (this.getValue() + 1) / 2;

        for (int var7 = 0; var7 <= var6; ++var7)
        {
            if (KirCompat.blockIdAt(world, x, y + var7, z) == GRASS)
            {
                return y + var7;
            }

            if (y >= var7 && KirCompat.blockIdAt(world, x, y - var7, z) == GRASS)
            {
                return y - var7;
            }
        }

        return -1;
    }

    protected boolean canUseOn(World world, ItemStack stack, int x, int y, int z)
    {
        int var6 = KirCompat.blockIdAt(world, x, y, z);

        if (var6 == GRASS)
        {
            return KirCompat.blockIdAt(world, x, y + 1, z) == 0;
        }

        return isGrowing(var6) && KirExtrasCompat.blockMeta(world, x, y, z) < RIPE;
    }

    /** Whether a block is a crop, or a pumpkin or melon stem, that takes bone meal and is switched on in Area Plants. */
    private static boolean isGrowing(int blockId)
    {
        int var1 = KirModuleAreaPlants.ofBlock(blockId);

        for (int var2 = KirModuleAreaPlants.PUMPKINS; var2 <= KirModuleAreaPlants.MELONS; ++var2)
        {
            if (blockId == KirModuleAreaPlants.stemOf(var2))
            {
                return mod_KirmodExtras.AREA_PLANTS.isOn(var2);
            }
        }

        return isCrop(blockId) && var1 != KirModuleAreaPlants.NETHER_WART && mod_KirmodExtras.AREA_PLANTS.isOn(var1);
    }

    private static boolean isBoneMeal(ItemStack stack)
    {
        return stack != null && KirCompat.itemId(stack) == DYE && KirExtrasCompat.itemDamage(stack) == BONE_MEAL;
    }
}
