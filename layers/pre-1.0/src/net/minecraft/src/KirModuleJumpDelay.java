//#if MC >= b1.0
package net.minecraft.src;

/**
 * Jump Delay (copy for Beta 1.7.3 and Alpha): unavailable. Beta 1.7.3 has no jump delay: holding jump already jumps again the moment you land (the 10-tick wait came with Beta 1.8). Kept so its key stays in Kirmod.cfg.
 */
public class KirModuleJumpDelay extends KirModule
{
    private static final String[] VALUES = new String[] {"Default", "Off"};

    public KirModuleJumpDelay()
    {
        super("jumpDelay", "Jump Delay", "Jump Delay", 0, "jumpdelay");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no jump delay (it came with Beta 1.8): holding jump already jumps again as you land.");
    }

    public String getCategory()
    {
        return CATEGORY_GAMEPLAY;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "After a jump, vanilla waits 10 ticks (half a second) before you can jump again.",
            describeValue("Default", "vanilla jump delay."),
            describeValue("Off", "holding jump jumps again the moment you land.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }
}
//#endif
