package net.minecraft.src;

/**
 * Freecam Block Selection (copy for Alpha): unavailable, as Alpha has no Freecam. Kept so its key stays in Kirmod.cfg, and so it is listed
 * (grayed out, with the reason) while Kirmod's Show Unsupported Features is on, like the other unavailable modules.
 */
public class KirModuleFreecamSelect extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleFreecamSelect()
    {
        super("freecamSelect", "Freecam Block Selection", "Freecam Select", 0, "freecamselect", "fcselect");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no Freecam (it always draws the world from the player), so this is off.");
    }

    public String getCategory()
    {
        return KirModuleIsometric.CATEGORY_CAMERA;
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Lets you break, place and use blocks with the Freecam camera's crosshair."
        };
    }

    public boolean isOn()
    {
        return false;
    }
}
