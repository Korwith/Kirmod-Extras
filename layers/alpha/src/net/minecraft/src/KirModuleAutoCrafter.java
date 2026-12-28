package net.minecraft.src;

import org.lwjgl.input.Keyboard;

/**
 * Auto Crafter (copy for Alpha): unavailable, as the Recipe Book it is part of. Kept so its key stays in Kirmod.cfg, and
 * so it is listed (grayed out, with the reason) while Kirmod's Show Unsupported Features is on. Its Auto Craft key is
 * never registered.
 */
public class KirModuleAutoCrafter extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public static final KeyBinding KEY = KirCompat.newKeyBinding("Auto Craft", Keyboard.KEY_C);

    public KirModuleAutoCrafter()
    {
        super("autoCrafter", "Auto Crafter", "Auto Crafter", 1, "autocrafter");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " can't have the Recipe Book, which this is part of, so this is off.");
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_RECIPE_BOOK;
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Crafts your whole inventory into one item, such as all your sugar canes into paper."
        };
    }
}
