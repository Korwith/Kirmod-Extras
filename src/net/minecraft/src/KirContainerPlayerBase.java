//#if MC >= b1.0
package net.minecraft.src;

/**
 * The player's inventory container, for KirContainerPlayer: vanilla's constructor, and vanilla's onCraftGuiClosed
 * (onContainerClosed from 1.6) handed to onClosed, which KirContainerPlayer overrides (vanillaOnClosed is vanilla's).
 */
public class KirContainerPlayerBase extends ContainerPlayer
{
    public KirContainerPlayerBase(InventoryPlayer inventory, boolean localWorld, EntityPlayer player)
    {
//#if MC < 1.4
        super(inventory, localWorld);
//#else
        super(inventory, localWorld, player);
//#endif
    }

//#if MC < 1.6
    public void onCraftGuiClosed(EntityPlayer par1EntityPlayer)
//#else
    public void onContainerClosed(EntityPlayer par1EntityPlayer)
//#endif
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
//#if MC < 1.6
        super.onCraftGuiClosed(player);
//#else
        super.onContainerClosed(player);
//#endif
    }
}
//#endif
