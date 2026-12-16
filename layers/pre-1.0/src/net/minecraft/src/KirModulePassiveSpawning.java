//#if MC >= b1.0
package net.minecraft.src;

/**
 * Passive Spawning (copy for Beta 1.7.3 and Alpha): unavailable. Beta 1.7.3 already spawns animals every tick, the way it spawns hostile mobs, and lets them despawn; the 20-second pass this module works around came with Beta 1.8. Kept so its key stays in Kirmod.cfg.
 */
public class KirModulePassiveSpawning extends KirModule
{
    private static final String[] VALUES = new String[] {"Vanilla", "Like Hostile"};

    public KirModulePassiveSpawning()
    {
        super("passiveSpawning", "Passive Spawning", "Passive Spawning", 0, "passivespawning", "animalspawning");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " already spawns animals every tick, like hostile mobs, and they despawn (that changed in Beta 1.8), so this is off.");
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_MOB_SPAWNING;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "How animals spawn: like hostile mobs, at any light level, with a higher cap.",
            describeValue("Vanilla", "the vanilla rules."),
            describeValue("Like Hostile", "animals spawn like hostile mobs, every tick, at any light level.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }
}
//#endif
