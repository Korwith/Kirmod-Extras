//#if MC >= 1.3
package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Freecam Chunk Loading: "On" loads the chunks around Freecam's camera, and generates the ones that don't exist yet, as
 * if the player were there. The chunks around the player stay loaded. See KirFreecamChunks.
 */
public class KirModuleFreecamChunks extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleFreecamChunks()
    {
        super("freecamChunks", "Freecam Chunk Loading", "Freecam Chunks", 0, "freecamchunks", "fcchunks");
    }

    public String getCategory()
    {
        return KirModuleIsometric.CATEGORY_CAMERA;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Loads the world around the Freecam camera, wherever it flies.",
            describeValue("Off", "only the chunks around your body are loaded, so the world ends there."),
            describeValue("On", "the chunks around the camera are loaded too, nearest first, and new ones are generated and saved with your world."),
            note("Mobs and items far from your body stay invisible: the game only sends the ones near you."),
            note("Works in singleplayer and on a LAN world you host. Other servers decide what they send.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
        return KirFreecam.isAvailable() && KirWorldHook.isAvailable() && KirFreecamChunks.isAvailable();
    }

    public boolean isOn()
    {
        return this.isEnabled() && this.getValue() == 1;
    }

    public void update(Minecraft mc)
    {
        if (this.getValue() == 1 && KirCamera.isFreecamOn())
        {
            KirWorldHook.installAll(mc);
        }
    }

    public void onServerWorldTick(World world)
    {
        KirFreecamChunks.tick(world);
    }
}
//#endif
