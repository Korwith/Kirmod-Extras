package net.minecraft.src;

import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * Area Plants: which plants Area Planting, Area Bone Meal and Area Harvesting work on, any number of them at once. The settings screen
 * shows a dropdown under the row, like Kirmod's Grass Color's, with a tile per plant; clicking a tile switches it.
 *
 * A module's value is one of a fixed list, so the row's only value is the count ("5 of 7", which clicking the row
 * leaves alone) and the plants themselves are an entry of their own in Kirmod.cfg, areaPlants.selected. Plants the
 * Minecraft version doesn't have aren't shown, and keep their place in it.
 */
public class KirModuleAreaPlants extends KirModule
{
    public static final int WHEAT = 0;
    public static final int CARROTS = 1;
    public static final int POTATOES = 2;
    public static final int NETHER_WART = 3;
    public static final int PUMPKINS = 4;
    public static final int MELONS = 5;
    public static final int SUGAR_CANE = 6;

    private static final String SETTING = "areaPlants.selected";
    private static final String[] KEYS = new String[] {"wheat", "carrots", "potatoes", "netherwart", "pumpkins", "melons", "sugarcane"};
    private static final String[] TITLES = new String[] {"Wheat", "Carrots", "Potatoes", "Nether Wart", "Pumpkins", "Melons", "Sugar Cane"};

    /** The block that is harvested. */
    private static final int[] BLOCKS = new int[] {59, 141, 142, 115, 86, 103, 83};

    /** What is planted. */
    private static final int[] SEEDS = new int[] {295, 391, 392, 372, 361, 362, 338};

    /** The item on the tile, or 0 for the block itself (pumpkins, melons). */
    private static final int[] ICONS = new int[] {296, 391, 392, 372, 0, 0, 338};
    private static final int ALL = (1 << KEYS.length) - 1;

    private static final int TILE = 16;
    private static final int TILE_GAP = 4;
    private static final int PAD = 4;
    private static final int LINE_H = 12;

    /** A bit per plant; read by the integrated server's thread too. */
    private volatile int selected = ALL;

    public KirModuleAreaPlants()
    {
        super("areaPlants", "Area Plants", "Area Plants", 0, null);
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_FARMING;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Which plants Area Planting, Area Bone Meal and Area Harvesting work on. Open the arrow and click the plants to switch each on or off.",
            describeValue("Pumpkins, Melons", "only the fruit is harvested, never the stem it grew on, and only fruit next to its stem: ones you placed are left alone. Seeds are planted in every other row, so the fruit has room."),
            describeValue("Sugar Cane", "the bottom block is left to grow back. It is planted only next to water, and takes no bone meal here."),
            note("A plant that is off is planted, bone mealed and broken one at a time, as in vanilla. On other people's servers, pumpkins and melons are always broken one at a time.")
        };
    }

    public String[] getValueNames()
    {
        int var1 = 0;
        int var2 = 0;

        for (int var3 = 0; var3 < KEYS.length; ++var3)
        {
            if (exists(var3))
            {
                ++var2;
                var1 += this.isOn(var3) ? 1 : 0;
            }
        }

        return new String[] {var1 + " of " + var2};
    }

    /** Reads the plants switched on, once the config is loaded. */
    public void install()
    {
        String var1 = mod_Kirmod.getSetting(SETTING, (String)null);

        if (var1 != null)
        {
            this.selected = parse(var1);
        }
    }

    public void resetValue()
    {
        this.select(ALL);
    }

    static int parse(String list)
    {
        String[] var1 = list.split(",");
        int var2 = 0;

        for (int var3 = 0; var3 < var1.length; ++var3)
        {
            for (int var4 = 0; var4 < KEYS.length; ++var4)
            {
                if (KEYS[var4].equals(KirUtil.normalize(var1[var3])))
                {
                    var2 |= 1 << var4;
                }
            }
        }

        return var2;
    }

    void select(int plants)
    {
        this.selected = plants;
        StringBuilder var2 = new StringBuilder();

        for (int var3 = 0; var3 < KEYS.length; ++var3)
        {
            if ((plants & 1 << var3) != 0)
            {
                var2.append(var2.length() > 0 ? "," : "").append(KEYS[var3]);
            }
        }

        mod_Kirmod.setSetting(SETTING, var2.toString());
    }

    void toggle(int plant)
    {
        this.select(this.selected ^ 1 << plant);
    }

    /** Whether the area features work on a plant; never for -1. */
    public boolean isOn(int plant)
    {
        return plant >= 0 && (this.selected & 1 << plant) != 0;
    }

    /** Whether this Minecraft version grows a plant: pumpkins and melons need their stems (104, 105), from Beta 1.8. */
    static boolean exists(int plant)
    {
        return KirCompat.block(BLOCKS[plant]) != null && (!isGourd(plant) || KirCompat.block(stemOf(plant)) != null);
    }

    static boolean isGourd(int plant)
    {
        return plant == PUMPKINS || plant == MELONS;
    }

    /** The stem block of pumpkins or melons. */
    static int stemOf(int plant)
    {
        return plant == PUMPKINS ? 104 : 105;
    }

    /** The plant whose harvested block that is, or -1. Stems are none. */
    static int ofBlock(int blockId)
    {
        return indexOf(BLOCKS, blockId);
    }

    /** The plant that item plants, or -1. */
    static int ofSeeds(int itemId)
    {
        return indexOf(SEEDS, itemId);
    }

    private static int indexOf(int[] ids, int id)
    {
        for (int var2 = 0; var2 < ids.length; ++var2)
        {
            if (ids[var2] == id)
            {
                return var2;
            }
        }

        return -1;
    }

    /* ------------------------------------------------------------------ The dropdown */

    private static int tilesPerRow(int width)
    {
        return Math.max(1, (width - 2 * PAD + TILE_GAP) / (TILE + TILE_GAP));
    }

    public int getPreviewHeight(int width)
    {
        int var2 = 0;

        for (int var3 = 0; var3 < KEYS.length; ++var3)
        {
            var2 += exists(var3) ? 1 : 0;
        }

        int var4 = tilesPerRow(width);
        return PAD + LINE_H + (var2 + var4 - 1) / var4 * (TILE + TILE_GAP) - TILE_GAP + PAD;
    }

    /** The plant whose tile is at mouseX, mouseY, or -1. */
    static int plantAt(int left, int y, int right, int mouseX, int mouseY)
    {
        int var5 = tilesPerRow(right - left);
        int var6 = 0;

        for (int var7 = 0; var7 < KEYS.length; ++var7)
        {
            if (exists(var7))
            {
                int var8 = left + PAD + var6 % var5 * (TILE + TILE_GAP);
                int var9 = y + PAD + LINE_H + var6 / var5 * (TILE + TILE_GAP);

                if (mouseX >= var8 && mouseX < var8 + TILE && mouseY >= var9 && mouseY < var9 + TILE)
                {
                    return var7;
                }

                ++var6;
            }
        }

        return -1;
    }

    public void drawPreview(Minecraft mc, int left, int y, int right, int mouseX, int mouseY)
    {
        int var7 = plantAt(left, y, right, mouseX, mouseY);
        String var8 = var7 < 0 ? "\u00a7fClick plants to switch them" : "\u00a7e" + TITLES[var7] + (this.isOn(var7) ? " \u00a7aOn" : " \u00a77Off");
        mc.fontRenderer.drawString(KirCompat.trimToWidth(mc.fontRenderer, var8, right - left - 2 * PAD), left + PAD, y + PAD + 1, 0xFFFFFF);
        int var9 = tilesPerRow(right - left);
        int var10 = 0;

        for (int var11 = 0; var11 < KEYS.length; ++var11)
        {
            if (!exists(var11))
            {
                continue;
            }

            int var12 = left + PAD + var10 % var9 * (TILE + TILE_GAP);
            int var13 = y + PAD + LINE_H + var10 / var9 * (TILE + TILE_GAP);
            ++var10;

            // Kirmod's accent around the ones that are on, white around the one pointed at.
            if (var11 == var7 || this.isOn(var11))
            {
                KirCompat.drawRect(var12 - 1, var13 - 1, var12 + TILE + 1, var13 + TILE + 1, var11 == var7 ? 0xFFFFFFFF : 0xFF94E4D3);
            }

            KirCompat.drawRect(var12, var13, var12 + TILE, var13 + TILE, 0xFF202020);
            float[] var14 = ICONS[var11] == 0 ? KirCompat.blockIconUV(mc, KirCompat.block(BLOCKS[var11]), 3, 0) : KirCompat.itemIconUV(mc, KirCompat.item(ICONS[var11]), 0);
            drawIcon(var14, var12, var13);

            if (!this.isOn(var11))
            {
                KirCompat.drawRect(var12, var13, var12 + TILE, var13 + TILE, 0xB0000000);
            }
        }

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void drawIcon(float[] uv, int x, int y)
    {
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        Tessellator var3 = Tessellator.instance;
        var3.startDrawingQuads();
        var3.addVertexWithUV((double)x, (double)(y + TILE), 0.0D, (double)uv[0], (double)uv[3]);
        var3.addVertexWithUV((double)(x + TILE), (double)(y + TILE), 0.0D, (double)uv[2], (double)uv[3]);
        var3.addVertexWithUV((double)(x + TILE), (double)y, 0.0D, (double)uv[2], (double)uv[1]);
        var3.addVertexWithUV((double)x, (double)y, 0.0D, (double)uv[0], (double)uv[1]);
        var3.draw();
    }

    public boolean previewClicked(int left, int y, int right, int mouseX, int mouseY, int button)
    {
        int var7 = plantAt(left, y, right, mouseX, mouseY);

        if (var7 < 0 || button != 0)
        {
            return false;
        }

        this.toggle(var7);
        return true;
    }
}
