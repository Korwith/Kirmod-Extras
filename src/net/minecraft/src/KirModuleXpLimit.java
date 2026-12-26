package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * XP Limit: a slider, "Off" (the default) or level 1 to 100. From that level on, the player leaves experience orbs
 * alone, so no experience goes into levels past the ones an enchantment needs.
 *
 * Vanilla only lets a player absorb an orb while EntityPlayer.xpCooldown is 0, and counts it down by 1 a tick right
 * before the player touches orbs, so keeping it at 2 refuses them all. The orbs stay in the world as they are: they
 * still drift to the player, despawn as usual, and are absorbed once the level is below the limit again. Only orbs are
 * limited, not /xp. It runs on the integrated server, for the host player; on a remote server it does nothing, as the
 * server decides when orbs are picked up.
 */
public class KirModuleXpLimit extends KirModule
{
    public static final int MAX_LEVEL = 100;

    /** "Off", then "1" to "100": value i is level i. */
    private static final String[] VALUES = new String[MAX_LEVEL + 1];

    static
    {
        VALUES[0] = "Off";

        for (int var0 = 1; var0 < VALUES.length; ++var0)
        {
            VALUES[var0] = String.valueOf(var0);
        }
    }

    public KirModuleXpLimit()
    {
        super("xpLimit", "XP Limit", "XP Limit", 0, "xplimit", "xpcap");
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isSlider()
    {
        return true;
    }

    public String getCategory()
    {
        return mod_KirmodExtras.CATEGORY_XP;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Stops you absorbing experience orbs once you reach a level, so none is wasted on levels you don't need.",
            describeValue("Off", "vanilla, no limit."),
            describeValue("1 to " + MAX_LEVEL, "at that level or above, orbs are left alone until you spend levels."),
//#if MC < 1.3
            note("The best enchantments take level 50 in this version."),
//#else
            note("The best enchantments take level 30 in this version."),
//#endif
            note("Orbs still drift to you, and despawn after 5 minutes as usual. Works in singleplayer and on a LAN world you host.")
        };
    }

    /** Accepts any level, clamped to 0 (Off) to 100, as well as the value names. */
    public int findValue(String name)
    {
        try
        {
            return Math.max(0, Math.min(Integer.parseInt(name.trim()), MAX_LEVEL));
        }
        catch (NumberFormatException var3)
        {
            return super.findValue(name);
        }
    }

    public boolean isAvailable()
    {
        return KirWorldHook.isAvailable();
    }

    public void update(Minecraft mc)
    {
        KirWorldHook.installAll(mc);
    }

    /** Whether player is at the limit and absorbs no more orbs (XP Pickup asks too). */
    public boolean isReached(EntityPlayer player)
    {
        return this.isEnabled() && this.getValue() > 0 && KirCompat.experienceLevel(player) >= this.getValue();
    }

    public boolean hasServerPlayerTick()
    {
        return this.getValue() > 0;
    }

    /** Keeps the player from absorbing orbs at the limit. Called on the server thread, every tick, for the host player. */
    public void onServerPlayerTick(EntityPlayer player)
    {
        if (this.isReached(player))
        {
            player.xpCooldown = 2;
        }
    }
}
