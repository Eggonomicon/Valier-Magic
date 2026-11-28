package com.valier.sorcery;

import java.io.File;
import java.util.Map;

import net.minecraftforge.common.MinecraftForge;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.valier.sorcery.codex.KnowledgeMessage;
import com.valier.sorcery.net.SkyMessage;
import com.valier.sorcery.net.WandMessage;
import com.valier.sorcery.sky.SkyEvents;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.network.NetworkCheckHandler;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

/**
 * Valier Sorcery: the starlight school of Valier Magic, a GTNH-tuned remake of Astral Sorcery's mechanics for
 * Minecraft 1.7.10. Starlight falls at night where the sky is open ({@link com.valier.sorcery.sky.Starlight}), the
 * constellations of each night are fixed by the world ({@link com.valier.sorcery.sky.Constellations}), and the
 * Luminous Crafting Table gathers it to craft. Based on Astral Sorcery by HellFirePvP (code) and wiiv (art):
 * https://github.com/HellFirePvP/AstralSorcery. See NOTICE.md.
 * <p>
 * It has blocks and items, so players need it too. The join check asks for the same major.minor version both ways.
 */
@Mod(
    modid = ValierSorcery.MODID,
    version = Tags.VERSION,
    name = "Valier Sorcery",
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "required-after:valiermagic;after:gregtech;after:serverutilities;after:GalacticraftCore;after:personalspace")
public class ValierSorcery {

    public static final String MODID = "valiersorcery";
    public static final Logger LOG = LogManager.getLogger("ValierSorcery");
    public static final SimpleNetworkWrapper NET = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);

    @Mod.Instance(MODID)
    public static ValierSorcery instance;

    @SidedProxy(clientSide = "com.valier.sorcery.client.ClientProxy", serverSide = "com.valier.sorcery.CommonProxy")
    public static CommonProxy proxy;

    /** Both sides must have Valier Sorcery with the same major.minor version: it adds blocks and items. */
    @NetworkCheckHandler
    public boolean checkRemote(Map<String, String> mods, Side remote) {
        String theirs = mods.get(MODID);
        if (theirs == null) return false;
        String a = majorMinor(theirs), b = majorMinor(Tags.VERSION);
        return a != null && a.equals(b);
    }

    /** "0.1" for "0.1.3", "v0.1.3-pre1" or "0.1"; null if it doesn't start with two numbers. */
    static String majorMinor(String version) {
        String v = version.trim();
        if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
        String[] parts = v.split("[.\\-+ ]");
        if (parts.length < 2 || !parts[0].matches("\\d+") || !parts[1].matches("\\d+")) return null;
        return Integer.parseInt(parts[0]) + "." + Integer.parseInt(parts[1]);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        SorceryConfig.load(new File(event.getModConfigurationDirectory(), MODID + ".cfg"));
        // Dawnstone and Starmetal as GT materials (core; idempotent, the merged mod calls it from the core too).
        com.valier.magic.material.MagicMaterials.preInit();
        SorceryBlocks.register();
        SorceryItems.register();
        NET.registerMessage(SkyMessage.Handler.class, SkyMessage.class, 0, Side.CLIENT);
        NET.registerMessage(WandMessage.Handler.class, WandMessage.class, 1, Side.CLIENT);
        NET.registerMessage(KnowledgeMessage.Handler.class, KnowledgeMessage.class, 2, Side.CLIENT);
        SkyEvents sky = new SkyEvents();
        MinecraftForge.EVENT_BUS.register(sky); // worlds loading
        FMLCommonHandler.instance()
            .bus()
            .register(sky); // logins, dimension changes, the night changing
        com.valier.sorcery.item.WandScanner wand = new com.valier.sorcery.item.WandScanner();
        FMLCommonHandler.instance()
            .bus()
            .register(wand); // held Resonating Wands, on player ticks
        com.valier.sorcery.world.SorceryFeatures.register(); // the ores, run by the Valier Magic core (new and old
                                                             // chunks)
        if (com.valier.magic.test.SelfTests.ENABLED) com.valier.sorcery.test.SelfTest.register(); // /vmagic selftest
                                                                                                  // sorcery.*
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new SorceryGui());
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        com.valier.sorcery.recipe.SorceryRecipes.registerCrafting();
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        com.valier.sorcery.recipe.SorceryRecipes.registerMachines(); // GregTech's machine recipes, once GT is set up
        com.valier.sorcery.world.OreFeatures.resolveHosts();
    }

    @Mod.EventHandler
    public void loadComplete(cpw.mods.fml.common.event.FMLLoadCompleteEvent event) {
        com.valier.magic.material.MagicMaterials.afterRecipes(); // Dawnstone stays out of the alloy smelter
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new SorceryCommand());
    }

}
