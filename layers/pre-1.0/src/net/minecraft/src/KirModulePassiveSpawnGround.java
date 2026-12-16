//#if MC >= b1.0
package net.minecraft.src;

/**
 * Passive Spawn Ground (copy for Beta 1.7.3 and Alpha): unavailable. It only changes Passive Spawning's Like Hostile pass, which Beta 1.7.3 does not need (see KirModulePassiveSpawning). Kept so its key stays in Kirmod.cfg.
 */
public class KirModulePassiveSpawnGround extends KirModule
{
    private static final String[] VALUES = new String[] {"Grass", "Any Block"};

    public KirModulePassiveSpawnGround()
    {
        super("passiveSpawnGround", "Passive Spawn Ground", "Spawn Ground", 0, "passiveground", "animalground");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no use for Passive Spawning (animals already spawn every tick), and this only changes it.");
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_MOB_SPAWNING;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "What animals may spawn on while Passive Spawning is Like Hostile.",
            describeValue("Grass", "vanilla: only on grass blocks."),
            describeValue("Any Block", "like hostile mobs: on any solid block.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAnyBlock()
    {
        return false;
    }
}
//#endif
