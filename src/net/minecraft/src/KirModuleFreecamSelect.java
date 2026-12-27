//#if MC >= b1.0
package net.minecraft.src;

/**
 * Freecam Block Selection: "On" lets Freecam's camera point at blocks, so they can be broken, placed and used while the
 * player stays where they are. Only blocks the player could reach from there, unless Freecam Reach is on. See KirFreecam.
 */
public class KirModuleFreecamSelect extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleFreecamSelect()
    {
        super("freecamSelect", "Freecam Block Selection", "Freecam Select", 0, "freecamselect", "fcselect");
    }

    public String getCategory()
    {
        return KirModuleIsometric.CATEGORY_CAMERA;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Lets you break, place and use blocks with the Freecam camera's crosshair.",
            describeValue("Off", "the camera only looks."),
            describeValue("On", "the block the camera points at is selected, if you could reach it from where your body stands."),
            note("Freecam Reach selects blocks near the camera too, however far away it is."),
            note("Blocks you place face as your body looks, and buckets are still used from your body. Mobs can't be hit from the camera.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
        return KirFreecam.isAvailable();
    }

    public boolean isOn()
    {
        return this.isEnabled() && this.getValue() == 1;
    }
}
//#endif
