package net.minecraft.src;

/**
 * Auto Trade Speed: a slider for how fast Auto Trader (KirModuleAutoTrader) trades, for its Trade button and its key
 * alike. The left end is the speed it always had, slow at first and faster the longer it runs; then 1 to 50 trades per
 * second, the same all the way through; the right end is Instant, every trade at once.
 */
public class KirModuleAutoTraderSpeed extends KirModule
{
    public static final int MAX_SPEED = 50;

    private static final int SPEEDS_UP = 0;
    private static final int INSTANT = MAX_SPEED + 1;

    /** "Speeds Up", "1" to "50" (value i is i trades per second), "Instant". */
    private static final String[] VALUES = new String[MAX_SPEED + 2];

    static
    {
        for (int var0 = 1; var0 <= MAX_SPEED; ++var0)
        {
            VALUES[var0] = String.valueOf(var0);
        }

        VALUES[SPEEDS_UP] = "Speeds Up";
        VALUES[INSTANT] = "Instant";
    }

    public KirModuleAutoTraderSpeed()
    {
        super("autoTraderSpeed", "Auto Trade Speed", "Trade Speed", SPEEDS_UP, "tradespeed", "autotradespeed");
//#if MC < 1.3
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no villager trading (it came with 1.3), so this is off.");
//#endif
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
        return CATEGORY_ITEMS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "How fast Auto Trader trades, with its Trade button and with the Auto Trade key.",
            describeValue("Speeds Up", "slow at first, up to 20 trades per second the longer it runs."),
            describeValue("1 to " + MAX_SPEED, "that many trades per second, from the first to the last."),
            describeValue("Instant", "all the trades at once. The Auto Trade key trades until you can't pay or have no room."),
            note("Does nothing while Auto Trader is off. A server may not like very fast clicks: use a slower speed if trades get undone.")
        };
    }

    public String getButtonString()
    {
        int var1 = this.getValue();
        return super.getButtonString() + (var1 == SPEEDS_UP || var1 == INSTANT ? "" : (var1 == 1 ? " trade/s" : " trades/s"));
    }

    /** Accepts any number of trades per second, clamped to 1 to 50, as well as the value names. */
    public int findValue(String name)
    {
        try
        {
            return Math.max(1, Math.min(Integer.parseInt(name.trim()), MAX_SPEED));
        }
        catch (NumberFormatException var3)
        {
            return super.findValue(name);
        }
    }

    public boolean isInstant()
    {
        return this.isEnabled() && this.getValue() == INSTANT;
    }

    /** The fixed speed in trades per second, or 0 to start slowly and speed up. */
    public int getSpeed()
    {
        return this.isEnabled() && this.getValue() != INSTANT ? this.getValue() : 0;
    }
}
