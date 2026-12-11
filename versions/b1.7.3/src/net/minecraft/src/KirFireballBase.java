package net.minecraft.src;

/**
 * What a ghast shoots (Minecraft Beta 1.7.3 copy): EntityFireball. KirModuleMobGriefing.KirFireball extends it; a
 * fireball of exactly this class is swapped for one.
 *
 * Beta 1.7.3's fireball has no impact method: onUpdate explodes it in place, unless the world is a multiplayer
 * client's. So for the tick, this fireball's world says it is one, which leaves vanilla's explosion out (the fireball
 * still flies, and dies where it hits, exactly as before); if it died in that tick, onImpact is called, with no hit
 * (vanilla's hit does no damage of its own: the explosion does).
 */
public class KirFireballBase extends EntityFireball
{
    public KirFireballBase(World par1World)
    {
        super(par1World);
    }

    public void onUpdate()
    {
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
    }

    /** The fireball hit something (no hit is given in Beta 1.7.3): vanilla's explosion by default. */
    protected void onImpact(MovingObjectPosition par1MovingObjectPosition)
    {
        this.worldObj.newExplosion((Entity)null, this.posX, this.posY, this.posZ, 1.0F, true);
    }
}
