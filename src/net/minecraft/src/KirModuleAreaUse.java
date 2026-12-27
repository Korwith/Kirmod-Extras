package net.minecraft.src;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;

/**
 * What Area Planting, Area Bone Meal, Area Tilling and Area Harvesting share: a size slider ("Off", 2x2 to
 * 10x10, or to 100x100 with Experimental Area Sizes; each module its own), and using the held item on every block of a
 * square that size around the clicked one.
 *
 * Every use is an ordinary click through mc.playerController (a right-click here, KirExtrasCompat.clickBlock; Area
 * Harvesting's break the block), so each one costs and gives what it does in vanilla, and it works on servers too.
 *
 * Servers ignore clicks too far from the player (inReach). In a world this client hosts, the integrated server is
 * therefore given the whole square as well (addWork): it checks every block and does those that are still to do,
 * however far. Before 1.3, and with Integrated Server Off, the clicks act on the world itself, without a limit. On
 * someone else's server, whose limit can't be changed, blocks out of reach are left out.
 */
public abstract class KirModuleAreaUse extends KirModule
{
    public static final int MAX_SIZE = 10;

    /** The biggest size while Experimental Area Sizes is on. */
    public static final int MAX_EXPERIMENTAL_SIZE = 100;

    /** "Off", then "2x2" to "10x10" (or "100x100"): value i is a square of i + 1 blocks a side. */
    private static final String[] VALUES = sizes(MAX_SIZE);
    private static final String[] EXPERIMENTAL_VALUES = sizes(MAX_EXPERIMENTAL_SIZE);

    /** A size as a command or Kirmod.cfg gives it: "5" or "5x5". */
    private static final Pattern SIZE = Pattern.compile("(\\d{1,6})(?:\\s*x\\s*\\1)?");

    /** Vanilla servers ignore clicks on blocks whose middle is this far (squared) from the player's feet. */
    private static final double REACH_SQ = 64.0D;

    /** How many server ticks to wait for the server to see the item in hand change to the one used. */
    private static final int HELD_ITEM_TICKS = 20;

    /** Server ticks after the last stack moved in which the client is sent its whole inventory (see syncsLeft). */
    private static final int SYNC_TICKS = 3;

    /** True while a square is being done: its clicks come back through onRightClickBlock. */
    private static boolean working = false;

    /** Blocks done per tick at most: a big square all at once would freeze the game. */
    private static final int BLOCKS_PER_TICK = 128;
    private static final long TICK_MS = 50L;

    /** How long after the last work its changes may still be reaching the client. */
    private static final long SETTLE_MS = 500L;

    /** Blocks left to do (see pack), in order, and what they are for; guarded by the set itself. */
    private final Set work = new LinkedHashSet();
    private int workItem;
    private int workDimension;
    private int workPatience;

    /** The hotbar slot the work is done from, which other stacks move into (usesWholeInventory). */
    private int workSlot;
    private Object workOwner;

    /** Whether the hand still has to be looked at once the work is done: it gets the next stack if it was left empty. */
    private boolean workEnding = false;

    /**
     * Ticks in which the client is still to be sent its whole inventory. The server moves stacks (refill) while the
     * clicks of the same square come in, and vanilla's handling of a click forgets about every slot that changed
     * without telling the client. The client would go on showing stacks that are gone, and Kirmod's Auto-Refill would
     * try to put one of those in the hand, which the server refuses.
     */
    private int syncsLeft = 0;

    /** Whether the integrated server has a share of the work it hasn't done yet. */
    private volatile boolean serverAsked = false;
    private volatile long lastWork = 0L;

    /** The last square: lowest x, y, lowest z, highest x, highest z. */
    private volatile int[] lastSquare;

    private static String[] sizes(int max)
    {
        String[] var1 = new String[max];
        var1[0] = "Off";

        for (int var2 = 1; var2 < max; ++var2)
        {
            var1[var2] = (var2 + 1) + "x" + (var2 + 1);
        }

        return var1;
    }

    protected KirModuleAreaUse(String key, String title, String commandName, String ... aliases)
    {
        super(key, title, title, 0, commandName, aliases);
    }

    /** Whether using stack (null: the bare hand) on the block at x, y, z would do something. */
    protected abstract boolean canUseOn(World world, ItemStack stack, int x, int y, int z);

    /** Whether the square leaves out the blocks that far from the clicked one (rows left free, say). */
    protected boolean leavesOut(ItemStack stack, int dx, int dz)
    {
        return false;
    }

    /** Whether other stacks of the same item in the inventory are used once the one in hand has run out. */
    protected boolean usesWholeInventory()
    {
        return false;
    }

    /**
     * The height of the block to use the item on at x, z, for a click on one at height y, or -1 to leave that column out.
     * The clicked block's own height, unless a module follows the ground.
     */
    protected int levelAt(World world, ItemStack stack, int x, int y, int z)
    {
        return y;
    }

    /**
     * Whether all of the square is left to doWork where it can be, which looks at the world itself right before each
     * block, instead of clicking what the client sees now. For items whose use changes the blocks around too.
     */
    protected boolean onlyFromWork()
    {
        return false;
    }

    /** Whether the block at x, y, z, if it still can be used on after a use, is used on again until it can't. */
    protected boolean repeatsOn(World world, int x, int y, int z)
    {
        return false;
    }

    /** How many uses doWork makes a tick at most. */
    protected int usesPerTick()
    {
        return BLOCKS_PER_TICK;
    }

    /** Whether stack (null: the bare hand, 0) is the item a square was started with. */
    protected boolean isWorkItem(ItemStack stack, int itemId)
    {
        return (stack == null ? 0 : KirCompat.itemId(stack)) == itemId;
    }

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
        return mod_KirmodExtras.CATEGORY_FARMING;
    }

    public String[] getValueNames()
    {
        return mod_KirmodExtras.AREA_EXPERIMENTAL.isOn() ? EXPERIMENTAL_VALUES : VALUES;
    }

    public boolean isSlider()
    {
        return true;
    }

    /**
     * Accepts a size as a number too ("5" for 5x5; 1 or less is Off). One above the maximum becomes the maximum, so a
     * big size saved while Experimental Area Sizes was on is read as 10x10 once that is off.
     */
    public int findValue(String name)
    {
        Matcher var2 = SIZE.matcher(name.trim().toLowerCase());
        return var2.matches() ? Math.max(1, Math.min(Integer.parseInt(var2.group(1)), this.getValueNames().length)) - 1 : super.findValue(name);
    }

    /**
     * Brings a size above the maximum back to it (Experimental Area Sizes was switched off). Doesn't save: that writes
     * every module's value, and the other sizes may still be above the maximum. Whoever switched it off saves after.
     */
    void limitSize()
    {
        int var1 = this.getValueNames().length - 1;

        if (this.getValue() > var1)
        {
            this.clearWork();
            this.applyValue(var1);
        }
    }

    /** Never past the maximum, also in the moment between Experimental Area Sizes going off and limitSize. */
    public String getValueName()
    {
        String[] var1 = this.getValueNames();
        return var1[Math.min(this.getValue(), var1.length - 1)];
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

        this.continueWork(mc);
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
        int var26 = 0;

        // The rest of the inventory is only moved in by doWork, not here: after this click the game empties the hand if
        // the stack it clicked with has run out, whatever is in it by then.
        boolean var29 = (var24 || var25) && this.usesWholeInventory();
        boolean var30 = false;
        boolean var31 = (var24 || var25) && this.onlyFromWork();
        ArrayList var27 = new ArrayList();
        this.lastSquare = new int[] {x + var16, y, z + var18, x + var17, z + var19};
        this.lastWork = System.currentTimeMillis();

        squares:

        for (int var21 = 0; var21 <= var11; ++var21)
        {
            for (int var22 = Math.max(var16, -var21); var22 <= Math.min(var17, var21); ++var22)
            {
                // Only the ring's own blocks: its first and last column whole, and the two ends of those between.
                int var28 = Math.abs(var22) == var21 ? 1 : Math.max(1, 2 * var21);

                for (int var23 = -var21; var23 <= var21; var23 += var28)
                {
                    if (var23 < var18 || var23 > var19 || this.leavesOut(stack, var22, var23))
                    {
                        continue;
                    }

                    if (stack != null && stack.stackSize <= 0)
                    {
                        if (!var29)
                        {
                            break squares;
                        }

                        var30 = true;
                    }

                    int var32 = this.levelAt(world, stack, x + var22, y, z + var23);

                    if (var32 >= 0 && this.canUseOn(world, stack, x + var22, var32, z + var23))
                    {
                        if (var25 || var31 || var24 && (var30 || var26 >= BLOCKS_PER_TICK))
                        {
                            var27.add(pack(x + var22, var32, z + var23));
                        }

                        if (!var30 && !var31 && (var24 ? var26 < BLOCKS_PER_TICK : this.inReach(player, x + var22, var32, z + var23)))
                        {
                            var20 |= this.use(mc, world, stack, x + var22, var32, z + var23);
                            ++var26;
                        }
                    }
                }
            }
        }

        if (!var27.isEmpty() || var20 && var29 && stack != null && stack.stackSize <= 0)
        {
            this.addWork(var27, stack == null ? 0 : KirCompat.itemId(stack), KirExtrasCompat.gameSession(world), KirExtrasCompat.dimension(player), player.inventory.currentItem);
            var20 = true;
        }

        return var20;
    }

    /**
     * Leaves blocks to be done from update(), usesPerTick a tick: by the integrated server, which checks every
     * block of the square and does those that still need it (the ones out of reach, and any whose click it didn't
     * take), or where the clicks act on the world itself, by more clicks. A block that is already done no longer passes
     * canUseOn, and a click that arrives after this finds nothing to do, so nothing is done or paid for twice.
     */
    private void addWork(List blocks, int itemId, Object owner, int dimension, int slot)
    {
        synchronized (this.work)
        {
            if (this.workItem != itemId || this.workOwner != owner || this.workDimension != dimension)
            {
                this.work.clear();
            }

            this.workItem = itemId;
            this.workOwner = owner;
            this.workDimension = dimension;
            this.workSlot = slot;
            this.workPatience = HELD_ITEM_TICKS;
            this.workEnding = true;
            this.work.addAll(blocks);
        }
    }

    private void clearWork()
    {
        synchronized (this.work)
        {
            this.work.clear();
            this.workEnding = false;
            this.workOwner = null;
        }
    }

    /** Forgets the work and the inventory updates still to send: the game they were for is over. */
    private void dropWork()
    {
        synchronized (this.work)
        {
            this.clearWork();
            this.syncsLeft = 0;
        }
    }

    /** Client thread, every frame: gets the next tick's share of the work done. */
    private void continueWork(final Minecraft mc)
    {
        synchronized (this.work)
        {
            if (this.work.isEmpty() && !this.workEnding && this.syncsLeft == 0)
            {
                return;
            }

            if (this.getValue() == 0)
            {
                this.clearWork();
            }
        }

        if (this.usesWholeInventory())
        {
            // This refills the hand itself: Auto-Refill would click at the same stacks.
            KirExtrasCompat.cancelAutoRefill();
        }

        if (mc.theWorld == null || mc.thePlayer == null)
        {
            this.dropWork();
        }
        else if (KirExtrasCompat.clicksActOnWorld(mc))
        {
            long var2 = System.currentTimeMillis();

            // Not while a menu is open: the game may be paused.
            if (mc.currentScreen == null && mc.playerController != null && var2 - this.lastWork >= TICK_MS)
            {
                working = true;

                try
                {
                    // The game, not the world, is what the work belongs to: with Integrated Server Off the clicks
                    // come with the server's world, which mc.theWorld only mirrors.
                    this.doWork(mc, mc.thePlayer, mc.theWorld, KirExtrasCompat.gameSession(mc.theWorld));
                }
                finally
                {
                    working = false;
                }
            }
        }
        else if (!KirInteraction.isOnIntegratedServer(mc))
        {
            this.dropWork();
        }
        else if (!this.serverAsked)
        {
            this.serverAsked = true;
            KirInteraction.runOnServer(new KirInteraction.ServerTask()
            {
                public String run(EntityPlayer host)
                {
                    try
                    {
                        doWork((Minecraft)null, host, host.worldObj, KirExtrasCompat.gameSession(host.worldObj));
                    }
                    finally
                    {
                        serverAsked = false;
                    }

                    return null;
                }
            });
        }
    }

    /** Does up to usesPerTick blocks of the work with player's held item: by clicks if mc is given, else as the server. */
    private void doWork(Minecraft mc, EntityPlayer player, World world, Object owner)
    {
        synchronized (this.work)
        {
            if (this.syncsLeft > 0)
            {
                --this.syncsLeft;
                KirExtrasCompat.sendInventory(player);
            }

            if (this.work.isEmpty() && !this.workEnding)
            {
                return;
            }

            if (player.isDead || this.workOwner != owner || this.workDimension != KirExtrasCompat.dimension(player))
            {
                this.clearWork();
                return;
            }

            this.lastWork = System.currentTimeMillis();
            Iterator var5 = this.work.iterator();
            int var6 = 0;
            Long var13 = null;

            while ((var13 != null || var5.hasNext()) && var6 < this.usesPerTick())
            {
                ItemStack var7 = this.heldStack(mc, player);

                if (!this.isWorkItem(var7, this.workItem))
                {
                    // Used up, broken or put away; or a switch of items the server hasn't heard of yet, so wait a little.
                    if (--this.workPatience <= 0)
                    {
                        this.clearWork();
                    }

                    return;
                }

                this.workPatience = HELD_ITEM_TICKS;

                if (var13 == null)
                {
                    var13 = (Long)var5.next();
                }

                long var8 = var13.longValue();
                int var10 = (int)(var8 >> 38);
                int var11 = (int)(var8 & 4095L);
                int var12 = (int)(var8 << 26 >> 38);
                boolean var14 = false;

                if (this.canUseOn(world, var7, var10, var11, var12))
                {
                    ++var6;

                    if (mc == null)
                    {
                        var14 = this.useOnServer(player, var7, var10, var11, var12);
                    }
                    else
                    {
                        var14 = this.use(mc, world, var7, var10, var11, var12);

                        // The game's own click handling empties the hand after a click; these aren't its own.
                        if (var7 != null && var7.stackSize <= 0 && player.inventory.getCurrentItem() == var7)
                        {
                            player.inventory.mainInventory[player.inventory.currentItem] = null;
                        }
                    }
                }

                // One to go on with stays first in the work, also when the item runs out or the tick's share is done.
                if (!var14 || !this.repeatsOn(world, var10, var11, var12) || !this.canUseOn(world, var7, var10, var11, var12))
                {
                    var5.remove();
                    var13 = null;
                }

                // Only the stack in the hand was meant: don't go on with the next one Kirmod's Auto-Refill puts there.
                if (var7 != null && var7.stackSize <= 0 && this.onlyFromWork() && !this.usesWholeInventory())
                {
                    this.clearWork();
                    return;
                }
            }

            // The hand is not left empty between ticks or at the end, so the next click has something to plant.
            this.heldStack(mc, player);

            if (this.work.isEmpty())
            {
                this.workEnding = false;
            }
        }
    }

    /** The stack in player's hand; if it has run out, the next one of the work's item where the whole inventory is used. */
    private ItemStack heldStack(Minecraft mc, EntityPlayer player)
    {
        ItemStack var3 = player.inventory.getCurrentItem();

        if (var3 == null && player.inventory.currentItem == this.workSlot && this.usesWholeInventory())
        {
            var3 = this.refill(player.inventory);

            if (var3 != null && mc == null)
            {
                this.syncsLeft = SYNC_TICKS;
            }
        }

        return var3;
    }

    /** Moves the next stack of the work's item into the empty hand, from the inventory before the hotbar; null if there is none. */
    private ItemStack refill(InventoryPlayer inventory)
    {
        ItemStack[] var2 = inventory.mainInventory;

        for (int var3 = 0; var3 < var2.length; ++var3)
        {
            int var4 = (var3 + 9) % var2.length;
            ItemStack var5 = var2[var4];

            if (var5 != null && var5.stackSize > 0 && this.workItem != 0 && this.isWorkItem(var5, this.workItem))
            {
                var2[var4] = null;
                var2[inventory.currentItem] = var5;
                return var5;
            }
        }

        return null;
    }

    /** Whether x, y, z is in the last square while that is being done, or was just now: changes there are the module's own. */
    protected boolean isInWork(int x, int y, int z)
    {
        int[] var4 = this.lastSquare;
        return var4 != null && System.currentTimeMillis() - this.lastWork < SETTLE_MS && y == var4[1] && x >= var4[0] && x <= var4[3] && z >= var4[2] && z <= var4[4];
    }

    /** x, y, z in one Long, for a set: 26 bits, 12 bits, 26 bits. */
    private static Long pack(int x, int y, int z)
    {
        return Long.valueOf((long)x << 38 | ((long)z & 67108863L) << 12 | (long)y & 4095L);
    }

    /** Whether a server would accept the click. */
    protected boolean inReach(EntityPlayer player, int x, int y, int z)
    {
        double var4 = player.posX - ((double)x + 0.5D);
        double var6 = KirCompat.boundingBox(player).minY - ((double)y + 0.5D);
        double var8 = player.posZ - ((double)z + 0.5D);
        return var4 * var4 + var6 * var6 + var8 * var8 < REACH_SQ;
    }

    /** Whether the block next to x, y, z on one of its four sides is id. */
    protected static boolean isNextTo(World world, int x, int y, int z, int id)
    {
        return KirCompat.blockIdAt(world, x - 1, y, z) == id || KirCompat.blockIdAt(world, x + 1, y, z) == id || KirCompat.blockIdAt(world, x, y, z - 1) == id || KirCompat.blockIdAt(world, x, y, z + 1) == id;
    }

    /** Wheat, nether wart, carrots, potatoes. */
    protected static boolean isCrop(int blockId)
    {
        return blockId == 59 || blockId == 115 || blockId == 141 || blockId == 142;
    }
}
