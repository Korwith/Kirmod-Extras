//#if MC >= b1.0
package net.minecraft.src;

import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;

/**
 * Crafting Grid Storage: "On" makes the inventory's 2x2 crafting grid keep its items when the inventory
 * closes, like four more inventory slots, instead of dropping them. Items are only put there by hand;
 * pickups and shift-clicks never fill it.
 *
 * The host player's (and the client's own) ContainerPlayer is swapped for a KirContainerPlayer. The grid is
 * saved with the host player into level.dat (tag KirmodCraftingGrid, through KirModule.onSaveHostPlayer), read
 * back when the world loads, dropped on death and carried over when leaving the End. Singleplayer and LAN host
 * only; on a remote server the grid stays vanilla. Switching it Off puts the grid's items back in the inventory.
 */
public class KirModuleCraftingGridStorage extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};
    private static final String TAG = "KirmodCraftingGrid";

    /** The game (KirExtrasCompat.gameSession) whose level.dat grid has been read, and the host player last seen in it. */
    private WeakReference loadedServer = new WeakReference((Object)null);
    private WeakReference lastHost = new WeakReference((Object)null);
    private NBTTagList pendingLoad;

    public KirModuleCraftingGridStorage()
    {
        super("craftingGridStorage", "Crafting Grid Storage", "Grid Storage", 0, "craftgridstorage", "craftgrid");
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String getCategory()
    {
        return CATEGORY_ITEMS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Makes the inventory's 2x2 crafting grid keep its items, like four extra slots.",
            describeValue("Off", "vanilla, closing the inventory drops what is in the grid."),
            describeValue("On", "the grid keeps its items (and is saved with the world). Items are never picked up into it; put them there by hand."),
            note("Works in singleplayer and on a LAN world you host. Dropped on death. Switching it Off puts the items back in your inventory.")
        };
    }

    public boolean isAvailable()
    {
        return KirWorldHook.isAvailable();
    }

    /** Kept on while the module is installed: loading, saving and death drops work even while Off. */
    public boolean hasServerPlayerTick()
    {
        return true;
    }

    public void update(Minecraft mc)
    {
        KirWorldHook.installAll(mc);
        KirExtrasCompat.hookHostSave(mc.theWorld);

        if (mc.thePlayer != null && !(mc.currentScreen instanceof GuiContainer))
        {
            swap(mc.thePlayer);
        }
    }

    /** Whether closing player's inventory should keep the grid (on whichever side this runs). */
    public boolean keepsGrid(EntityPlayer player)
    {
        if (!this.isEnabled() || this.getValue() != 1)
        {
            return false;
        }

        if (!KirCompat.isRemote(player.worldObj))
        {
            return KirInteraction.isHost(player);
        }

        Minecraft var2 = ModLoader.getMinecraftInstance();

        if (KirLocalGame.isLocal(var2))
        {
            return true;
        }

        if (!KirInteraction.isOnIntegratedServer(var2))
        {
            return false;
        }

        return KirExtrasCompat.hostInventoryContainer(var2) instanceof KirContainerPlayer;
    }

    /** Kirmod's Inventory Tweaks asks this before sorting: a grid that keeps its items is left where it is (Kirmod 1.41). */
    public boolean keepsCraftingGrid(EntityPlayer player)
    {
        return KirCompat.inventoryContainer(player) instanceof KirContainerPlayer && this.keepsGrid(player);
    }

    /** Gives player a KirContainerPlayer with the same grid; returns the new one, or null if it already had one. */
    private static KirContainerPlayer swap(EntityPlayer player)
    {
        if (KirCompat.inventoryContainer(player) == null || KirCompat.inventoryContainer(player).getClass() != ContainerPlayer.class)
        {
            return null;
        }

        ContainerPlayer var1 = (ContainerPlayer)KirCompat.inventoryContainer(player);
        KirContainerPlayer var2 = new KirContainerPlayer(player.inventory, KirExtrasCompat.isLocalWorld(var1), player);

        for (int var3 = 0; var3 < 4; ++var3)
        {
            var2.craftMatrix.setInventorySlotContents(var3, var1.craftMatrix.getStackInSlot(var3));
        }

        if (KirCompat.openContainer(player) == var1)
        {
            KirCompat.setOpenContainer(player, var2);
        }

        KirExtrasCompat.setInventoryContainer(player, var2);
        return var2;
    }

    public void onServerPlayerTick(EntityPlayer player)
    {
        Object var2 = KirExtrasCompat.gameSession(player.worldObj);

        if (this.loadedServer.get() != var2)
        {
            this.loadedServer = new WeakReference(var2);
            this.lastHost = new WeakReference((Object)null);
            NBTTagCompound var3 = KirExtrasCompat.hostPlayerTag(player.worldObj);
            this.pendingLoad = var3 != null && var3.hasKey(TAG) ? KirExtrasCompat.tagList(var3, TAG) : null;
        }

        KirContainerPlayer var4 = swap(player);

        if (var4 != null)
        {
            EntityPlayer var5 = (EntityPlayer)this.lastHost.get();

            if (this.pendingLoad != null)
            {
                for (int var6 = 0; var6 < this.pendingLoad.tagCount(); ++var6)
                {
                    NBTTagCompound var7 = KirExtrasCompat.compoundAt(this.pendingLoad, var6);
                    int var8 = var7.getByte("Slot") & 255;

                    if (var8 < 4 && var4.craftMatrix.getStackInSlot(var8) == null)
                    {
                        var4.craftMatrix.setInventorySlotContents(var8, KirExtrasCompat.loadStack(var7));
                    }
                }

                this.pendingLoad = null;
            }
            else if (var5 != null && var5 != player && KirCompat.inventoryContainer(var5) instanceof KirContainerPlayer)
            {
                // A new player object for the same host: leaving the End (alive) carries the grid over.
                ContainerPlayer var9 = (ContainerPlayer)KirCompat.inventoryContainer(var5);

                for (int var10 = 0; var10 < 4; ++var10)
                {
                    ItemStack var11 = var9.craftMatrix.getStackInSlot(var10);

                    if (var11 != null)
                    {
                        var9.craftMatrix.setInventorySlotContents(var10, (ItemStack)null);

                        if (KirCompat.health(var5) > 0.0F)
                        {
                            var4.craftMatrix.setInventorySlotContents(var10, var11);
                        }
                        else
                        {
                            KirExtrasCompat.dropPlayerItem(var5, var11, true);
                        }
                    }
                }
            }

            KirExtrasCompat.sendContainer(player, var4);
        }

        this.lastHost = new WeakReference(player);

        if (KirCompat.health(player) <= 0.0F && KirCompat.inventoryContainer(player) instanceof KirContainerPlayer)
        {
            empty(player, true);
        }
    }

    /** Takes everything out of player's grid: dropped (death), or back into the inventory where it fits. */
    private static void empty(EntityPlayer player, boolean drop)
    {
        ContainerPlayer var2 = (ContainerPlayer)KirCompat.inventoryContainer(player);

        for (int var3 = 0; var3 < 4; ++var3)
        {
            ItemStack var4 = var2.craftMatrix.getStackInSlot(var3);

            if (var4 != null)
            {
                var2.craftMatrix.setInventorySlotContents(var3, (ItemStack)null);

                if (drop || !player.inventory.addItemStackToInventory(var4) || var4.stackSize > 0)
                {
                    if (var4.stackSize > 0)
                    {
                        KirExtrasCompat.dropPlayerItem(player, var4, drop);
                    }
                }
            }
        }
    }

    public void onSaveHostPlayer(EntityPlayer player, NBTTagCompound tag)
    {
        if (!(KirCompat.inventoryContainer(player) instanceof KirContainerPlayer) || !((KirContainerPlayer)KirCompat.inventoryContainer(player)).hasItems())
        {
            return;
        }

        ContainerPlayer var3 = (ContainerPlayer)KirCompat.inventoryContainer(player);
        NBTTagList var4 = new NBTTagList();

        for (int var5 = 0; var5 < 4; ++var5)
        {
            ItemStack var6 = var3.craftMatrix.getStackInSlot(var5);

            if (var6 != null)
            {
                NBTTagCompound var7 = new NBTTagCompound();
                var7.setByte("Slot", (byte)var5);
                var6.writeToNBT(var7);
                KirExtrasCompat.appendTag(var4, var7);
            }
        }

        tag.setTag(TAG, var4);
    }

    protected void onValueChanged()
    {
        if (this.getValue() == 0)
        {
            KirInteraction.runOnServer(new KirInteraction.ServerTask()
            {
                public String run(EntityPlayer host)
                {
                    if (KirCompat.inventoryContainer(host) instanceof KirContainerPlayer && ((KirContainerPlayer)KirCompat.inventoryContainer(host)).hasItems())
                    {
                        KirModuleCraftingGridStorage.empty(host, false);
                        return "Crafting Grid Storage: the grid's items are back in your inventory.";
                    }

                    return null;
                }
            });
        }
    }
}
//#endif
