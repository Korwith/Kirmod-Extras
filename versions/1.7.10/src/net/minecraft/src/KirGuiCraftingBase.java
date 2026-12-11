package net.minecraft.src;

/**
 * GuiCrafting (Minecraft 1.7.10 copy) for GuiKirRecipeCrafting: the recipe book's screen reaches GuiContainer's position and size
 * and its two layers through these, named the same on every version (drawGuiContainerForegroundLayer takes the mouse position from 1.4; guiLeft, guiTop, xSize and ySize are field_147003_i, field_147009_r, field_146999_f and field_147000_g, and the background and foreground layers func_146976_a and func_146979_b, in 1.7's MCP).
 */
public class KirGuiCraftingBase extends GuiCrafting
{
    /** The mouse position vanilla gave the foreground layer, for drawForegroundLayer. */
    private int foregroundMouseX;
    private int foregroundMouseY;

    public KirGuiCraftingBase(InventoryPlayer inventory, World world, int x, int y, int z)
    {
        super(inventory, world, x, y, z);
    }

    protected void func_146976_a(float partialTicks, int mouseX, int mouseY)
    {
        this.drawBackgroundLayer(partialTicks, mouseX, mouseY);
    }

    protected void func_146979_b(int mouseX, int mouseY)
    {
        this.foregroundMouseX = mouseX;
        this.foregroundMouseY = mouseY;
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
        super.func_146979_b(this.foregroundMouseX, this.foregroundMouseY);
    }

    protected void drawVanillaBackground(float partialTicks, int mouseX, int mouseY)
    {
        super.func_146976_a(partialTicks, mouseX, mouseY);
    }

    public int getGuiLeft()
    {
        return this.field_147003_i;
    }

    public void setGuiLeft(int left)
    {
        this.field_147003_i = left;
    }

    public int getGuiTop()
    {
        return this.field_147009_r;
    }

    public int getXSize()
    {
        return this.field_146999_f;
    }

    public int getYSize()
    {
        return this.field_147000_g;
    }
}
