package net.minecraft.src;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * Item Magnet Ignore's screen (KirModuleItemMagnetIgnore), opened by the "+" of its dropdown: every item of the game with
 * a search box, scrollable with the wheel or the arrow keys. Clicking an item puts it on the list or takes it off.
 */
public class GuiKirMagnetIgnore extends GuiScreen
{
    private static final int DONE_ID = 0;
    private static final int CLEAR_ID = 1;

    private static final int TOP = 58;
    private static final int CELL = 20;
    private static final int MAX_COLUMNS = 20;

    private final GuiScreen parentScreen;

    /** Every item's key (Integer), by ID, and its name in lower case, to search. */
    private final List items = new ArrayList();
    private final List names = new ArrayList();

    /** The keys the search leaves. */
    private final List found = new ArrayList();
    private GuiTextField searchField;
    private String searchText = "";
    private int columns;
    private int rows;
    private int left;

    /** The first row shown. */
    private int scroll = 0;

    public GuiKirMagnetIgnore(GuiScreen parentScreen)
    {
        this.parentScreen = parentScreen;
        this.listItems();
    }

    private void listItems()
    {
        HashSet var1 = new HashSet();
        // Alpha names no item: there every item is listed, by its ID.
        boolean var9 = KirModuleItemMagnetIgnore.nameOf(4 << 16).length() > 0;

        for (int var2 = 1; var2 < KirCompat.ITEM_IDS; ++var2)
        {
            Item var3 = KirCompat.item(var2);

            if (var3 == null || var2 < 256 && KirCompat.block(var2) == null || !KirExtrasCompat.inCreativeInventory(var3))
            {
                continue;
            }

            ArrayList var4 = new ArrayList();

            try
            {
                if (KirExtrasCompat.hasSubtypes(var3))
                {
                    KirExtrasCompat.subItems(var3, var2, var4);
                }
            }
            catch (RuntimeException var8)
            {
                // An item from another mod that can't list its kinds: just the item.
                var4.clear();
            }

            if (var4.isEmpty())
            {
                var4.add(KirCompat.stack(var2, 1, 0));
            }

            for (int var5 = 0; var5 < var4.size(); ++var5)
            {
                Integer var6 = Integer.valueOf(KirModuleItemMagnetIgnore.keyOf((ItemStack)var4.get(var5)));
                String var7 = KirModuleItemMagnetIgnore.nameOf(var6.intValue());

                // Without a name, or with an untranslated one ("tile.foo.name"): technical blocks and damages that mean nothing.
                if ((var7.length() > 0 || !var9) && !var7.endsWith(".name") && var1.add(var6))
                {
                    this.items.add(var6);
                    this.names.add(KirModuleItemMagnetIgnore.titleOf(var6.intValue()).toLowerCase());
                }
            }
        }
    }

    public void initGui()
    {
        Keyboard.enableRepeatEvents(true);
        KirCompat.buttons(this).clear();
        KirCompat.buttons(this).add(new GuiButton(CLEAR_ID, this.width / 2 - 102, this.height - 25, 100, 20, "Clear List"));
        KirCompat.buttons(this).add(new GuiButton(DONE_ID, this.width / 2 + 2, this.height - 25, 100, 20, "Done"));
        this.searchField = KirCompat.newTextField(this.mc.fontRenderer, this.width / 2 - 100, 22, 200, 16);
        KirCompat.setMaxLength(this.searchField, 48);
        this.searchField.setText(this.searchText);
        this.searchField.setFocused(true);
        this.columns = Math.max(1, Math.min(MAX_COLUMNS, (this.width - 20) / CELL));
        this.rows = Math.max(1, (this.height - 32 - TOP) / CELL);
        this.left = (this.width - this.columns * CELL) / 2;
        this.search();
    }

    private void search()
    {
        String var1 = this.searchText.trim().toLowerCase();
        this.found.clear();

        for (int var2 = 0; var2 < this.items.size(); ++var2)
        {
            if (((String)this.names.get(var2)).indexOf(var1) >= 0)
            {
                this.found.add(this.items.get(var2));
            }
        }

        this.scrollBy(0);
    }

    private int getMaxScroll()
    {
        return Math.max(0, (this.found.size() + this.columns - 1) / this.columns - this.rows);
    }

    private void scrollBy(int amount)
    {
        this.scroll = Math.max(0, Math.min(this.getMaxScroll(), this.scroll + amount));
    }

    public void updateScreen()
    {
        this.searchField.updateCursorCounter();
    }

    public void onGuiClosed()
    {
        Keyboard.enableRepeatEvents(false);
    }

//#if MC < 1.8
    protected void actionPerformed(GuiButton par1GuiButton)
//#else
    protected void actionPerformed(GuiButton par1GuiButton) throws java.io.IOException
//#endif
    {
        if (par1GuiButton.id == DONE_ID)
        {
            this.mc.displayGuiScreen(this.parentScreen);
        }
        else if (par1GuiButton.id == CLEAR_ID)
        {
            mod_KirmodExtras.ITEM_MAGNET_IGNORE.clear();
        }
    }

//#if MC < 1.8
    public void handleMouseInput()
//#else
    public void handleMouseInput() throws java.io.IOException
//#endif
    {
        super.handleMouseInput();
        int var1 = Mouse.getEventDWheel();

        if (var1 != 0)
        {
            this.scrollBy(var1 > 0 ? -1 : 1);
        }
    }

//#if MC < 1.8
    protected void keyTyped(char par1, int par2)
//#else
    protected void keyTyped(char par1, int par2) throws java.io.IOException
//#endif
    {
        if (par2 == Keyboard.KEY_ESCAPE)
        {
            this.mc.displayGuiScreen(this.parentScreen);
        }
        else if (par2 == Keyboard.KEY_UP)
        {
            this.scrollBy(-1);
        }
        else if (par2 == Keyboard.KEY_DOWN)
        {
            this.scrollBy(1);
        }
        else
        {
            // Typing anywhere searches.
            this.searchField.setFocused(true);
            this.searchField.textboxKeyTyped(par1, par2);

            if (!this.searchField.getText().equals(this.searchText))
            {
                this.searchText = this.searchField.getText();
                this.scroll = 0;
                this.search();
            }
        }
    }

    /** The place in found of the item under the mouse, or -1. */
    private int itemAt(int mouseX, int mouseY)
    {
        if (mouseX < this.left || mouseY < TOP || mouseX >= this.left + this.columns * CELL || mouseY >= TOP + this.rows * CELL)
        {
            return -1;
        }

        int var3 = (this.scroll + (mouseY - TOP) / CELL) * this.columns + (mouseX - this.left) / CELL;
        return var3 < this.found.size() ? var3 : -1;
    }

//#if MC < 1.8
    protected void mouseClicked(int par1, int par2, int par3)
//#else
    protected void mouseClicked(int par1, int par2, int par3) throws java.io.IOException
//#endif
    {
        int var4 = par3 == 0 ? this.itemAt(par1, par2) : -1;

        if (var4 >= 0)
        {
            KirCompat.playUiSound(this.mc, "random.click", 1.0F, 1.0F);
            mod_KirmodExtras.ITEM_MAGNET_IGNORE.toggle(((Integer)this.found.get(var4)).intValue());
            return;
        }

        this.searchField.mouseClicked(par1, par2, par3);
        super.mouseClicked(par1, par2, par3);
    }

    public void drawScreen(int par1, int par2, float par3)
    {
        this.drawDefaultBackground();
        this.drawCenteredString(this.mc.fontRenderer, "Items Item Magnet Ignores", this.width / 2, 8, 0xFFFFFF);
        this.searchField.drawTextBox();
        int var4 = this.itemAt(par1, par2);
        String var5 = this.found.isEmpty() ? "\u00a77No items found" : "\u00a77Type to search, click items to ignore them";

        if (var4 >= 0)
        {
            int var6 = ((Integer)this.found.get(var4)).intValue();
            var5 = "\u00a7e" + KirModuleItemMagnetIgnore.titleOf(var6) + (mod_KirmodExtras.ITEM_MAGNET_IGNORE.isIgnored(var6) ? " \u00a7aIgnored" : " \u00a77Pulled");
        }

        this.drawCenteredString(this.mc.fontRenderer, var5, this.width / 2, 44, 0xFFFFFF);
        int var12 = this.scroll * this.columns;

        for (int var7 = var12; var7 < this.found.size() && var7 < var12 + this.rows * this.columns; ++var7)
        {
            int var8 = ((Integer)this.found.get(var7)).intValue();
            int var9 = this.left + (var7 - var12) % this.columns * CELL + 2;
            int var10 = TOP + (var7 - var12) / this.columns * CELL + 2;
            int var11 = KirModuleItemMagnetIgnore.TILE;

            // As in the dropdown: Kirmod's accent around the ones on the list, white around the one pointed at.
            if (var7 == var4 || mod_KirmodExtras.ITEM_MAGNET_IGNORE.isIgnored(var8))
            {
                KirCompat.drawRect(var9 - 1, var10 - 1, var9 + var11 + 1, var10 + var11 + 1, var7 == var4 ? 0xFFFFFFFF : 0xFF94E4D3);
            }

            KirCompat.drawRect(var9, var10, var9 + var11, var10 + var11, mod_KirmodExtras.ITEM_MAGNET_IGNORE.isIgnored(var8) ? 0xFF2F5F56 : 0xFF202020);
            KirModuleItemMagnetIgnore.drawItem(this.mc, var8, var9, var10);
        }

        if (this.getMaxScroll() > 0)
        {
            int var13 = this.left + this.columns * CELL + 2;
            int var14 = this.rows * CELL;
            int var15 = Math.max(8, var14 * this.rows / (this.rows + this.getMaxScroll()));
            int var16 = TOP + (var14 - var15) * this.scroll / this.getMaxScroll();
            KirCompat.drawRect(var13, TOP, var13 + 3, TOP + var14, 0x80000000);
            KirCompat.drawRect(var13, var16, var13 + 3, var16 + var15, 0xFF94E4D3);
        }

        super.drawScreen(par1, par2, par3);
    }
}
