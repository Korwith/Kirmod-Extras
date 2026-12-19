package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Furnace Catch-Up's work (see KirModuleFurnaceCatchUp): runs the furnaces of a chunk that was unloaded for the ticks
 * it was away, with the same result as if it had stayed loaded: fuel burns, items smelt, a furnace that runs out of
 * fuel or of things to smelt goes out.
 *
 * Kirmod's Efficient Furnaces makes every furnace a KirFurnaceBase (its own furnace tile entity, from Kirmod's
 * zip), which gives the furnace's times, canSmelt and smelting under the same names on every version. Those furnaces
 * are run in steps, as Efficient Furnaces' own batches are: stretches where only the counters change (fuel stays lit,
 * no item finishes) are done at once, and the ticks where fuel runs out or gets lit are the furnace's own update, so
 * fuel handling stays vanilla's (and Forge's). So a full stack takes a few hundred steps, not 12800 ticks, and a
 * furnace with nothing to do stops at once. Any other furnace (Efficient Furnaces turned off with its "enabled"
 * switch, another mod's) gets its own update tick by tick while it burns: the lit furnace block (62) says so.
 *
 * Hoppers (from 1.5) are not run: a furnace catches up with what was in it when its chunk was unloaded.
 */
public class KirFurnaceCatchUp
{
    private static final int FURNACE_LIT = 62;

    /** Runs every furnace in the chunk for the given ticks; returns how many there were. */
    public static int catchUpChunk(World world, Chunk chunk, long ticks)
    {
        Map var4 = KirExtrasCompat.chunkTileEntities(chunk);

        if (var4 == null || var4.isEmpty() || ticks <= 0L)
        {
            return 0;
        }

        // Copied first: a furnace that lights up or goes out swaps its block, which takes its tile entity out of the map and puts it back.
        List var5 = new ArrayList(var4.values());
        int var6 = (int)Math.min(ticks, (long)Integer.MAX_VALUE);
        int var7 = 0;

        for (int var8 = 0; var8 < var5.size(); ++var8)
        {
            Object var9 = var5.get(var8);

            if (var9 instanceof KirFurnaceBase)
            {
                runBatched((KirFurnaceBase)var9, var6);
                ++var7;
            }
            else if (var9 instanceof TileEntityFurnace)
            {
                runTicks(world, (TileEntityFurnace)var9, var6);
                ++var7;
            }
        }

        return var7;
    }

    /** Efficient Furnaces' furnace: the same as its own update run the given number of times, in steps. */
    private static void runBatched(KirFurnaceBase furnace, int ticks)
    {
        boolean var2 = false;

        while (ticks > 0)
        {
            int var3 = furnace.burnTime();

            if (var3 > 1)
            {
                if (furnace.canSmeltNow())
                {
                    // Lit and smelting: the fuel lasts this many ticks more before the tick that may light the next.
                    int var4 = Math.min(ticks, Math.min(var3 - 1, furnace.cookTotal() - furnace.cookTime()));

                    if (var4 <= 0)
                    {
                        furnace.vanillaTick();
                        --ticks;
                        continue;
                    }

                    furnace.setBurnTime(var3 - var4);
                    furnace.setCookTime(furnace.cookTime() + var4);
                    ticks -= var4;

                    if (furnace.cookTime() >= furnace.cookTotal())
                    {
                        furnace.setCookTime(0);
                        furnace.smelt();
                        var2 = true;
                    }
                }
                else
                {
                    // Nothing to smelt: the fuel burns down, and goes out on a tick of the furnace's own below.
                    int var5 = Math.min(ticks, var3 - 1);
                    furnace.setBurnTime(var3 - var5);
                    furnace.setCookTime(0);
                    ticks -= var5;
                }
            }
            else if (var3 == 1)
            {
                // The fuel's last tick: the furnace's own update lights the next fuel or puts the furnace out.
                furnace.vanillaTick();
                --ticks;
            }
            else
            {
                // Out: a tick of its own lights fuel if it has fuel and something to smelt. If it stays out, nothing
                // in it changes any more (only from 1.8, the progress of an unfinished item goes back 2 a tick).
                furnace.vanillaTick();
                --ticks;

                if (furnace.burnTime() == 0)
                {
//#if MC >= 1.8
                    furnace.setCookTime(Math.max(0, furnace.cookTime() - 2 * ticks));
//#endif
                    break;
                }
            }
        }

        if (var2)
        {
            furnace.changed();
        }
    }

    /** Any other furnace: its own update, tick by tick, while it burns (its block is the lit furnace). */
    private static void runTicks(World world, TileEntityFurnace furnace, int ticks)
    {
        int var4 = KirCompat.tileX(furnace);
        int var5 = KirCompat.tileY(furnace);
        int var6 = KirCompat.tileZ(furnace);

        for (int var7 = 0; var7 < ticks; ++var7)
        {
            KirExtrasCompat.tickFurnace(furnace);

            if (KirCompat.blockIdAt(world, var4, var5, var6) != FURNACE_LIT)
            {
                break;
            }
        }
    }
}
