//#if MC >= b1.0
package net.minecraft.src;

import net.minecraft.client.Minecraft;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

/**
 * The crafting table with the recipe book (3 x 3 recipes). Swapped in for GuiCrafting by KirModuleRecipeBook. Extends
 * the version's KirGuiCraftingBase, which names GuiContainer's fields and layer methods the same on every version.
 */
public class GuiKirRecipeCrafting extends KirGuiCraftingBase implements KirRecipeBookHost
{
    private final KirRecipeBookGui book = new KirRecipeBookGui(this, 3);

    /** Takes over the open crafting table's container (and so its window id). */
    public GuiKirRecipeCrafting(EntityPlayer player, Container container)
    {
        super(player.inventory, player.worldObj, 0, 0, 0);
        KirExtrasCompat.setContainerOf(this, container);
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
        // GuiCrafting centres its texture itself; draw it at guiLeft so it moves with the book.
        // KirTheme.textureColor: Kirmod's Dark Theme darkens the texture like the book's panel. It reads the bound
        // texture to allow for crafting.png being darkened by Kirmod already, so bind it first.
        KirCompat.bindTexture(this.mc, "/gui/crafting.png");
        KirTheme.textureColor();
        this.drawTexturedModalRect(this.getGuiLeft(), this.getGuiTop(), 0, 0, this.getXSize(), this.getYSize());
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.book.drawBackground(mouseX, mouseY);
    }

    protected void drawForegroundLayer()
    {
        this.mc.fontRenderer.drawString(KirCompat.translate("container.crafting"), 28, 6, KirTheme.text(4210752));
        this.mc.fontRenderer.drawString(KirCompat.translate("container.inventory"), 8, this.getYSize() - 96 + 2, KirTheme.text(4210752));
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
    public int getBookButtonX() { return 5; }
    public int getBookButtonY() { return 34; }
}
//#endif
