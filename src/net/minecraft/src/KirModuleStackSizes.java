package net.minecraft.src;

/**
 * Stack Sizes (from StackMaster): "64" lets boats, minecarts, doors, signs, saddles, eggs, snowballs and
 * ender pearls stack to 64.
 *
 * Left out on purpose: potions, every bucket (empty, water, lava, milk) and mushroom stew. Using one of
 * those swaps the whole held stack for an empty bottle, bucket or bowl, so a stack of them would lose
 * all but one.
 *
 * Item.maxStackSize is shared by the client and the integrated server, so this works in singleplayer
 * and on a LAN world you host. A remote server keeps its own stack sizes and corrects the client.
 */
public class KirModuleStackSizes extends KirModule
{
    private static final String[] VALUES = new String[] {"Vanilla", "64"};

    private Item[] items;
    private int[] vanillaSizes;

    public KirModuleStackSizes()
    {
        super("stackSizes", "Stack Sizes", "Stack Sizes", 0, "stacksizes");
    }

    public String getCategory()
    {
        return CATEGORY_ITEMS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Lets items that normally stack to 1 or 16 stack to 64.",
            describeValue("Vanilla", "vanilla stack sizes."),
            describeValue("64", "boats, minecarts (all three), wooden and iron doors, signs, saddles, eggs, snowballs and ender pearls stack to 64."),
            note("Potions, buckets and mushroom stew are left alone: using one empties the whole stack. Items your Minecraft version doesn't have yet are left out. Works in singleplayer and on a LAN world you host.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public void install()
    {
        // By id: boat, minecart, storage and powered minecart, wooden and iron door, sign, saddle, egg, snowball, ender pearl.
        int[] var3 = new int[] {333, 328, 342, 343, 324, 330, 323, 329, 344, 332, 368};
        java.util.ArrayList var5 = new java.util.ArrayList();

        // Ender pearls came with Beta 1.8: what the version doesn't have is left out.
        for (int var4 = 0; var4 < var3.length; ++var4)
        {
            if (KirCompat.item(var3[var4]) != null)
            {
                var5.add(KirCompat.item(var3[var4]));
            }
        }

        this.items = (Item[])var5.toArray(new Item[var5.size()]);

        this.vanillaSizes = new int[this.items.length];

        for (int var1 = 0; var1 < this.items.length; ++var1)
        {
            this.vanillaSizes[var1] = this.items[var1].getItemStackLimit();
        }

        this.apply();
    }

    protected void onValueChanged()
    {
        this.apply();
    }

    private void apply()
    {
        if (this.items == null)
        {
            return;
        }

        for (int var1 = 0; var1 < this.items.length; ++var1)
        {
            KirExtrasCompat.setMaxStackSize(this.items[var1], this.getValue() == 1 ? 64 : this.vanillaSizes[var1]);
        }
    }
}
