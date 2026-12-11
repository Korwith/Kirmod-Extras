package net.minecraft.src;

/**
 * GuiInventory (Minecraft 1.6.4 copy) for GuiKirRecipeInventory: the recipe book's screen reaches GuiContainer's position and size
 * and its two layers through these, named the same on every version (drawGuiContainerForegroundLayer takes the mouse position from 1.4).
 */
public class KirGuiInventoryBase extends GuiInventory
{
    public KirGuiInventoryBase(EntityPlayer player)
    {
        super(player);
    }

    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY)
    {
        this.drawBackgroundLayer(partialTicks, mouseX, mouseY);
    }

    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY)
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
        super.drawGuiContainerForegroundLayer(mouseX, mouseY);
    }

    protected void drawVanillaBackground(float partialTicks, int mouseX, int mouseY)
    {
        super.drawGuiContainerBackgroundLayer(partialTicks, mouseX, mouseY);
    }

    public int getGuiLeft()
    {
        return this.guiLeft;
    }

    public void setGuiLeft(int left)
    {
        this.guiLeft = left;
    }

    public int getGuiTop()
    {
        return this.guiTop;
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
