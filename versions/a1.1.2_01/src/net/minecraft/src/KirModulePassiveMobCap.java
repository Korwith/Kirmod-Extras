package net.minecraft.src;

/**
 * Passive Mob Cap (copy for Alpha 1.1.2_01): unavailable. Its animal cap is the player controller's SpawnerAnimals, counted over the whole world, not a creature type's cap. Kept so its key stays in Kirmod.cfg, and so it is listed
 * (grayed out, with the reason) while Kirmod's Show Unsupported Features is on, like the other unavailable modules.
 */
public class KirModulePassiveMobCap extends KirModule
{
    public static final int STEP = 5;
    public static final int MIN_CAP = 5;
    public static final int MAX_CAP = 200;
    public static final int VANILLA_CAP = 20;
    private static final String[] VALUES = new String[MAX_CAP / STEP];

    static
    {
        for (int var0 = 0; var0 < VALUES.length; ++var0)
        {
            VALUES[var0] = String.valueOf((var0 + 1) * STEP);
        }
    }

    public KirModulePassiveMobCap()
    {
        super("passiveMobCap", "Passive Mob Cap", "Passive Cap", VANILLA_CAP / STEP - 1, "passivecap", "animalcap");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " counts animals over the whole world in its own spawner, with no cap to change, so this is off.");
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_MOB_SPAWNING;
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isSlider()
    {
        return true;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "How many animals may be around you before new ones stop spawning."
        };
    }
}
