//#if MC >= b1.0
package net.minecraft.src;

import org.lwjgl.input.Keyboard;

/**
 * Auto Trader (copy for the versions before 1.3): unavailable. Villagers only trade from Minecraft 1.3, which brought
 * the trading screen this module adds to. Kept so its key stays in Kirmod.cfg; its Auto Trade key is never registered.
 */
public class KirModuleAutoTrader extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public static final KeyBinding KEY = KirCompat.newKeyBinding("Auto Trade", Keyboard.KEY_N);

    public KirModuleAutoTrader()
    {
        super("autoTrader", "Auto Trader", "Auto Trader", 0, "autotrader");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no villager trading (it came with 1.3), so this is off.");
    }

    public String getCategory()
    {
        return CATEGORY_ITEMS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Faster villager trading, like the AutoTrader mod.",
            describeValue("Off", "vanilla trading screen."),
            describeValue("On", "the trading screen gets a panel to make the selected trade several times at once, and holding the Auto Trade key trades over and over.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }
}
//#endif
