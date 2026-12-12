package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;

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

    /** FurnaceRecipes.experienceList: the experience smelting gives, by output item ID (private, with no setter). */
    private static final Field fieldSmeltingXp = KirExtrasUtil.findField(FurnaceRecipes.class, "experienceList");

    /** Sets the experience smelting gives for output (per item, like vanilla's 0.3 for a brick). */
    public static void setSmeltingXp(ItemStack output, float xp)
    {
        Map var2 = smeltingXp();

        if (var2 != null)
        {
            var2.put(Integer.valueOf(KirCompat.itemId(output)), Float.valueOf(xp));
        }
    }

    /** Takes back what setSmeltingXp set for output. */
    public static void removeSmeltingXp(ItemStack output)
    {
        Map var1 = smeltingXp();

        if (var1 != null)
        {
            var1.remove(Integer.valueOf(KirCompat.itemId(output)));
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

    /** Whether the creative inventory lists an item (it has a creative tab, from 1.3; before 1.3 all but technical blocks). */
    public static boolean inCreativeInventory(Item item)
    {
        return item.getCreativeTab() != null;
    }

    /** The subtypes of an item (id) its creative tab shows, into out (Item.getSubItems; with the Item from 1.7). */
    public static void subItems(Item item, int id, List out)
    {
        item.getSubItems(id, item.getCreativeTab(), out);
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

    /** Removes an entity from its world (Entity.setDead; setEntityDead before 1.2). */
    public static void setDead(Entity entity)
    {
        entity.setDead();
    }

    /** Adds an entity to a world (World.spawnEntityInWorld; entityJoinedWorld before 1.1). */
    public static boolean spawnEntity(World world, Entity entity)
    {
        return world.spawnEntityInWorld(entity);
    }

    /** A world's provider (World.provider; worldProvider before 1.3). */
    public static WorldProvider provider(World world)
    {
        return world.provider;
    }

    /**
     * Whether world is the one the game itself runs, where the modules' world-side work belongs: a WorldServer (before
     * 1.3, a singleplayer world, the client's own).
     */
    public static boolean isServerWorld(World world)
    {
        return world instanceof WorldServer;
    }

    /** Adds a tag to the end of a list (NBTTagList.appendTag; setTag before 1.2). */
    public static void appendTag(NBTTagList list, NBTBase tag)
    {
        list.appendTag(tag);
    }

    /** A stack read from its tag (ItemStack.loadItemStackFromNBT; Beta 1.7.3's constructor), or null if it has no item. */
    public static ItemStack loadStack(NBTTagCompound tag)
    {
        return ItemStack.loadItemStackFromNBT(tag);
    }

    /** Whether player is in creative mode (Beta 1.7.3 has none). */
    public static boolean isCreative(EntityPlayer player)
    {
        return player.capabilities.isCreativeMode;
    }

    /** Whether rain falls at x, y, z (World.canLightningStrikeAt; canBlockBeRainedOn in Beta 1.7.3). */
    public static boolean isRainingAt(World world, int x, int y, int z)
    {
        return world.canLightningStrikeAt(x, y, z);
    }

    /** Turns a painting to hang facing direction (EntityPainting.setDirection; func_412_b before 1.2). */
    public static void setPaintingDirection(EntityPainting painting, int direction)
    {
        painting.setDirection(direction);
    }

    /** Whether a painting fits where it hangs (EntityPainting.onValidSurface; func_410_i before 1.2). */
    public static boolean paintingFits(EntityPainting painting)
    {
        return painting.onValidSurface();
    }

    /** Whether the Use Item button is held (Beta 1.7.3 has no such key binding: the right mouse button). */
    public static boolean useItemHeld(Minecraft mc)
    {
        return KirCompat.keyHeld(mc.gameSettings.keyBindUseItem);
    }

    /**
     * Uses stack on side of the block at x, y, z through the player controller, as a right-click does
     * (PlayerController.sendPlaceBlock before 1.1; onPlayerRightClick, with where the block was hit from 1.3).
     */
    public static boolean clickBlock(Minecraft mc, ItemStack stack, int x, int y, int z, int side, Vec3 hit)
    {
        return mc.playerController.onPlayerRightClick(mc.thePlayer, mc.theWorld, stack, x, y, z, side, hit);
    }

    /** The point on the rail at x, y, z a minecart there follows (EntityMinecart.func_70489_a; func_514_g before 1.3), or null. */
    public static Vec3 railPos(EntityMinecart cart, double x, double y, double z)
    {
        return cart.func_70489_a(x, y, z);
    }

    /**
     * What stands for the game being played, to tell when a new one starts (read a world's saved data again): from 1.3
     * the integrated server; before 1.3 the singleplayer world's save handler, which its dimensions share.
     */
    public static Object gameSession(World world)
    {
        return MinecraftServer.getServer();
    }

    /** EntityEnderman.carriableBlocks: the blocks endermen pick up, by block ID (canCarryBlocks before 1.3), or null. */
    public static Field endermanCarriableField()
    {
        return KirExtrasUtil.findField(EntityEnderman.class, "carriableBlocks");
    }

    /** How fast a creeper's fuse runs this tick: 1 while it swells, -1 while it shrinks back (EntityCreeper.getCreeperState). */
    public static int creeperState(EntityCreeper creeper)
    {
        return creeper.getCreeperState();
    }

    /**
     * WorldServer.newExplosion without breaking or burning blocks: entities are still hurt and pushed, and nearby
     * players get the explosion packet (with no blocks in it) for the sound, particles and push.
     */
    public static void explodeWithoutBlocks(World world, Entity exploder, double x, double y, double z, float size, boolean flaming)
    {
        Explosion var9 = new Explosion(world, exploder, x, y, z, size);
        var9.isFlaming = flaming;
        var9.doExplosionA();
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
    }

    /** Vanilla's damage to what a ghast's fireball hits (6 from 1.3; 4 before; none in Beta 1.7.3, only the explosion). */
    public static void hurtByFireball(Entity hit, EntityFireball fireball)
    {
        hit.attackEntityFrom(DamageSource.causeFireballDamage(fireball, fireball.shootingEntity), 6);
    }

    /** Makes the singleplayer world save what the modules add to its player (KirExtrasHostSave; Kirmod does it from 1.3). */
    public static void hookHostSave(World world)
    {
    }

    /**
     * The client's view of the host player's inventory container on the integrated server it plays on, or null: from
     * 1.3 only (before 1.3 a singleplayer world's player is the client's own).
     */
    public static Container hostInventoryContainer(Minecraft mc)
    {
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
    }

    /** Sends a container's slots to its player, if the player is a server's (from 1.3; before, nothing to send). */
    public static void sendContainer(EntityPlayer player, Container container)
    {
        if (player instanceof EntityPlayerMP)
        {
            container.addCraftingToCrafters((EntityPlayerMP)player);
        }
    }

    /** Whether a player's inventory container is a singleplayer world's (ContainerPlayer.isLocalWorld; isSinglePlayer before 1.2). */
    public static boolean isLocalWorld(ContainerPlayer container)
    {
        return container.isLocalWorld;
    }

    /** The heights a natural spawn in chunk may try, from 0 (SpawnerAnimals: up to the chunk's top filled section). */
    public static int spawnHeight(World world, Chunk chunk)
    {
        return chunk == null ? world.getActualHeight() : chunk.getTopFilledSegment() + 16 - 1;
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
        return world.isAnyLiquid(box);
    }

    /** A random mob of type for the biome at x, y, z, or null (WorldServer.spawnRandomCreature; World's before 1.3). */
    public static SpawnListEntry randomSpawn(World world, EnumCreatureType type, int x, int y, int z)
    {
        return ((WorldServer)world).spawnRandomCreature(type, x, y, z);
    }

    /** Whether a mob of type can spawn at x, y, z (SpawnerAnimals.canCreatureTypeSpawnAtLocation; private before 1.2). */
    public static boolean canSpawnAt(EnumCreatureType type, World world, int x, int y, int z)
    {
        return SpawnerAnimals.canCreatureTypeSpawnAtLocation(type, world, x, y, z);
    }

    /** Draws a block as in the inventory, with the inventory's tint (RenderBlocks.renderBlockAsItem; renderBlockOnInventory before 1.1). */
    public static void renderBlockAsItem(RenderBlocks renderer, Block block, int meta)
    {
        renderer.useInventoryTint = true;
        renderer.renderBlockAsItem(block, meta, 1.0F);
    }

    /** How many render passes an item's icon has (2 for Item.requiresMultipleRenderPasses; 1 before 1.1). */
    public static int renderPasses(Item item)
    {
        return item.requiresMultipleRenderPasses() ? 2 : 1;
    }

    /** Whether a block is a cocoa pod (BlockCocoa; cocoa pods came with 1.3). */
    public static boolean isCocoa(Block block)
    {
        return block instanceof BlockCocoa;
    }

    /** Whether a material stops liquids and entities (Material.blocksMovement; getIsSolid before 1.2). */
    public static boolean blocksMovement(Material material)
    {
        return material.blocksMovement();
    }

    /** Lets an experience orb be absorbed straight away (its pickup delay, EntityXPOrb.field_70532_c). */
    public static void clearXpOrbDelay(EntityXPOrb orb)
    {
        orb.field_70532_c = 0;
    }

    /** Draws a sign's board and stick (ModelSign.renderSign; SignModel.func_887_a in Beta 1.7.3). */
    public static void renderSignModel(ModelSign model)
    {
        model.renderSign();
    }

    /** The parameters of Block.onBlockActivated (blockActivated before 1.3, without the side and the hit point). */
    public static final Class[] BLOCK_ACTIVATED_PARAMS = new Class[] {World.class, Integer.TYPE, Integer.TYPE, Integer.TYPE, EntityPlayer.class, Integer.TYPE, Float.TYPE, Float.TYPE, Float.TYPE};

    /**
     * Whether the modules' world tick (KirWorldHook) comes after the world's entities have ticked: before 1.3 it is
     * hooked into the tile entities' loop, which follows the entities'; from 1.3 it runs right before the entities.
     */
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

    /** Whether the game has an item (or block) of this ID and damage: Beta 1.7.3 also has only 4 kinds of slab (stone, sandstone, wooden, cobblestone). */
    public static boolean hasStack(int id, int damage)
    {
        return KirCompat.item(id) != null;
    }

    private static final Field fieldBlockHitDelay = KirExtrasUtil.findField(PlayerControllerMP.class, "blockHitDelay");

    /**
     * The field of a player controller that counts the ticks before the next block starts breaking (blockHitDelay of
     * PlayerControllerMP, which plays every world from 1.3), or null.
     */
    public static Field blockHitDelayField(Object controller)
    {
        return controller instanceof PlayerControllerMP ? fieldBlockHitDelay : null;
    }

    /** Whether blockHitDelayField found the fields it needs. */
    public static boolean hasBlockHitDelay()
    {
        return fieldBlockHitDelay != null;
    }

    /** The HUD's icons texture (hearts, armor, food), for KirCompat.textureId. */
    public static final String ICONS_TEXTURE = "/gui/icons.png";

    /** Whether the HUD draws the armor bar above the hearts, on the left (from Beta 1.8; Beta 1.7.3 draws it right of them). */
    public static final boolean ARMOR_ABOVE_HEARTS = true;

    /** Whether the HUD shows the health of the player's mount where the food bar is: only from 1.6. */
    public static boolean mountHealthShown(EntityPlayer player)
    {
        return false;
    }
}
