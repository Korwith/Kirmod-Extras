//#if MC >= a1.2
package net.minecraft.src;

/**
 * What a ghast shoots: EntityFireball up to 1.3, EntityLargeFireball from 1.4 (EntityFireball is abstract, and also
 * the blaze's and the wither's). KirModuleMobGriefing.KirFireball extends it; a fireball of exactly this class is
 * swapped for one.
 *
 * From 1.0 to 1.2 vanilla's impact (func_40071_a) is handed to onImpact, as 1.3 names it. Beta 1.7.3's fireball has
 * no impact method: onUpdate explodes it in place, unless the world is a multiplayer client's. So for the tick, this
 * fireball's world says it is one, which leaves vanilla's explosion out (the fireball still flies, and dies where it
 * hits, exactly as before); if it died in that tick, onImpact is called, with no hit (vanilla's hit does no damage of
 * its own: the explosion does).
 *
 * Alpha's fireball explodes in onUpdate whatever the world is. So before vanilla's tick this one makes vanilla's own hit
 * test (the blocks on its way, then the entities, its ghast left out for its first 25 ticks); on a hit, that tick is
 * onImpact's instead of vanilla's.
 */
//#if MC < 1.4
public class KirFireballBase extends EntityFireball
//#else
public class KirFireballBase extends EntityLargeFireball
//#endif
{
    public KirFireballBase(World par1World)
    {
        super(par1World);
    }

//#if MC < b1.0
    private static final java.lang.reflect.Field fieldShooter = KirExtrasUtil.findField(EntityFireball.class, "field_9397_j");
    private static final java.lang.reflect.Field fieldTicksInAir = KirExtrasUtil.findField(EntityFireball.class, "field_9395_l");

    public void onUpdate()
    {
        MovingObjectPosition var1 = KirCompat.isRemote(this.worldObj) ? null : this.nextHit();

        if (var1 == null)
        {
            super.onUpdate();
        }
        else
        {
            this.onImpact(var1);
        }
    }

    /** What vanilla's onUpdate is about to hit this tick, or null (its own test, before it moves). */
    private MovingObjectPosition nextHit()
    {
        Vec3D var1 = Vec3D.createVector(this.posX, this.posY, this.posZ);
        Vec3D var2 = Vec3D.createVector(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
        MovingObjectPosition var3 = this.worldObj.rayTraceBlocks(var1, var2);

        if (var3 != null)
        {
            var2 = Vec3D.createVector(var3.hitVec.xCoord, var3.hitVec.yCoord, var3.hitVec.zCoord);
        }

        Object var4 = null;
        int var5 = KirUtil.getInt(fieldTicksInAir, this, 0) + 1;

        try
        {
            var4 = fieldShooter != null ? fieldShooter.get(this) : null;
        }
        catch (IllegalAccessException var14)
        {
            ;
        }

        Entity var6 = null;
        double var7 = 0.0D;
        java.util.List var9 = this.worldObj.getEntitiesWithinAABBExcludingEntity(this, this.boundingBox.addCoord(this.motionX, this.motionY, this.motionZ).expand(1.0D, 1.0D, 1.0D));

        for (int var10 = 0; var10 < var9.size(); ++var10)
        {
            Entity var11 = (Entity)var9.get(var10);

            if (!var11.canBeCollidedWith() || var11 == var4 && var5 < 25)
            {
                continue;
            }

            MovingObjectPosition var12 = var11.boundingBox.expand(0.30000001192092896D, 0.30000001192092896D, 0.30000001192092896D).func_1169_a(var1, var2);

            if (var12 != null)
            {
                double var13 = var1.distanceTo(var12.hitVec);

                if (var13 < var7 || var7 == 0.0D)
                {
                    var6 = var11;
                    var7 = var13;
                }
            }
        }

        return var6 != null ? new MovingObjectPosition(var6) : var3;
    }
//#elif MC < 1.0
    public void onUpdate()
//#elif MC < 1.3
    protected void func_40071_a(MovingObjectPosition par1MovingObjectPosition)
//#endif
//#if MC < 1.3
    {
//#endif
//#if MC < 1.0
        boolean var1 = this.worldObj.multiplayerWorld;
        boolean var2 = this.isDead;
        this.worldObj.multiplayerWorld = true;

        try
        {
            super.onUpdate();
        }
        finally
        {
            this.worldObj.multiplayerWorld = var1;
        }

        if (!var1 && !var2 && this.isDead)
        {
            this.onImpact((MovingObjectPosition)null);
        }
//#elif MC < 1.3
        this.onImpact(par1MovingObjectPosition);
//#endif
//#if MC < 1.3
    }

//#endif
    /** The fireball hit something: vanilla's explosion by default. */
//#if MC < 1.3
    protected void onImpact(MovingObjectPosition par1MovingObjectPosition)
    {
//#endif
//#if MC < b1.0
        // Vanilla's impact: the hit is attacked for no damage, then the explosion, and the fireball is gone.
        if (par1MovingObjectPosition != null && par1MovingObjectPosition.entityHit != null)
        {
            KirExtrasCompat.hurtByFireball(par1MovingObjectPosition.entityHit, this);
        }

        this.worldObj.newExplosion((Entity)null, this.posX, this.posY, this.posZ, 1.0F, true);
        KirExtrasCompat.setDead(this);
//#elif MC < 1.0
        this.worldObj.newExplosion((Entity)null, this.posX, this.posY, this.posZ, 1.0F, true);
//#elif MC < 1.3
        super.func_40071_a(par1MovingObjectPosition);
//#endif
//#if MC < 1.3
    }
//#endif
}
//#endif
