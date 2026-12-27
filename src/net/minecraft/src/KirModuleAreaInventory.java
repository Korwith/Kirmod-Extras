package net.minecraft.src;

/**
 * Use Whole Inventory: when the stack Area Planting or Area Bone Meal uses runs out, the next stack of the same item in the
 * inventory takes its place in the hand, until the square is done or none are left (see KirModuleAreaUse.refill).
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
            "Lets Area Planting use every stack of the same seeds you carry, and Area Bone Meal all your bone meal, so big squares don't stop after 64.",
            describeValue("Off", "only the stack in your hand is used."),
            describeValue("On", "when that stack runs out, the next one in your inventory moves into your hand and the square goes on. Holding another item stops it."),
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
