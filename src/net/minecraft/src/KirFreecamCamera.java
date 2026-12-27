//#if MC >= b1.0
package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Freecam's camera with a crosshair: it points at the block KirFreecam.select gives (see there). It flies and turns as
 * Kirmod's does.
 */
class KirFreecamCamera extends KirCamera.Camera
{
    /** True between rayTrace and the getPosition that follows it in EntityRenderer.getMouseOver. */
    private boolean pointing = false;

    KirFreecamCamera(Minecraft mc)
    {
        super(mc, true);
    }

    /** Called by EntityRenderer.getMouseOver, every frame and every tick before clicks are handled. */
    public MovingObjectPosition rayTrace(double par1, float par3)
    {
        // Moves the camera.
        super.rayTrace(par1, par3);
        this.pointing = true;
        return KirFreecam.select(this.mc, this);
    }

    /**
     * getMouseOver goes on to look for an entity at this position. The camera has no look, so that only ever finds one it
     * is inside of: the player's own body, as Freecam starts there, and a click would hit it. Looked for far below the
     * world there is none.
     */
//#if MC < 1.8
    public Vec3 getPosition(float par1)
//#else
    public Vec3 getPositionEyes(float par1)
//#endif
    {
        if (this.pointing)
        {
            this.pointing = false;
            return KirCompat.vec3(this.worldObj, this.posX, -1000000.0D, this.posZ);
        }

//#if MC < 1.8
        return super.getPosition(par1);
//#else
        return super.getPositionEyes(par1);
//#endif
    }
}
//#endif
