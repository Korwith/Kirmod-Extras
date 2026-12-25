package net.minecraft.src;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * How many items lie on the ground, for Item Counter and Item Warning: item entities, so a stack counts as one whatever
 * its size, and items that merge count as one from then on.
 *
 * In singleplayer and on a LAN world you host it is every loaded item of every dimension, counted on the server's
 * thread once a second. On a remote server it is the items the server has told the client about: the ones nearby.
 */
public class KirItemCount
{
    /** A dimension not counted for this long while another was isn't running. */
    private static final long STALE_MS = 5000L;

    /** Dimension (Integer) to its count and when it was counted (long[2]). Synchronized on itself. */
    private static final Map counts = new HashMap();

    private static World clientWorld;
    private static int clientCount;
    private static long clientCountedAt;

    /** Counts a server world's items if it is time to; from the modules' onServerWorldTick. */
    static void tick(World world)
    {
        Integer var1 = Integer.valueOf(KirExtrasCompat.dimension(world));
        long var2 = System.currentTimeMillis();

        synchronized (counts)
        {
            long[] var4 = (long[])counts.get(var1);

            if (var4 == null || var2 - var4[1] >= 1000L || var2 < var4[1])
            {
                counts.put(var1, new long[] {(long)count(world), var2});
            }
        }
    }

    /** Whether this game runs the world, so that all of its items are counted. */
    static boolean countsAll(Minecraft mc)
    {
        return KirWorldHook.isAvailable() && (KirInteraction.isOnIntegratedServer(mc) || KirLocalGame.isLocal(mc));
    }

    /** The items on the ground, at most about a second old. Client thread. */
    static int get(Minecraft mc)
    {
        if (mc.theWorld == null)
        {
            clientWorld = null;
            return 0;
        }

        if (countsAll(mc))
        {
            return serverCount();
        }

        long var1 = System.currentTimeMillis();

        if (mc.theWorld != clientWorld || var1 - clientCountedAt >= 1000L || var1 < clientCountedAt)
        {
            clientWorld = mc.theWorld;
            clientCountedAt = var1;
            clientCount = count(mc.theWorld);
        }

        return clientCount;
    }

    private static int serverCount()
    {
        synchronized (counts)
        {
            long var0 = 0L;
            Iterator var2 = counts.values().iterator();

            while (var2.hasNext())
            {
                var0 = Math.max(var0, ((long[])var2.next())[1]);
            }

            // Against the newest count, not the clock: a paused game counts nothing.
            int var3 = 0;
            var2 = counts.values().iterator();

            while (var2.hasNext())
            {
                long[] var4 = (long[])var2.next();
                var3 += var0 - var4[1] < STALE_MS ? (int)var4[0] : 0;
            }

            return var3;
        }
    }

    private static int count(World world)
    {
        List var1 = world.loadedEntityList;
        int var2 = 0;

        for (int var3 = 0; var3 < var1.size(); ++var3)
        {
            Object var4 = var1.get(var3);
            var2 += var4 instanceof EntityItem && !((EntityItem)var4).isDead ? 1 : 0;
        }

        return var2;
    }
}
