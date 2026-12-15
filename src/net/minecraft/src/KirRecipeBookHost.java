//#if MC >= b1.0
package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * What the recipe book needs from the screen it sits in (the inventory or the crafting table). The screens
 * are subclasses of the vanilla ones, so they reach GuiContainer's protected fields; the book itself only uses
 * these public methods, which also works when the plugin's classes come from another class loader.
 */
public interface KirRecipeBookHost
{
    Minecraft getMinecraft();

    GuiContainer getScreen();

    int getGuiLeft();

    void setGuiLeft(int left);

    int getGuiTop();

    int getXSize();

    /** The recipe book button's position relative to guiLeft / guiTop. */
    int getBookButtonX();

    int getBookButtonY();
}
//#endif
