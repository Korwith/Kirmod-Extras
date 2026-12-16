package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * The game's HUD (mc.ingameGUI) with the status icons changed, for HUD Bars, Heart Color and Hardcore Hearts.
 *
 * Every version from Beta 1.7.3 to 1.7.10 draws the hearts, armor, food and air bubbles as 9 x 9 cells of the icons
 * texture with GuiIngame's own drawTexturedModalRect, at the same places in it: hearts on row v = 0 (v = 45 in a
 * hardcore world, from 1.0), armor u = 16, 25, 34 on row 9 (1.6's mount hearts are on row 9 from u = 52), air bubbles
 * on row 18 and food on row 27. The red hearts are u = 52 and 61 (full and half) and 70 and 79 (the same, flashing).
 * So this subclass changes only that method: it leaves out food or armor cells, moves the armor cells to where the
 * food was, draws hearts from the hardcore row, and draws red hearts from a recolored copy of the icons texture.
 * The rest of the HUD is vanilla's own code.
 *
 * It takes the place of the game's GuiIngame with that one's fields copied over (its chat, its tick counter, the
 * record message), so nothing is lost. Only a GuiIngame of exactly the vanilla class is replaced: another mod's HUD
 * (Forge's GuiIngameForge from 1.6) is left alone, and then these modules do nothing. Kirmod's KirHudHider, which
 * stands in while its settings screen is open, is waited out: it puts back the HUD it hid.
 */
public class KirExtrasHud extends GuiIngame
{
    /** Where the food bar starts, from the left end of the armor bar (91 + 91 - 9 - 9 * 8), and how far up it is (from the bottom). */
    private static final int FOOD_SHIFT_X = 101;
    private static final int FOOD_ROW_UP = 39;

    private static boolean failed;

    private final Minecraft game;

    private KirExtrasHud(Minecraft mc)
    {
        super(mc);
        this.game = mc;
    }

    /** Puts a KirExtrasHud in place of the game's own HUD if one of the modules changes something and it isn't yet. */
    static void install(Minecraft mc)
    {
        if (failed || mc.ingameGUI == null || mc.ingameGUI.getClass() != GuiIngame.class || !isNeeded())
        {
            return;
        }

        try
        {
            KirExtrasHud var1 = new KirExtrasHud(mc);
            copyFields(GuiIngame.class, mc.ingameGUI, var1);
            copyFields(Gui.class, mc.ingameGUI, var1);
            mc.ingameGUI = var1;
        }
        catch (Throwable var2)
        {
            failed = true;
            KirUtil.log("Could not take over the HUD: HUD Bars, Heart Color and Hardcore Hearts won't change it", var2);
        }
    }

    private static boolean isNeeded()
    {
//#if MC < b1.0
        // No Hardcore Hearts on Alpha.
        return mod_KirmodExtras.HUD_BARS.getValue() != 0 || mod_KirmodExtras.HEART_COLOR.getValue() != 0;
//#else
        return mod_KirmodExtras.HUD_BARS.getValue() != 0 || mod_KirmodExtras.HEART_COLOR.getValue() != 0 || mod_KirmodExtras.HARDCORE_HEARTS.getValue() != 0;
//#endif
    }

    private static void copyFields(Class owner, Object from, Object to) throws IllegalAccessException
    {
        Field[] var3 = owner.getDeclaredFields();

        for (int var4 = 0; var4 < var3.length; ++var4)
        {
            if (!Modifier.isStatic(var3[var4].getModifiers()))
            {
                var3[var4].setAccessible(true);
                var3[var4].set(to, var3[var4].get(from));
            }
        }
    }

    private static boolean usable(KirModule module)
    {
        return module.isEnabled() && module.isAvailable() && module.getValue() != 0;
    }

    public void drawTexturedModalRect(int x, int y, int u, int v, int width, int height)
    {
        if (width != 9 || height != 9 || u < 16)
        {
            super.drawTexturedModalRect(x, y, u, v, width, height);
            return;
        }

        int var7 = usable(mod_KirmodExtras.HUD_BARS) ? mod_KirmodExtras.HUD_BARS.getValue() : 0;
        boolean var8 = var7 == KirModuleHudBars.HIDE_HUNGER || var7 == KirModuleHudBars.HIDE_BOTH;
        boolean var9 = var7 == KirModuleHudBars.HIDE_ARMOR || var7 == KirModuleHudBars.HIDE_BOTH;

        if (v == 27 && var8)
        {
            return;
        }

        if (v == 9 && u <= 34)
        {
            if (var9)
            {
                return;
            }

            if (var8 && KirExtrasCompat.ARMOR_ABOVE_HEARTS && !KirExtrasCompat.mountHealthShown(this.game.thePlayer))
            {
                // Into the food bar's place: right of the hearts, on their row.
                x += FOOD_SHIFT_X;
                y = KirCompat.scaledResolution(this.game).getScaledHeight() - FOOD_ROW_UP;
            }
        }

//#if MC < b1.0
        if (v == 0 && KirModuleHeartColor.isRedHeart(u) && usable(mod_KirmodExtras.HEART_COLOR))
//#else
        if (v == 0 && usable(mod_KirmodExtras.HARDCORE_HEARTS))
        {
            v = KirModuleHardcoreHearts.HARDCORE_ROW;
        }

        if ((v == 0 || v == KirModuleHardcoreHearts.HARDCORE_ROW) && KirModuleHeartColor.isRedHeart(u) && usable(mod_KirmodExtras.HEART_COLOR))
//#endif
        {
            int var10 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            int var11 = mod_KirmodExtras.HEART_COLOR.recoloredIcons(var10);

            if (var11 > 0)
            {
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, var11);
                super.drawTexturedModalRect(x, y, u, v, width, height);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, var10);
                return;
            }
        }

        super.drawTexturedModalRect(x, y, u, v, width, height);
    }
}
