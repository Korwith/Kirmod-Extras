package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * Vanilla names and calls that differ between the Minecraft versions Kirmod Extras supports, behind one API, for
 * what Kirmod's own KirCompat doesn't cover. Each version has its own copy in versions/<version>/src/; shared code
 * calls these instead of the vanilla member, so it compiles for every version. This is the copy for Minecraft 1.7.10.
 *
 * 1.7 made blocks and items registry objects (Extras keeps using their ids through KirCompat), moved networking to
 * Netty, and its MCP (9.08) leaves many members with their searge names (field_145915_a is TileEntitySign's text).
 * Protected members of classes outside net.minecraft.src are reached by reflection here.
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
        return player.canPlayerEdit(x, y, z, 0, player.getCurrentEquippedItem());
    }

    /** The tint of an item's render pass (Item.getColorFromDamage; getColorFromItemStack from 1.4). */
    public static int itemColor(ItemStack stack, int pass)
    {
        return stack.getItem().getColorFromItemStack(stack, pass);
    }

    /**
     * Binds the sheet of an item's icon for a render pass (multiPass: the item has two) and gives the icon's corners
     * there (u0, v0, u1, v1), or null if it has none. From 1.5 icons are Icons of the blocks' or the items' atlas.
     */
    public static float[] itemIconUV(Minecraft mc, ItemStack stack, int pass, boolean multiPass)
    {
        IIcon var4 = multiPass ? stack.getItem().getIconFromDamageForRenderPass(stack.getItemDamage(), pass) : stack.getIconIndex();

        if (var4 == null)
        {
            return null;
        }

        KirCompat.bindTexture(mc, stack.getItemSpriteNumber() == 0 ? "/terrain.png" : "/gui/items.png");
        return new float[] {var4.getMinU(), var4.getMinV(), var4.getMaxU(), var4.getMaxV()};
    }

    /** Binds the sign's texture for a tile entity renderer (bindTextureByName("/item/sign.png"); a ResourceLocation from 1.6). */
    public static void bindSignTexture(TileEntitySpecialRenderer renderer)
    {
        KirCompat.bindTexture(Minecraft.getMinecraft(), "textures/entity/sign.png");
    }

    /** The villager of a trading screen (GuiMerchant.func_74199_h; getIMerchant from 1.4; func_147035_g in 1.7's MCP). */
    public static IMerchant merchant(GuiMerchant gui)
    {
        return gui.func_147035_g();
    }

    /** The blocks an explosion destroys (Explosion.field_77281_g; affectedBlockPositions from 1.4). */
    public static List explosionBlocks(Explosion explosion)
    {
        return explosion.affectedBlockPositions;
    }

    /** How far an explosion pushes each player, by player (Explosion.func_77277_b). */
    public static Map explosionKnockback(Explosion explosion)
    {
        return explosion.func_77277_b();
    }

    /** Sets the container a container screen shows (GuiContainer.inventorySlots; field_147002_h in 1.7's MCP). */
    public static void setContainerOf(GuiContainer gui, Container container)
    {
        gui.field_147002_h = container;
    }

    /** Sets a player's own inventory container (EntityPlayer.inventorySlots; inventoryContainer from 1.4). */
    public static void setInventoryContainer(EntityPlayer player, Container container)
    {
        player.inventoryContainer = container;
    }

    /** Sets the metadata at x, y, z, telling neighbours and clients (World.setBlockMetadataWithNotify; with flags 3 from 1.5). */
    public static void setBlockMetadataWithNotify(World world, int x, int y, int z, int meta)
    {
        world.setBlockMetadataWithNotify(x, y, z, meta, 3);
    }

    /** How many ticks between a block's scheduled updates (Block.tickRate; tickRate(World) from 1.5; func_149738_a in 1.7's MCP). */
    public static int tickRate(Block block, World world)
    {
        return block.func_149738_a(world);
    }

    /** Whether no entity is in a box (World.checkIfAABBIsClear; checkNoEntityCollision from 1.5). */
    public static boolean noEntityIn(World world, AxisAlignedBB box)
    {
        return world.checkNoEntityCollision(box);
    }

    /** The damage of a recipe ingredient that matches any damage (-1; 32767 from 1.5). */
    public static final int ANY_DAMAGE = 32767;

    /** Whether the furnace already smelts an ID (any damage; from 1.7 the furnace's recipes are keyed by ItemStack). */
    public static boolean hasSmelting(int id)
    {
        return FurnaceRecipes.smelting().func_151395_a(KirCompat.stack(id, 1, 0)) != null;
    }

    /** Makes the furnace smelt an ID (any damage) into output. */
    public static void addSmelting(int id, ItemStack output)
    {
        FurnaceRecipes.smelting().getSmeltingList().put(KirCompat.stack(id, 1, ANY_DAMAGE), output);
    }

    /** Takes back a smelting recipe addSmelting made, if it is still that one. */
    public static void removeSmelting(int id, ItemStack output)
    {
        Iterator var2 = FurnaceRecipes.smelting().getSmeltingList().entrySet().iterator();

        while (var2.hasNext())
        {
            Map.Entry var3 = (Map.Entry)var2.next();

            if (var3.getValue() == output)
            {
                var2.remove();
            }
        }
    }

    /** Binds the paintings' image (/art/kz.png; a resource from 1.6). */
    public static void bindPaintingTexture(Minecraft mc)
    {
        KirCompat.bindTexture(mc, "textures/painting/paintings_kristoffer_zetterstrand.png");
    }

    /** EntityLivingBase.jumpTicks: the ticks until a held jump key jumps again (EntityLivingBase from 1.6). */
    public static Field jumpTicksField()
    {
        return KirExtrasUtil.findField(EntityLivingBase.class, "jumpTicks");
    }

    /** EntityLivingBase.entityAge: the ticks since a mob last saw a player, for despawning. */
    public static Field entityAgeField()
    {
        return KirExtrasUtil.findField(EntityLivingBase.class, "entityAge");
    }

    /** Vanilla's per-mob setup after a natural spawn (EntityLiving.onSpawnWithEgg from 1.6), handing on the group's data. */
    public static Object initSpawnedMob(EntityLiving mob, World world, float x, float y, float z, Object groupData)
    {
        return mob.onSpawnWithEgg((IEntityLivingData)groupData);
    }

    /** A sign's four lines (TileEntitySign.signText; field_145915_a in 1.7's MCP). */
    public static String[] signText(TileEntitySign sign)
    {
        return sign.field_145915_a;
    }

    /** Whether a sign still takes its text from a player (TileEntitySign.isEditable; func_145914_a in 1.7's MCP). */
    public static boolean isSignEditable(TileEntitySign sign)
    {
        return sign.func_145914_a();
    }

    public static void setSignEditable(TileEntitySign sign, boolean editable)
    {
        sign.func_145913_a(editable);
    }

    /** The line of a sign being typed in its screen, or -1 (TileEntitySign.lineBeingEdited; field_145918_i in 1.7's MCP). */
    public static int signLineBeingEdited(TileEntitySign sign)
    {
        return sign.field_145918_i;
    }

    /** A list of compound tags in tag (NBTTagCompound.getTagList; with the tags' type from 1.7, 10 for compounds). */
    public static NBTTagList tagList(NBTTagCompound tag, String key)
    {
        return tag.getTagList(key, 10);
    }

    /** The compound tag at index of a list (NBTTagList.tagAt; getCompoundTagAt from 1.7). */
    public static NBTTagCompound compoundAt(NBTTagList list, int index)
    {
        return list.getCompoundTagAt(index);
    }

    /** The subtypes of an item (id) a creative tab shows, into out (Item.getSubItems; with the Item from 1.7). */
    public static void subItems(Item item, int id, CreativeTabs tab, List out)
    {
        item.getSubItems(item, tab, out);
    }

    /** Whether a character can be typed in chat and on signs (ChatAllowedCharacters). */
    public static boolean isAllowedChar(char c)
    {
        return ChatAllowedCharacters.isAllowedCharacter(c);
    }

    /** Sends a player an explosion (Packet60Explosion; S27PacketExplosion from 1.7). */
    public static void sendExplosion(EntityPlayerMP player, double x, double y, double z, float size, List blocks, Vec3 push)
    {
        KirCompat.netHandler(player).sendPacket(new S27PacketExplosion(x, y, z, size, blocks, push));
    }

    private static final Field fieldSpecialRenderers = KirExtrasUtil.findField(TileEntityRendererDispatcher.class, "mapSpecialRenderers");

    /** The tile entity renderers by tile entity class (TileEntityRenderer's; TileEntityRendererDispatcher's from 1.7), or null. */
    public static Map tileEntityRenderers()
    {
        try
        {
            return fieldSpecialRenderers != null ? (Map)fieldSpecialRenderers.get(TileEntityRendererDispatcher.instance) : null;
        }
        catch (IllegalAccessException var1)
        {
            return null;
        }
    }

    /** Gives a tile entity renderer made by Extras what vanilla gives its own when it registers them. */
    public static void attachRenderer(TileEntitySpecialRenderer renderer)
    {
        renderer.func_147497_a(TileEntityRendererDispatcher.instance);
    }

    /** A block's material (Block.blockMaterial; getMaterial() from 1.7). */
    public static Material material(Block block)
    {
        return block.getMaterial();
    }

    /** The material at x, y, z (World.getBlockMaterial; the block's from 1.7). */
    public static Material materialAt(World world, int x, int y, int z)
    {
        return world.getBlock(x, y, z).getMaterial();
    }

    /** Whether the block at x, y, z is a full opaque cube (World.isBlockNormalCube; the block's from 1.7). */
    public static boolean isNormalCube(World world, int x, int y, int z)
    {
        return world.getBlock(x, y, z).isNormalCube();
    }

    /** The block ID at x, y, z of a 16-block section (ExtendedBlockStorage.getExtBlockID; the block from 1.7). */
    public static int blockIdIn(ExtendedBlockStorage storage, int x, int y, int z)
    {
        return Block.getIdFromBlock(storage.func_150819_a(x, y, z));
    }

    /** A cocoa pod's age from its metadata (BlockCocoa.func_72219_c; func_149987_c in 1.7's MCP). */
    public static int cocoaAge(int meta)
    {
        return BlockCocoa.func_149987_c(meta);
    }

    /** Whether a block is nether wart (BlockNetherStalk; BlockNetherWart from 1.7). */
    public static boolean isNetherWart(Block block)
    {
        return block instanceof BlockNetherWart;
    }

    /** Whether there is a rail at x, y, z (BlockRailBase.func_150049_b_ in 1.7's MCP). */
    public static boolean isRailAt(World world, int x, int y, int z)
    {
        return BlockRailBase.func_150049_b_(world, x, y, z);
    }

    /** Whether a block ID is a rail (BlockRailBase.func_150051_a in 1.7's MCP, which takes the block). */
    public static boolean isRail(int id)
    {
        Block var1 = KirCompat.block(id);
        return var1 != null && BlockRailBase.func_150051_a(var1);
    }

    /** Whether a rail keeps its power in metadata bit 8 and never curves (powered, detector, activator rails). */
    public static boolean isPoweredRail(Block block)
    {
        return block instanceof BlockRailBase && ((BlockRailBase)block).func_150050_e();
    }

    private static final Method methodBlockCollisions = KirExtrasUtil.findMethod(Entity.class, "func_145775_I");

    /** Lets the blocks an entity is in act on it (Entity.doBlockCollisions; func_145775_I in 1.7's MCP, protected). */
    public static void doBlockCollisions(Entity entity)
    {
        if (methodBlockCollisions != null)
        {
            try
            {
                methodBlockCollisions.invoke(entity, new Object[0]);
            }
            catch (Exception var2)
            {
                KirUtil.log("Could not run an entity's block collisions", var2);
            }
        }
    }

    /** GuiMerchant.currentRecipeIndex: the trade shown in a trading screen (field_147041_z in 1.7's MCP). */
    public static Field recipeIndexField()
    {
        return KirExtrasUtil.findField(GuiMerchant.class, "field_147041_z");
    }

    private static final Field fieldGuiHeight = KirExtrasUtil.findField(GuiContainer.class, "field_147000_g");

    /** A container screen's height (GuiContainer.ySize; field_147000_g in 1.7's MCP, protected). */
    public static int guiHeight(GuiContainer gui)
    {
        return KirUtil.getInt(fieldGuiHeight, gui, 166);
    }
    /** A tile entity's world (TileEntity.worldObj, protected; getWorldObj from 1.4). */
    public static World tileWorld(TileEntity tile)
    {
        return tile.getWorldObj();
    }
}
