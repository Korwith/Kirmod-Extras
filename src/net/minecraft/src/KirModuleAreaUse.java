package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * What Area Planting, Area Tilling and Area Harvesting share: a size slider ("Off", 2x2 to 9x9, each module its own),
 * and using the held item on every block of a square that size around the clicked one.
 *
 * Every use is an ordinary click through mc.playerController (a right-click here, KirExtrasCompat.clickBlock; Area
 * Harvesting's break the block), so each one costs and gives what it does in vanilla, and it works on servers too.
 * Servers ignore clicks too far from the player, so those are left out (inReach).
 */
public abstract class KirModuleAreaUse extends KirModule
{
    public static final int MAX_SIZE = 9;

    /** "Off", then "2x2" to "9x9": value i is a square of i + 1 blocks a side. */
    private static final String[] VALUES = new String[MAX_SIZE];

    /** Vanilla servers ignore clicks on blocks whose middle is this far (squared) from the player's feet. */
    private static final double REACH_SQ = 64.0D;

    /** True while a square is being done: its clicks come back through onRightClickBlock. */
    private static boolean working = false;

    static
    {
        VALUES[0] = "Off";

        for (int var0 = 1; var0 < VALUES.length; ++var0)
        {
            VALUES[var0] = (var0 + 1) + "x" + (var0 + 1);
        }
    }

    protected KirModuleAreaUse(String key, String title, String commandName, String ... aliases)
    {
        super(key, title, title, 0, commandName, aliases);
    }

    /** Whether using stack (null: the bare hand) on the block at x, y, z would do something. */
    protected abstract boolean canUseOn(World world, ItemStack stack, int x, int y, int z);

    /** Uses stack on the block at x, y, z: a right-click on the middle of its top. Returns whether it did something. */
    protected boolean use(Minecraft mc, World world, ItemStack stack, int x, int y, int z)
    {
        return KirExtrasCompat.clickBlock(mc, stack, x, y, z, 1, KirCompat.vec3(world, (double)x + 0.5D, (double)y + 1.0D, (double)z + 0.5D));
    }

    public String getCategory()
    {
        return CATEGORY_GAMEPLAY;
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isSlider()
    {
        return true;
    }

    /** Accepts a size as a number too ("5" for 5x5; 1 or less is Off), clamped to 9. */
    public int findValue(String name)
    {
        try
        {
            return Math.max(1, Math.min(Integer.parseInt(name.trim()), MAX_SIZE)) - 1;
        }
        catch (NumberFormatException var3)
        {
            return super.findValue(name);
        }
    }

    public boolean isAvailable()
    {
        return KirInteraction.isClientAvailable();
    }

    public void update(Minecraft mc)
    {
        if (this.getValue() > 0)
        {
            KirInteraction.installClient(mc);
        }
    }

    /** Whether a click should start a square: the module is on, and the click isn't one of a square's own. */
    protected boolean isReady(ItemStack stack)
    {
        return !working && this.getValue() > 0 && stack != null;
    }

    /** Uses stack on the square around x, y, z; returns true (the click is handled) if any block took it. */
    protected boolean useOnSquare(Minecraft mc, EntityPlayer player, World world, ItemStack stack, int x, int y, int z)
    {
        working = true;

        try
        {
            return this.clickSquare(mc, player, world, stack, x, y, z);
        }
        finally
        {
            working = false;
        }
    }

    /** From the clicked block outwards, so that a stack that runs out leaves the edges undone. */
    private boolean clickSquare(Minecraft mc, EntityPlayer player, World world, ItemStack stack, int x, int y, int z)
    {
        int var9 = this.getValue() + 1;
        int var10 = (var9 - 1) / 2;
        int var11 = var9 / 2;
        double var12 = Math.toRadians((double)player.rotationYaw);

        // An even square has no middle block: its extra row and column go away from the player.
        boolean var14 = -Math.sin(var12) >= 0.0D;
        boolean var15 = Math.cos(var12) >= 0.0D;
        int var16 = var14 ? -var10 : -var11;
        int var17 = var14 ? var11 : var10;
        int var18 = var15 ? -var10 : -var11;
        int var19 = var15 ? var11 : var10;
        boolean var20 = false;

        for (int var21 = 0; var21 <= var11; ++var21)
        {
            for (int var22 = Math.max(var16, -var21); var22 <= Math.min(var17, var21); ++var22)
            {
                for (int var23 = Math.max(var18, -var21); var23 <= Math.min(var19, var21); ++var23)
                {
                    if (Math.max(Math.abs(var22), Math.abs(var23)) != var21)
                    {
                        continue;
                    }

                    if (stack != null && stack.stackSize <= 0)
                    {
                        return var20;
                    }

                    if (this.inReach(player, x + var22, y, z + var23) && this.canUseOn(world, stack, x + var22, y, z + var23))
                    {
                        var20 |= this.use(mc, world, stack, x + var22, y, z + var23);
                    }
                }
            }
        }

        return var20;
    }

    /** Whether a server would accept the click. */
    protected boolean inReach(EntityPlayer player, int x, int y, int z)
    {
        double var4 = player.posX - ((double)x + 0.5D);
        double var6 = KirCompat.boundingBox(player).minY - ((double)y + 0.5D);
        double var8 = player.posZ - ((double)z + 0.5D);
        return var4 * var4 + var6 * var6 + var8 * var8 < REACH_SQ;
    }

    /** Wheat, nether wart, carrots, potatoes. */
    protected static boolean isCrop(int blockId)
    {
        return blockId == 59 || blockId == 115 || blockId == 141 || blockId == 142;
    }
}
