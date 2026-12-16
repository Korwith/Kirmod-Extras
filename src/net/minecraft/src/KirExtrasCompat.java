package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
//#if MC >= 1.3
import java.util.Iterator;
import net.minecraft.server.MinecraftServer;
//#endif

/**
 * Vanilla names and calls that differ between the Minecraft versions Kirmod Extras supports, behind one API, for
 * what Kirmod's own KirCompat doesn't cover: shared code calls these instead of the vanilla member, so it compiles for
 * every version. Where the versions differ, each one's call is here between //#if MC lines (see Kirmod's ci/layout.py).
 *
 * 1.7 made blocks and items registry objects (Extras keeps using their ids through KirCompat), moved networking to
 * Netty, and its MCP (9.08) leaves many members with their searge names (field_145915_a is TileEntitySign's text).
 * Protected members of classes outside net.minecraft.src are reached by reflection here.
 *
 * To add one: add the method here once; where versions call vanilla differently, give each its call under //#if MC.
 */
public final class KirExtrasCompat
{
//#if MC == 1.6.4
    private static final ResourceLocation SIGN_TEXTURE = new ResourceLocation("textures/entity/sign.png");

//#endif
    private KirExtrasCompat()
    {
    }

    /** Whether player may change the block at x, y, z (EntityPlayer.canPlayerEdit; from 1.4 with a side and an item). */
    public static boolean canPlayerEdit(EntityPlayer player, int x, int y, int z)
    {
//#if MC < 1.1
        return true;
//#elif MC < 1.4
        return player.canPlayerEdit(x, y, z);
//#else
        return player.canPlayerEdit(x, y, z, 0, player.getCurrentEquippedItem());
//#endif
    }

    /** Lets an entity move through blocks or not (Entity.noClip; field_633_aN in Alpha 1.1.2). */
    public static void setNoClip(Entity entity, boolean noClip)
    {
//#if MC < a1.2
        entity.field_633_aN = noClip;
//#else
        entity.noClip = noClip;
//#endif
    }

    /** How far an entity's position is above the bottom of its box (Entity.yOffset; field_645_aB in Alpha 1.1.2). */
    public static float yOffset(Entity entity)
    {
//#if MC < a1.2
        return entity.field_645_aB;
//#else
        return entity.yOffset;
//#endif
    }

    /** A stack's damage or subtype (ItemStack.getItemDamage; Alpha has only the itemDamage field). */
    public static int itemDamage(ItemStack stack)
    {
//#if MC < a1.2
        return stack.itemDmg;
//#elif MC < b1.0
        return stack.itemDamage;
//#else
        return stack.getItemDamage();
//#endif
    }

    /** Sets a stack's damage (ItemStack.setItemDamage; Alpha has only the itemDamage field). */
    public static void setItemDamage(ItemStack stack, int damage)
    {
//#if MC < a1.2
        stack.itemDmg = damage;
//#elif MC < b1.0
        stack.itemDamage = damage;
//#else
        stack.setItemDamage(damage);
//#endif
    }

    /** Whether a stack's item wears out (ItemStack.isItemStackDamageable; in Alpha, whether it has a max damage). */
    public static boolean isDamageable(ItemStack stack)
    {
//#if MC < b1.0
        return stack.getMaxDamage() > 0;
//#else
        return stack.isItemStackDamageable();
//#endif
    }

    /** Whether an item's damage is a subtype (Item.getHasSubtypes; no item has subtypes in Alpha). */
    public static boolean hasSubtypes(Item item)
    {
//#if MC < b1.0
        return false;
//#else
        return item.getHasSubtypes();
//#endif
    }

//#if MC < b1.0
    private static final Field fieldMaxStackSize = KirExtrasUtil.findField(Item.class, "maxStackSize");

//#endif
    /** Sets how many of an item stack together (Item.setMaxStackSize; Alpha's maxStackSize is protected and has no setter). */
    public static void setMaxStackSize(Item item, int size)
    {
//#if MC < b1.0
        KirUtil.setInt(fieldMaxStackSize, item, size);
//#else
        item.setMaxStackSize(size);
//#endif
    }

    /** The tint of an item's render pass (Item.getColorFromDamage; getColorFromItemStack from 1.4). */
    public static int itemColor(ItemStack stack, int pass)
    {
//#if MC < b1.0
        return 16777215;
//#elif MC < 1.1
        return stack.getItem().getColorFromDamage(stack.getItemDamage());
//#elif MC < 1.4
        return stack.getItem().getColorFromDamage(stack.getItemDamage(), pass);
//#else
        return stack.getItem().getColorFromItemStack(stack, pass);
//#endif
    }

    /**
     * Binds the sheet of an item's icon for a render pass (multiPass: the item has two) and gives the icon's corners there
     * (u0, v0, u1, v1), or null if it has none. Before 1.1 no item has two passes, and before 1.3 the pass's icon is
     * Item.func_46057_a. Up to 1.4 icons are 16 by 16 tiles of terrain.png and items.png; from 1.5 they are Icons of the
     * blocks' or the items' atlas.
     */
    public static float[] itemIconUV(Minecraft mc, ItemStack stack, int pass, boolean multiPass)
    {
//#if MC < 1.1
        int var4 = stack.getIconIndex();
//#elif MC < 1.3
        int var4 = multiPass ? stack.getItem().func_46057_a(stack.getItemDamage(), pass) : stack.getIconIndex();
//#elif MC < 1.5
        int var4 = multiPass ? stack.getItem().getIconFromDamageForRenderPass(stack.getItemDamage(), pass) : stack.getIconIndex();
//#elif MC < 1.7
        Icon var4 = multiPass ? stack.getItem().getIconFromDamageForRenderPass(stack.getItemDamage(), pass) : stack.getIconIndex();
//#else
        IIcon var4 = multiPass ? stack.getItem().getIconFromDamageForRenderPass(stack.getItemDamage(), pass) : stack.getIconIndex();
//#endif

//#if MC < 1.5
        if (var4 < 0)
//#else
        if (var4 == null)
//#endif
        {
            return null;
        }

//#if MC < 1.5
        KirCompat.bindTexture(mc, stack.itemID < 256 ? "/terrain.png" : "/gui/items.png");
        float var5 = (float)(var4 % 16) / 16.0F;
        float var6 = (float)(var4 / 16) / 16.0F;
        return new float[] {var5, var6, var5 + 0.0625F, var6 + 0.0625F};
//#else
        KirCompat.bindTexture(mc, stack.getItemSpriteNumber() == 0 ? "/terrain.png" : "/gui/items.png");
        return new float[] {var4.getMinU(), var4.getMinV(), var4.getMaxU(), var4.getMaxV()};
//#endif
    }

//#if MC >= 1.3
    /** Binds the sign's texture for a tile entity renderer (bindTextureByName("/item/sign.png"); a ResourceLocation from 1.6). */
    public static void bindSignTexture(TileEntitySpecialRenderer renderer)
    {
//#endif
//#if MC >= 1.3 && MC < 1.6
        renderer.bindTextureByName("/item/sign.png");
//#elif MC == 1.6.4
        renderer.bindTexture(SIGN_TEXTURE);
//#elif MC >= 1.7
        KirCompat.bindTexture(Minecraft.getMinecraft(), "textures/entity/sign.png");
//#endif
//#if MC >= 1.3
    }

//#endif
    /** The villager of a trading screen (GuiMerchant.func_74199_h; getIMerchant from 1.4; func_147035_g in 1.7's MCP). */
//#if MC >= 1.3
    public static IMerchant merchant(GuiMerchant gui)
    {
//#endif
//#if MC == 1.3.2
        return gui.func_74199_h();
//#elif MC >= 1.4 && MC < 1.7
        return gui.getIMerchant();
//#elif MC >= 1.7
        return gui.func_147035_g();
//#endif
//#if MC >= 1.3
    }

    /** The blocks an explosion destroys (Explosion.field_77281_g; affectedBlockPositions from 1.4). */
    public static List explosionBlocks(Explosion explosion)
    {
//#endif
//#if MC == 1.3.2
        return explosion.field_77281_g;
//#elif MC >= 1.4
        return explosion.affectedBlockPositions;
//#endif
//#if MC >= 1.3
    }

    /** How far an explosion pushes each player, by player (Explosion.func_77277_b). */
    public static Map explosionKnockback(Explosion explosion)
    {
        return explosion.func_77277_b();
    }

//#endif
//#if MC >= b1.0
    /** Sets the container a container screen shows (GuiContainer.inventorySlots; field_147002_h in 1.7's MCP). */
    public static void setContainerOf(GuiContainer gui, Container container)
    {
//#endif
//#if MC >= b1.0 && MC < 1.7
        gui.inventorySlots = container;
//#elif MC >= 1.7
        gui.field_147002_h = container;
//#endif
//#if MC >= b1.0
    }

//#endif
//#if MC < 1.3
    /** Binds the sign's texture for a tile entity renderer (bindTextureByName("/item/sign.png"); a ResourceLocation from 1.6). */
    public static void bindSignTexture(TileEntitySpecialRenderer renderer)
    {
        renderer.bindTextureByName("/item/sign.png");
    }

//#endif
//#if MC >= b1.0
    /** Sets a player's own inventory container (EntityPlayer.inventorySlots; inventoryContainer from 1.4). */
    public static void setInventoryContainer(EntityPlayer player, Container container)
    {
//#if MC < 1.4
        player.inventorySlots = container;
//#else
        player.inventoryContainer = container;
//#endif
    }
//#endif

    /** Sets the metadata at x, y, z, telling neighbours and clients (World.setBlockMetadataWithNotify; with flags 3 from 1.5). */
    public static void setBlockMetadataWithNotify(World world, int x, int y, int z, int meta)
    {
//#if MC < 1.5
        world.setBlockMetadataWithNotify(x, y, z, meta);
//#else
        world.setBlockMetadataWithNotify(x, y, z, meta, 3);
//#endif
    }

    /** How many ticks between a block's scheduled updates (Block.tickRate; tickRate(World) from 1.5; func_149738_a in 1.7's MCP). */
    public static int tickRate(Block block, World world)
    {
//#if MC < 1.5
        return block.tickRate();
//#elif MC < 1.7
        return block.tickRate(world);
//#else
        return block.func_149738_a(world);
//#endif
    }

    /** Whether no entity is in a box (World.checkIfAABBIsClear; checkNoEntityCollision from 1.5). */
    public static boolean noEntityIn(World world, AxisAlignedBB box)
    {
//#if MC < 1.5
        return world.checkIfAABBIsClear(box);
//#else
        return world.checkNoEntityCollision(box);
//#endif
    }

    /** The damage of a recipe ingredient that matches any damage (-1; 32767 from 1.5). */
//#if MC < 1.5
    public static final int ANY_DAMAGE = -1;
//#else
    public static final int ANY_DAMAGE = 32767;
//#endif

//#if MC >= b1.0
    /** Whether the furnace already smelts an ID (any damage; from 1.7 the furnace's recipes are keyed by ItemStack). */
    public static boolean hasSmelting(int id)
    {
//#if MC < 1.7
        return FurnaceRecipes.smelting().getSmeltingList().containsKey(Integer.valueOf(id));
//#else
        return FurnaceRecipes.smelting().func_151395_a(KirCompat.stack(id, 1, 0)) != null;
//#endif
    }
//#endif

//#if MC >= b1.0
    /** Makes the furnace smelt an ID (any damage) into output. */
    public static void addSmelting(int id, ItemStack output)
    {
//#if MC < 1.7
        FurnaceRecipes.smelting().getSmeltingList().put(Integer.valueOf(id), output);
//#else
        FurnaceRecipes.smelting().getSmeltingList().put(KirCompat.stack(id, 1, ANY_DAMAGE), output);
//#endif
    }
//#endif

//#if MC >= b1.0
    /** Takes back a smelting recipe addSmelting made, if it is still that one. */
    public static void removeSmelting(int id, ItemStack output)
    {
//#if MC < 1.7
        Map var2 = FurnaceRecipes.smelting().getSmeltingList();
//#else
        Iterator var2 = FurnaceRecipes.smelting().getSmeltingList().entrySet().iterator();
//#endif

//#if MC < 1.7
        if (var2.get(Integer.valueOf(id)) == output)
//#else
        while (var2.hasNext())
//#endif
        {
//#if MC < 1.7
            var2.remove(Integer.valueOf(id));
//#else
            Map.Entry var3 = (Map.Entry)var2.next();

            if (var3.getValue() == output)
            {
                var2.remove();
            }
//#endif
        }
    }
//#endif

//#if MC < 1.3
    /** Sets the experience smelting gives for output: none before 1.3, whose furnace has no experience per recipe. */
//#elif MC < 1.7
    /** FurnaceRecipes.experienceList: the experience smelting gives, by output item ID (private, with no setter). */
//#else
    /** FurnaceRecipes.experienceList: the experience smelting gives, by output ItemStack from 1.7 (private, with no setter). */
//#endif
//#if MC >= 1.3
    private static final Field fieldSmeltingXp = KirExtrasUtil.findField(FurnaceRecipes.class, "experienceList");

    /** Sets the experience smelting gives for output (per item, like vanilla's 0.3 for a brick). */
//#endif
    public static void setSmeltingXp(ItemStack output, float xp)
    {
//#if MC >= 1.3
        Map var2 = smeltingXp();

        if (var2 != null)
        {
//#endif
//#if MC >= 1.3 && MC < 1.7
            var2.put(Integer.valueOf(KirCompat.itemId(output)), Float.valueOf(xp));
//#elif MC >= 1.7
            var2.put(output, Float.valueOf(xp));
//#endif
//#if MC >= 1.3
        }
//#endif
    }

    /** Takes back what setSmeltingXp set for output. */
    public static void removeSmeltingXp(ItemStack output)
    {
//#if MC >= 1.3
        Map var1 = smeltingXp();

        if (var1 != null)
        {
//#endif
//#if MC >= 1.3 && MC < 1.7
            var1.remove(Integer.valueOf(KirCompat.itemId(output)));
//#elif MC >= 1.7
            var1.remove(output);
//#endif
//#if MC >= 1.3
        }
    }

    private static Map smeltingXp()
    {
        try
        {
            return fieldSmeltingXp != null ? (Map)fieldSmeltingXp.get(FurnaceRecipes.smelting()) : null;
        }
        catch (IllegalAccessException var1)
        {
            return null;
        }
//#endif
    }

    /** Binds the paintings' image (/art/kz.png; a resource from 1.6). */
    public static void bindPaintingTexture(Minecraft mc)
    {
//#if MC < 1.6
        KirCompat.bindTexture(mc, "/art/kz.png");
//#else
        KirCompat.bindTexture(mc, "textures/painting/paintings_kristoffer_zetterstrand.png");
//#endif
//#if MC >= 1.0
    }

//#endif
    /** EntityLivingBase.jumpTicks: the ticks until a held jump key jumps again (EntityLivingBase from 1.6). */
//#if MC >= 1.0
    public static Field jumpTicksField()
    {
//#endif
//#if MC >= 1.0 && MC < 1.2
        return KirExtrasUtil.findField(EntityLiving.class, "field_39003_d");
//#elif MC >= 1.2 && MC < 1.6
        return KirExtrasUtil.findField(EntityLiving.class, "jumpTicks");
//#elif MC >= 1.6
        return KirExtrasUtil.findField(EntityLivingBase.class, "jumpTicks");
//#endif
    }

//#if MC >= b1.0
    /** EntityLivingBase.entityAge: the ticks since a mob last saw a player, for despawning. */
    public static Field entityAgeField()
    {
//#if MC < 1.6
        return KirExtrasUtil.findField(EntityLiving.class, "entityAge");
//#else
        return KirExtrasUtil.findField(EntityLivingBase.class, "entityAge");
//#endif
    }
//#endif

//#if MC >= b1.0 && MC < 1.6
    private static final Method methodSpecificInit = KirExtrasUtil.findMethod(SpawnerAnimals.class, "creatureSpecificInit", new Class[] {EntityLiving.class, World.class, Float.TYPE, Float.TYPE, Float.TYPE});

//#endif
//#if MC >= b1.0
    /**
     * Vanilla's per-mob setup after a natural spawn at x, y, z: SpawnerAnimals.creatureSpecificInit (Forge hooks
     * LivingSpecialSpawnEvent there), or else EntityLiving.initCreature, which it calls; from 1.6
     * EntityLiving.onSpawnWithEgg. Returns the group's spawn data for the next mob (none before 1.6).
     */
    public static Object initSpawnedMob(EntityLiving mob, World world, float x, float y, float z, Object groupData)
    {
//#if MC < 1.6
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

//#endif
//#if MC < 1.4
        if (mob instanceof EntitySheep)
        {
            ((EntitySheep)mob).setFleeceColor(EntitySheep.getRandomFleeceColor(world.rand));
//#endif
//#if MC >= 1.2 && MC < 1.4
        }
        else if (mob instanceof EntityOcelot && world.rand.nextInt(7) == 0)
        {
            for (int var6 = 0; var6 < 2; ++var6)
            {
                EntityOcelot var7 = new EntityOcelot(world);
                var7.setLocationAndAngles((double)x, (double)y, (double)z, mob.rotationYaw, 0.0F);
//#if MC < 1.2.4
                var7.func_48122_d(-24000);
//#else
                var7.setGrowingAge(-24000);
//#endif
                world.spawnEntityInWorld(var7);
            }
//#endif
//#if MC < 1.4
        }

//#elif MC < 1.6
        mob.initCreature();
//#endif
//#if MC < 1.6
        return null;
//#elif MC < 1.7
        return mob.onSpawnWithEgg((EntityLivingData)groupData);
//#else
        return mob.onSpawnWithEgg((IEntityLivingData)groupData);
//#endif
    }
//#endif

    /** A sign's four lines (TileEntitySign.signText; field_145915_a in 1.7's MCP). */
    public static String[] signText(TileEntitySign sign)
    {
//#if MC < 1.7
        return sign.signText;
//#else
        return sign.field_145915_a;
//#endif
    }

//#if MC < 1.3
    /**
     * Whether a sign still takes its text from a player: before 1.3 a singleplayer world is the client's own, so its
     * signs are written directly and never locked.
     */
//#elif MC < 1.7
    /** Whether a sign still takes its text from a player (TileEntitySign.isEditable). */
//#else
    /** Whether a sign still takes its text from a player (TileEntitySign.isEditable; func_145914_a in 1.7's MCP). */
//#endif
    public static boolean isSignEditable(TileEntitySign sign)
    {
//#if MC < 1.3
        return true;
//#elif MC < 1.7
        return sign.isEditable();
//#else
        return sign.func_145914_a();
//#endif
    }

    public static void setSignEditable(TileEntitySign sign, boolean editable)
    {
//#if MC >= 1.3 && MC < 1.7
        sign.setEditable(editable);
//#elif MC >= 1.7
        sign.func_145913_a(editable);
//#endif
    }

    /** The line of a sign being typed in its screen, or -1 (TileEntitySign.lineBeingEdited; field_145918_i in 1.7's MCP). */
    public static int signLineBeingEdited(TileEntitySign sign)
    {
//#if MC < 1.7
        return sign.lineBeingEdited;
//#else
        return sign.field_145918_i;
//#endif
    }

    /** A list of compound tags in tag (NBTTagCompound.getTagList; with the tags' type from 1.7, 10 for compounds). */
    public static NBTTagList tagList(NBTTagCompound tag, String key)
    {
//#if MC < 1.7
        return tag.getTagList(key);
//#else
        return tag.getTagList(key, 10);
//#endif
    }

    /** The compound tag at index of a list (NBTTagList.tagAt; getCompoundTagAt from 1.7). */
    public static NBTTagCompound compoundAt(NBTTagList list, int index)
    {
//#if MC < 1.7
        return (NBTTagCompound)list.tagAt(index);
//#else
        return list.getCompoundTagAt(index);
//#endif
    }

//#if MC < 1.3
    /** Blocks that are the placed form of an item of their own (bed, redstone, door, sign, sugar cane...) or never an item. */
    private static final int[] TECHNICAL_BLOCKS = new int[] {26, 34, 36, 55, 59, 62, 63, 64, 68, 71, 74, 75, 76, 83, 90, 92, 93, 94, 104, 105, 115, 117, 118, 119, 124};

//#endif
    /** Whether the creative inventory lists an item (it has a creative tab, from 1.3; before 1.3 all but technical blocks). */
    public static boolean inCreativeInventory(Item item)
    {
//#if MC < 1.3
        int var1 = KirCompat.itemID(item);

        for (int var2 = 0; var2 < TECHNICAL_BLOCKS.length; ++var2)
        {
            if (TECHNICAL_BLOCKS[var2] == var1)
            {
                return false;
            }
        }

        return true;
//#else
        return item.getCreativeTab() != null;
//#endif
    }

//#if MC < 1.3
    /** The subtypes of an item (id), into out: before 1.3, which has no creative tabs to list them, damage 0 to 15. */
//#else
    /** The subtypes of an item (id) its creative tab shows, into out (Item.getSubItems; with the Item from 1.7). */
//#endif
    public static void subItems(Item item, int id, List out)
    {
//#if MC < 1.3
        for (int var3 = 0; var3 < 16; ++var3)
        {
            out.add(KirCompat.stack(id, 1, var3));
        }
//#elif MC < 1.7
        item.getSubItems(id, item.getCreativeTab(), out);
//#else
        item.getSubItems(item, item.getCreativeTab(), out);
//#endif
    }

//#if MC < b1.0
    /** What Alpha's sign screen lets you type (GuiEditSign.keyTyped has the list itself: there is no ChatAllowedCharacters). */
    private static final String ALPHA_ALLOWED_CHARS = " !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_'abcdefghijklmnopqrstuvwxyz{|}~\u2302\u00c7\u00fc\u00e9\u00e2\u00e4\u00e0\u00e5\u00e7\u00ea\u00eb\u00e8\u00ef\u00ee\u00ec\u00c4\u00c5\u00c9\u00e6\u00c6\u00f4\u00f6\u00f2\u00fb\u00f9\u00ff\u00d6\u00dc\u00f8\u00a3\u00d8\u00d7\u0192\u00e1\u00ed\u00f3\u00fa\u00f1\u00d1\u00aa\u00ba\u00bf\u00ae\u00ac\u00bd\u00bc\u00a1\u00ab\u00bb";

//#endif
    /** Whether a character can be typed in chat and on signs (ChatAllowedCharacters). */
    public static boolean isAllowedChar(char c)
    {
//#if MC < b1.0
        return ALPHA_ALLOWED_CHARS.indexOf(c) >= 0;
//#elif MC < 1.7
        return ChatAllowedCharacters.allowedCharacters.indexOf(c) >= 0;
//#else
        return ChatAllowedCharacters.isAllowedCharacter(c);
//#endif
//#if MC >= 1.3
    }

    /** Sends a player an explosion (Packet60Explosion; S27PacketExplosion from 1.7). */
    public static void sendExplosion(EntityPlayerMP player, double x, double y, double z, float size, List blocks, Vec3 push)
    {
//#endif
//#if MC >= 1.3 && MC < 1.7
        KirCompat.netHandler(player).sendPacketToPlayer(new Packet60Explosion(x, y, z, size, blocks, push));
//#elif MC >= 1.7
        KirCompat.netHandler(player).sendPacket(new S27PacketExplosion(x, y, z, size, blocks, push));
//#endif
    }

//#if MC < 1.7
    private static final Field fieldSpecialRenderers = KirExtrasUtil.findField(TileEntityRenderer.class, "specialRendererMap");
//#else
    private static final Field fieldSpecialRenderers = KirExtrasUtil.findField(TileEntityRendererDispatcher.class, "mapSpecialRenderers");
//#endif

    /** The tile entity renderers by tile entity class (TileEntityRenderer's; TileEntityRendererDispatcher's from 1.7), or null. */
    public static Map tileEntityRenderers()
    {
        try
        {
//#if MC < 1.7
            return fieldSpecialRenderers != null ? (Map)fieldSpecialRenderers.get(TileEntityRenderer.instance) : null;
//#else
            return fieldSpecialRenderers != null ? (Map)fieldSpecialRenderers.get(TileEntityRendererDispatcher.instance) : null;
//#endif
        }
        catch (IllegalAccessException var1)
        {
            return null;
        }
    }

    /** Gives a tile entity renderer made by Extras what vanilla gives its own when it registers them. */
    public static void attachRenderer(TileEntitySpecialRenderer renderer)
    {
//#if MC < 1.7
        renderer.setTileEntityRenderer(TileEntityRenderer.instance);
//#else
        renderer.func_147497_a(TileEntityRendererDispatcher.instance);
//#endif
    }

    /** A block's material (Block.blockMaterial; getMaterial() from 1.7). */
    public static Material material(Block block)
    {
//#if MC < 1.7
        return block.blockMaterial;
//#else
        return block.getMaterial();
//#endif
    }

    /** The material at x, y, z (World.getBlockMaterial; the block's from 1.7). */
    public static Material materialAt(World world, int x, int y, int z)
    {
//#if MC < 1.7
        return world.getBlockMaterial(x, y, z);
//#else
        return world.getBlock(x, y, z).getMaterial();
//#endif
    }

//#if MC >= b1.0
    /** Whether the block at x, y, z is a full opaque cube (World.isBlockNormalCube; the block's from 1.7). */
    public static boolean isNormalCube(World world, int x, int y, int z)
    {
//#if MC < 1.7
        return world.isBlockNormalCube(x, y, z);
//#else
        return world.getBlock(x, y, z).isNormalCube();
//#endif
    }
//#endif

    /** The block ID at x, y, z of a 16-block section (ExtendedBlockStorage.getExtBlockID; the block from 1.7). */
//#if MC >= 1.2
    public static int blockIdIn(ExtendedBlockStorage storage, int x, int y, int z)
    {
//#endif
//#if MC >= 1.2 && MC < 1.2.4
        return storage.func_48703_a(x, y, z);
//#elif MC >= 1.2 && MC < 1.7
        return storage.getExtBlockID(x, y, z);
//#elif MC >= 1.7
        return Block.getIdFromBlock(storage.func_150819_a(x, y, z));
//#endif
//#if MC >= 1.2
    }

//#endif
//#if MC < 1.3
    /** Whether a block is a cocoa pod (BlockCocoa; cocoa pods came with 1.3). */
    public static boolean isCocoa(Block block)
    {
        return false;
    }

    /** A cocoa pod's age from its metadata (BlockCocoa.func_72219_c; cocoa pods came with 1.3). */
//#elif MC < 1.7
    /** A cocoa pod's age from its metadata (BlockCocoa.func_72219_c). */
//#else
    /** A cocoa pod's age from its metadata (BlockCocoa.func_72219_c; func_149987_c in 1.7's MCP). */
//#endif
    public static int cocoaAge(int meta)
    {
//#if MC < 1.3
        return 0;
//#elif MC < 1.7
        return BlockCocoa.func_72219_c(meta);
//#else
        return BlockCocoa.func_149987_c(meta);
//#endif
    }

    /** Whether a block is nether wart (BlockNetherStalk; BlockNetherWart from 1.7). */
    public static boolean isNetherWart(Block block)
    {
//#if MC < 1.0
        return false;
//#elif MC < 1.7
        return block instanceof BlockNetherStalk;
//#else
        return block instanceof BlockNetherWart;
//#endif
    }

    /** Whether there is a rail at x, y, z (BlockRailBase.func_150049_b_ in 1.7's MCP). */
    public static boolean isRailAt(World world, int x, int y, int z)
    {
//#if MC < b1.0
        return world.getBlockId(x, y, z) == Block.minecartTrack.blockID;
//#elif MC < 1.5
        return BlockRail.isRailBlockAt(world, x, y, z);
//#elif MC < 1.7
        return BlockRailBase.isRailBlockAt(world, x, y, z);
//#else
        return BlockRailBase.func_150049_b_(world, x, y, z);
//#endif
    }

    /** Whether a block ID is a rail (BlockRailBase.func_150051_a in 1.7's MCP, which takes the block). */
    public static boolean isRail(int id)
    {
//#if MC < b1.0
        return id == Block.minecartTrack.blockID;
//#elif MC < 1.5
        return BlockRail.isRailBlock(id);
//#elif MC < 1.7
        return BlockRailBase.isRailBlock(id);
//#else
        Block var1 = KirCompat.block(id);
        return var1 != null && BlockRailBase.func_150051_a(var1);
//#endif
    }

    /** Whether a rail keeps its power in metadata bit 8 and never curves (powered, detector, activator rails). */
    public static boolean isPoweredRail(Block block)
    {
//#if MC < b1.0
        return false;
//#elif MC < 1.2
        return block instanceof BlockRail && ((BlockRail)block).getIsPowered();
//#elif MC < 1.5
        return block instanceof BlockRail && ((BlockRail)block).isPowered();
//#elif MC < 1.7
        return block instanceof BlockRailBase && ((BlockRailBase)block).isPowered();
//#else
        return block instanceof BlockRailBase && ((BlockRailBase)block).func_150050_e();
//#endif
    }

//#if MC < 1.3
    /**
     * Lets the blocks an entity is in act on it (detector rails, pressure plates): Entity.doBlockCollisions from 1.3;
     * before that the end of Entity.moveEntity, copied here.
     */
//#elif MC < 1.7
    /** Lets the blocks an entity is in act on it (Entity.doBlockCollisions: detector rails, pressure plates). */
//#else
    private static final Method methodBlockCollisions = KirExtrasUtil.findMethod(Entity.class, "func_145775_I");

    /** Lets the blocks an entity is in act on it (Entity.doBlockCollisions; func_145775_I in 1.7's MCP, protected). */
//#endif
    public static void doBlockCollisions(Entity entity)
    {
//#if MC < 1.3
        AxisAlignedBB var1 = entity.boundingBox;
        int var2 = MathHelper.floor_double(var1.minX + 0.001D);
        int var3 = MathHelper.floor_double(var1.minY + 0.001D);
        int var4 = MathHelper.floor_double(var1.minZ + 0.001D);
        int var5 = MathHelper.floor_double(var1.maxX - 0.001D);
        int var6 = MathHelper.floor_double(var1.maxY - 0.001D);
        int var7 = MathHelper.floor_double(var1.maxZ - 0.001D);
//#elif MC < 1.7
        entity.doBlockCollisions();
//#else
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
//#endif
//#if MC >= 1.3
    }
//#endif

//#if MC < 1.3
        if (!entity.worldObj.checkChunksExist(var2, var3, var4, var5, var6, var7))
        {
            return;
        }

        for (int var8 = var2; var8 <= var5; ++var8)
        {
            for (int var9 = var3; var9 <= var6; ++var9)
            {
                for (int var10 = var4; var10 <= var7; ++var10)
                {
                    int var11 = KirCompat.blockIdAt(entity.worldObj, var8, var9, var10);

                    if (var11 > 0)
                    {
                        KirCompat.block(var11).onEntityCollidedWithBlock(entity.worldObj, var8, var9, var10, entity);
                    }
                }
            }
        }
//#elif MC < 1.7
    /** GuiMerchant.currentRecipeIndex: the trade shown in a trading screen. */
//#else
    /** GuiMerchant.currentRecipeIndex: the trade shown in a trading screen (field_147041_z in 1.7's MCP). */
//#endif
//#if MC >= 1.3
    public static Field recipeIndexField()
    {
//#endif
//#if MC >= 1.3 && MC < 1.7
        return KirExtrasUtil.findField(GuiMerchant.class, "currentRecipeIndex");
//#elif MC >= 1.7
        return KirExtrasUtil.findField(GuiMerchant.class, "field_147041_z");
//#endif
    }

//#if MC < 1.7
    /** A container screen's height (GuiContainer.ySize). */
//#else
    private static final Field fieldGuiHeight = KirExtrasUtil.findField(GuiContainer.class, "field_147000_g");

    /** A container screen's height (GuiContainer.ySize; field_147000_g in 1.7's MCP, protected). */
//#endif
    public static int guiHeight(GuiContainer gui)
    {
//#if MC < a1.2
        return gui.ySize_ee;
//#elif MC < 1.7
        return gui.ySize;
//#else
        return KirUtil.getInt(fieldGuiHeight, gui, 166);
//#endif
    }
    /** A tile entity's world (TileEntity.worldObj, protected; getWorldObj from 1.4). */
    public static World tileWorld(TileEntity tile)
    {
//#if MC < a1.2
        return tile.world;
//#elif MC < 1.4
        return tile.worldObj;
//#else
        return tile.getWorldObj();
//#endif
    }

    /** Drops stack from player as dropped (or, with random, flung in a random direction) (EntityPlayer.dropPlayerItemWithRandomChoice). */
    public static void dropPlayerItem(EntityPlayer player, ItemStack stack, boolean random)
    {
//#if MC >= 1.2 && MC < 1.2.4
        player.func_48151_a(stack, random);
//#else
        player.dropPlayerItemWithRandomChoice(stack, random);
//#endif
    }

    /** Removes an entity from its world (Entity.setDead; setEntityDead before 1.2.4). */
    public static void setDead(Entity entity)
    {
//#if MC < 1.2.4
        entity.setEntityDead();
//#else
        entity.setDead();
//#endif
    }

    /** Adds an entity to a world (World.spawnEntityInWorld; entityJoinedWorld before 1.1). */
    public static boolean spawnEntity(World world, Entity entity)
    {
//#if MC < 1.1
        return world.entityJoinedWorld(entity);
//#else
        return world.spawnEntityInWorld(entity);
//#endif
    }

//#if MC >= a1.2
    /** A world's provider (World.provider; worldProvider before 1.3). */
    public static WorldProvider provider(World world)
    {
//#if MC < 1.3
        return world.worldProvider;
//#else
        return world.provider;
//#endif
    }

//#endif
    /** A world's dimension: 0 overworld, -1 Nether, 1 End (always 0 before Alpha 1.2, which has no others). */
    public static int dimension(World world)
    {
//#if MC < a1.2
        return 0;
//#else
        return KirCompat.dimension(provider(world));
//#endif
    }

    /** The dimension a player is in (EntityPlayer.dimension; always 0 before Alpha 1.2). */
    public static int dimension(EntityPlayer player)
    {
//#if MC < a1.2
        return 0;
//#else
        return player.dimension;
//#endif
    }

    /** Whether a world is the Nether (WorldProvider.isHellWorld; no Nether before Alpha 1.2). */
    public static boolean isHellWorld(World world)
    {
//#if MC < a1.2
        return false;
//#else
        return provider(world).isHellWorld;
//#endif
    }

    /** The sun's angle at a world time (WorldProvider.calculateCelestialAngle; World.getCelestialAngle's formula in Alpha 1.1.2, which takes no time). */
    public static float celestialAngle(World world, long time)
    {
//#if MC < a1.2
        float var3 = (float)(int)(time % 24000L) / 24000.0F - 0.25F;

        if (var3 < 0.0F)
        {
            ++var3;
        }

        if (var3 > 1.0F)
        {
            --var3;
        }

        float var4 = 1.0F - (float)((Math.cos((double)var3 * Math.PI) + 1.0D) / 2.0D);
        return var3 + (var4 - var3) / 3.0F;
//#else
        return provider(world).calculateCelestialAngle(time, 1.0F);
//#endif
    }

    /** How bright each light level looks in a world (WorldProvider.lightBrightnessTable; Alpha 1.1.2's one static table on World). */
    public static float[] brightnessTable(World world)
    {
//#if MC < a1.2
        return World.field_1042_i;
//#else
        return provider(world).lightBrightnessTable;
//#endif
    }

    /**
     * Whether world is the one the game itself runs, where the modules' world-side work belongs: a WorldServer (before
     * 1.3, a singleplayer world, the client's own).
     */
    public static boolean isServerWorld(World world)
    {
//#if MC < 1.3
        return world != null && !KirCompat.isRemote(world);
//#else
        return world instanceof WorldServer;
//#endif
    }

    /** Adds a tag to the end of a list (NBTTagList.appendTag; setTag before 1.2). */
    public static void appendTag(NBTTagList list, NBTBase tag)
    {
//#if MC < 1.2
        list.setTag(tag);
//#else
        list.appendTag(tag);
//#endif
    }

    /** A stack read from its tag (ItemStack.loadItemStackFromNBT; Beta 1.7.3's constructor), or null if it has no item. */
    public static ItemStack loadStack(NBTTagCompound tag)
    {
//#if MC < 1.0
        ItemStack var1 = new ItemStack(tag);
        return var1.getItem() != null ? var1 : null;
//#else
        return ItemStack.loadItemStackFromNBT(tag);
//#endif
    }

    /** Whether player is in creative mode (Beta 1.7.3 has none). */
    public static boolean isCreative(EntityPlayer player)
    {
//#if MC < 1.0
        return false;
//#elif MC < 1.2.4
        return player.capabilities.depleteBuckets;
//#else
        return player.capabilities.isCreativeMode;
//#endif
    }

    /** Whether rain falls at x, y, z (World.canLightningStrikeAt; canBlockBeRainedOn in Beta 1.7.3; no weather before Beta 1.5). */
    public static boolean isRainingAt(World world, int x, int y, int z)
    {
//#if MC < b1.0
        return false;
//#elif MC < 1.0
        return world.canBlockBeRainedOn(x, y, z);
//#else
        return world.canLightningStrikeAt(x, y, z);
//#endif
    }

    /** Turns a painting to hang facing direction (EntityPainting.setDirection; func_412_b before 1.2). */
    public static void setPaintingDirection(EntityPainting painting, int direction)
    {
//#if MC < 1.3
        painting.func_412_b(direction);
//#else
        painting.setDirection(direction);
//#endif
    }

    /** Whether a painting fits where it hangs (EntityPainting.onValidSurface; func_410_i before 1.2). */
    public static boolean paintingFits(EntityPainting painting)
    {
//#if MC < 1.0
        return painting.func_410_i();
//#elif MC < 1.2
        return painting.canStay();
//#else
        return painting.onValidSurface();
//#endif
    }

    /** Whether the Use Item button is held (Beta 1.7.3 has no such key binding: the right mouse button). */
    public static boolean useItemHeld(Minecraft mc)
    {
//#if MC < 1.0
        return org.lwjgl.input.Mouse.isButtonDown(1);
//#else
        return KirCompat.keyHeld(mc.gameSettings.keyBindUseItem);
//#endif
    }

    /**
     * Uses stack on side of the block at x, y, z through the player controller, as a right-click does
     * (PlayerController.sendPlaceBlock before 1.1; onPlayerRightClick, with where the block was hit from 1.3).
     */
    public static boolean clickBlock(Minecraft mc, ItemStack stack, int x, int y, int z, int side, Vec3 hit)
    {
//#if MC < 1.1
        return mc.playerController.sendPlaceBlock(mc.thePlayer, mc.theWorld, stack, x, y, z, side);
//#elif MC < 1.3
        return mc.playerController.onPlayerRightClick(mc.thePlayer, mc.theWorld, stack, x, y, z, side);
//#else
        return mc.playerController.onPlayerRightClick(mc.thePlayer, mc.theWorld, stack, x, y, z, side, hit);
//#endif
    }

    /** The point on the rail at x, y, z a minecart there follows (EntityMinecart.func_70489_a; func_514_g before 1.3), or null. */
    public static Vec3 railPos(EntityMinecart cart, double x, double y, double z)
    {
//#if MC < 1.3
        return cart.func_514_g(x, y, z);
//#else
        return cart.func_70489_a(x, y, z);
//#endif
    }

    /**
     * What stands for the game being played, to tell when a new one starts (read a world's saved data again): from 1.3
     * the integrated server; before 1.3 the singleplayer world's save handler, which its dimensions share.
     */
    public static Object gameSession(World world)
    {
//#if MC < 1.3
        return KirExtrasHostSave.saveHandler(world);
    }

    /**
     * The host player's tag as the world last saved it, with what the modules added (KirModule.onSaveHostPlayer), or
     * null: before 1.3 read from level.dat (KirExtrasHostSave.savedPlayerTag), as the world forgets it once the
     * player spawns; from 1.3 the world's own copy.
     */
    public static NBTTagCompound hostPlayerTag(World world)
    {
        return KirExtrasHostSave.savedPlayerTag(world);
//#else
        return MinecraftServer.getServer();
//#endif
    }

//#if MC < 1.0
    /** EntityEnderman.carriableBlocks, or null: endermen came with Beta 1.8. */
//#else
    /** EntityEnderman.carriableBlocks: the blocks endermen pick up, by block ID (canCarryBlocks before 1.3), or null. */
//#endif
    public static Field endermanCarriableField()
    {
//#if MC < 1.0
        return null;
//#elif MC < 1.3
        return KirExtrasUtil.findField(EntityEnderman.class, "canCarryBlocks");
//#else
        return KirExtrasUtil.findField(EntityEnderman.class, "carriableBlocks");
//#endif
    }

//#if MC < b1.0
    private static final Field fieldCreeperState = KirExtrasUtil.findField(EntityCreeper.class, "creeperState");

    /** How fast a creeper's fuse runs this tick: 1 while it swells, -1 while it shrinks back (Alpha's private EntityCreeper.creeperState, which is 2 while it looks for its target again). */
//#elif MC < 1.2
    private static final Method methodCreeperState = KirExtrasUtil.findMethod(EntityCreeper.class, "getCreeperState");

    /** How fast a creeper's fuse runs this tick: 1 while it swells, -1 while it shrinks back (EntityCreeper.getCreeperState, private before 1.2). */
//#else
    /** How fast a creeper's fuse runs this tick: 1 while it swells, -1 while it shrinks back (EntityCreeper.getCreeperState). */
//#endif
    public static int creeperState(EntityCreeper creeper)
    {
//#if MC < b1.0
        return KirUtil.getInt(fieldCreeperState, creeper, -1) > 0 ? 1 : -1;
//#elif MC < 1.2
        try
        {
            return methodCreeperState != null ? ((Integer)methodCreeperState.invoke(creeper, new Object[0])).intValue() : 0;
        }
        catch (Exception var2)
        {
            return 0;
        }
//#else
        return creeper.getCreeperState();
//#endif
    }

    /** Whether a creeper is charged (EntityCreeper.getPowered; no charged creepers before Beta 1.7). */
    public static boolean isPowered(EntityCreeper creeper)
    {
//#if MC < b1.0
        return false;
//#else
        return creeper.getPowered();
//#endif
    }

//#if MC >= a1.2 && MC < b1.0
    private static final Field fieldExplosionBlocks = KirExtrasUtil.findField(Explosion.class, "field_12251_g");
//#if MC >= a1.2
    private static final Field fieldFireballShooter = KirExtrasUtil.findField(EntityFireball.class, "field_9397_j");
//#endif

//#endif
    /**
     * WorldServer.newExplosion without breaking or burning blocks: entities are still hurt and pushed, and nearby
     * players get the explosion packet (with no blocks in it) for the sound, particles and push.
     */
    public static void explodeWithoutBlocks(World world, Entity exploder, double x, double y, double z, float size, boolean flaming)
    {
//#if MC < a1.2
        // Alpha 1.1.2's explosion is one method that breaks the blocks it reaches, so this is its sound and its harm to
        // the entities around, as there (with no blocks broken there are no particles, as in the later versions).
        world.playSoundEffect(x, y, z, "random.explode", 4.0F, (1.0F + (world.rand.nextFloat() - world.rand.nextFloat()) * 0.2F) * 0.7F);
        double var9 = (double)size * 2.0D;
        java.util.List var11 = world.getEntitiesWithinAABBExcludingEntity(exploder, AxisAlignedBB.getBoundingBoxFromPool((double)MathHelper.floor_double(x - var9 - 1.0D), (double)MathHelper.floor_double(y - var9 - 1.0D), (double)MathHelper.floor_double(z - var9 - 1.0D), (double)MathHelper.floor_double(x + var9 + 1.0D), (double)MathHelper.floor_double(y + var9 + 1.0D), (double)MathHelper.floor_double(z + var9 + 1.0D)));
        Vec3D var12 = Vec3D.createVector(x, y, z);

        for (int var13 = 0; var13 < var11.size(); ++var13)
        {
            Entity var14 = (Entity)var11.get(var13);
            double var15 = var14.getDistance(x, y, z) / var9;

            if (var15 <= 1.0D)
            {
                double var17 = var14.posX - x;
                double var19 = var14.posY - y;
                double var21 = var14.posZ - z;
                double var23 = (double)MathHelper.sqrt_double(var17 * var17 + var19 * var19 + var21 * var21);
                double var25 = (1.0D - var15) * (double)world.func_675_a(var12, var14.boundingBox);
                var14.attackEntityFrom(exploder, (int)((var25 * var25 + var25) / 2.0D * 8.0D * var9 + 1.0D));
                var14.motionX += var17 / var23 * var25;
                var14.motionY += var19 / var23 * var25;
                var14.motionZ += var21 / var23 * var25;
            }
        }
//#else
        Explosion var9 = new Explosion(world, exploder, x, y, z, size);
//#endif
//#if MC < a1.2
//#elif MC < b1.0
        // Alpha lights the fires in doExplosionA, from the blocks it would break: too early to clear them first.
        var9.isFlaming = false;
//#else
        var9.isFlaming = flaming;
//#endif
//#if MC >= a1.2
        var9.doExplosionA();
//#endif
//#if MC < a1.2
//#elif MC < b1.0
        // Alpha keeps the blocks to break private, and its second half (sound, particles, breaking) takes no flag.
        try
        {
            ((java.util.Set)fieldExplosionBlocks.get(var9)).clear();
            var9.doExplosionB();
        }
        catch (Exception var10)
        {
            KirUtil.log("Could not make a creeper explode without breaking blocks", var10);
        }
//#elif MC < 1.3
        var9.destroyedBlockPositions.clear();
        var9.doExplosionB(true);
//#else
        explosionBlocks(var9).clear();
        var9.doExplosionB(false);
        Iterator var10 = world.playerEntities.iterator();

        while (var10.hasNext())
        {
            EntityPlayer var11 = (EntityPlayer)var10.next();

            if (var11 instanceof EntityPlayerMP && var11.getDistanceSq(x, y, z) < 4096.0D)
            {
                sendExplosion((EntityPlayerMP)var11, x, y, z, size, explosionBlocks(var9), (Vec3)explosionKnockback(var9).get(var11));
            }
        }
//#endif
    }

//#if MC >= a1.2
    /** Vanilla's damage to what a ghast's fireball hits (6 from 1.3; 4 before; none in Beta 1.7.3, only the explosion). */
    public static void hurtByFireball(Entity hit, EntityFireball fireball)
    {
//#if MC < b1.0
        // As Alpha's own fireball does: the hit is "attacked" by the ghast for no damage (the shooter is private).
        try
        {
            hit.attackEntityFrom((Entity)fieldFireballShooter.get(fireball), 0);
        }
        catch (Exception var3)
        {
            hit.attackEntityFrom(fireball, 0);
        }
//#elif MC < 1.0
        hit.attackEntityFrom(fireball.field_9397_j, 0);
//#elif MC < 1.3
        hit.attackEntityFrom(DamageSource.causeFireballDamage(fireball, fireball.shootingEntity), 4);
//#else
        hit.attackEntityFrom(DamageSource.causeFireballDamage(fireball, fireball.shootingEntity), 6);
//#endif
    }
//#endif

    /** Makes the singleplayer world save what the modules add to its player (KirExtrasHostSave; Kirmod does it from 1.3). */
    public static void hookHostSave(World world)
    {
//#if MC < 1.3
        KirExtrasHostSave.install(world);
//#endif
    }

    /**
     * The client's view of the host player's inventory container on the integrated server it plays on, or null: from
     * 1.3 only (before 1.3 a singleplayer world's player is the client's own).
     */
    public static Container hostInventoryContainer(Minecraft mc)
    {
//#if MC < 1.3
        return null;
//#else
        try
        {
            IntegratedServer var1 = mc.getIntegratedServer();
            EntityPlayerMP var2 = var1 != null ? KirCompat.playerByName(var1, var1.getServerOwner()) : null;
            return var2 != null ? KirCompat.inventoryContainer(var2) : null;
        }
        catch (RuntimeException var3)
        {
            return null;
        }
//#endif
    }

    /** Sends a container's slots to its player, if the player is a server's (from 1.3; before, nothing to send). */
    public static void sendContainer(EntityPlayer player, Container container)
    {
//#if MC >= 1.3
        if (player instanceof EntityPlayerMP)
        {
            container.addCraftingToCrafters((EntityPlayerMP)player);
        }
//#endif
    }

//#if MC >= b1.0
    /** Whether a player's inventory container is a singleplayer world's (ContainerPlayer.isLocalWorld; isSinglePlayer before 1.2). */
    public static boolean isLocalWorld(ContainerPlayer container)
    {
//#if MC < 1.2
        return container.isSinglePlayer;
//#else
        return container.isLocalWorld;
//#endif
    }
//#endif

//#if MC < 1.0
    /** Draws a block as in the inventory (RenderBlocks.renderBlockOnInventory before 1.1, which takes only the block in Alpha; Beta 1.7.3 has no inventory tint). */
//#else
    /** The heights a natural spawn in chunk may try, from 0 (SpawnerAnimals: up to the chunk's top filled section). */
    public static int spawnHeight(World world, Chunk chunk)
    {
//#endif
//#if MC >= 1.0 && MC < 1.2
        return 128;
//#elif MC >= 1.2 && MC < 1.2.4
        return chunk == null ? 128 : chunk.func_48498_h() + 16 - 1;
//#elif MC >= 1.2 && MC < 1.3
        return chunk == null ? 128 : chunk.getTopFilledSegment() + 16 - 1;
//#elif MC >= 1.3
        return chunk == null ? world.getActualHeight() : chunk.getTopFilledSegment() + 16 - 1;
//#endif
//#if MC >= 1.0
    }

    /** The world's spawn point: x, y, z (ChunkCoordinates' fields are x, y, z in Beta 1.7.3). */
    public static int[] spawnPoint(World world)
    {
        ChunkCoordinates var1 = world.getSpawnPoint();
        return new int[] {var1.posX, var1.posY, var1.posZ};
    }

    /** Whether there is any liquid in a box (World.isAnyLiquid; getIsAnyLiquid before 1.2). */
    public static boolean isAnyLiquid(World world, AxisAlignedBB box)
    {
//#endif
//#if MC >= 1.0 && MC < 1.2
        return world.getIsAnyLiquid(box);
//#elif MC >= 1.2
        return world.isAnyLiquid(box);
//#endif
//#if MC >= 1.0
    }

    /** A random mob of type for the biome at x, y, z, or null (WorldServer.spawnRandomCreature; World's before 1.3). */
    public static SpawnListEntry randomSpawn(World world, EnumCreatureType type, int x, int y, int z)
    {
//#endif
//#if MC >= 1.0 && MC < 1.2
        return world.func_40474_a(type, x, y, z);
//#elif MC >= 1.2 && MC < 1.3
        return world.getRandomMob(type, x, y, z);
//#elif MC >= 1.3
        return ((WorldServer)world).spawnRandomCreature(type, x, y, z);
//#endif
//#if MC >= 1.0
    }
//#endif
//#if MC >= 1.0 && MC < 1.2

    private static final java.lang.reflect.Method methodCanSpawnAt = KirExtrasUtil.findMethod(SpawnerAnimals.class, "canCreatureTypeSpawnAtLocation", new Class[] {EnumCreatureType.class, World.class, Integer.TYPE, Integer.TYPE, Integer.TYPE});
//#endif
//#if MC >= 1.0

    /** Whether a mob of type can spawn at x, y, z (SpawnerAnimals.canCreatureTypeSpawnAtLocation; private before 1.2). */
    public static boolean canSpawnAt(EnumCreatureType type, World world, int x, int y, int z)
    {
//#endif
//#if MC >= 1.0 && MC < 1.2
        try
        {
            return methodCanSpawnAt != null && ((Boolean)methodCanSpawnAt.invoke((Object)null, new Object[] {type, world, Integer.valueOf(x), Integer.valueOf(y), Integer.valueOf(z)})).booleanValue();
        }
        catch (Exception var6)
        {
            return false;
        }
//#elif MC >= 1.2
        return SpawnerAnimals.canCreatureTypeSpawnAtLocation(type, world, x, y, z);
//#endif
//#if MC >= 1.0
    }

    /** Draws a block as in the inventory, with the inventory's tint (RenderBlocks.renderBlockAsItem; renderBlockOnInventory before 1.1). */
//#endif
    public static void renderBlockAsItem(RenderBlocks renderer, Block block, int meta)
    {
//#if MC >= 1.0
        renderer.useInventoryTint = true;
//#endif
//#if MC < b1.0
        renderer.renderBlockOnInventory(block);
//#elif MC < 1.1
        renderer.renderBlockOnInventory(block, meta, 1.0F);
//#else
        renderer.renderBlockAsItem(block, meta, 1.0F);
//#endif
    }

    /** How many render passes an item's icon has (2 for Item.requiresMultipleRenderPasses; 1 before 1.1). */
    public static int renderPasses(Item item)
    {
//#if MC < 1.1
        return 1;
//#elif MC < 1.3
        return item.func_46058_c() ? 2 : 1;
//#else
        return item.requiresMultipleRenderPasses() ? 2 : 1;
    }

    /** Whether a block is a cocoa pod (BlockCocoa; cocoa pods came with 1.3). */
    public static boolean isCocoa(Block block)
    {
        return block instanceof BlockCocoa;
//#endif
    }

    /** Whether a material stops liquids and entities (Material.blocksMovement; getIsSolid before 1.2). */
    public static boolean blocksMovement(Material material)
    {
//#if MC < 1.2
        return material.getIsSolid();
//#else
        return material.blocksMovement();
//#endif
    }

//#if MC < b1.0
    private static final Field fieldLoaderDir = KirExtrasUtil.findField(ChunkLoader.class, "saveDir");
    private static final Field fieldChunkProvider = KirExtrasUtil.findField(World.class, "chunkProvider");
//#elif MC < 1.0
    private static final Field fieldLoaderDir = KirExtrasUtil.findField(McRegionChunkLoader.class, "worldDir");
//#elif MC < 1.2
    /** Lets an experience orb be absorbed straight away (its pickup delay: unusedPickupCooldown in 1.0 and 1.1). */
//#elif MC < 1.3
    /** Lets an experience orb be absorbed straight away (its pickup delay, field_35126_c in 1.2.5's MCP). */
//#else
    /** Lets an experience orb be absorbed straight away (its pickup delay, EntityXPOrb.field_70532_c). */
//#endif
//#if MC >= 1.0
    public static void clearXpOrbDelay(EntityXPOrb orb)
    {
//#endif
//#if MC >= 1.0 && MC < 1.2
        orb.unusedPickupCooldown = 0;
//#elif MC >= 1.2 && MC < 1.3
        orb.field_35126_c = 0;
//#endif
//#if MC >= 1.0 && MC < 1.3
    }
//#endif

//#if MC < b1.0
    /** A world's chunk provider (World.chunkProvider, private in Alpha), or null. */
    public static IChunkProvider chunkProvider(World world)
    {
        try
        {
            return fieldChunkProvider != null ? (IChunkProvider)fieldChunkProvider.get(world) : null;
        }
        catch (IllegalAccessException var2)
        {
            return null;
        }
    }

    /** The folder of a world's vanilla chunk loader (ChunkLoader, one file a chunk, in Alpha), or null for any other loader. */
//#elif MC < 1.0
    /** The folder of a world's vanilla chunk loader (McRegionChunkLoader before 1.0), or null for any other loader. */
//#elif MC < 1.1
    private static final Field fieldLoaderDir = KirExtrasUtil.findField(ThreadedChunkLoader.class, "field_40553_d");
//#elif MC < 1.2
    private static final Field fieldLoaderDir = KirExtrasUtil.findField(ThreadedChunkLoader.class, "chunkSaveLocation");
//#elif MC < 1.2.4
    private static final Field fieldLoaderDir = KirExtrasUtil.findField(AnvilChunkLoader.class, "field_48448_d");
//#elif MC < 1.3
    private static final Field fieldLoaderDir = KirExtrasUtil.findField(AnvilChunkLoader.class, "chunkSaveLocation");
//#endif

    /** The folder of a world's vanilla chunk loader (AnvilChunkLoader from 1.2), or null for any other loader. */
//#if MC < 1.3
    public static java.io.File chunkLoaderDir(Object loader)
    {
        try
        {
//#endif
//#if MC < b1.0
            return loader != null && loader.getClass() == ChunkLoader.class && fieldLoaderDir != null ? (java.io.File)fieldLoaderDir.get(loader) : null;
//#elif MC < 1.0
            return loader != null && loader.getClass() == McRegionChunkLoader.class && fieldLoaderDir != null ? (java.io.File)fieldLoaderDir.get(loader) : null;
//#elif MC < 1.2
            return loader != null && loader.getClass() == ThreadedChunkLoader.class && fieldLoaderDir != null ? (java.io.File)fieldLoaderDir.get(loader) : null;
//#elif MC < 1.3
            return loader != null && loader.getClass() == AnvilChunkLoader.class && fieldLoaderDir != null ? (java.io.File)fieldLoaderDir.get(loader) : null;
//#endif
//#if MC < 1.3
        }
        catch (IllegalAccessException var2)
        {
            return null;
        }
    }

//#endif
    /** Waits for the chunks being written on the file IO thread (ThreadedFileIOBase). */
//#if MC < 1.3
    public static void waitForChunkWrites()
    {
//#endif
//#if MC >= 1.0 && MC < 1.3
        try
        {
//#endif
//#if MC == 1.0
            ThreadedFileIOBase.field_40573_a.func_40566_a();
//#elif MC >= 1.1 && MC < 1.3
            ThreadedFileIOBase.threadedIOInstance.waitForFinish();
//#endif
//#if MC >= 1.0 && MC < 1.3
        }
        catch (InterruptedException var1)
        {
            Thread.currentThread().interrupt();
        }
//#endif
//#if MC < 1.3
    }

//#if MC >= b1.0
    /** A chunk's tag from its region file stream (CompressedStreamTools.read; func_1141_a before 1.1). */
    public static NBTTagCompound readChunkTag(java.io.DataInputStream in) throws java.io.IOException
    {
//#endif
//#endif
//#if MC >= b1.0 && MC < 1.1
        return CompressedStreamTools.func_1141_a(in);
//#elif MC >= 1.1 && MC < 1.3
        return CompressedStreamTools.read(in);
//#endif
//#if MC >= b1.0 && MC < 1.3
    }

//#endif
//#if MC < 1.3

    /** How many blocks high the world is (128 before 1.2). */
    public static int worldHeight(World world)
    {
//#endif
//#if MC < 1.2
        return 128;
//#elif MC < 1.2.4
        return world.func_48453_b();
//#elif MC < 1.3
        return world.getHeight();
//#endif
//#if MC < 1.3
    }

    /** Whether a block is a melon or pumpkin stem (BlockStem; stems came with Beta 1.8). */
    public static boolean isStem(Block block)
    {
//#endif
//#if MC < 1.0
        return false;
//#elif MC < 1.3
        return block instanceof BlockStem;
//#else
        orb.field_70532_c = 0;
//#endif
    }

    /** Draws a sign's board and stick (ModelSign.renderSign; SignModel.func_887_a in Beta 1.7.3). */
    public static void renderSignModel(ModelSign model)
    {
//#if MC < 1.0
        model.func_887_a();
//#else
        model.renderSign();
//#endif
    }

    /** The parameters of Block.onBlockActivated (blockActivated before 1.3, without the side and the hit point). */
//#if MC < 1.3
    public static final Class[] BLOCK_ACTIVATED_PARAMS = new Class[] {World.class, Integer.TYPE, Integer.TYPE, Integer.TYPE, EntityPlayer.class};
//#else
    public static final Class[] BLOCK_ACTIVATED_PARAMS = new Class[] {World.class, Integer.TYPE, Integer.TYPE, Integer.TYPE, EntityPlayer.class, Integer.TYPE, Float.TYPE, Float.TYPE, Float.TYPE};
//#endif

    /**
     * Whether the modules' world tick (KirWorldHook) comes after the world's entities have ticked: before 1.3 it is
     * hooked into the tile entities' loop, which follows the entities'; from 1.3 it runs right before the entities.
     */
//#if MC < 1.3
    public static final boolean WORLD_TICK_AFTER_ENTITIES = true;
//#else
    public static final boolean WORLD_TICK_AFTER_ENTITIES = false;

    /**
     * The host player's tag as the world last saved it, with what the modules added (KirModule.onSaveHostPlayer), or
     * null: before 1.3 read from level.dat (KirExtrasHostSave.savedPlayerTag), as the world forgets it once the
     * player spawns; from 1.3 the world's own copy.
     */
    public static NBTTagCompound hostPlayerTag(World world)
    {
        return world.getWorldInfo().getPlayerNBTTagCompound();
    }
//#endif

    /** Whether the game has an item (or block) of this ID and damage: Beta 1.7.3 also has only 4 kinds of slab (stone, sandstone, wooden, cobblestone). */
    public static boolean hasStack(int id, int damage)
    {
//#if MC < 1.0
        return KirCompat.item(id) != null && (id != 43 && id != 44 || damage < 4);
//#else
        return KirCompat.item(id) != null;
//#endif
    }

    private static final Field fieldBlockHitDelay = KirExtrasUtil.findField(PlayerControllerMP.class, "blockHitDelay");
//#if MC < 1.3
    private static final Field fieldBlockHitWait = KirExtrasUtil.findField(PlayerControllerSP.class, "blockHitWait");
//#endif
//#if MC >= 1.0 && MC < 1.3
    private static final Field fieldCreativeHitDelay = KirExtrasUtil.findField(PlayerControllerCreative.class, "field_35647_c");
//#endif

    /**
     * The field of a player controller that counts the ticks before the next block starts breaking, or null. Before 1.3
     * singleplayer has its own controller (PlayerControllerSP.blockHitWait; from 1.0 creative mode's too), and multiplayer
     * PlayerControllerMP's; from 1.3 it is blockHitDelay of PlayerControllerMP, which plays every world.
     */
    public static Field blockHitDelayField(Object controller)
    {
//#if MC < 1.0
        return controller instanceof PlayerControllerMP ? fieldBlockHitDelay : (controller instanceof PlayerControllerSP ? fieldBlockHitWait : null);
//#elif MC < 1.3
        return controller instanceof PlayerControllerMP ? fieldBlockHitDelay : (controller instanceof PlayerControllerSP ? fieldBlockHitWait : (controller instanceof PlayerControllerCreative ? fieldCreativeHitDelay : null));
//#else
        return controller instanceof PlayerControllerMP ? fieldBlockHitDelay : null;
//#endif
    }

    /** Whether blockHitDelayField found the fields it needs. */
    public static boolean hasBlockHitDelay()
    {
//#if MC < 1.3
        return fieldBlockHitDelay != null && fieldBlockHitWait != null;
//#else
        return fieldBlockHitDelay != null;
//#endif
    }

    /** The HUD's icons texture (hearts, armor, food), for KirCompat.textureId. */
//#if MC < 1.6
    public static final String ICONS_TEXTURE = "/gui/icons.png";
//#else
    public static final String ICONS_TEXTURE = "textures/gui/icons.png";
//#endif

//#if MC < 1.0
    /** Whether the HUD draws the armor bar above the hearts, on the left: from Beta 1.8. Beta 1.7.3 draws it right of the hearts, where the food bar went later. */
    public static final boolean ARMOR_ABOVE_HEARTS = false;
//#else
    /** Whether the HUD draws the armor bar above the hearts, on the left (from Beta 1.8; Beta 1.7.3 draws it right of them). */
    public static final boolean ARMOR_ABOVE_HEARTS = true;
//#endif

    /** Whether the HUD shows the health of the player's mount where the food bar is (from 1.6, riding a living entity). */
    public static boolean mountHealthShown(EntityPlayer player)
    {
//#if MC < 1.6
        return false;
//#else
        return player != null && player.ridingEntity instanceof EntityLivingBase;
//#endif
    }
}
