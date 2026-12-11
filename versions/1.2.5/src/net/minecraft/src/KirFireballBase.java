package net.minecraft.src;

/**
 * What a ghast shoots (Minecraft 1.2.5 copy): EntityFireball, up to 1.3. KirModuleMobGriefing.KirFireball extends it; a
 * fireball of exactly this class is swapped for one. Vanilla's impact (func_40071_a in this version) is handed to
 * onImpact, as 1.3 names it.
 */
public class KirFireballBase extends EntityFireball
{
    public KirFireballBase(World par1World)
    {
        super(par1World);
    }

    protected void func_40071_a(MovingObjectPosition par1MovingObjectPosition)
    {
        this.onImpact(par1MovingObjectPosition);
    }

    /** The fireball hit something: vanilla's explosion by default. */
    protected void onImpact(MovingObjectPosition par1MovingObjectPosition)
    {
        super.func_40071_a(par1MovingObjectPosition);
    }
}
