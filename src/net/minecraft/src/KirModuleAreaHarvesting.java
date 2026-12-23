package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Area Harvesting: breaking a crop (wheat, carrots, potatoes, nether wart) breaks every fully grown crop in a square
 * around it, 2x2 to 10x10; the others are left to grow. "Off" (the default) is vanilla.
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

    /** Servers ignore digging further than this (squared) from the player. */
    private static final double DIG_REACH_SQ = 36.0D;

    /** The crops seen at the crosshair last frame, the one pointed at first: x, y, z each; count of them. */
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
            describeValue("2x2 to 10x10", "breaking wheat, carrots, potatoes or nether wart breaks every fully grown one in a square that size. Crops still growing are left alone."),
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

                // Its soil still being there tells it from a crop lost to trampling.
                if (KirCompat.blockIdAt(mc.theWorld, var5[0], var5[1], var5[2]) == 0 && !this.isInWork(var5[0], var5[1], var5[2]) && isSoil(KirCompat.blockIdAt(mc.theWorld, var5[0], var5[1] - 1, var5[2])))
                {
                    this.useOnSquare(mc, mc.thePlayer, mc.theWorld, mc.thePlayer.inventory.getCurrentItem(), var5[0], var5[1], var5[2]);
                    break;
                }
            }
        }

        this.watch(mc);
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
        if (isCrop(KirCompat.blockIdAt(world, x, y, z)))
        {
            this.watched[this.watchedCount++] = new int[] {x, y, z};
        }
    }

    protected boolean canUseOn(World world, ItemStack stack, int x, int y, int z)
    {
        int var6 = KirCompat.blockIdAt(world, x, y, z);

        // Fully grown: nether wart (115) at 3, the others at 7.
        return isCrop(var6) && KirExtrasCompat.blockMeta(world, x, y, z) >= (var6 == 115 ? 3 : 7);
    }

    protected boolean use(Minecraft mc, World world, ItemStack stack, int x, int y, int z)
    {
        KirExtrasCompat.breakBlock(mc, x, y, z, 1);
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
