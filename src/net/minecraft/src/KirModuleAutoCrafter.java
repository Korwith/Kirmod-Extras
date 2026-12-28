//#if MC >= b1.0
package net.minecraft.src;

import org.lwjgl.input.Keyboard;

/**
 * Auto Crafter: Ctrl-clicking a recipe in the recipe book crafts everything the player carries into it, such as an
 * inventory of sugar canes into paper to trade. The Auto Craft key does the last such recipe again. The recipe
 * book's screens run it (KirAutoCrafter, from KirRecipeBookGui).
 */
public class KirModuleAutoCrafter extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public static final KeyBinding KEY = KirCompat.newKeyBinding("Auto Craft", Keyboard.KEY_C);

    public KirModuleAutoCrafter()
    {
        super("autoCrafter", "Auto Crafter", "Auto Crafter", 1, "autocrafter");
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_RECIPE_BOOK;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Crafts your whole inventory into one item, such as all your sugar canes into paper.",
            describeValue("Off", "a recipe only fills the grid."),
            describeValue("On", "Ctrl-click a recipe in the recipe book to craft it until you run out of ingredients or room. In the inventory or the crafting table, the Auto Craft key (C, see Controls) crafts the last one again, also with the book closed."),
            note("Needs the Recipe Book on. Enchanted and renamed items are never used up. Works on servers: it only clicks for you.")
        };
    }

    boolean isOn()
    {
        return this.isEnabled() && this.getValue() == 1;
    }
}
//#endif
