package net.minecraft.src;

/**
 * Use Whole Inventory: when the stack Area Planting plants from runs out, the next stack of the same seeds in the
 * inventory takes its place in the hand, until the square is full or none are left (see KirModuleAreaUse.refill).
 */
public class KirModuleAreaInventory extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleAreaInventory()
    {
        super("areaInventory", "Use Whole Inventory", "Whole Inventory", 0, "areainventory");
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_FARMING;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Lets Area Planting use every stack of the same seeds you carry, so big squares don't stop after 64.",
            describeValue("Off", "plants from the stack in your hand only."),
            describeValue("On", "when that stack runs out, the next one in your inventory moves into your hand and planting goes on. Holding another item stops it."),
            note("Works in singleplayer and on a LAN world you host.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isOn()
    {
        return this.isEnabled() && this.getValue() == 1;
    }
}
