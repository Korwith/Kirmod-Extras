package net.minecraft.src;

/**
 * The player's inventory container (Minecraft 1.4.7 copy), for KirContainerPlayer: vanilla's constructor, and
 * vanilla's onCraftGuiClosed handed to onClosed, which KirContainerPlayer overrides (vanillaOnClosed is vanilla's).
 */
public class KirContainerPlayerBase extends ContainerPlayer
{
    public KirContainerPlayerBase(InventoryPlayer inventory, boolean localWorld, EntityPlayer player)
    {
        super(inventory, localWorld, player);
    }

    public void onCraftGuiClosed(EntityPlayer par1EntityPlayer)
    {
        this.onClosed(par1EntityPlayer);
    }

    /** Called when the container is closed: vanilla's by default. */
    protected void onClosed(EntityPlayer player)
    {
        this.vanillaOnClosed(player);
    }

    protected final void vanillaOnClosed(EntityPlayer player)
    {
        super.onCraftGuiClosed(player);
    }
}
