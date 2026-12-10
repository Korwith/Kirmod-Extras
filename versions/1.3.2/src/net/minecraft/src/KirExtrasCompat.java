package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * Vanilla names and calls that differ between the Minecraft versions Kirmod Extras supports, behind one API, for
 * what Kirmod's own KirCompat doesn't cover. Each version has its own copy in versions/<version>/src/; shared code
 * calls these instead of the vanilla member, so it compiles for every version. This is the copy for Minecraft 1.3.2.
 *
 * To add one: add the method to every version's KirExtrasCompat, each with that version's vanilla call.
 */
public final class KirExtrasCompat
{
    private KirExtrasCompat()
    {
    }

    /** Whether player may change the block at x, y, z (EntityPlayer.canPlayerEdit; from 1.4 with a side and an item). */
    public static boolean canPlayerEdit(EntityPlayer player, int x, int y, int z)
    {
        return player.canPlayerEdit(x, y, z);
    }

    /** The tint of an item's render pass (Item.getColorFromDamage; getColorFromItemStack from 1.4). */
    public static int itemColor(ItemStack stack, int pass)
    {
        return stack.getItem().getColorFromDamage(stack.getItemDamage(), pass);
    }

    /**
     * Binds the sheet of an item's icon for a render pass (multiPass: the item has two) and gives the icon's corners
     * there (u0, v0, u1, v1), or null if it has none. Up to 1.4 icons are 16 by 16 tiles of terrain.png and items.png.
     */
    public static float[] itemIconUV(Minecraft mc, ItemStack stack, int pass, boolean multiPass)
    {
        int var4 = multiPass ? stack.getItem().getIconFromDamageForRenderPass(stack.getItemDamage(), pass) : stack.getIconIndex();

        if (var4 < 0)
        {
            return null;
        }

        KirCompat.bindTexture(mc, stack.itemID < 256 ? "/terrain.png" : "/gui/items.png");
        float var5 = (float)(var4 % 16) / 16.0F;
        float var6 = (float)(var4 / 16) / 16.0F;
        return new float[] {var5, var6, var5 + 0.0625F, var6 + 0.0625F};
    }

    /** Binds the sign's texture for a tile entity renderer (bindTextureByName("/item/sign.png"); a ResourceLocation from 1.6). */
    public static void bindSignTexture(TileEntitySpecialRenderer renderer)
    {
        renderer.bindTextureByName("/item/sign.png");
    }

    /** The villager of a trading screen (GuiMerchant.func_74199_h; getIMerchant from 1.4). */
    public static IMerchant merchant(GuiMerchant gui)
    {
        return gui.func_74199_h();
    }

    /** The blocks an explosion destroys (Explosion.field_77281_g; affectedBlockPositions from 1.4). */
    public static List explosionBlocks(Explosion explosion)
    {
        return explosion.field_77281_g;
    }

    /** How far an explosion pushes each player, by player (Explosion.func_77277_b). */
    public static Map explosionKnockback(Explosion explosion)
    {
        return explosion.func_77277_b();
    }

    /** Sets the container a container screen shows (GuiContainer.inventorySlots). */
    public static void setContainerOf(GuiContainer gui, Container container)
    {
        gui.inventorySlots = container;
    }

    /** Sets a player's own inventory container (EntityPlayer.inventorySlots; inventoryContainer from 1.4). */
    public static void setInventoryContainer(EntityPlayer player, Container container)
    {
        player.inventorySlots = container;
    }
    /** Sets the metadata at x, y, z, telling neighbours and clients (World.setBlockMetadataWithNotify; with flags 3 from 1.5). */
    public static void setBlockMetadataWithNotify(World world, int x, int y, int z, int meta)
    {
        world.setBlockMetadataWithNotify(x, y, z, meta);
    }

    /** How many ticks between a block's scheduled updates (Block.tickRate; tickRate(World) from 1.5). */
    public static int tickRate(Block block, World world)
    {
        return block.tickRate();
    }

    /** Whether no entity is in a box (World.checkIfAABBIsClear; checkNoEntityCollision from 1.5). */
    public static boolean noEntityIn(World world, AxisAlignedBB box)
    {
        return world.checkIfAABBIsClear(box);
    }
    /** The damage of a recipe ingredient that matches any damage (-1; 32767 from 1.5). */
    public static final int ANY_DAMAGE = -1;

    /** Whether the furnace already smelts an ID (any damage). */
    public static boolean hasSmelting(int id)
    {
        return FurnaceRecipes.smelting().getSmeltingList().containsKey(Integer.valueOf(id));
    }

    /** Makes the furnace smelt an ID (any damage) into output. */
    public static void addSmelting(int id, ItemStack output)
    {
        FurnaceRecipes.smelting().getSmeltingList().put(Integer.valueOf(id), output);
    }

    /** Takes back a smelting recipe addSmelting made, if it is still that one. */
    public static void removeSmelting(int id, ItemStack output)
    {
        Map var2 = FurnaceRecipes.smelting().getSmeltingList();

        if (var2.get(Integer.valueOf(id)) == output)
        {
            var2.remove(Integer.valueOf(id));
        }
    }

    /** Binds the paintings' image (/art/kz.png; a resource from 1.6). */
    public static void bindPaintingTexture(Minecraft mc)
    {
        KirCompat.bindTexture(mc, "/art/kz.png");
    }

    /** EntityLiving.jumpTicks: the ticks until a held jump key jumps again (EntityLiving up to 1.5). */
    public static Field jumpTicksField()
    {
        return KirExtrasUtil.findField(EntityLiving.class, "jumpTicks");
    }

    /** EntityLiving.entityAge: the ticks since a mob last saw a player, for despawning. */
    public static Field entityAgeField()
    {
        return KirExtrasUtil.findField(EntityLiving.class, "entityAge");
    }

    private static final Method methodSpecificInit = KirExtrasUtil.findMethod(SpawnerAnimals.class, "creatureSpecificInit", new Class[] {EntityLiving.class, World.class, Float.TYPE, Float.TYPE, Float.TYPE});

    /**
     * Vanilla's per-mob setup after a natural spawn at x, y, z: SpawnerAnimals.creatureSpecificInit (Forge hooks
     * LivingSpecialSpawnEvent there), or else what it does. Returns the group's spawn data for the next mob (none before 1.6).
     */
    public static Object initSpawnedMob(EntityLiving mob, World world, float x, float y, float z, Object groupData)
    {
        if (methodSpecificInit != null)
        {
            try
            {
                methodSpecificInit.invoke((Object)null, new Object[] {mob, world, Float.valueOf(x), Float.valueOf(y), Float.valueOf(z)});
                return null;
            }
            catch (Exception var7)
            {
                ;
            }
        }

        if (mob instanceof EntitySheep)
        {
            ((EntitySheep)mob).setFleeceColor(EntitySheep.getRandomFleeceColor(world.rand));
        }
        else if (mob instanceof EntityOcelot && world.rand.nextInt(7) == 0)
        {
            for (int var6 = 0; var6 < 2; ++var6)
            {
                EntityOcelot var7 = new EntityOcelot(world);
                var7.setLocationAndAngles((double)x, (double)y, (double)z, mob.rotationYaw, 0.0F);
                var7.setGrowingAge(-24000);
                world.spawnEntityInWorld(var7);
            }
        }

        return null;
    }
    /** A sign's four lines (TileEntitySign.signText; field_145915_a in 1.7's MCP). */
    public static String[] signText(TileEntitySign sign)
    {
        return sign.signText;
    }

    /** Whether a sign still takes its text from a player (TileEntitySign.isEditable). */
    public static boolean isSignEditable(TileEntitySign sign)
    {
        return sign.isEditable();
    }

    public static void setSignEditable(TileEntitySign sign, boolean editable)
    {
        sign.setEditable(editable);
    }

    /** The line of a sign being typed in its screen, or -1 (TileEntitySign.lineBeingEdited). */
    public static int signLineBeingEdited(TileEntitySign sign)
    {
        return sign.lineBeingEdited;
    }

    /** A list of compound tags in tag (NBTTagCompound.getTagList; with the tags' type from 1.7). */
    public static NBTTagList tagList(NBTTagCompound tag, String key)
    {
        return tag.getTagList(key);
    }

    /** The compound tag at index of a list (NBTTagList.tagAt; getCompoundTagAt from 1.7). */
    public static NBTTagCompound compoundAt(NBTTagList list, int index)
    {
        return (NBTTagCompound)list.tagAt(index);
    }

    /** The subtypes of an item (id) a creative tab shows, into out (Item.getSubItems; with the Item from 1.7). */
    public static void subItems(Item item, int id, CreativeTabs tab, List out)
    {
        item.getSubItems(id, tab, out);
    }

    /** Whether a character can be typed in chat and on signs (ChatAllowedCharacters). */
    public static boolean isAllowedChar(char c)
    {
        return ChatAllowedCharacters.allowedCharacters.indexOf(c) >= 0;
    }

    /** Sends a player an explosion (Packet60Explosion; S27PacketExplosion from 1.7). */
    public static void sendExplosion(EntityPlayerMP player, double x, double y, double z, float size, List blocks, Vec3 push)
    {
        KirCompat.netHandler(player).sendPacketToPlayer(new Packet60Explosion(x, y, z, size, blocks, push));
    }

    private static final Field fieldSpecialRenderers = KirExtrasUtil.findField(TileEntityRenderer.class, "specialRendererMap");

    /** The tile entity renderers by tile entity class (TileEntityRenderer's; TileEntityRendererDispatcher's from 1.7), or null. */
    public static Map tileEntityRenderers()
    {
        try
        {
            return fieldSpecialRenderers != null ? (Map)fieldSpecialRenderers.get(TileEntityRenderer.instance) : null;
        }
        catch (IllegalAccessException var1)
        {
            return null;
        }
    }

    /** Gives a tile entity renderer made by Extras what vanilla gives its own when it registers them. */
    public static void attachRenderer(TileEntitySpecialRenderer renderer)
    {
        renderer.setTileEntityRenderer(TileEntityRenderer.instance);
    }

    /** A block's material (Block.blockMaterial; getMaterial() from 1.7). */
    public static Material material(Block block)
    {
        return block.blockMaterial;
    }

    /** The material at x, y, z (World.getBlockMaterial). */
    public static Material materialAt(World world, int x, int y, int z)
    {
        return world.getBlockMaterial(x, y, z);
    }

    /** Whether the block at x, y, z is a full opaque cube (World.isBlockNormalCube). */
    public static boolean isNormalCube(World world, int x, int y, int z)
    {
        return world.isBlockNormalCube(x, y, z);
    }

    /** The block ID at x, y, z of a 16-block section (ExtendedBlockStorage.getExtBlockID). */
    public static int blockIdIn(ExtendedBlockStorage storage, int x, int y, int z)
    {
        return storage.getExtBlockID(x, y, z);
    }

    /** A cocoa pod's age from its metadata (BlockCocoa.func_72219_c). */
    public static int cocoaAge(int meta)
    {
        return BlockCocoa.func_72219_c(meta);
    }

    /** Whether a block is nether wart (BlockNetherStalk; BlockNetherWart from 1.7). */
    public static boolean isNetherWart(Block block)
    {
        return block instanceof BlockNetherStalk;
    }

    /** Whether there is a rail at x, y, z (BlockRail.isRailBlockAt). */
    public static boolean isRailAt(World world, int x, int y, int z)
    {
        return BlockRail.isRailBlockAt(world, x, y, z);
    }

    /** Whether a block ID is a rail (BlockRail.isRailBlock). */
    public static boolean isRail(int id)
    {
        return BlockRail.isRailBlock(id);
    }

    /** Whether a rail keeps its power in metadata bit 8 and never curves (powered, detector rails). */
    public static boolean isPoweredRail(Block block)
    {
        return block instanceof BlockRail && ((BlockRail)block).isPowered();
    }

    /** Lets the blocks an entity is in act on it (Entity.doBlockCollisions: detector rails, pressure plates). */
    public static void doBlockCollisions(Entity entity)
    {
        entity.doBlockCollisions();
    }

    /** GuiMerchant.currentRecipeIndex: the trade shown in a trading screen. */
    public static Field recipeIndexField()
    {
        return KirExtrasUtil.findField(GuiMerchant.class, "currentRecipeIndex");
    }

    /** A container screen's height (GuiContainer.ySize). */
    public static int guiHeight(GuiContainer gui)
    {
        return gui.ySize;
    }
    /** A tile entity's world (TileEntity.worldObj, protected; getWorldObj from 1.4). */
    public static World tileWorld(TileEntity tile)
    {
        return tile.worldObj;
    }
}
