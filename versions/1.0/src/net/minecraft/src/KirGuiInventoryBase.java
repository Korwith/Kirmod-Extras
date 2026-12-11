package net.minecraft.src;

/**
 * GuiInventory (Minecraft 1.0 copy) for GuiKirRecipeInventory: the recipe book's screen reaches GuiContainer's position and size
 * and its two layers through these, named the same on every version (drawGuiContainerForegroundLayer takes no arguments before 1.4; guiLeft and guiTop are field_40216_e and field_40215_f in 1.0's MCP).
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

    protected void drawVanillaBackground(float partialTicks, int mouseX, int mouseY)
    {
        super.drawGuiContainerBackgroundLayer(partialTicks, mouseX, mouseY);
    }

    public int getGuiLeft()
    {
        return this.field_40216_e;
    }

    public void setGuiLeft(int left)
    {
        this.field_40216_e = left;
    }

    public int getGuiTop()
    {
        return this.field_40215_f;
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
