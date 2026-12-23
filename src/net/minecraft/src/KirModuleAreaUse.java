package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * What Area Planting, Area Tilling and Area Harvesting share: a size slider ("Off", 2x2 to 10x10, each module its own),
 * and using the held item on every block of a square that size around the clicked one.
 *
 * Every use is an ordinary click through mc.playerController (a right-click here, KirExtrasCompat.clickBlock; Area
 * Harvesting's break the block), so each one costs and gives what it does in vanilla, and it works on servers too.
 *
 * Servers ignore clicks too far from the player (inReach). In a world this client hosts, the integrated server is
 * therefore given the whole square as well (confirmOnServer): it checks every block and does those that are still to do,
 * however far. Before 1.3, and with Integrated Server Off, the clicks act on the world itself, without a limit. On
 * someone else's server, whose limit can't be changed, blocks out of reach are left out.
 */
public abstract class KirModuleAreaUse extends KirModule
{
    public static final int MAX_SIZE = 10;

    /** "Off", then "2x2" to "10x10": value i is a square of i + 1 blocks a side. */
    private static final String[] VALUES = new String[MAX_SIZE];

    /** Vanilla servers ignore clicks on blocks whose middle is this far (squared) from the player's feet. */
    private static final double REACH_SQ = 64.0D;

    /** How many server ticks to wait for the server to see the item in hand change to the one used. */
    private static final int HELD_ITEM_TICKS = 20;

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

    /** Like use, but by the integrated server for its player, wherever they stand. Server thread. */
    protected boolean useOnServer(EntityPlayer player, ItemStack stack, int x, int y, int z)
    {
        return KirExtrasCompat.useItemOnServer(player, stack, x, y, z, 1);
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

    /** Accepts a size as a number too ("5" for 5x5; 1 or less is Off), clamped to 10. */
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
        boolean var24 = KirExtrasCompat.clicksActOnWorld(mc);
        boolean var25 = !var24 && KirInteraction.isOnIntegratedServer(mc);
        int var26 = stack == null ? 0 : KirCompat.itemId(stack);
        ArrayList var27 = new ArrayList();

        squares:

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
                        break squares;
                    }

                    if (this.canUseOn(world, stack, x + var22, y, z + var23))
                    {
                        if (var25)
                        {
                            var27.add(new int[] {x + var22, y, z + var23});
                        }

                        if (var24 || this.inReach(player, x + var22, y, z + var23))
                        {
                            var20 |= this.use(mc, world, stack, x + var22, y, z + var23);
                        }
                    }
                }
            }
        }

        if (!var27.isEmpty())
        {
            this.confirmOnServer(var27, var26, KirExtrasCompat.dimension(player), HELD_ITEM_TICKS);
            var20 = true;
        }

        return var20;
    }

    /**
     * Has the integrated server check every block of the square and do those that still need it: the ones out of reach,
     * and any whose click it didn't take. A block that is already done no longer passes canUseOn, and a click that
     * arrives after this finds nothing to do, so nothing is done or paid for twice.
     */
    private void confirmOnServer(final List blocks, final int itemId, final int dimension, final int ticks)
    {
        KirInteraction.runOnServer(new KirInteraction.ServerTask()
        {
            public String run(EntityPlayer host)
            {
                if (host.isDead || KirExtrasCompat.dimension(host) != dimension)
                {
                    return null;
                }

                for (int var2 = 0; var2 < blocks.size(); ++var2)
                {
                    ItemStack var3 = host.inventory.getCurrentItem();

                    if ((var3 == null ? 0 : KirCompat.itemId(var3)) != itemId)
                    {
                        // Used up or broken; or, before the first block, a switch of items the server hasn't heard of yet.
                        if (var2 == 0 && ticks > 0)
                        {
                            confirmOnServer(blocks, itemId, dimension, ticks - 1);
                        }

                        return null;
                    }

                    int[] var4 = (int[])blocks.get(var2);

                    if (canUseOn(host.worldObj, var3, var4[0], var4[1], var4[2]))
                    {
                        useOnServer(host, var3, var4[0], var4[1], var4[2]);
                    }
                }

                return null;
            }
        });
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
