//#if MC >= b1.0
package net.minecraft.src;

import net.minecraft.client.Minecraft;
import org.lwjgl.input.Mouse;

/**
 * The inventory with the recipe book (2 x 2 recipes). Swapped in for GuiInventory by KirModuleRecipeBook. Extends the
 * version's KirGuiInventoryBase, which names GuiContainer's fields and layer methods the same on every version.
 */
public class GuiKirRecipeInventory extends KirGuiInventoryBase implements KirRecipeBookHost
{
    private final KirRecipeBookGui book = new KirRecipeBookGui(this, 2);

    public GuiKirRecipeInventory(EntityPlayer player)
    {
        super(player);
    }

    public void initGui()
    {
        super.initGui();

        if (this.mc.currentScreen == this || this.mc.currentScreen == null)
        {
            this.book.initGui();
        }
    }

    protected void drawBackgroundLayer(float partialTicks, int mouseX, int mouseY)
    {
        this.drawVanillaBackground(partialTicks, mouseX, mouseY);
        int var4 = this.getGuiLeft();
        int var5 = this.getGuiTop();
        // Kirmod's Dark Theme: coat inventory.png like the book, but not the player model in its black box.
        // coatPanel only makes up what Kirmod hasn't already darkened inventory.png by, which it reads from the bound
        // texture: vanilla's background leaves the player's skin bound (it draws the model last), so bind
        // inventory.png again first, or the already-dark panel is coated a second time and comes out darker
        // than the tint.
        KirCompat.bindTexture(this.mc, "/gui/inventory.png");
        KirTheme.coatPanel(var4, var5, var4 + this.getXSize(), var5 + this.getYSize(), var4 + 26, var5 + 8, var4 + 78, var5 + 78);
        this.book.drawBackground(mouseX, mouseY);
    }

    protected void drawForegroundLayer()
    {
        this.mc.fontRenderer.drawString(KirCompat.translate("container.crafting"), 86, 16, KirTheme.text(4210752));
    }

    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        boolean var4 = this.book.coversScreen() && KirRecipeBookGui.inside(mouseX, mouseY, (this.width - KirRecipeBookGui.WIDTH) / 2 - 30, (this.height - KirRecipeBookGui.HEIGHT) / 2, KirRecipeBookGui.WIDTH + 30, KirRecipeBookGui.HEIGHT);
        super.drawScreen(var4 ? -1000 : mouseX, var4 ? -1000 : mouseY, partialTicks);
        this.book.drawForeground(mouseX, mouseY);
    }

//#if MC < 1.8
    protected void mouseClicked(int mouseX, int mouseY, int button)
//#else
    protected void mouseClicked(int mouseX, int mouseY, int button) throws java.io.IOException
//#endif
    {
        if (!this.book.mouseClicked(mouseX, mouseY, button))
        {
            super.mouseClicked(mouseX, mouseY, button);
        }
    }

//#if MC < 1.8
    protected void keyTyped(char c, int key)
//#else
    protected void keyTyped(char c, int key) throws java.io.IOException
//#endif
    {
        if (!this.book.keyTyped(c, key))
        {
            super.keyTyped(c, key);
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
            this.book.mouseWheel(Mouse.getEventX() * this.width / this.mc.displayWidth, this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1, var1);
        }
    }

    public void updateScreen()
    {
        super.updateScreen();
        this.book.updateScreen();
    }

    public void onGuiClosed()
    {
        super.onGuiClosed();
        this.book.onGuiClosed();
    }

    public KirRecipeBookGui getBook() { return this.book; }
    public Minecraft getMinecraft() { return this.mc; }
    public GuiContainer getScreen() { return this; }
    public int getBookButtonX() { return 95; }
    public int getBookButtonY() { return 62; }
}
//#endif
