package com.valier.magic;

import java.io.File;

import net.minecraftforge.common.MinecraftForge;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.valier.magic.config.MagicConfig;
import com.valier.magic.test.CoreSelfTests;
import com.valier.magic.test.SelfTests;
import com.valier.magic.worldgen.ChunkMarkers;
import com.valier.magic.worldgen.GtBridge;
import com.valier.magic.worldgen.MagicWorldGenerator;
import com.valier.magic.worldgen.RetroGen;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Valier Magic core: the pieces its two schools share, Valier Embers (an Embers port) and Valier Sorcery (an Astral
 * Sorcery port).
 * <ul>
 * <li>{@code worldgen}: features that generate once per chunk, inside GregTech's world generation for new chunks and by
 * a lazy retro-gen pass for chunks that already exist. A marker in the chunk ({@code Level.ValierMagic}) keeps it to
 * once. Structures stay out of claimed land and away from player blocks.</li>
 * <li>{@code test}: the self-test runner ({@code /vmagic selftest <step>}, only with
 * {@code -Dvaliermagic.selftest=true}).
 * Schools register their own steps.</li>
 * <li>{@code energy.ember}: the Ember API. {@code client.model}: a renderer for 1.12-style JSON element models.</li>
 * <li>{@code codex}, {@code material}, {@code energy.starlight}: written by the Valier Sorcery side.</li>
 * </ul>
 */
@Mod(
    modid = ValierMagic.MODID,
    name = "Valier Magic",
    version = Tags.VERSION,
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "after:gregtech;after:serverutilities")
public class ValierMagic {

    public static final String MODID = "valiermagic";
    public static final Logger LOG = LogManager.getLogger("ValierMagic");
    public static final SimpleNetworkWrapper NET = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);

    @Mod.Instance(MODID)
    public static ValierMagic instance;

    @SidedProxy(clientSide = "com.valier.magic.client.ClientProxy", serverSide = "com.valier.magic.CommonProxy")
    public static CommonProxy proxy;

    public static File configDir;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        configDir = event.getModConfigurationDirectory();
        MagicConfig.load(new File(configDir, "valiermagic.cfg"));
        ChunkMarkers markers = ChunkMarkers.INSTANCE;
        MinecraftForge.EVENT_BUS.register(markers);
        FMLCommonHandler.instance()
            .bus()
            .register(RetroGen.INSTANCE);
        MinecraftForge.EVENT_BUS.register(RetroGen.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(com.valier.magic.perf.MagicScheduler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(com.valier.magic.perf.MagicScheduler.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(com.valier.magic.perf.Cost.TICKER);
        if (SelfTests.ENABLED) {
            FMLCommonHandler.instance()
                .bus()
                .register(SelfTests.TICKER);
            CoreSelfTests.register();
        }
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        // After GregTech's own generator (also Integer.MAX_VALUE, registered earlier): only runs features for chunks
        // the
        // GT bridge did not cover (dimensions GT generates no ores in).
        GameRegistry.registerWorldGenerator(new MagicWorldGenerator(), Integer.MAX_VALUE);
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        if (Loader.isModLoaded("gregtech")) GtBridge.install();
        proxy.postInit(event);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new MagicCommand());
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        RetroGen.INSTANCE.clear();
        ChunkMarkers.INSTANCE.clear();
        com.valier.magic.perf.MagicScheduler.INSTANCE.clear();
    }
}
