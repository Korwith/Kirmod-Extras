package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Offline Catch-Up: Crop Catch-Up and Furnace Catch-Up also count the real time the world was closed (you left the
 * world, or quit the game) or the game was paused, 20 ticks a second, as if it had been left running. Off (the default), only time the
 * world runs counts. KirOfflineTime measures it; KirModuleCropCatchUp adds it to what each chunk was away for.
 */
public class KirModuleOfflineCatchUp extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    /** Kirmod.cfg: when the setting was last switched on, in milliseconds. */
    private static final String SINCE_KEY = "offlineCatchUpSince";

    public KirModuleOfflineCatchUp()
    {
        super("offlineCatchUp", "Offline Catch-Up", "Offline Catch-Up", 0, "offlinecatchup");
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_CATCH_UP;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Whether Crop Catch-Up and Furnace Catch-Up also count the real time you were out of the game or had it paused.",
            describeValue("Off", "only time the world is running counts."),
            describeValue("On", "when you come back to a world, crops have grown and furnaces have smelted for as long as it was closed, as if you had left the game running. The same when you unpause."),
            note("Needs Crop Catch-Up, Furnace Catch-Up or both switched on. Counts from when you switch this on. Works in singleplayer worlds and ones you host.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
        return mod_KirmodExtras.CROP_CATCH_UP.isAvailable();
    }

    public boolean isOn()
    {
        return this.isEnabled() && this.getValue() == 1 && this.isAvailable();
    }

    /** When the setting was last switched on (System.currentTimeMillis), or 0 if that isn't known. */
    long onSince()
    {
        try
        {
            return Long.parseLong(mod_Kirmod.getSetting(SINCE_KEY, "0"));
        }
        catch (NumberFormatException var2)
        {
            return 0L;
        }
    }

    protected void onValueChanged()
    {
        if (this.getValue() == 1)
        {
            mod_Kirmod.setSetting(SINCE_KEY, Long.toString(System.currentTimeMillis()));
        }
    }

    public void update(Minecraft mc)
    {
        if (this.getValue() == 1)
        {
            KirWorldHook.installAll(mc);

            // Someone else's server has no such time.
            if (mc.theWorld != null && (KirExtrasCompat.clicksActOnWorld(mc) || KirInteraction.isOnIntegratedServer(mc)))
            {
                KirOfflineTime.frame(mc.theWorld, KirCompat.isGamePaused(mc));
            }
        }
    }
}
