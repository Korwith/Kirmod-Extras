//#if MC >= b1.0
package net.minecraft.src;

/**
 * GuiCrafting for GuiKirRecipeCrafting: the recipe book's screen reaches GuiContainer's position and size and its two layers through these,
 * named the same on every version. drawGuiContainerForegroundLayer takes no arguments before 1.4 and the mouse
 * position from 1.4; guiLeft and guiTop are field_40216_e and field_40215_f in 1.0's MCP, and guiLeft, guiTop, xSize
 * and ySize are field_147003_i, field_147009_r, field_146999_f and field_147000_g, and the background and foreground
 * layers func_146976_a and func_146979_b, in 1.7's (1.8's MCP names them as before 1.7).
 *
 * Beta 1.7.3's GuiContainer has no guiLeft: it places everything at (width - xSize) / 2. So setGuiLeft keeps a shift,
 * and vanilla's drawing and clicks run with width made larger by twice that shift, which moves the screen by it. Its
 * background layer takes no mouse position (the last one drawScreen had is passed on), and its foreground layer no
 * arguments.
 */
public class KirGuiCraftingBase extends GuiCrafting
{
//#if MC < 1.0
    private int shift;
    private boolean widened;
    private int mouseX;
    private int mouseY;

//#elif MC >= 1.4
    /** The mouse position vanilla gave the foreground layer, for drawForegroundLayer. */
    private int foregroundMouseX;
    private int foregroundMouseY;

//#endif
    public KirGuiCraftingBase(InventoryPlayer inventory, World world, int x, int y, int z)
    {
//#if MC < 1.8
        super(inventory, world, x, y, z);
//#else
        super(inventory, world, new BlockPos(x, y, z));
//#endif
    }

//#if MC < 1.0
    /** Centred again, like guiLeft in the later versions' initGui. */
    public void initGui()
//#elif MC < 1.7 || MC >= 1.8
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY)
//#else
    protected void func_146976_a(float partialTicks, int mouseX, int mouseY)
//#endif
    {
//#if MC < 1.0
        this.widen(false);
        this.shift = 0;
        super.initGui();
    }

    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.widen(true);

        try
        {
            super.drawScreen(mouseX, mouseY, partialTicks);
        }
        finally
        {
            this.widen(false);
        }
    }

    protected void mouseClicked(int mouseX, int mouseY, int button)
    {
        this.widen(true);

        try
        {
            super.mouseClicked(mouseX, mouseY, button);
        }
        finally
        {
            this.widen(false);
        }
    }

    private void widen(boolean on)
    {
        if (on != this.widened)
        {
            this.width += on ? this.shift * 2 : -this.shift * 2;
            this.widened = on;
        }
    }

    /** The screen's real width, also while vanilla's code runs widened. */
    private int realWidth()
    {
        return this.widened ? this.width - this.shift * 2 : this.width;
    }

    protected void drawGuiContainerBackgroundLayer(float partialTicks)
    {
        this.drawBackgroundLayer(partialTicks, this.mouseX, this.mouseY);
//#else
        this.drawBackgroundLayer(partialTicks, mouseX, mouseY);
//#endif
    }

//#if MC < 1.4
    protected void drawGuiContainerForegroundLayer()
//#elif MC < 1.7 || MC >= 1.8
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY)
//#else
    protected void func_146979_b(int mouseX, int mouseY)
//#endif
    {
//#if MC >= 1.4
        this.foregroundMouseX = mouseX;
        this.foregroundMouseY = mouseY;
//#endif
        this.drawForegroundLayer();
    }

    /** The screen's background; vanilla's unless overridden. */
    protected void drawBackgroundLayer(float partialTicks, int mouseX, int mouseY)
    {
        this.drawVanillaBackground(partialTicks, mouseX, mouseY);
    }

    /** The screen's titles; vanilla's unless overridden. */
    protected void drawForegroundLayer()
    {
//#if MC < 1.4
        super.drawGuiContainerForegroundLayer();
//#elif MC < 1.7 || MC >= 1.8
        super.drawGuiContainerForegroundLayer(this.foregroundMouseX, this.foregroundMouseY);
//#else
        super.func_146979_b(this.foregroundMouseX, this.foregroundMouseY);
//#endif
    }

    /** Vanilla's background, at getGuiLeft (it is only drawn from drawScreen, while widened). */
    protected void drawVanillaBackground(float partialTicks, int mouseX, int mouseY)
    {
//#if MC < 1.0
        boolean var4 = this.widened;
        this.widen(true);

        try
        {
            super.drawGuiContainerBackgroundLayer(partialTicks);
        }
        finally
        {
            this.widen(var4);
        }
//#elif MC < 1.7 || MC >= 1.8
        super.drawGuiContainerBackgroundLayer(partialTicks, mouseX, mouseY);
//#else
        super.func_146976_a(partialTicks, mouseX, mouseY);
//#endif
    }

    public int getGuiLeft()
    {
//#if MC < 1.0
        return (this.realWidth() - this.xSize) / 2 + this.shift;
//#elif MC < 1.1
        return this.field_40216_e;
//#elif MC < 1.7 || MC >= 1.8
        return this.guiLeft;
//#else
        return this.field_147003_i;
//#endif
    }

    public void setGuiLeft(int left)
    {
//#if MC < 1.0
        boolean var2 = this.widened;
        this.widen(false);
        this.shift = left - (this.width - this.xSize) / 2;
        this.widen(var2);
//#elif MC < 1.1
        this.field_40216_e = left;
//#elif MC < 1.7 || MC >= 1.8
        this.guiLeft = left;
//#else
        this.field_147003_i = left;
//#endif
    }

    public int getGuiTop()
    {
//#if MC < 1.0
        return (this.height - this.ySize) / 2;
//#elif MC < 1.1
        return this.field_40215_f;
//#elif MC < 1.7 || MC >= 1.8
        return this.guiTop;
//#else
        return this.field_147009_r;
//#endif
    }

    public int getXSize()
    {
//#if MC < 1.7 || MC >= 1.8
        return this.xSize;
//#else
        return this.field_146999_f;
//#endif
    }

    public int getYSize()
    {
//#if MC < 1.7 || MC >= 1.8
        return this.ySize;
//#else
        return this.field_147000_g;
//#endif
    }
}
//#endif
