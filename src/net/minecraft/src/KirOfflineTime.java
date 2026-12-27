package net.minecraft.src;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.lang.ref.WeakReference;
import java.util.Properties;

/**
 * How long a world has been closed or paused for, for Offline Catch-Up (KirModuleOfflineCatchUp): Crop and Furnace
 * Catch-Up measure with the world's own clock, which stands still while the world is closed and while the game is paused.
 *
 * A small file in the world's folder (kirmod_offline.txt) keeps when the world was last seen open and the total of the
 * ticks it has been closed or paused for. Every chunk is saved with what that total was when its crops and its furnaces last
 * ran (KirCatchUpChunkLoader), so what a chunk is owed is the total now less its own, however many times the world was
 * closed meanwhile, and whatever sleeping or /time set did to the clock.
 *
 * A pause is added on the first world tick after it, and the chunks that were loaded all along are then owed it
 * (KirCatchUpChunkLoader.settle). Until then the file says the world was last seen when the pause began, so leaving the
 * world from the pause menu counts the pause as time closed.
 *
 * The time counts from when the setting is switched on.
 */
public final class KirOfflineTime
{
    private static final String FILE = "kirmod_offline.txt";

    /** How often the file is brought up to date while the world is open. */
    private static final long SAVE_MS = 5000L;

    /** Shorter times closed are left out: up to SAVE_MS of them the world was really open. */
    private static final long MIN_CLOSED_MS = 10000L;

    /** Shorter pauses are left out (as KirModuleCropCatchUp.MIN_GAP would). */
    private static final long MIN_PAUSED_MS = 1000L;

    private static final long TICK_MS = 50L;

    /** The game (KirExtrasCompat.gameSession) the rest is about. */
    private static WeakReference session = new WeakReference((Object)null);
    private static File folder;

    /** Whether the world has a file: the setting has been on in it. */
    private static boolean started;
    private static boolean on;

    /** Ticks the world has been closed or paused for in all. */
    private static long total;
    private static long lastSeen;

    /** When a world of the game last ticked, and whether the client was paused since. */
    private static long lastTick;
    private static boolean pausedSinceTick;

    /** The world's clock (KirExtrasCompat.chunkClock) when the file was made. */
    private static long startClock;

    /** Each tick of a world of the game, before its chunks are caught up; chunkDir is where its chunk loader saves. Server thread. */
    static synchronized void tick(World world, File chunkDir)
    {
        Object var2 = KirExtrasCompat.gameSession(world);

        if (var2 == null || chunkDir == null)
        {
            return;
        }

        on = mod_KirmodExtras.OFFLINE_CATCH_UP.isOn();
        long var3 = System.currentTimeMillis();

        if (session.get() != var2)
        {
            session = new WeakReference(var2);
            // The other dimensions save in a folder of their own (DIM-1, DIM1) in the world's.
            folder = chunkDir.getName().startsWith("DIM") ? chunkDir.getParentFile() : chunkDir;
            lastTick = 0L;
            pausedSinceTick = false;
            open();
        }

        if (on)
        {
            if (!started)
            {
                started = true;
                total = 0L;
                lastSeen = 0L;
                startClock = KirExtrasCompat.chunkClock(world);
            }

            if (pausedSinceTick && lastTick > 0L)
            {
                // Not the part of the pause before the setting was switched on.
                long var5 = var3 - Math.max(lastTick, mod_KirmodExtras.OFFLINE_CATCH_UP.onSince());

                if (var5 >= MIN_PAUSED_MS)
                {
                    total += var5 / TICK_MS;
                    // Saved right away, with the new total.
                    lastSeen = 0L;
                }
            }

            seen();
        }

        lastTick = var3;
        pausedSinceTick = false;
    }

    /** Each frame, also while the game is paused and no world ticks. Client thread. */
    static synchronized void frame(World world, boolean paused)
    {
        if (world == null || session.get() == null || session.get() != KirExtrasCompat.gameSession(world))
        {
            return;
        }

        if (paused)
        {
            pausedSinceTick = true;
        }

        if (!on || !started)
        {
            return;
        }

        if (paused && lastTick > 0L && System.currentTimeMillis() - lastTick >= MIN_PAUSED_MS)
        {
            // The world stands still: last seen when it last ticked, in case it is left without ticking again.
            if (lastSeen != lastTick)
            {
                lastSeen = lastTick;
                save();
            }
        }
        else
        {
            seen();
        }
    }

    private static void seen()
    {
        long var0 = System.currentTimeMillis();

        // Math.abs: the computer's clock may have been set back.
        if (Math.abs(var0 - lastSeen) >= SAVE_MS)
        {
            lastSeen = var0;
            save();
        }
    }

    /** Reads the world's file and adds the time since it was last seen open. */
    private static void open()
    {
        started = false;
        total = 0L;
        lastSeen = 0L;
        startClock = 0L;
        File var0 = new File(folder, FILE);

        if (!var0.isFile())
        {
            // Between deleting the old file and naming the new one, if the game was killed right then.
            var0 = new File(folder, FILE + ".new");
        }

        if (!var0.isFile())
        {
            return;
        }

        try
        {
            Properties var1 = new Properties();
            FileInputStream var2 = new FileInputStream(var0);

            try
            {
                var1.load(var2);
            }
            finally
            {
                var2.close();
            }

            total = Math.max(0L, Long.parseLong(var1.getProperty("closedTicks")));
            startClock = Long.parseLong(var1.getProperty("startClock"));
            lastSeen = Long.parseLong(var1.getProperty("lastSeen"));
            started = true;
        }
        catch (Exception var7)
        {
            KirUtil.log("Offline Catch-Up could not read " + var0 + ", starting it anew", var7);
            return;
        }

        if (on)
        {
            // Not the time since the world was last seen while the setting was off.
            long var3 = System.currentTimeMillis() - Math.max(lastSeen, mod_KirmodExtras.OFFLINE_CATCH_UP.onSince());

            if (lastSeen > 0L && var3 >= MIN_CLOSED_MS)
            {
                total += var3 / TICK_MS;
                KirUtil.log("Offline Catch-Up: the world was closed for " + var3 / 60000L + " minutes", (Throwable)null);
            }

            lastSeen = 0L;
        }
    }

    private static void save()
    {
        Properties var0 = new Properties();
        var0.setProperty("closedTicks", Long.toString(total));
        var0.setProperty("startClock", Long.toString(startClock));
        var0.setProperty("lastSeen", Long.toString(lastSeen));
        File var1 = new File(folder, FILE);
        File var2 = new File(folder, FILE + ".new");

        if (!folder.isDirectory())
        {
            // The world was deleted: its folder must not come back.
            return;
        }

        try
        {
            FileOutputStream var3 = new FileOutputStream(var2);

            try
            {
                var0.store(var3, "Kirmod Extras, Offline Catch-Up: how long this world has been closed or paused");
            }
            finally
            {
                var3.close();
            }

            var1.delete();
            var2.renameTo(var1);
        }
        catch (Exception var8)
        {
            KirUtil.log("Offline Catch-Up could not write " + var1, var8);
        }
    }

    /** What to save with a chunk that is owed nothing (see owed). */
    static synchronized long total()
    {
        return total;
    }

    /** Whether chunks are saved with the total. */
    static synchronized boolean isStarted()
    {
        return started;
    }

    /** Whether there can be chunks that are owed time. */
    static synchronized boolean owesAny()
    {
        return on && started && total > 0L;
    }

    /**
     * The total a chunk was saved with, from its Level compound. Without one it was last saved before the setting was
     * first on, and is owed everything since; or later, but with the catch-ups off, and is owed nothing.
     */
    static synchronized long savedTotal(NBTTagCompound level, String tag)
    {
        if (level.hasKey(tag))
        {
            return level.getLong(tag);
        }

        return started && level.hasKey("LastUpdate") && level.getLong("LastUpdate") <= startClock ? 0L : total;
    }

    /** The ticks the world was closed or paused for since a chunk was saved with savedTotal; 0 while the setting is off. */
    static synchronized long owed(long savedTotal)
    {
        return on && started ? Math.max(0L, total - savedTotal) : 0L;
    }

    private KirOfflineTime()
    {
    }
}
