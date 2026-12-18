//#if MC >= 1.3
package net.minecraft.src;

//#if MC < 1.5 || MC >= 1.8
/**
 * GuiMerchant for KirModuleAutoTrader.GuiKirMerchant, made in place of an open one (original). From 1.8 the screen
 * takes its title from the villager itself.
 */
public class KirGuiMerchantBase extends GuiMerchant
{
    public KirGuiMerchantBase(InventoryPlayer inventory, IMerchant merchant, World world, GuiMerchant original)
    {
        super(inventory, merchant, world);
    }
}
//#else
import java.lang.reflect.Field;

/**
 * GuiMerchant for KirModuleAutoTrader.GuiKirMerchant, made in place of an open one (original), with its title (the
 * villager's name, from 1.5; field_147040_A in 1.7's MCP).
 */
public class KirGuiMerchantBase extends GuiMerchant
{
//#if MC < 1.7
    private static final Field fieldTitle = KirExtrasUtil.findField(GuiMerchant.class, "field_94082_v");
//#else
    private static final Field fieldTitle = KirExtrasUtil.findField(GuiMerchant.class, "field_147040_A");
//#endif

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
//#endif
//#endif
