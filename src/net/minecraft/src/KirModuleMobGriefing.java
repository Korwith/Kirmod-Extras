package net.minecraft.src;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * Mob Griefing (from Friendsss): what creepers, ghasts and endermen may do to the landscape.
 *
 * - "On": vanilla.
 * - "Off": like later versions' mobGriefing gamerule. Creepers and ghast fireballs still explode and hurt
 *   and knock back whatever is near, but break no blocks and light no fires; endermen pick nothing up.
 * - "Harmless": what Friendsss did. Creepers hiss and flash but never go off, ghasts never fire, and
 *   endermen only pick up flowers.
 *
 * Creepers and ghasts are handled on the integrated server's own world tick (KirWorldHook's "regular"
 * section, right before the entities tick, on the server thread; before 1.3, the singleplayer world's tick). A creeper whose fuse would run out in
 * this tick is blown up there by Kirmod with an explosion whose block list is emptied, and removed; a
 * ghast's fireball is swapped for a KirFireball, whose impact does the same. Endermen read a static
 * table of carriable blocks, which is changed in place. So this works in singleplayer and on a LAN world
 * you host, and never on a remote server. Endermen came with Beta 1.8: in Beta 1.7.3 and Alpha 1.2 only creepers
 * and ghasts are changed, and before Alpha 1.2 (no Nether) only creepers.
 */
public class KirModuleMobGriefing extends KirModule
{
    private static final String[] VALUES = new String[] {"On", "Off", "Harmless"};
    private static final int ON = 0;
    private static final int OFF = 1;
    private static final int HARMLESS = 2;

    /** A creeper explodes when timeSinceIgnited reaches this. */
    private static final int FUSE = 30;

    private static final Field fieldTimeSinceIgnited = KirExtrasUtil.findField(EntityCreeper.class, "timeSinceIgnited");
    private static final Field fieldCarriable = KirExtrasCompat.endermanCarriableField();

//#if MC < 1.8
    private boolean[] carriable;
    private boolean[] vanillaCarriable;
//#else
    /** 1.8's table is a set of the Block objects themselves. */
    private java.util.Set carriable;
    private java.util.Set vanillaCarriable;
//#endif

    public KirModuleMobGriefing()
    {
        super("mobGriefing", "Mob Griefing", "Mob Griefing", 0, "mobgriefing");
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_MOBS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Whether creepers, ghasts and endermen can change the landscape.",
            describeValue("On", "vanilla."),
            describeValue("Off", "like later versions' mobGriefing rule: creeper and ghast explosions still hurt you and push things, but break no blocks and start no fires; endermen pick up nothing."),
            describeValue("Harmless", "like the Friendsss mod: creepers flash but never explode, ghasts never shoot, and endermen only pick up flowers."),
            note("Works in singleplayer and on a LAN world you host.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
        return KirWorldHook.isAvailable() && fieldTimeSinceIgnited != null;
    }

    public void install()
    {
        try
        {
//#if MC < 1.8
            this.carriable = fieldCarriable != null ? (boolean[])fieldCarriable.get((Object)null) : null;
//#else
            this.carriable = fieldCarriable != null ? (java.util.Set)fieldCarriable.get((Object)null) : null;
//#endif
        }
        catch (IllegalAccessException var2)
        {
            this.carriable = null;
        }

        if (this.carriable != null)
        {
//#if MC < 1.8
            this.vanillaCarriable = (boolean[])this.carriable.clone();
//#else
            this.vanillaCarriable = new java.util.HashSet(this.carriable);
//#endif
        }

        this.applyEndermen();
    }

    protected void onValueChanged()
    {
        this.applyEndermen();
    }

    public void update(Minecraft mc)
    {
        if (this.getValue() != ON)
        {
            KirWorldHook.installAll(mc);
        }
    }

    /** Changes the endermen's carriable block table in place; Forge and other mods keep the same array (set from 1.8). */
    private void applyEndermen()
    {
        if (this.carriable == null)
        {
            return;
        }

//#if MC < 1.8
        for (int var1 = 0; var1 < this.carriable.length; ++var1)
        {
            boolean var2 = this.vanillaCarriable[var1];

            if (this.getValue() == OFF)
            {
                var2 = false;
            }
            else if (this.getValue() == HARMLESS)
            {
                var2 = var2 && (var1 == 37 || var1 == 38);
            }

            this.carriable[var1] = var2;
        }
//#else
        this.carriable.clear();
        Iterator var1 = this.vanillaCarriable.iterator();

        while (var1.hasNext())
        {
            Block var2 = (Block)var1.next();
            int var3 = KirCompat.blockId(var2);

            if (this.getValue() == ON || this.getValue() == HARMLESS && (var3 == 37 || var3 == 38))
            {
                this.carriable.add(var2);
            }
        }
//#endif
    }

    /** Called on the server thread right before a server world ticks its entities (KirWorldHook). */
    public void onServerWorldTick(World world)
    {
        int var2 = this.getValue();

        if (var2 == ON || !KirExtrasCompat.isServerWorld(world))
        {
            return;
        }

        List var3 = world.loadedEntityList;
        List var4 = null;

        for (int var5 = 0; var5 < var3.size(); ++var5)
        {
            Entity var6 = (Entity)var3.get(var5);

            if (var6.isDead)
            {
                continue;
            }

            if (var6 instanceof EntityCreeper)
            {
                this.tickCreeper(world, (EntityCreeper)var6, var2);
            }
//#if MC >= a1.2
            else if (var6 instanceof EntityGhast && var2 == HARMLESS)
            {
                EntityGhast var7 = (EntityGhast)var6;

//#if MC < 1.8
                // The ghast fires when its counter reaches 20; it never gets there.
                if (var7.attackCounter >= 18)
                {
                    var7.attackCounter = -42;
                }
//#else
                // 1.8's ghast fires from an AI task that runs only while it has a target, and counts to 20 from the
                // start each time: without a target for more than a tick or two, it never gets there.
                if (var7.getAttackTarget() != null)
                {
                    var7.setAttackTarget((EntityLivingBase)null);
                }
//#endif
            }
            else if (var6.getClass() == KirFireballBase.class.getSuperclass() && var2 == OFF)
            {
                if (var4 == null)
                {
                    var4 = new ArrayList();
                }

                var4.add(var6);
            }
//#endif
        }

//#if MC >= a1.2
        if (var4 != null)
        {
            Iterator var8 = var4.iterator();

            while (var8.hasNext())
            {
                swapFireball(world, (Entity)var8.next());
            }
        }
//#endif
    }

    private void tickCreeper(World world, EntityCreeper creeper, int value)
    {
        int var4 = KirUtil.getInt(fieldTimeSinceIgnited, creeper, 0);

        if (value == HARMLESS)
        {
            // Keeps hissing and flashing, but this tick's step can't reach the end of the fuse.
            if (var4 > FUSE - 5)
            {
                KirUtil.setInt(fieldTimeSinceIgnited, creeper, FUSE - 5);
            }
        }
        else if (creeper.isEntityAlive() && KirExtrasCompat.creeperState(creeper) > 0 && var4 + KirExtrasCompat.creeperState(creeper) >= FUSE)
        {
            // It would explode during this tick: explode it here without the block damage instead.
            KirExtrasCompat.explodeWithoutBlocks(world, creeper, creeper.posX, creeper.posY, creeper.posZ, KirExtrasCompat.isPowered(creeper) ? 6.0F : 3.0F, false);
            KirExtrasCompat.setDead(creeper);
        }
    }

//#if MC >= a1.2
    /** Replaces a ghast's fireball with a KirFireball, which flies the same but breaks no blocks. */
    private static void swapFireball(World world, Entity fireball)
    {
        try
        {
            KirFireball var2 = new KirFireball(world);
            int var3 = KirCompat.entityId(var2);
            KirUtil.copyFields(fireball, var2);
            KirCompat.setEntityId(var2, var3);
            var2.isDead = false;
            KirExtrasCompat.setDead(fireball);
            KirExtrasCompat.spawnEntity(world, var2);
        }
        catch (Exception var4)
        {
            KirUtil.log("Could not replace a ghast fireball", var4);
        }
    }

    /** A ghast fireball whose explosion breaks no blocks (Mob Griefing: Off). */
    public static class KirFireball extends KirFireballBase
    {
        public KirFireball(World par1World)
        {
            super(par1World);
        }

        protected void onImpact(MovingObjectPosition par1MovingObjectPosition)
        {
            if (KirExtrasCompat.isServerWorld(this.worldObj) && mod_KirmodExtras.MOB_GRIEFING.getValue() == OFF)
            {
                // Beta 1.7.3's fireball gives no hit (see its KirFireballBase): there the explosion does the harm.
                if (par1MovingObjectPosition != null && par1MovingObjectPosition.entityHit != null)
                {
                    KirExtrasCompat.hurtByFireball(par1MovingObjectPosition.entityHit, this);
                }

                KirExtrasCompat.explodeWithoutBlocks(this.worldObj, (Entity)null, this.posX, this.posY, this.posZ, 1.0F, true);
                KirExtrasCompat.setDead(this);
            }
            else
            {
                super.onImpact(par1MovingObjectPosition);
            }
        }
    }
//#endif
}
