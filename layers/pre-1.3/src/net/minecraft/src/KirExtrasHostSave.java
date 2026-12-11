package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;

/**
 * The host player's saved data for the versions before 1.3 (KirModule.onSaveHostPlayer: Crafting Grid Storage's grid,
 * Sign Item Display's choices). From 1.3 Kirmod wraps the integrated server's player saver; before 1.3 the
 * singleplayer world saves its player into level.dat itself (ISaveHandler.saveWorldInfoAndPlayer), and Kirmod has no
 * hook there. So the world's save handler is wrapped: when the world saves with its player, the player's tag is
 * written as vanilla writes it, the modules add to it (mod_Kirmod.saveHostPlayer), and level.dat is saved with that
 * tag (saveWorldInfo, which writes the same file from WorldInfo's player tag, lent for the call). Everything else is
 * the save handler's own. The world's other dimensions get the same handler (vanilla hands it on).
 *
 * Reading it back: before 1.3 the world hands its saved player tag to the player as it spawns and then forgets it
 * (World.spawnPlayerWithLoadedChunks), before any module ticks, so world.getWorldInfo().getPlayerNBTTagCompound() is
 * empty by then. savedPlayerTag reads it from level.dat instead, which holds what the last save wrote.
 */
public final class KirExtrasHostSave implements InvocationHandler
{
    private static final Field fieldSaveHandler = KirExtrasUtil.findField(World.class, "saveHandler");
    private static final Method methodSaveDirectory = KirExtrasUtil.findMethod(SaveHandler.class, "getSaveDirectory");

    private static boolean failed = false;

    private final Object handler;

    private KirExtrasHostSave(Object handler)
    {
        this.handler = handler;
    }

    /** Wraps world's save handler, once; a multiplayer world (the server's) is left alone. */
    public static void install(World world)
    {
        if (failed || fieldSaveHandler == null || world == null || KirCompat.isRemote(world))
        {
            return;
        }

        try
        {
            Object var1 = fieldSaveHandler.get(world);

            if (var1 == null || Proxy.isProxyClass(var1.getClass()) && Proxy.getInvocationHandler(var1) instanceof KirExtrasHostSave)
            {
                return;
            }

            Class var2 = fieldSaveHandler.getType();
            fieldSaveHandler.set(world, Proxy.newProxyInstance(var2.getClassLoader(), new Class[] {var2}, new KirExtrasHostSave(var1)));
        }
        catch (Exception var3)
        {
            failed = true;
            KirUtil.log("Kirmod Extras could not hook into saving the player (the crafting grid and sign choices are not saved)", var3);
        }
    }

    /** A world's save handler as vanilla made it (this class's wrapper unwrapped), or null. */
    public static Object saveHandler(World world)
    {
        try
        {
            Object var1 = world != null && fieldSaveHandler != null ? fieldSaveHandler.get(world) : null;

            if (var1 != null && Proxy.isProxyClass(var1.getClass()) && Proxy.getInvocationHandler(var1) instanceof KirExtrasHostSave)
            {
                return ((KirExtrasHostSave)Proxy.getInvocationHandler(var1)).handler;
            }

            return var1;
        }
        catch (IllegalAccessException var2)
        {
            return null;
        }
    }

    /** The player's tag as the singleplayer world's level.dat last saved it (with the modules' additions), or null. */
    public static NBTTagCompound savedPlayerTag(World world)
    {
        Object var1 = saveHandler(world);

        if (!(var1 instanceof SaveHandler) || methodSaveDirectory == null)
        {
            return null;
        }

        try
        {
            java.io.File var2 = new java.io.File((java.io.File)methodSaveDirectory.invoke(var1, new Object[0]), "level.dat");

            if (!var2.isFile())
            {
                return null;
            }

            java.io.FileInputStream var3 = new java.io.FileInputStream(var2);
            NBTTagCompound var4;

            try
            {
                var4 = KirCompat.readCompressed(var3).getCompoundTag("Data");
            }
            finally
            {
                var3.close();
            }

            return var4.hasKey("Player") ? var4.getCompoundTag("Player") : null;
        }
        catch (Exception var8)
        {
            KirUtil.log("Kirmod Extras could not read the player from level.dat", var8);
            return null;
        }
    }

    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
    {
        Class[] var4 = method.getParameterTypes();

        try
        {
            if (var4.length == 2 && var4[0] == WorldInfo.class && var4[1] == List.class && ((List)args[1]).size() > 0)
            {
                this.saveWithPlayer((WorldInfo)args[0], (EntityPlayer)((List)args[1]).get(0), method);
                return null;
            }

            return method.invoke(this.handler, args);
        }
        catch (InvocationTargetException var6)
        {
            throw var6.getCause();
        }
    }

    /** saveWorldInfoAndPlayer(info, [player]) as vanilla does it, with the modules' additions in the player's tag. */
    private void saveWithPlayer(WorldInfo info, EntityPlayer player, Method original) throws Exception
    {
        Method var4 = null;
        Method[] var5 = original.getDeclaringClass().getMethods();

        for (int var6 = 0; var6 < var5.length; ++var6)
        {
            Class[] var7 = var5[var6].getParameterTypes();

            if (var7.length == 1 && var7[0] == WorldInfo.class && var5[var6].getReturnType() == Void.TYPE)
            {
                var4 = var5[var6];
            }
        }

        if (var4 == null)
        {
            original.invoke(this.handler, new Object[] {info, java.util.Collections.singletonList(player)});
            return;
        }

        NBTTagCompound var8 = new NBTTagCompound();
        player.writeToNBT(var8);
        mod_Kirmod.saveHostPlayer(player, var8);

        // WorldInfo's player tag is the one a world hands the player as it spawns (vanilla empties it then): it is
        // only lent for the save, so a later spawn can't load this copy.
        NBTTagCompound var9 = info.getPlayerNBTTagCompound();
        info.setPlayerNBTTagCompound(var8);

        try
        {
            var4.invoke(this.handler, new Object[] {info});
        }
        finally
        {
            info.setPlayerNBTTagCompound(var9);
        }
    }
}
