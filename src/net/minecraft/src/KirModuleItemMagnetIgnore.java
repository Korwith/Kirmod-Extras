package net.minecraft.src;

import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * Item Magnet Ignore: the items Item Magnet (KirModuleItemMagnet) leaves on the ground, any number of them. The settings
 * screen shows a dropdown under the row, like Area Plants', with a tile per ignored item (clicking one takes it off the
 * list) after a "+" tile, which opens the list of every item (GuiKirMagnetIgnore).
 *
 * A module's value is one of a fixed list, so the row's only value is the count, and the items are an entry of their own
 * in Kirmod.cfg, magnetIgnore.items: item IDs, with ":damage" for one kind of an item that has several ("81,344,35:14").
 * Items the Minecraft version doesn't have aren't shown or counted, and keep their place in it.
 *
 * In the code an item is a key, its ID << 16 with the damage of its kind (see keyOf).
 */
public class KirModuleItemMagnetIgnore extends KirModule
{
    private static final String SETTING = "magnetIgnore.items";

    static final int TILE = 16;
    private static final int TILE_GAP = 4;
    private static final int PAD = 4;
    private static final int LINE_H = 12;

    /** What tileAt gives for the "+" tile. */
    private static final int ADD = -2;

    /** The keys (Integer) ignored. Never changed, only replaced: the integrated server's thread reads it too. */
    private volatile Set ignored = Collections.EMPTY_SET;

    /** Item ID << 16 with a stack's own damage, to its key; for items with subtypes. */
    private static final Map kinds = new ConcurrentHashMap();

    private static RenderItem itemRenderer;

    public KirModuleItemMagnetIgnore()
    {
        super("magnetIgnore", "Item Magnet Ignore", "Magnet Ignore", 0, null);
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_ITEM_MAGNET;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Items that Item Magnet doesn't pull, such as cactus or eggs. Open the arrow and click + to choose them; click an item there to take it off the list.",
            note("Walking over an ignored item still picks it up, as in vanilla. Does nothing while Item Magnet is off.")
        };
    }

    public String[] getValueNames()
    {
        int var1 = this.shown().size();
        return new String[] {var1 == 0 ? "None" : var1 + (var1 == 1 ? " item" : " items")};
    }

    /** Reads the list, once the config is loaded. */
    public void install()
    {
        this.ignored = parse(mod_Kirmod.getSetting(SETTING, ""));
    }

    public void resetValue()
    {
        this.clear();
    }

    /** The keys in a list like "81,344,35:14"; anything else in it is skipped. */
    static Set parse(String list)
    {
        TreeSet var1 = new TreeSet();
        String[] var2 = list.split(",");

        for (int var3 = 0; var3 < var2.length; ++var3)
        {
            String var4 = var2[var3].trim();

            if (var4.matches("\\d{1,5}(:\\d{1,5})?"))
            {
                int var5 = var4.indexOf(':');
                int var6 = Integer.parseInt(var5 < 0 ? var4 : var4.substring(0, var5));
                int var7 = var5 < 0 ? 0 : Integer.parseInt(var4.substring(var5 + 1));

                if (var6 > 0 && var6 <= 32767 && var7 <= 65535)
                {
                    var1.add(Integer.valueOf(var6 << 16 | var7));
                }
            }
        }

        return var1;
    }

    private void save(Set keys)
    {
        this.ignored = keys;
        StringBuilder var2 = new StringBuilder();
        Iterator var3 = keys.iterator();

        while (var3.hasNext())
        {
            int var4 = ((Integer)var3.next()).intValue();
            var2.append(var2.length() > 0 ? "," : "").append(var4 >> 16);

            if ((var4 & 65535) != 0)
            {
                var2.append(':').append(var4 & 65535);
            }
        }

        mod_Kirmod.setSetting(SETTING, var2.toString());
    }

    void toggle(int key)
    {
        TreeSet var2 = new TreeSet(this.ignored);

        if (!var2.remove(Integer.valueOf(key)))
        {
            var2.add(Integer.valueOf(key));
        }

        this.save(var2);
    }

    void clear()
    {
        this.save(new TreeSet());
    }

    boolean isIgnored(int key)
    {
        return this.ignored.contains(Integer.valueOf(key));
    }

    /** Whether Item Magnet leaves a stack on the ground. Called on the server thread. */
    public boolean ignores(ItemStack stack)
    {
        return stack != null && this.isEnabled() && !this.ignored.isEmpty() && this.isIgnored(keyOf(stack));
    }

    /** The ignored items this Minecraft version has. */
    private Set shown()
    {
        TreeSet var1 = new TreeSet();
        Iterator var2 = this.ignored.iterator();

        while (var2.hasNext())
        {
            Integer var3 = (Integer)var2.next();

            if (KirCompat.item(var3.intValue() >> 16) != null)
            {
                var1.add(var3);
            }
        }

        return var1;
    }

    /* ------------------------------------------------------------------ Items */

    /**
     * The key of a stack's item: every damage of a tool is the same item, and so are subtypes the game gives the same name
     * (a Beta "Sapling" is one of three kinds, a log's damage has its direction, a map's its number): their key has the
     * lowest damage of that name.
     */
    static int keyOf(ItemStack stack)
    {
        int var1 = KirCompat.itemId(stack);
        Item var2 = KirCompat.item(var1);
        int var3 = KirExtrasCompat.itemDamage(stack) & 65535;

        if (var2 == null || var3 == 0 || !KirExtrasCompat.hasSubtypes(var2))
        {
            return var1 << 16;
        }

        Integer var4 = Integer.valueOf(var1 << 16 | var3);
        Integer var5 = (Integer)kinds.get(var4);

        if (var5 == null)
        {
            var5 = var4;
            String var6 = nameOf(var4.intValue());

            for (int var7 = 0; var7 < 16 && var7 < var3; ++var7)
            {
                if (var6.length() > 0 && var6.equals(nameOf(var1 << 16 | var7)))
                {
                    var5 = Integer.valueOf(var1 << 16 | var7);
                    break;
                }
            }

            kinds.put(var4, var5);
        }

        return var5.intValue();
    }

    static ItemStack stackOf(int key)
    {
        return KirCompat.stack(key >> 16, 1, key & 65535);
    }

    /** The game's name for an item, or "" if it has none (no item has one in Alpha). */
    static String nameOf(int key)
    {
        try
        {
            String var1 = KirCompat.itemDisplayName(stackOf(key));
            return var1 == null ? "" : var1;
        }
        catch (RuntimeException var2)
        {
            // An item from another mod that can't name this stack.
            return "";
        }
    }

    /** The name to show for an item: its ID when the game has none. */
    static String titleOf(int key)
    {
        String var1 = nameOf(key);
        return var1.length() > 0 ? var1 : "Item " + (key >> 16);
    }

    /** Draws an item as in the inventory. Leaves the depth test off, so that what is drawn next goes over it. */
    static void drawItem(Minecraft mc, int key, int x, int y)
    {
        if (itemRenderer == null)
        {
            itemRenderer = KirCompat.itemRenderer();
        }

        GL11.glPushMatrix();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        KirCompat.enableGuiItemLighting();

        try
        {
            KirCompat.renderItemIntoGUI(itemRenderer, mc, stackOf(key), x, y);
        }
        catch (RuntimeException var5)
        {
            // A broken icon shouldn't break the screen.
        }

        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glPopMatrix();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /* ------------------------------------------------------------------ The dropdown */

    private static int tilesPerRow(int width)
    {
        return Math.max(1, (width - 2 * PAD + TILE_GAP) / (TILE + TILE_GAP));
    }

    public int getPreviewHeight(int width)
    {
        int var2 = tilesPerRow(width);
        return PAD + LINE_H + (this.shown().size() + var2) / var2 * (TILE + TILE_GAP) - TILE_GAP + PAD;
    }

    /** The key of the item whose tile is at mouseX, mouseY, ADD for the "+" tile (the first), or -1. */
    private int tileAt(int left, int y, int right, int mouseX, int mouseY)
    {
        int var6 = mouseX - left - PAD;
        int var7 = mouseY - y - PAD - LINE_H;
        int var8 = tilesPerRow(right - left);

        if (var6 < 0 || var7 < 0 || var6 % (TILE + TILE_GAP) >= TILE || var7 % (TILE + TILE_GAP) >= TILE || var6 / (TILE + TILE_GAP) >= var8)
        {
            return -1;
        }

        int var9 = var7 / (TILE + TILE_GAP) * var8 + var6 / (TILE + TILE_GAP) - 1;
        Object[] var10 = this.shown().toArray();
        return var9 < 0 ? ADD : (var9 < var10.length ? ((Integer)var10[var9]).intValue() : -1);
    }

    public void drawPreview(Minecraft mc, int left, int y, int right, int mouseX, int mouseY)
    {
        int var7 = this.tileAt(left, y, right, mouseX, mouseY);
        Object[] var8 = this.shown().toArray();
        String var9 = var7 == ADD ? "\u00a7eChoose items..." : (var7 >= 0 ? "\u00a7e" + titleOf(var7) + " \u00a77Click to remove" : (var8.length == 0 ? "\u00a77Click + to choose items" : "\u00a7fLeft on the ground"));
        mc.fontRenderer.drawString(KirCompat.trimToWidth(mc.fontRenderer, var9, right - left - 2 * PAD), left + PAD, y + PAD + 1, 0xFFFFFF);
        int var10 = tilesPerRow(right - left);

        for (int var11 = 0; var11 <= var8.length; ++var11)
        {
            int var12 = left + PAD + var11 % var10 * (TILE + TILE_GAP);
            int var13 = y + PAD + LINE_H + var11 / var10 * (TILE + TILE_GAP);
            int var14 = var11 == 0 ? ADD : ((Integer)var8[var11 - 1]).intValue();
            // White around the one pointed at, else Kirmod's accent.
            KirCompat.drawRect(var12 - 1, var13 - 1, var12 + TILE + 1, var13 + TILE + 1, var14 == var7 ? 0xFFFFFFFF : 0xFF94E4D3);
            KirCompat.drawRect(var12, var13, var12 + TILE, var13 + TILE, 0xFF202020);

            if (var14 == ADD)
            {
                KirCompat.drawRect(var12 + 4, var13 + 7, var12 + 12, var13 + 9, 0xFFFFFFFF);
                KirCompat.drawRect(var12 + 7, var13 + 4, var12 + 9, var13 + 12, 0xFFFFFFFF);
            }
            else
            {
                drawItem(mc, var14, var12, var13);
            }
        }

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public boolean previewClicked(int left, int y, int right, int mouseX, int mouseY, int button)
    {
        int var7 = this.tileAt(left, y, right, mouseX, mouseY);

        if (var7 == -1 || button != 0)
        {
            return false;
        }

        Minecraft var8 = ModLoader.getMinecraftInstance();

        if (var7 == ADD)
        {
            var8.displayGuiScreen(new GuiKirMagnetIgnore(var8.currentScreen));
            return true;
        }

        this.toggle(var7);

        // The dropdown may have lost a row of tiles: lay the settings screen out again, as on a resize.
        if (var8.currentScreen != null)
        {
            KirCompat.buttons(var8.currentScreen).clear();
            var8.currentScreen.initGui();
        }

        return true;
    }
}
