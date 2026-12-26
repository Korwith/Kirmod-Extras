package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Item Warning: says in chat when more items than a set number lie on the ground (KirItemCount), 500 by default. It says
 * so once, and again only after the number has gone well below the limit in between.
 */
public class KirModuleItemWarning extends KirModule
{
    private static final int DEFAULT = 4;
    private static final String[] VALUES = new String[] {"Off", "100", "200", "300", "500", "750", "1000", "1500", "2000", "3000", "5000"};
    private static final int[] LIMITS = new int[] {0, 100, 200, 300, 500, 750, 1000, 1500, 2000, 3000, 5000};

    private boolean warned;
    private long nextCheck;

    public KirModuleItemWarning()
    {
        super("itemWarning", "Item Warning", "Item Warning", DEFAULT, "itemwarning");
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
            "Tells you in chat when there are more items on the ground than this, as they can slow the game down.",
            describeValue("Off", "no warning."),
            describeValue("100 to 5000", "warns once when there are more, and again if it happens again later."),
            note("A stack counts as one, whether it is 1 item or 64. In singleplayer and on a LAN world you host every loaded item counts, in all dimensions; on other servers only the ones near you.")
        };
    }

    protected void onValueChanged()
    {
        this.warned = false;
    }

    /** Whether that many items are more than the limit. */
    boolean isOver(int count)
    {
        return this.isEnabled() && this.getValue() > 0 && count > LIMITS[this.getValue()];
    }

    public void onServerWorldTick(World world)
    {
        if (this.getValue() > 0)
        {
            KirItemCount.tick(world);
        }
    }

    public void update(Minecraft mc)
    {
        if (this.getValue() == 0)
        {
            return;
        }

        KirWorldHook.installAll(mc);

        if (mc.theWorld == null || mc.thePlayer == null || mc.ingameGUI == null)
        {
            // The next world gets a warning of its own, once its items have been counted.
            this.warned = false;
            this.nextCheck = System.currentTimeMillis() + 3000L;
            return;
        }

        if (System.currentTimeMillis() < this.nextCheck)
        {
            return;
        }

        this.nextCheck = System.currentTimeMillis() + 1000L;
        int var2 = KirItemCount.get(mc);

        if (!this.isOver(var2))
        {
            // Not right below the limit, or a number going up and down around it would warn every time.
            this.warned = this.warned && var2 > LIMITS[this.getValue()] * 4 / 5;
        }
        else if (!this.warned)
        {
            this.warned = true;
            KirCompat.printChat(mc, "\u00a7eItem Warning: " + var2 + (KirItemCount.countsAll(mc) ? " item stacks are on the ground" : " item stacks are on the ground near you") + " (over " + LIMITS[this.getValue()] + "). They may be slowing the game down.");
        }
    }
}
