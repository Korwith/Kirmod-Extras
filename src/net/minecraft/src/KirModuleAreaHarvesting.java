package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Area Harvesting: breaking a plant switched on in Area Plants breaks every fully grown one of those in a square around
 * it, 2x2 to 10x10; the others are left to grow. "Off" (the default) is vanilla.
 *
 * Of pumpkins and melons only the fruit is broken, never a stem, and only fruit beside its stem, so placed ones stay. They
 * can't be broken by one click like crops, so the integrated server breaks them (or the player controller, where it acts
 * on the world itself); on someone else's server they are left out. Of sugar cane the bottom block is left to grow back.
 *
 * Each crop is broken by an ordinary left-click with the held item (KirExtrasCompat.breakBlock), so the game itself
 * works out its drops, Fortune included, and the tool's wear, on servers too.
 *
 * Nothing in Kirmod tells a module that a block broke, so update() watches: it remembers the crops at the crosshair each
 * frame (the one pointed at and its neighbours, as the view may turn between a frame and the click), and one that is
 * gone the next frame, with the attack button just used, was broken by the player.
 */
public class KirModuleAreaHarvesting extends KirModuleAreaUse
{
    /** How long after the attack button was last held a crop's disappearance counts as the player's doing. */
    private static final long ATTACK_MS = 250L;

    private static final int SUGAR_CANE_BLOCK = 83;

    /** Servers ignore digging further than this (squared) from the player. */
    private static final double DIG_REACH_SQ = 36.0D;

    /** The crops seen at the crosshair last frame, the one pointed at first: x, y, z, block id each; count of them. */
    private final int[][] watched = new int[9][];
    private int watchedCount = 0;
    private World watchedWorld;
    private long lastAttack = 0L;

    public KirModuleAreaHarvesting()
    {
        super("areaHarvesting", "Area Harvesting", "areaharvesting", "harvestarea");
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Breaks a whole square of crops when you break one, around the crop you break.",
            describeValue("Off", "vanilla, one crop at a time."),
            describeValue("2x2 to 10x10", "breaking a plant switched on in Area Plants breaks every fully grown one in a square that size. Plants still growing, and pumpkin and melon stems, are left alone."),
            note("Every crop is broken with the tool in your hand, so Fortune works on all of them. Level ground only. Even sizes reach one block further away from you. On other people's servers, only within 6 blocks of you.")
        };
    }

    public void update(Minecraft mc)
    {
        super.update(mc);

        if (this.getValue() == 0 || mc.thePlayer == null || mc.theWorld == null || mc.playerController == null || mc.currentScreen != null)
        {
            this.watchedCount = 0;
            this.watchedWorld = null;
            return;
        }

        long var2 = System.currentTimeMillis();

        if (KirExtrasCompat.attackHeld(mc))
        {
            this.lastAttack = var2;
        }

        if (this.watchedWorld == mc.theWorld && var2 - this.lastAttack <= ATTACK_MS)
        {
            for (int var4 = 0; var4 < this.watchedCount; ++var4)
            {
                int[] var5 = this.watched[var4];

                int var6 = KirCompat.blockIdAt(mc.theWorld, var5[0], var5[1], var5[2]) == 0 ? harvestLevel(mc.theWorld, var5[0], var5[1], var5[2], var5[3]) : -1;

                if (var6 >= 0 && !this.isInWork(var5[0], var6, var5[2]))
                {
                    this.useOnSquare(mc, mc.thePlayer, mc.theWorld, mc.thePlayer.inventory.getCurrentItem(), var5[0], var6, var5[2]);
                    break;
                }
            }
        }

        this.watch(mc);
    }

    /**
     * The height to harvest at after the plant blockId at x, y, z is gone, or -1 if it wasn't broken by itself (trampled,
     * or washed away with what it stood on): a crop's soil, or a fruit's stem, is still there.
     */
    private static int harvestLevel(World world, int x, int y, int z, int blockId)
    {
        int var5 = KirModuleAreaPlants.ofBlock(blockId);
        int var6 = KirCompat.blockIdAt(world, x, y - 1, z);

        if (KirModuleAreaPlants.isGourd(var5))
        {
            return isNextTo(world, x, y, z, KirModuleAreaPlants.stemOf(var5)) ? y : -1;
        }

        if (var5 != KirModuleAreaPlants.SUGAR_CANE)
        {
            return isSoil(var6) ? y : -1;
        }

        if (var6 != SUGAR_CANE_BLOCK && var6 != 2 && var6 != 3 && var6 != 12)
        {
            return -1;
        }

        // The second block of the canes, whichever was broken.
        while (KirCompat.blockIdAt(world, x, y - 1, z) == SUGAR_CANE_BLOCK)
        {
            --y;
        }

        return y + 1;
    }

    /** Remembers the crop at the crosshair and the ones next to it. */
    private void watch(Minecraft mc)
    {
        this.watchedCount = 0;
        this.watchedWorld = mc.theWorld;
        MovingObjectPosition var2 = mc.objectMouseOver;

        if (var2 == null || !KirCompat.isBlockHit(var2))
        {
            return;
        }

        int[] var3 = KirExtrasCompat.hitBlock(var2);

        // Pointing at the soil between crops: they stand on top of it.
        int var4 = isSoil(KirCompat.blockIdAt(mc.theWorld, var3[0], var3[1], var3[2])) ? var3[1] + 1 : var3[1];
        this.watchCrop(mc.theWorld, var3[0], var4, var3[2]);

        for (int var5 = -1; var5 <= 1; ++var5)
        {
            for (int var6 = -1; var6 <= 1; ++var6)
            {
                if (var5 != 0 || var6 != 0)
                {
                    this.watchCrop(mc.theWorld, var3[0] + var5, var4, var3[2] + var6);
                }
            }
        }
    }

    private void watchCrop(World world, int x, int y, int z)
    {
        int var5 = KirCompat.blockIdAt(world, x, y, z);
        int var6 = KirModuleAreaPlants.ofBlock(var5);

        if (mod_KirmodExtras.AREA_PLANTS.isOn(var6) && (!KirModuleAreaPlants.isGourd(var6) || isNextTo(world, x, y, z, KirModuleAreaPlants.stemOf(var6))))
        {
            this.watched[this.watchedCount++] = new int[] {x, y, z, var5};
        }
    }

    protected boolean canUseOn(World world, ItemStack stack, int x, int y, int z)
    {
        int var6 = KirCompat.blockIdAt(world, x, y, z);
        int var7 = KirModuleAreaPlants.ofBlock(var6);

        if (!mod_KirmodExtras.AREA_PLANTS.isOn(var7))
        {
            return false;
        }

        if (KirModuleAreaPlants.isGourd(var7))
        {
            return isNextTo(world, x, y, z, KirModuleAreaPlants.stemOf(var7));
        }

        if (var7 == KirModuleAreaPlants.SUGAR_CANE)
        {
            // The second block from the bottom: the ones above it fall with it.
            return KirCompat.blockIdAt(world, x, y - 1, z) == SUGAR_CANE_BLOCK && KirCompat.blockIdAt(world, x, y - 2, z) != SUGAR_CANE_BLOCK;
        }

        // Fully grown: nether wart at 3, the others at 7.
        return KirExtrasCompat.blockMeta(world, x, y, z) >= (var7 == KirModuleAreaPlants.NETHER_WART ? 3 : 7);
    }

    protected boolean use(Minecraft mc, World world, ItemStack stack, int x, int y, int z)
    {
        if (!KirModuleAreaPlants.isGourd(KirModuleAreaPlants.ofBlock(KirCompat.blockIdAt(world, x, y, z))))
        {
            KirExtrasCompat.breakBlock(mc, x, y, z, 1);
        }
        else if (KirExtrasCompat.clicksActOnWorld(mc))
        {
            KirExtrasCompat.breakBlockNow(mc, x, y, z, 1);
        }

        return KirCompat.blockIdAt(world, x, y, z) == 0;
    }

    protected boolean useOnServer(EntityPlayer player, ItemStack stack, int x, int y, int z)
    {
        return KirExtrasCompat.breakBlockOnServer(player, x, y, z);
    }

    /** Servers measure digging from the feet, or (from 1.3) from 1.5 blocks above them: both have to be close enough. */
    protected boolean inReach(EntityPlayer player, int x, int y, int z)
    {
        double var5 = player.posX - ((double)x + 0.5D);
        double var7 = KirCompat.boundingBox(player).minY - ((double)y + 0.5D);
        double var9 = player.posZ - ((double)z + 0.5D);
        double var11 = Math.max(var7 * var7, (var7 + 1.5D) * (var7 + 1.5D));
        return var5 * var5 + var11 + var9 * var9 <= DIG_REACH_SQ;
    }

    /** Farmland or soul sand. */
    private static boolean isSoil(int blockId)
    {
        return blockId == 60 || blockId == 88;
    }
}
