package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Item Counter: "On" shows how many items lie on the ground (KirItemCount) in the top left corner of the HUD, in red
 * while there are more than Item Warning (KirModuleItemWarning) warns about.
 */
public class KirModuleItemCounter extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleItemCounter()
    {
        super("itemCounter", "Item Counter", "Item Counter", 0, "itemcounter", "itemcount");
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_DROPPED_ITEMS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Shows how many items are on the ground, to see whether they are what slows the game down.",
            describeValue("On", "the number is in the top left corner, red while it is over Item Warning's."),
            note("A stack counts as one, whether it is 1 item or 64. In singleplayer and on a LAN world you host every loaded item counts, in all dimensions; on other servers only the ones near you. Hidden while F3 is open.")
        };
    }

    public void update(Minecraft mc)
    {
        if (this.getValue() == 1)
        {
            KirWorldHook.installAll(mc);
        }
    }

    public void onServerWorldTick(World world)
    {
        if (this.getValue() == 1)
        {
            KirItemCount.tick(world);
        }
    }

    public boolean drawsHud()
    {
        return this.getValue() == 1;
    }

    public void drawHud(Minecraft mc, int width, int height, float partialTicks)
    {
        if (mc.theWorld != null && !KirCompat.showDebugInfo(mc))
        {
            int var5 = KirItemCount.get(mc);
            mc.fontRenderer.drawStringWithShadow("Items: " + var5, 2, 2, mod_KirmodExtras.ITEM_WARNING.isOver(var5) ? 0xFF5555 : 0xFFFFFF);
        }
    }
}
