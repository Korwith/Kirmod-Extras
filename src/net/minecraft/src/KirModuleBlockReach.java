package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Block Reach: a slider for how far away blocks can be broken, placed and used, 5 to 8 blocks in steps of a half, or
 * vanilla's reach. KirReach does the work, on the client and on the integrated server.
 */
public class KirModuleBlockReach extends KirModule
{
    private static final double MIN_REACH = 5.0D;
    private static final double MAX_REACH = 8.0D;
    private static final double STEP = 0.5D;

    /** Value i, from 1, is a reach of MIN_REACH + (i - 1) * STEP blocks. */
    private static final String[] VALUES = new String[] {"Default", "5", "5.5", "6", "6.5", "7", "7.5", "8"};

    public KirModuleBlockReach()
    {
        super("blockReach", "Block Reach", "Block Reach", 0, "blockreach", "reach");
    }

    public String[] getTooltip()
    {
        return new String[] {
            "How far away you can break, place and use blocks.",
            describeValue("Default", "vanilla, 4.5 blocks from your eyes (4 before Minecraft 1.3) and 5 in creative."),
            describeValue("5 to 8 blocks", "that many blocks. Never less than vanilla's."),
            note("Hitting mobs keeps vanilla's reach, and so do buckets. Chests and other screens still close more than 8 blocks away from you."),
            note("Works in singleplayer, where the server checks the distance too, and on a LAN world you host. Other servers decide the reach themselves, so it stays vanilla there.")
        };
    }

    public boolean isSlider()
    {
        return true;
    }

    public String getButtonString()
    {
        return this.getValue() == 0 ? super.getButtonString() : super.getButtonString() + " blocks";
    }

    /** Accepts any number of blocks, taken to the nearest half and to 8 at most (less than 5 is Default), as well as the value names. */
    public int findValue(String name)
    {
        try
        {
            double var2 = Double.parseDouble(name.trim());
            return var2 < MIN_REACH ? 0 : 1 + (int)Math.round((Math.min(var2, MAX_REACH) - MIN_REACH) / STEP);
        }
        catch (NumberFormatException var4)
        {
            return super.findValue(name);
        }
    }

    /** The reach in blocks, or 0 for vanilla's. */
    public double getReach()
    {
        return this.isEnabled() && this.getValue() > 0 ? MIN_REACH + (double)(this.getValue() - 1) * STEP : 0.0D;
    }

    public String getCategory()
    {
        return CATEGORY_GAMEPLAY;
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
        return KirReach.isAvailable();
    }

    public void update(Minecraft mc)
    {
        KirReach.update(mc);
    }

    /** Gives the host player Kirmod's server-side hooks, where the server's own check is changed (KirReachServer). */
    public boolean hasServerPlayerTick()
    {
        return this.getValue() > 0;
    }

    public void onServerPlayerTick(EntityPlayer player)
    {
        KirReach.tickServer(player);
    }
}
