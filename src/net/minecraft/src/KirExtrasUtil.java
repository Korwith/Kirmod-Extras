package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * Reflection for Kirmod Extras that works on every Minecraft version, like Kirmod's KirUtil.findField: give the
 * vanilla member's MCP name only, as a string literal. ci/layout.py checks every name against the version's
 * mappings (the build fails on a name the version doesn't have) and writes its obfuscated names into
 * KirExtrasNames, Extras' own table: Kirmod's KirNames only lists the names Kirmod itself uses.
 */
public final class KirExtrasUtil
{
    private static Map classTable;
    private static Map fieldTable;
    private static Map methodTable;

    /** A declared field by its MCP name (in MCP and in a release), or null (logged). */
    public static Field findField(Class owner, String name)
    {
        return KirUtil.findField(owner, names(fieldTable(), owner, name));
    }

    /** A declared method by its MCP name and parameter types (none by default), or null (logged). */
    public static Method findMethod(Class owner, String name, Class ... params)
    {
        String[] var3 = names(methodTable(), owner, name);

        for (int var4 = 0; var4 < var3.length; ++var4)
        {
            try
            {
                Method var5 = owner.getDeclaredMethod(var3[var4], params);
                var5.setAccessible(true);
                return var5;
            }
            catch (NoSuchMethodException var6)
            {
                ;
            }
        }

        KirUtil.log("Method " + owner.getName() + "." + name + " not found", (Throwable)null);
        return null;
    }

    /** The names a member may have at runtime: the MCP name, then what KirExtrasNames lists for it. */
    private static String[] names(Map table, Class owner, String name)
    {
        String var3 = mcpClassName(owner);
        String var4 = var3 != null ? (String)table.get(var3 + "." + name) : null;

        if (var4 == null)
        {
            return new String[] {name};
        }

        String[] var5 = var4.split(" ");
        String[] var6 = new String[var5.length + 1];
        var6[0] = name;
        System.arraycopy(var5, 0, var6, 1, var5.length);
        return var6;
    }

    private static String mcpClassName(Class owner)
    {
        String var1 = owner.getName();

        if (var1.startsWith("net.minecraft."))
        {
            return var1.substring(var1.lastIndexOf('.') + 1);
        }

        if (classTable == null)
        {
            classTable = table(KirExtrasNames.CLASSES);
        }

        return (String)classTable.get(var1);
    }

    private static Map fieldTable()
    {
        if (fieldTable == null)
        {
            fieldTable = table(KirExtrasNames.FIELDS);
        }

        return fieldTable;
    }

    private static Map methodTable()
    {
        if (methodTable == null)
        {
            methodTable = table(KirExtrasNames.METHODS);
        }

        return methodTable;
    }

    private static Map table(String[] pairs)
    {
        HashMap var1 = new HashMap();

        for (int var2 = 0; var2 + 1 < pairs.length; var2 += 2)
        {
            var1.put(pairs[var2], pairs[var2 + 1]);
        }

        return var1;
    }

    private KirExtrasUtil()
    {
    }
}
