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

//#if MC < 1.0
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
//#if MC < 1.0
        this.worldObj.newExplosion((Entity)null, this.posX, this.posY, this.posZ, 1.0F, true);
//#elif MC < 1.3
        super.func_40071_a(par1MovingObjectPosition);
//#endif
//#if MC < 1.3
    }
//#endif
}
