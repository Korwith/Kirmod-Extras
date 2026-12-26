package net.minecraft.src;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;

/**
 * Item Despawn Time: a slider from 30 seconds to Never, how long an item lies on the ground before it disappears. "5 min"
 * (the default) is vanilla, which removes an item once its age reaches 6000 ticks.
 *
 * That check stays vanilla's: this moves items' ages instead, so that they reach 6000 sooner or later. An item's age is
 * then the part of its life it has used up, which vanilla saves with it and carries over when items merge.
 *
 * Ages move by STEP at a time, not a little every tick, because an item is drawn spinning and bobbing by its age (and
 * before 1.3 the world's items are the ones drawn): 377 ticks are three whole turns, so the jump can't be seen.
 *
 * It runs on the integrated server's worlds (the singleplayer world before 1.3). On a remote server it does nothing.
 */
public class KirModuleItemDespawn extends KirModule
{
    /** The age vanilla removes an item at. */
    private static final int VANILLA = 6000;

    /** Three periods of an item's spinning and bobbing: 3 * 2 pi * 20 is 376.99. */
    private static final int STEP = 377;

    /** Ages from here on are kept from reaching VANILLA, where items must not disappear. */
    private static final int OLD = 5600;

    private static final int NEVER = 0;
    private static final int DEFAULT = 5;

    private static final String[] VALUES = new String[] {"30 sec", "1 min", "2 min", "3 min", "4 min", "5 min", "6 min", "7 min", "8 min", "9 min", "10 min", "15 min", "20 min", "30 min", "45 min", "60 min", "90 min", "120 min", "Never"};

    /** What the values are in ticks. */
    private static final int[] TICKS = new int[] {600, 1200, 2400, 3600, 4800, 6000, 7200, 8400, 9600, 10800, 12000, 18000, 24000, 36000, 54000, 72000, 108000, 144000, NEVER};

    /** World to its ticks counted here (long[1]); server thread only. */
    private final Map worldTicks = new WeakHashMap();

    private long nextClientCheck;

    public KirModuleItemDespawn()
    {
        super("itemDespawn", "Item Despawn Time", "Item Despawn", DEFAULT, "itemdespawn", "despawntime");
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isSlider()
    {
        return true;
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_DROPPED_ITEMS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "How long items lie on the ground before they disappear.",
            describeValue("5 min", "vanilla."),
            describeValue("Never", "items stay until something picks them up or destroys them. Many of them slow the game down: see Item Counter and Item Warning."),
            note("Time only passes for items near a player, as in vanilla. Items already on the ground keep the share of their time they have left. Works in singleplayer and on a LAN world you host.")
        };
    }

    public boolean isAvailable()
    {
        return KirWorldHook.isAvailable();
    }

    /** Accepts a number of minutes as well as the value names. */
    public int findValue(String name)
    {
        String var2 = name.trim();
        return super.findValue(var2.matches("\\d+") ? var2 + " min" : var2);
    }

    public void update(Minecraft mc)
    {
        KirWorldHook.installAll(mc);

        // The client ages its own copies of the server's items, and on some versions removes them at 6000 by itself.
        if (this.getValue() > DEFAULT && mc.theWorld != null && KirCompat.isRemote(mc.theWorld) && !KirLocalGame.isLocal(mc) && System.currentTimeMillis() >= this.nextClientCheck)
        {
            this.nextClientCheck = System.currentTimeMillis() + 1000L;
            moveAges(mc.theWorld, 0, true);
        }
    }

    public void onServerWorldTick(World world)
    {
        int var2 = TICKS[this.getValue()];

        if (var2 == VANILLA)
        {
            return;
        }

        long[] var3 = (long[])this.worldTicks.get(world);

        if (var3 == null)
        {
            var3 = new long[1];
            this.worldTicks.put(world, var3);
        }

        long var4 = var3[0]++;
        int var6 = (int)(steps(var4 + 1L, var2) - steps(var4, var2));
        // Looking through the entities now and then is enough: items don't get from OLD to VANILLA in a second.
        boolean var7 = var2 == NEVER && var4 % 20L == 0L;

        if (var6 != 0 || var7)
        {
            moveAges(world, var6 * STEP, var7);
        }
    }

    /**
     * How many STEPs ages have to be moved in all after that many ticks, for 6000 of age to last limit ticks: forward
     * (positive) for a shorter time than vanilla's, back (negative) for a longer one.
     */
    static long steps(long ticks, int limit)
    {
        return limit == NEVER ? -(ticks / (long)STEP) : ticks * (long)(VANILLA - limit) / ((long)limit * (long)STEP);
    }

    /** Moves the age of the items that tick in a world; with keep, also takes the old ones back from disappearing. */
    private static void moveAges(World world, int amount, boolean keep)
    {
        List var3 = world.loadedEntityList;

        for (int var4 = 0; var4 < var3.size(); ++var4)
        {
            Object var5 = var3.get(var4);

            if (!(var5 instanceof EntityItem) || ((EntityItem)var5).isDead)
            {
                continue;
            }

            EntityItem var6 = (EntityItem)var5;
            int var7 = KirExtrasCompat.despawnAge(var6);
            int var8 = var7;

            if (amount != 0 && ticks(world, var6))
            {
                var8 += amount;
            }

            while (keep && var8 >= OLD)
            {
                var8 -= STEP;
            }

            if (var8 != var7)
            {
                KirExtrasCompat.setDespawnAge(var6, var8);
            }
        }
    }

    /** Whether the world ticks an item: only with the chunks for 32 blocks around it loaded (World.updateEntityWithOptionalForce). */
    private static boolean ticks(World world, EntityItem item)
    {
        int var2 = MathHelper.floor_double(item.posX);
        int var3 = MathHelper.floor_double(item.posZ);
        return KirExtrasCompat.areaLoaded(world, var2 - 32, var3 - 32, var2 + 32, var3 + 32);
    }
}
