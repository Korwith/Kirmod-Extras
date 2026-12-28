//#if MC >= b1.0
package net.minecraft.src;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * The recipe book panel, as in later versions: a green book button in the inventory / crafting table opens a
 * panel left of it with category tabs, a search box, a switch between all recipes and craftable ones only,
 * 5 x 4 recipe buttons (red = missing ingredients) and pages. Clicking a recipe puts its ingredients into the
 * grid (shift-click: as many as possible); a recipe you can't make is shown as a ghost in the grid.
 * Ctrl-click crafts everything into it (Auto Crafter, KirAutoCrafter).
 */
public class KirRecipeBookGui
{
    static final int WIDTH = 147;
    static final int HEIGHT = 166;
    static final int COLUMNS = 5;
    static final int ROWS = 4;
    static final int CELL = 25;

    private static final String[] TAB_NAMES = new String[] {"All Recipes", "Tools & Combat", "Building Blocks", "Food & Miscellaneous", "Redstone"};

    private static final int PANEL = 0xFFC6C6C6;
    private static final int BLACK = 0xFF000000;
    private static final int LIGHT = 0xFFFFFFFF;
    private static final int SHADOW = 0xFF555555;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int SLOT_DARK = 0xFF373737;

    /** Shared by both screens, like later versions remember the open tab and search. */
    private static int tab;
    private static int page;
    private static String searchText = "";

//#if MC < 1.8
    private static RenderItem itemRenderer = new RenderItem();
//#else
    /** 1.8's item renderer is the game's own (it needs the model manager). */
    private static RenderItem itemRenderer = KirCompat.itemRenderer();
//#endif
    private static int bookTexture = -1;

    private final KirRecipeBookHost host;
    private final int gridSize;
    private final KirAutoCrafter autoCrafter;
    private int baseLeft;
    private int bookX;
    private int bookY;
    private boolean wide;
    private GuiTextField search;

    private List shown = new ArrayList();
    private String shownKey;

    /** A recipe clicked without the ingredients, drawn faded in the grid until the grid changes. */
    private KirRecipe ghost;

    /** What the mouse is over this frame, for the tooltip drawn last. */
    private List tooltip;

    public KirRecipeBookGui(KirRecipeBookHost host, int gridSize)
    {
        this.host = host;
        this.gridSize = gridSize;
        this.autoCrafter = new KirAutoCrafter(host, gridSize);
    }

    static boolean isOpen()
    {
        return "true".equals(mod_Kirmod.getSetting("recipeBook.open", "false"));
    }

    private static void setOpen(boolean open)
    {
        mod_Kirmod.setSetting("recipeBook.open", String.valueOf(open));
    }

    static boolean isCraftableOnly()
    {
        return mod_KirmodExtras.RECIPE_BOOK_FILTER.getValue() == 1;
    }

    /** Called after the screen's own initGui: moves the screen right when the book is open. */
    public void initGui()
    {
        this.baseLeft = this.host.getGuiLeft();
        Keyboard.enableRepeatEvents(true);
        this.layout();
    }

    public void onGuiClosed()
    {
        Keyboard.enableRepeatEvents(false);
    }

    private void layout()
    {
        GuiContainer var1 = this.host.getScreen();
        this.wide = var1.width >= 379;
        boolean var2 = isOpen();

        if (var2 && this.wide)
        {
            this.host.setGuiLeft(177 + (var1.width - this.host.getXSize() - 200) / 2);
            this.bookX = (var1.width - WIDTH) / 2 - 86;
        }
        else
        {
            this.host.setGuiLeft(this.baseLeft);
            this.bookX = (var1.width - WIDTH) / 2;
        }

        this.bookY = (var1.height - HEIGHT) / 2;
        boolean var3 = this.search != null && this.search.isFocused();
//#if MC < 1.8
        this.search = new GuiTextField(this.host.getMinecraft().fontRenderer, this.bookX + 25, this.bookY + 14, 80, 12);
//#else
        this.search = new GuiTextField(0, this.host.getMinecraft().fontRenderer, this.bookX + 25, this.bookY + 14, 80, 12);
//#endif
        KirCompat.setMaxLength(this.search, 50);
        this.search.setText(searchText);
        this.search.setFocused(var3);
    }

    /** True while the book is open in a window too narrow for both: it then covers the inventory. */
    public boolean coversScreen()
    {
        return isOpen() && !this.wide;
    }

    public void updateScreen()
    {
        if (this.search != null)
        {
            this.search.updateCursorCounter();
        }

        this.autoCrafter.tick();
    }

    // ------------------------------------------------------------------ drawing

    /** Drawn with the screen's background, so slots, the held stack and tooltips go over it. */
    public void drawBackground(int mouseX, int mouseY)
    {
        fullBright(this.host.getMinecraft());
        this.tooltip = null;
        this.drawBookButton(mouseX, mouseY);

        if (isOpen() && this.wide)
        {
            this.drawBook(mouseX, mouseY);
        }
    }

    /** Drawn after the screen: the narrow-window book, the ghost recipe and the book's tooltips. */
    public void drawForeground(int mouseX, int mouseY)
    {
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        RenderHelper.disableStandardItemLighting();
        fullBright(this.host.getMinecraft());

        if (this.coversScreen())
        {
            this.tooltip = null;
            this.drawBook(mouseX, mouseY);
            this.drawBookButton(mouseX, mouseY);
        }

        this.drawGhost();
        this.drawAutoCrafterMessage();

        if (this.tooltip != null && this.host.getMinecraft().thePlayer.inventory.getItemStack() == null)
        {
            this.drawTooltip(this.tooltip, mouseX, mouseY);
        }

        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** What Auto Crafter is doing or did, centred above the screen. */
    private void drawAutoCrafterMessage()
    {
        String var1 = this.autoCrafter.getMessage();

        if (var1 != null)
        {
            FontRenderer var2 = this.host.getMinecraft().fontRenderer;
            var2.drawStringWithShadow(var1, this.host.getGuiLeft() + (this.host.getXSize() - var2.getStringWidth(var1)) / 2, this.host.getGuiTop() - 12, 0xFFFF55);
        }
    }

    private void drawBookButton(int mouseX, int mouseY)
    {
        int var3 = this.host.getGuiLeft() + this.host.getBookButtonX();
        int var4 = this.host.getGuiTop() + this.host.getBookButtonY();
        boolean var5 = inside(mouseX, mouseY, var3, var4, 20, 18);
        drawRaised(var3, var4, 20, 18, var5 ? 0xFFDADAE8 : PANEL);
        this.drawBookIcon(var3 + 2, var4 + 1);

        if (var5)
        {
            this.tooltip = list(isOpen() ? "Hide Recipes" : "Show Recipes");
        }
    }

    private void drawBookIcon(int x, int y)
    {
        Minecraft var3 = this.host.getMinecraft();

        if (bookTexture < 0)
        {
            try
            {
                java.io.InputStream var4 = KirRecipeBookGui.class.getResourceAsStream("/kirrecipebook/book.png");
                bookTexture = KirCompat.newTexture(var3, javax.imageio.ImageIO.read(var4));
                var4.close();
            }
            catch (Exception var5)
            {
                bookTexture = 0;
            }
        }

        if (bookTexture > 0)
        {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            KirCompat.bindTexture(var3, bookTexture);
            Tessellator var6 = Tessellator.instance;
            var6.startDrawingQuads();
            var6.addVertexWithUV((double)x, (double)(y + 16), 0.0D, 0.0D, 1.0D);
            var6.addVertexWithUV((double)(x + 16), (double)(y + 16), 0.0D, 1.0D, 1.0D);
            var6.addVertexWithUV((double)(x + 16), (double)y, 0.0D, 1.0D, 0.0D);
            var6.addVertexWithUV((double)x, (double)y, 0.0D, 0.0D, 0.0D);
            var6.draw();
            GL11.glDisable(GL11.GL_BLEND);
        }
        else
        {
            this.drawItem(KirCompat.stack(340, 1, 0), x, y, false);
        }
    }

    private void drawBook(int mouseX, int mouseY)
    {
        Minecraft var3 = this.host.getMinecraft();
        FontRenderer var4 = var3.fontRenderer;
        this.refreshShown();
        int var5 = this.bookX;
        int var6 = this.bookY;

        // Tabs: the others behind the panel, the selected one in front, joined to it.
        for (int var7 = 0; var7 < TAB_NAMES.length; ++var7)
        {
            if (var7 != tab)
            {
                this.drawTab(var7, mouseX, mouseY);
            }
        }

        drawRaised(var5, var6, WIDTH, HEIGHT, PANEL);
        this.drawTab(tab, mouseX, mouseY);

        // Search box with a magnifier in front of it.
        drawMagnifier(var5 + 10, var6 + 15);
        this.search.drawTextBox();

        if (this.search.getText().length() == 0 && !this.search.isFocused())
        {
            var4.drawString("Search...", var5 + 29, var6 + 16, KirTheme.text(0xFF808080));
        }

        // The craftable switch: crafting table with a red x = showing all, green = craftable only.
        int var8 = var5 + 110;
        int var9 = var6 + 11;
        boolean var10 = inside(mouseX, mouseY, var8, var9, 28, 18);
        boolean var11 = isCraftableOnly();
        drawRaised(var8, var9, 28, 18, var11 ? (var10 ? 0xFF8CC872 : 0xFF6FAE52) : (var10 ? 0xFFDADAE8 : PANEL));

        if (!var11)
        {
            drawCross(var8 + 3, var9 + 6, 0xFFD02020);
        }
        else
        {
            drawCheck(var8 + 2, var9 + 6, 0xFF1E6E14);
        }

        this.drawItem(KirCompat.stack(58, 1, 0), var8 + 10, var9 + 1, false);

        if (var10)
        {
            this.tooltip = list(var11 ? "Showing Craftable" : "Showing All", "§7Click to show " + (var11 ? "all recipes" : "only what you can craft now"));
        }

        // Recipe buttons.
        int var12 = Math.max(1, (this.shown.size() + COLUMNS * ROWS - 1) / (COLUMNS * ROWS));
        page = Math.max(0, Math.min(page, var12 - 1));
        int var13 = page * COLUMNS * ROWS;

        for (int var14 = 0; var14 < COLUMNS * ROWS && var13 + var14 < this.shown.size(); ++var14)
        {
            KirRecipe var15 = (KirRecipe)this.shown.get(var13 + var14);
            int var16 = var5 + 11 + var14 % COLUMNS * CELL;
            int var17 = var6 + 31 + var14 / COLUMNS * CELL;
            boolean var18 = var15.craftable > 0;
            boolean var19 = inside(mouseX, mouseY, var16, var17, CELL, CELL);
            drawCell(var16, var17, var18);
            this.drawItem(var15.output, var16 + 4, var17 + 4, true);

            if (var19)
            {
                KirCompat.drawRect(var16 + 1, var17 + 1, var16 + CELL - 1, var17 + CELL - 1, 0x60FFFFFF);
                this.tooltip = this.recipeTooltip(var15);
            }
        }

        if (this.shown.isEmpty())
        {
            String var20 = var11 ? "Nothing craftable" : "No recipes found";
            var4.drawString(var20, var5 + (WIDTH - var4.getStringWidth(var20)) / 2, var6 + 76, KirTheme.text(0xFF555555));
        }

        // Pages.
        if (var12 > 1)
        {
            String var21 = page + 1 + "/" + var12;
            var4.drawStringWithShadow(var21, var5 + (WIDTH - var4.getStringWidth(var21)) / 2, var6 + 141, 0xFFFFFF);

            if (page > 0)
            {
                drawArrow(var5 + 38, var6 + 137, false, inside(mouseX, mouseY, var5 + 38, var6 + 137, 12, 17));
            }

            if (page < var12 - 1)
            {
                drawArrow(var5 + 97, var6 + 137, true, inside(mouseX, mouseY, var5 + 97, var6 + 137, 12, 17));
            }
        }
    }

    private int tabX(int index)
    {
        return this.bookX - (index == tab ? 30 : 27);
    }

    private int tabY(int index)
    {
        return this.bookY + 4 + index * 27;
    }

    private void drawTab(int index, int mouseX, int mouseY)
    {
        int var4 = this.tabX(index);
        int var5 = this.tabY(index);
        boolean var6 = index == tab;
        int var7 = var6 ? 33 : 28;
        boolean var8 = inside(mouseX, mouseY, var4, var5, var7, 25);
        drawRaised(var4, var5, var7, 25, var6 ? PANEL : (var8 ? 0xFFB4B4C0 : 0xFFA0A0A0));

        if (var6)
        {
            // Join it to the panel: no border between them.
            KirCompat.drawRect(this.bookX - 1, var5 + 2, this.bookX + 3, var5 + 23, KirTheme.surface(PANEL));
            KirCompat.drawRect(this.bookX - 1, var5 + 1, this.bookX + 2, var5 + 2, KirTheme.surface(LIGHT));
        }

        int var9 = var4 + 7;
        int var10 = var5 + 4;

        // Icons by id (their fields are renamed between versions): iron axe and gold sword, bricks, lava bucket and
        // apple, redstone, compass.
        switch (index)
        {
            case 1:
                this.drawItem(KirCompat.stack(258, 1, 0), var9 - 3, var10, false);
                this.drawItem(KirCompat.stack(283, 1, 0), var9 + 3, var10, false);
                break;

            case 2:
                this.drawItem(KirCompat.stack(45, 1, 0), var9, var10, false);
                break;

            case 3:
                this.drawItem(KirCompat.stack(327, 1, 0), var9 - 3, var10, false);
                this.drawItem(KirCompat.stack(260, 1, 0), var9 + 3, var10, false);
                break;

            case 4:
                this.drawItem(KirCompat.stack(331, 1, 0), var9, var10, false);
                break;

            default:
                this.drawItem(KirCompat.stack(345, 1, 0), var9, var10, false);
        }

        if (var8)
        {
            this.tooltip = list(TAB_NAMES[index]);
        }
    }

    private List recipeTooltip(KirRecipe recipe)
    {
        List var2 = list(recipe.getName() + (recipe.output.stackSize > 1 ? " §7x" + recipe.output.stackSize : ""));

        if (recipe.craftable > 0)
        {
            var2.add("§7Click: put it in the grid");
            var2.add("§7Shift-click: as many as possible");

            if (mod_KirmodExtras.AUTO_CRAFTER.isOn())
            {
                var2.add("§7Ctrl-click: craft everything into it");
            }
        }
        else
        {
            Minecraft var3 = this.host.getMinecraft();
            List var4 = KirRecipeBook.getMissing(var3.thePlayer, KirCompat.containerOf(this.host.getScreen()), recipe);

            for (int var5 = 0; var5 < var4.size() && var5 < 6; ++var5)
            {
                var2.add("§cMissing: " + var4.get(var5));
            }

            var2.add("§7Click: show it in the grid");
        }

        return var2;
    }

    /** Faded ingredients in the grid (red behind the ones you have none of) and the result. */
    private void drawGhost()
    {
        if (this.ghost == null)
        {
            return;
        }

        Container var1 = KirCompat.containerOf(this.host.getScreen());
        List var2 = KirRecipeBook.getGridSlots(var1);

        for (int var3 = 0; var3 < var2.size(); ++var3)
        {
            if (((Slot)var2.get(var3)).getHasStack())
            {
                this.ghost = null;
                return;
            }
        }

        if (!this.ghost.fits(this.gridSize))
        {
            this.ghost = null;
            return;
        }

        Minecraft var4 = this.host.getMinecraft();
        int var5 = this.host.getGuiLeft();
        int var6 = this.host.getGuiTop();
        int var7 = (int)(System.currentTimeMillis() / 1000L);

        for (int var8 = 0; var8 < this.ghost.ingredients.length; ++var8)
        {
            ItemStack[] var9 = this.ghost.ingredients[var8];

            if (var9 != null)
            {
                Slot var10 = (Slot)var2.get(this.ghost.gridIndex(var8, this.gridSize));
                int var11 = var5 + var10.xDisplayPosition;
                int var12 = var6 + var10.yDisplayPosition;

                if (KirRecipeBook.hasNone(var4.thePlayer, var1, var9))
                {
                    KirCompat.drawRect(var11, var12, var11 + 16, var12 + 16, 0x70FF2020);
                }

                this.drawItem(var9[var7 % var9.length], var11, var12, false);
                GL11.glDisable(GL11.GL_DEPTH_TEST);
                KirCompat.drawRect(var11, var12, var11 + 16, var12 + 16, 0x808B8B8B);
            }
        }

        Slot var13 = KirRecipeBook.getResultSlot(var1);

        if (var13 != null && !var13.getHasStack())
        {
            int var14 = var5 + var13.xDisplayPosition;
            int var15 = var6 + var13.yDisplayPosition;
            this.drawItem(this.ghost.output, var14, var15, true);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            KirCompat.drawRect(var14, var15, var14 + 16, var15 + 16, 0x808B8B8B);
        }
    }

    private void drawItem(ItemStack stack, int x, int y, boolean count)
    {
        Minecraft var5 = this.host.getMinecraft();
        ItemStack var6 = KirRecipe.forDisplay(stack);
        var6.stackSize = stack.stackSize;
        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        KirCompat.enableGuiItemLighting();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        KirCompat.setZLevel(itemRenderer, 100.0F);

        try
        {
            KirCompat.renderItemIntoGUI(itemRenderer, var5, var6, x, y);

            if (count)
            {
                KirCompat.renderItemOverlayIntoGUI(itemRenderer, var5, var6, x, y);
            }
        }
        catch (RuntimeException var8)
        {
            ;
        }

        KirCompat.setZLevel(itemRenderer, 0.0F);
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glPopMatrix();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void drawTooltip(List lines, int mouseX, int mouseY)
    {
        FontRenderer var4 = this.host.getMinecraft().fontRenderer;
        int var5 = 0;

        for (int var6 = 0; var6 < lines.size(); ++var6)
        {
            var5 = Math.max(var5, var4.getStringWidth((String)lines.get(var6)));
        }

        int var7 = 8 + (lines.size() - 1) * 10 + (lines.size() > 1 ? 2 : 0);
        int var8 = mouseX + 12;
        int var9 = mouseY - 12;
        GuiContainer var10 = this.host.getScreen();

        if (var8 + var5 + 4 > var10.width)
        {
            var8 = Math.max(4, mouseX - 16 - var5);
        }

        if (var9 + var7 + 4 > var10.height)
        {
            var9 = var10.height - var7 - 4;
        }

        var9 = Math.max(4, var9);
        GL11.glPushMatrix();
        GL11.glTranslatef(0.0F, 0.0F, 300.0F);
        int var11 = 0xF0100010;
        KirCompat.drawRect(var8 - 3, var9 - 4, var8 + var5 + 3, var9 - 3, var11);
        KirCompat.drawRect(var8 - 3, var9 + var7 + 3, var8 + var5 + 3, var9 + var7 + 4, var11);
        KirCompat.drawRect(var8 - 3, var9 - 3, var8 + var5 + 3, var9 + var7 + 3, var11);
        KirCompat.drawRect(var8 - 4, var9 - 3, var8 - 3, var9 + var7 + 3, var11);
        KirCompat.drawRect(var8 + var5 + 3, var9 - 3, var8 + var5 + 4, var9 + var7 + 3, var11);
        int var12 = 0x505000FF;
        int var13 = 0x5028007F;
        KirCompat.drawRect(var8 - 3, var9 - 3, var8 + var5 + 3, var9 - 2, var12);
        KirCompat.drawRect(var8 - 3, var9 + var7 + 2, var8 + var5 + 3, var9 + var7 + 3, var13);
        KirCompat.drawRect(var8 - 3, var9 - 2, var8 - 2, var9 + var7 + 2, var12);
        KirCompat.drawRect(var8 + var5 + 2, var9 - 2, var8 + var5 + 3, var9 + var7 + 2, var12);

        for (int var14 = 0; var14 < lines.size(); ++var14)
        {
            var4.drawStringWithShadow((String)lines.get(var14), var8, var9, -1);
            var9 += var14 == 0 ? 12 : 10;
        }

        GL11.glPopMatrix();
    }

    // ------------------------------------------------------------------ input

    /** Returns true if the click was the book's (the screen then ignores it). */
    public boolean mouseClicked(int mouseX, int mouseY, int button)
    {
        Minecraft var4 = this.host.getMinecraft();
        int var5 = this.host.getGuiLeft() + this.host.getBookButtonX();
        int var6 = this.host.getGuiTop() + this.host.getBookButtonY();

        if (button == 0 && inside(mouseX, mouseY, var5, var6, 20, 18))
        {
            setOpen(!isOpen());
            this.ghost = null;
            this.layout();
            playClick(var4);
            return true;
        }

        if (!isOpen())
        {
            return false;
        }

        this.search.mouseClicked(mouseX, mouseY, button);

        if (button == 1 && inside(mouseX, mouseY, this.bookX + 24, this.bookY + 13, 82, 14))
        {
            this.setSearch("");
            return true;
        }

        if (!this.insideBook(mouseX, mouseY))
        {
            return false;
        }

        if (button != 0)
        {
            return true;
        }

        for (int var7 = 0; var7 < TAB_NAMES.length; ++var7)
        {
            if (inside(mouseX, mouseY, this.tabX(var7), this.tabY(var7), 28, 25) && var7 != tab)
            {
                tab = var7;
                page = 0;
                playClick(var4);
                return true;
            }
        }

        if (inside(mouseX, mouseY, this.bookX + 110, this.bookY + 11, 28, 18))
        {
            mod_KirmodExtras.RECIPE_BOOK_FILTER.setValue(isCraftableOnly() ? 0 : 1);
            page = 0;
            playClick(var4);
            return true;
        }

        int var8 = Math.max(1, (this.shown.size() + COLUMNS * ROWS - 1) / (COLUMNS * ROWS));

        if (page > 0 && inside(mouseX, mouseY, this.bookX + 38, this.bookY + 137, 12, 17))
        {
            --page;
            playClick(var4);
            return true;
        }

        if (page < var8 - 1 && inside(mouseX, mouseY, this.bookX + 97, this.bookY + 137, 12, 17))
        {
            ++page;
            playClick(var4);
            return true;
        }

        KirRecipe var9 = this.recipeAt(mouseX, mouseY);

        if (var9 != null)
        {
            if (var9.craftable > 0 && mod_KirmodExtras.AUTO_CRAFTER.isOn() && isCtrlDown())
            {
                this.autoCraft(var9);
            }
            else
            {
                this.clickRecipe(var9, Keyboard.isKeyDown(42) || Keyboard.isKeyDown(54));
            }

            playClick(var4);
        }

        return true;
    }

    /** Either Ctrl key, or Command on a Mac (where Ctrl-click is a right click). */
    private static boolean isCtrlDown()
    {
        return Keyboard.isKeyDown(29) || Keyboard.isKeyDown(157) || Keyboard.isKeyDown(219) || Keyboard.isKeyDown(220);
    }

    /** What a Ctrl-click on a recipe button does; public for the test harness. */
    public void autoCraft(KirRecipe recipe)
    {
        this.ghost = null;
        this.autoCrafter.start(recipe);
    }

    /** What a click on a recipe button does; public for the test harness. */
    public void clickRecipe(KirRecipe recipe, boolean max)
    {
        Minecraft var3 = this.host.getMinecraft();
        this.ghost = null;

        if (!KirRecipeBook.place(var3, KirCompat.containerOf(this.host.getScreen()), recipe, max))
        {
            Container var4 = KirCompat.containerOf(this.host.getScreen());
            List var5 = KirRecipeBook.getGridSlots(var4);
            boolean var6 = false;

            for (int var7 = 0; var7 < var5.size(); ++var7)
            {
                var6 |= ((Slot)var5.get(var7)).getHasStack();
            }

            if (!var6 && var3.thePlayer.inventory.getItemStack() == null)
            {
                this.ghost = recipe;
            }
            else if (var3.thePlayer.inventory.getItemStack() == null)
            {
                // Empty the grid first, so the ghost has room.
                for (int var8 = 0; var8 < var5.size(); ++var8)
                {
                    Slot var9 = (Slot)var5.get(var8);

                    if (var9.getHasStack())
                    {
                        KirRecipeBook.click(var3, var4, var9.slotNumber, 0, true);
                    }
                }

                this.ghost = recipe;
            }
        }
    }

    KirRecipe getGhost()
    {
        return this.ghost;
    }

    List getShown()
    {
        this.refreshShown();
        return this.shown;
    }

    private KirRecipe recipeAt(int mouseX, int mouseY)
    {
        int var3 = mouseX - (this.bookX + 11);
        int var4 = mouseY - (this.bookY + 31);

        if (var3 < 0 || var4 < 0 || var3 >= COLUMNS * CELL || var4 >= ROWS * CELL)
        {
            return null;
        }

        int var5 = page * COLUMNS * ROWS + var4 / CELL * COLUMNS + var3 / CELL;
        return var5 < this.shown.size() ? (KirRecipe)this.shown.get(var5) : null;
    }

    private boolean insideBook(int mouseX, int mouseY)
    {
        return inside(mouseX, mouseY, this.bookX, this.bookY, WIDTH, HEIGHT) || inside(mouseX, mouseY, this.bookX - 30, this.bookY + 4, 30, TAB_NAMES.length * 27);
    }

    /** Returns true if the key was the book's: typed in the search box (so E types an e instead of closing), or Auto Craft. */
    public boolean keyTyped(char c, int key)
    {
        if (!isOpen() || !this.search.isFocused() || key == 1)
        {
            if (key > 1 && key == KirCompat.keyCode(KirModuleAutoCrafter.KEY) && mod_KirmodExtras.AUTO_CRAFTER.isOn())
            {
                this.ghost = null;
                this.autoCrafter.startLast();
                return true;
            }

            return false;
        }

        this.search.textboxKeyTyped(c, key);

        if (!this.search.getText().equals(searchText))
        {
            searchText = this.search.getText();
            page = 0;
        }

        return true;
    }

    private void setSearch(String text)
    {
        this.search.setText(text);
        searchText = text;
        page = 0;
    }

    public void mouseWheel(int mouseX, int mouseY, int delta)
    {
        if (delta != 0 && isOpen() && this.insideBook(mouseX, mouseY))
        {
            page += delta > 0 ? -1 : 1;
            int var4 = Math.max(1, (this.shown.size() + COLUMNS * ROWS - 1) / (COLUMNS * ROWS));
            page = Math.max(0, Math.min(page, var4 - 1));
        }
    }

    // ------------------------------------------------------------------ filtering

    private void refreshShown()
    {
        Minecraft var1 = this.host.getMinecraft();
        Container var2 = KirCompat.containerOf(this.host.getScreen());
        KirRecipeBook.refresh(var1.thePlayer, var2);
        String var3 = tab + "|" + searchText + "|" + isCraftableOnly() + "|" + KirRecipeBook.getAvailabilityVersion() + "|" + this.gridSize + "|" + KirRecipeBook.getRecipes().size();

        if (var3.equals(this.shownKey))
        {
            return;
        }

        this.shownKey = var3;
        String var4 = searchText.trim().toLowerCase();
        List var5 = KirRecipeBook.getRecipes();
        List var6 = new ArrayList();
        Map var7 = new HashMap();

        for (int var8 = 0; var8 < var5.size(); ++var8)
        {
            KirRecipe var9 = (KirRecipe)var5.get(var8);

            if (!var9.fits(this.gridSize) || tab != KirRecipe.TAB_ALL && var9.tab != tab || isCraftableOnly() && var9.craftable <= 0)
            {
                continue;
            }

            if (var4.length() > 0 && var9.getName().toLowerCase().indexOf(var4) < 0)
            {
                continue;
            }

            // One button per result; the craftable recipe wins if there are several.
            String var10 = KirCompat.itemId(var9.output) + ":" + var9.output.getItemDamage();
            Integer var11 = (Integer)var7.get(var10);

            if (var11 == null)
            {
                var7.put(var10, Integer.valueOf(var6.size()));
                var6.add(var9);
            }
            else if (((KirRecipe)var6.get(var11.intValue())).craftable <= 0 && var9.craftable > 0)
            {
                var6.set(var11.intValue(), var9);
            }
        }

        // Craftable ones first, as in later versions; otherwise the CraftingManager's order.
        List var12 = new ArrayList();

        for (int var13 = 0; var13 < var6.size(); ++var13)
        {
            if (((KirRecipe)var6.get(var13)).craftable > 0)
            {
                var12.add(var6.get(var13));
            }
        }

        for (int var13 = 0; var13 < var6.size(); ++var13)
        {
            if (((KirRecipe)var6.get(var13)).craftable <= 0)
            {
                var12.add(var6.get(var13));
            }
        }

        this.shown = var12;
    }

    // ------------------------------------------------------------------ shapes

    /**
     * The inventory draws the player model before the book, which leaves the lightmap at the player's own
     * brightness (and switched on), so the book went dark with the light where the player stands. Even at full
     * coordinates the lightmap dims a little at night, so it is switched off; the world turns it on again.
     */
    static void fullBright(Minecraft mc)
    {
        // Both do nothing in Beta 1.7.3, which has no lightmap.
        KirCompat.setLightmapCoords(240.0F, 240.0F);
        KirCompat.disableLightmap(mc, 0.0F);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    static boolean inside(int x, int y, int left, int top, int width, int height)
    {
        return x >= left && y >= top && x < left + width && y < top + height;
    }

    static List list(String ... lines)
    {
        List var1 = new ArrayList();

        for (int var2 = 0; var2 < lines.length; ++var2)
        {
            var1.add(lines[var2]);
        }

        return var1;
    }

    private static void playClick(Minecraft mc)
    {
        KirCompat.playUiSound(mc, "random.click", 1.0F, 1.0F);
    }

    /**
     * A raised box in the inventory's style: black rounded outline, white top-left, grey bottom-right. Its colors go
     * through KirTheme, so Kirmod's Dark Theme coats it; the items drawn on it afterwards are not darkened.
     */
    static void drawRaised(int x, int y, int w, int h, int fill)
    {
        KirCompat.drawRect(x + 1, y + 1, x + w - 1, y + h - 1, KirTheme.surface(fill));
        KirCompat.drawRect(x + 2, y, x + w - 2, y + 1, BLACK);
        KirCompat.drawRect(x + 2, y + h - 1, x + w - 2, y + h, BLACK);
        KirCompat.drawRect(x, y + 2, x + 1, y + h - 2, BLACK);
        KirCompat.drawRect(x + w - 1, y + 2, x + w, y + h - 2, BLACK);
        KirCompat.drawRect(x + 1, y + 1, x + 2, y + 2, BLACK);
        KirCompat.drawRect(x + w - 2, y + 1, x + w - 1, y + 2, BLACK);
        KirCompat.drawRect(x + 1, y + h - 2, x + 2, y + h - 1, BLACK);
        KirCompat.drawRect(x + w - 2, y + h - 2, x + w - 1, y + h - 1, BLACK);
        KirCompat.drawRect(x + 2, y + 1, x + w - 3, y + 3, KirTheme.surface(LIGHT));
        KirCompat.drawRect(x + 1, y + 2, x + 3, y + h - 3, KirTheme.surface(LIGHT));
        KirCompat.drawRect(x + 3, y + h - 3, x + w - 2, y + h - 1, KirTheme.surface(SHADOW));
        KirCompat.drawRect(x + w - 3, y + 3, x + w - 1, y + h - 2, KirTheme.surface(SHADOW));
        KirCompat.drawRect(x + w - 3, y + 2, x + w - 2, y + 3, KirTheme.surface(fill));
        KirCompat.drawRect(x + 2, y + h - 3, x + 3, y + h - 2, KirTheme.surface(fill));
    }

    /** A recipe button: a sunken slot, with a red frame and tint when ingredients are missing. */
    static void drawCell(int x, int y, boolean craftable)
    {
        if (craftable)
        {
            KirCompat.drawRect(x, y, x + CELL, y + CELL, KirTheme.surface(SLOT));
            KirCompat.drawRect(x, y, x + CELL - 1, y + 1, KirTheme.surface(SLOT_DARK));
            KirCompat.drawRect(x, y, x + 1, y + CELL - 1, KirTheme.surface(SLOT_DARK));
            KirCompat.drawRect(x + 1, y + CELL - 1, x + CELL, y + CELL, KirTheme.surface(LIGHT));
            KirCompat.drawRect(x + CELL - 1, y + 1, x + CELL, y + CELL, KirTheme.surface(LIGHT));
        }
        else
        {
            KirCompat.drawRect(x, y, x + CELL, y + CELL, KirTheme.surface(0xFF8E2A22));
            KirCompat.drawRect(x + 1, y + 1, x + CELL - 1, y + CELL - 1, KirTheme.surface(0xFFC0392B));
            KirCompat.drawRect(x + 2, y + 2, x + CELL - 2, y + CELL - 2, KirTheme.surface(0xFF9A7470));
        }
    }

    private static void drawArrow(int x, int y, boolean right, boolean hover)
    {
        int var4 = hover ? 0xFFFFFFA0 : 0xFFFFFFFF;

        for (int var5 = 0; var5 < 9; ++var5)
        {
            int var6 = right ? x + 2 + var5 : x + 10 - var5;
            int var7 = 8 - var5;
            KirCompat.drawRect(var6 - 1, y + var5 - 1 + 0, var6, y + 17 - var5 + 1 - 1, BLACK);
            KirCompat.drawRect(var6, y + var5, var6 + 1, y + 17 - var5, var5 == 8 ? BLACK : var4);
        }
    }

    private static void drawMagnifier(int x, int y)
    {
        int var2 = 0xFF3A3A3A;
        KirCompat.drawRect(x + 1, y, x + 5, y + 1, var2);
        KirCompat.drawRect(x + 1, y + 5, x + 5, y + 6, var2);
        KirCompat.drawRect(x, y + 1, x + 1, y + 5, var2);
        KirCompat.drawRect(x + 5, y + 1, x + 6, y + 5, var2);
        KirCompat.drawRect(x + 1, y + 1, x + 5, y + 5, 0xFF9CD3F0);
        KirCompat.drawRect(x + 2, y + 2, x + 3, y + 3, LIGHT);
        KirCompat.drawRect(x + 5, y + 5, x + 7, y + 7, var2);
        KirCompat.drawRect(x + 6, y + 6, x + 9, y + 9, 0xFF7A4E2A);
    }

    private static void drawCross(int x, int y, int color)
    {
        for (int var3 = 0; var3 < 5; ++var3)
        {
            KirCompat.drawRect(x + var3, y + var3, x + var3 + 2, y + var3 + 1, color);
            KirCompat.drawRect(x + 4 - var3, y + var3, x + 6 - var3, y + var3 + 1, color);
        }
    }

    private static void drawCheck(int x, int y, int color)
    {
        KirCompat.drawRect(x, y + 2, x + 2, y + 3, color);
        KirCompat.drawRect(x + 1, y + 3, x + 3, y + 4, color);
        KirCompat.drawRect(x + 2, y + 4, x + 4, y + 5, color);

        for (int var3 = 0; var3 < 5; ++var3)
        {
            KirCompat.drawRect(x + 3 + var3, y + 3 - var3, x + 5 + var3, y + 4 - var3, color);
        }
    }
}
//#endif
