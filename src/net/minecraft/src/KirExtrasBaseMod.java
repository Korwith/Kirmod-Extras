package net.minecraft.src;

/**
 * The BaseMod mod_KirmodExtras extends. It is in Extras' own zip so that Forge finds the mod: FML (1.3.2 to 1.5.2)
 * only takes a mod_ class in a mods/ zip for a ModLoader mod if its superclass is BaseMod or a BaseMod subclass in
 * the same zip, so a mod_KirmodExtras extending Kirmod's KirBaseMod (in Kirmod's zip) was put on the classpath as a
 * "non-mod file" and never loaded. From ModLoader 1.2.5 on KirBaseMod only has static helpers, which Extras calls as
 * KirBaseMod.registerKey(...). Before 1.2 (Beta 1.7.3, 1.0, 1.1) ModLoader capitalizes its hooks, so this extends
 * Kirmod's KirBaseMod instead, which passes them on to the names Extras implements; there is no FML there, so a
 * superclass in Kirmod's zip is fine.
 */
//#if MC < 1.2
public abstract class KirExtrasBaseMod extends KirBaseMod
//#else
public abstract class KirExtrasBaseMod extends BaseMod
//#endif
{
}
