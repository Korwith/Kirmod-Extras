package net.minecraft.src;

import java.lang.reflect.Field;

/**
 * GuiMerchant (Minecraft 1.7.10 copy) for KirModuleAutoTrader.GuiKirMerchant, made in place of an open one (original),
 * with its title (the villager's name, from 1.5; field_147040_A in 1.7's MCP).
 */
public class KirGuiMerchantBase extends GuiMerchant
{
    private static final Field fieldTitle = KirExtrasUtil.findField(GuiMerchant.class, "field_147040_A");

    public KirGuiMerchantBase(InventoryPlayer inventory, IMerchant merchant, World world, GuiMerchant original)
    {
        super(inventory, merchant, world, title(original));
    }

    private static String title(GuiMerchant original)
    {
        try
        {
            return original != null && fieldTitle != null ? (String)fieldTitle.get(original) : null;
        }
        catch (IllegalAccessException var2)
        {
            return null;
        }
    }
}
