package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Kirmod's player controllers (see its KirInteraction) with the crosshair's reach from KirReach: one subclass of each, as
 * the game swaps between them. Kirmod recognizes them as its own and leaves them in place. With both reach settings
 * back to vanilla they give the vanilla reach.
 */
final class KirReachControllers
{
    private static boolean failed = false;

    private KirReachControllers()
    {
    }

    /** Swaps Kirmod's controller for its subclass here. Called every frame; cheap once done. */
    static void install(Minecraft mc)
    {
        if (failed || mc.playerController == null)
        {
            return;
        }

        try
        {
//#if MC < 1.3
            PlayerController var1 = mc.playerController;
            PlayerController var2 = null;
//#else
            PlayerControllerMP var1 = mc.playerController;
            PlayerControllerMP var2 = null;
//#endif
            Class var3 = var1.getClass();

//#if MC < 1.3
            if (var3 == KirControllers.SP.class)
            {
                var2 = new SP(mc);
            }
//#if MC >= 1.0
            else if (var3 == KirControllers.Creative.class)
            {
                var2 = new Creative(mc);
            }
//#endif
//#else
            if (var3 == KirInteraction.KirPlayerController.class)
            {
                var2 = new Online(mc);
            }
//#if MC < 1.7
            else if (var3 == KirLocalController.class)
            {
                var2 = new Local(mc);
            }
//#endif
//#endif

            if (var2 != null)
            {
                KirUtil.copyFields(var1, var2);
                mc.playerController = var2;
            }
        }
        catch (Exception var4)
        {
            failed = true;
            KirUtil.log("Could not change the block reach", var4);
        }
    }

//#if MC < 1.3
    /** Survival in singleplayer. Multiplayer's controller is left alone: its reach is the server's to decide. */
    static class SP extends KirControllers.SP
    {
        private final Minecraft client;

        SP(Minecraft mc)
        {
            super(mc);
            this.client = mc;
        }

        public float getBlockReachDistance()
        {
            return KirReach.rayLength(this.client, super.getBlockReachDistance());
        }
    }

//#if MC >= 1.0
    static class Creative extends KirControllers.Creative
    {
        private final Minecraft client;

        Creative(Minecraft mc)
        {
            super(mc);
            this.client = mc;
        }

        public float getBlockReachDistance()
        {
            return KirReach.rayLength(this.client, super.getBlockReachDistance());
        }
    }
//#endif
//#else
    static class Online extends KirInteraction.KirPlayerController
    {
        private final Minecraft client;

        Online(Minecraft mc)
        {
            super(mc, (Object)null);
            this.client = mc;
        }

        public float getBlockReachDistance()
        {
            return KirReach.rayLength(this.client, super.getBlockReachDistance());
        }
    }

//#if MC < 1.7
    /** Integrated Server Off. */
    static class Local extends KirLocalController
    {
        private final Minecraft client;

        Local(Minecraft mc)
        {
            super(mc, (Object)null);
            this.client = mc;
        }

        public float getBlockReachDistance()
        {
            return KirReach.rayLength(this.client, super.getBlockReachDistance());
        }
    }
//#endif
//#endif
}
