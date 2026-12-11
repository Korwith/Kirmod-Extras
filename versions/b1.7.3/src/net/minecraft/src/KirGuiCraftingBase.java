package net.minecraft.src;

/**
 * GuiCrafting (Minecraft Beta 1.7.3 copy) for GuiKirRecipeCrafting: the recipe book's screen reaches GuiContainer's position and
 * size and its two layers through these, named the same on every version. Beta 1.7.3's GuiContainer has no guiLeft:
 * it places everything at (width - xSize) / 2. So setGuiLeft keeps a shift, and vanilla's drawing and clicks run with
 * width made larger by twice that shift, which moves the screen by it. Its background layer takes no mouse position
 * (the last one drawScreen had is passed on), and its foreground layer no arguments.
 */
public class KirGuiCraftingBase extends GuiCrafting
{
    private int shift;
    private boolean widened;
    private int mouseX;
    private int mouseY;

    public KirGuiCraftingBase(InventoryPlayer inventory, World world, int x, int y, int z)
    {
        super(inventory, world, x, y, z);
    }

    /** Centred again, like guiLeft in the later versions' initGui. */
    public void initGui()
    {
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
    }

    protected void drawGuiContainerForegroundLayer()
    {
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
        super.drawGuiContainerForegroundLayer();
    }

    /** Vanilla's background, at getGuiLeft (it is only drawn from drawScreen, while widened). */
    protected void drawVanillaBackground(float partialTicks, int mouseX, int mouseY)
    {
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
    }

    public int getGuiLeft()
    {
        return (this.realWidth() - this.xSize) / 2 + this.shift;
    }

    public void setGuiLeft(int left)
    {
        boolean var2 = this.widened;
        this.widen(false);
        this.shift = left - (this.width - this.xSize) / 2;
        this.widen(var2);
    }

    public int getGuiTop()
    {
        return (this.height - this.ySize) / 2;
    }

    public int getXSize()
    {
        return this.xSize;
    }

    public int getYSize()
    {
        return this.ySize;
    }
}
