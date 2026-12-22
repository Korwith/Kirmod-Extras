package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Sleep Through Night Instantly: skips the bed animation delay in singleplayer. By default shows a "Press
 * [Space] to skip" message in bed; can be set to always skip automatically, or off (vanilla).
 *
 * When the player is sleeping, the sleep timer normally counts from 0 to 100 over 5 seconds before the
 * night is skipped. "Always" sets the timer to 99 on each server tick so the skip happens within one
 * tick. "Button" waits for the player to press Space (or Enter), then sets the timer to 99.
 *
 * Not available on Alpha (no beds).
 */
public class KirModuleSleepInstant extends KirModule
{
    public static final int BUTTON = 0;
    public static final int ALWAYS = 1;
    public static final int OFF = 2;

    private static final String[] VALUES = new String[] {"Button", "Always", "Off"};

    private boolean skipRequested;

    public KirModuleSleepInstant()
    {
        super("sleepInstant", "Sleep Instant", "Sleep Instant", 0, "sleepinstant", "sleep");
    }

    public String getCategory()
    {
        return CATEGORY_GAMEPLAY;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Skips the bed animation delay. In singleplayer there is no reason to wait.",
            describeValue("Button", "while in bed, press Space to skip the night immediately."),
            describeValue("Always", "the night is skipped the moment you get into bed."),
            describeValue("Off", "vanilla bed animation delay."),
            note("Singleplayer and LAN host only.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean hasServerPlayerTick()
    {
        return this.getValue() != OFF;
    }

    public void update(Minecraft mc)
    {
        KirWorldHook.installAll(mc);

        if (this.getValue() == BUTTON && mc.thePlayer != null && KirExtrasCompat.isPlayerSleeping(mc.thePlayer))
        {
//#if MC < 1.0
            boolean var2 = org.lwjgl.input.Keyboard.isKeyDown(57) || org.lwjgl.input.Keyboard.isKeyDown(28);
//#else
            boolean var2 = org.lwjgl.input.Keyboard.isKeyDown(57) || org.lwjgl.input.Keyboard.isKeyDown(28);
//#endif

            if (var2)
            {
                this.skipRequested = true;
            }
        }
    }

    /** The hint while in bed (Button). */
    public boolean drawsHud()
    {
        Minecraft var1 = ModLoader.getMinecraftInstance();
        return this.getValue() == BUTTON && var1.thePlayer != null && KirExtrasCompat.isPlayerSleeping(var1.thePlayer);
    }

    public void drawHud(Minecraft mc, int width, int height, float partialTicks)
    {
        String var5 = "Press [Space] to skip the night";
        mc.fontRenderer.drawStringWithShadow(var5, width / 2 - mc.fontRenderer.getStringWidth(var5) / 2, height / 2 + 20, 0xFFFF00);
    }

    public void onServerPlayerTick(EntityPlayer player)
    {
        if (this.getValue() == OFF || !KirExtrasCompat.isPlayerSleeping(player))
        {
            this.skipRequested = false;
            return;
        }

        if (this.getValue() == ALWAYS || this.skipRequested)
        {
            int var3 = KirExtrasCompat.sleepTimer(player);

            if (var3 >= 0 && var3 < 99)
            {
                KirExtrasCompat.setSleepTimer(player, 99);
            }

            this.skipRequested = false;
        }
    }
}
