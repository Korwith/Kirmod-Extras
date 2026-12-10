package net.minecraft.src;

/**
 * What a ghast shoots (Minecraft 1.7.10 copy): EntityLargeFireball, from 1.4 (EntityFireball is abstract, and also
 * the blaze's and the wither's). KirModuleMobGriefing.KirFireball extends it; a fireball of exactly this class is
 * swapped for one.
 */
public class KirFireballBase extends EntityLargeFireball
{
    public KirFireballBase(World par1World)
    {
        super(par1World);
    }
}
