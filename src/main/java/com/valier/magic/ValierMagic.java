package com.valier.magic;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraftforge.common.MinecraftForge;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.valier.magic.config.MagicConfig;
import com.valier.magic.material.MagicMaterials;
import com.valier.magic.perf.Cost;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketEvents;
import com.valier.magic.socket.SocketRecipes;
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
import cpw.mods.fml.common.event.FMLLoadCompleteEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Valier Magic: one mod with two schools of magic for GTNH, Embers (based on Embers Rekindled, MIT) and Sorcery (based
 * on Astral Sorcery by HellFirePvP and wiiv, GPLv3), plus the core they share. Each school is a {@link Module} in its
 * own package ({@code embers}, {@code sorcery}); this class calls them in order. The core:
 * <ul>
 * <li>{@code worldgen}: features that generate once per chunk, inside GregTech's world generation for new chunks and by
 * a lazy retro-gen pass for chunks that already exist. A marker in the chunk ({@code Level.ValierMagic}) keeps it to
 * once. Structures stay out of claimed land and away from player blocks.</li>
 * <li>{@code test}: the self-test runner ({@code /vmagic selftest <step>}, only with
 * {@code -Dvaliermagic.selftest=true}). Schools register their own steps.</li>
 * <li>{@code perf}: one bounded loop a tick for every machine ({@code MagicScheduler}) and {@code /vmagic cost}.</li>
 * <li>{@code socket}: equipment sockets (heat, levels, socketed augments/gems/runes with a GT-tier power factor).</li>
 * <li>{@code energy.ember}: the Ember API. {@code client.model}: a renderer for 1.12-style JSON element models.</li>
 * <li>{@code codex}, {@code material}, {@code energy.starlight}: written by the Sorcery side.</li>
 * </ul>
 */
@Mod(
    modid = ValierMagic.MODID,
    name = "Valier Magic",
    version = Tags.VERSION,
    acceptedMinecraftVersions = "[1.7.10]",
    // 1.8.1: clients from 1.8.0 on may join (1.8.x patches stay network-compatible: server-only changes).
    acceptableRemoteVersions = "[1.11.0,1.12)",
    dependencies = "required-after:gregtech;after:bartworks;after:serverutilities;after:NotEnoughItems;after:GalacticraftCore;after:personalspace;after:cropsnh")
public class ValierMagic {

    public static final String MODID = "valiermagic";
    public static final Logger LOG = LogManager.getLogger("ValierMagic");
    public static final SimpleNetworkWrapper NET = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);

    @Mod.Instance(MODID)
    public static ValierMagic instance;

    @SidedProxy(clientSide = "com.valier.magic.client.ClientProxy", serverSide = "com.valier.magic.CommonProxy")
    public static CommonProxy proxy;

    public static File configDir;

    /**
     * The schools, in load order. Looked up by name so each branch builds while the other school is being moved in; a
     * school missing from the jar is logged loudly, and its self-tests are missing from the run.
     */
    private static final String[][] MODULE_CLASSES = { { "embers", "com.valier.magic.embers.EmbersModule" },
        { "sorcery", "com.valier.magic.sorcery.SorceryModule" },
        { "confluence", "com.valier.magic.confluence.ConfluenceModule" },
        { "fairy", "com.valier.magic.fae.FaeModule" } };

    private static final List<Module> modules = new ArrayList<>();

    /** The loaded schools, in load order. */
    public static List<Module> modules() {
        return Collections.unmodifiableList(modules);
    }

    public static boolean hasModule(String id) {
        for (Module m : modules) if (m.id()
            .equals(id)) return true;
        return false;
    }

    private static void loadModules() {
        for (String[] mc : MODULE_CLASSES) {
            try {
                Module m = (Module) Class.forName(mc[1])
                    .getConstructor()
                    .newInstance();
                if (!m.id()
                    .equals(mc[0]))
                    throw new IllegalStateException(mc[1] + " has id " + m.id() + ", expected " + mc[0]);
                modules.add(m);
            } catch (ClassNotFoundException e) {
                LOG.warn("Valier Magic: the {} school is not in this build ({} missing)", mc[0], mc[1]);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Valier Magic: could not load the " + mc[0] + " school", e);
            }
        }
        List<String> ids = new ArrayList<>();
        for (Module m : modules) ids.add(m.id());
        LOG.info("Valier Magic schools: {}", ids);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        configDir = event.getModConfigurationDirectory();
        MagicConfig.load(new File(configDir, "valiermagic.cfg"));
        MinecraftForge.EVENT_BUS.register(ChunkMarkers.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(RetroGen.INSTANCE);
        MinecraftForge.EVENT_BUS.register(RetroGen.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(com.valier.magic.worldgen.RetroSweep.INSTANCE); // /vmagic retrogen sweep
        FMLCommonHandler.instance()
            .bus()
            .register(MagicScheduler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(MagicScheduler.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(Cost.TICKER);
        MinecraftForge.EVENT_BUS.register(SocketEvents.INSTANCE);
        MinecraftForge.EVENT_BUS.register(com.valier.magic.energy.GtCables.INSTANCE); // GT6-style cables (VT 2.4.3)
        FMLCommonHandler.instance()
            .bus()
            .register(SocketEvents.INSTANCE); // the once-a-second tick hook (PlayerTickEvent is on the FML bus)
        FMLCommonHandler.instance()
            .bus()
            .register(SocketRecipes.EVENTS);
        if (SelfTests.ENABLED) {
            FMLCommonHandler.instance()
                .bus()
                .register(SelfTests.TICKER);
            CoreSelfTests.register();
        }
        // the mod adds its own BetterQuesting line when it is missing (after a pack update), if the config allows
        if (Loader.isModLoaded("betterquesting")) com.valier.magic.compat.quests.QuestAutoInstall.register();
        MagicMaterials.preInit(); // Dawnstone and Starmetal as GT materials (BartWorks Werkstoffs)
        com.valier.magic.codex.Codex.preInit(); // the shared research map: channel, unlock events, toasts
        com.valier.magic.boon.Boons.preInit(); // 1.2: Valier boons (timed effects, no potion ids): channel, HUD
        proxy.preInit(event);
        loadModules();
        for (Module m : modules) m.preInit(event, MagicConfig.config);
        if (MagicConfig.config.hasChanged()) MagicConfig.config.save();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        // After GregTech's own generator (also Integer.MAX_VALUE, registered earlier): only runs features for chunks
        // the GT bridge did not cover (dimensions GT generates no ores in).
        GameRegistry.registerWorldGenerator(new MagicWorldGenerator(), Integer.MAX_VALUE);
        NetworkRegistry.INSTANCE.registerGuiHandler(this, MagicGui.INSTANCE);
        SocketRecipes.register();
        proxy.init(event);
        for (Module m : modules) m.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        if (Loader.isModLoaded("gregtech")) GtBridge.install();
        proxy.postInit(event);
        for (Module m : modules) m.postInit(event);
        com.valier.magic.confluence.crops.ConfluenceCrops.postInit(); // CropsNH crops, after its own (1.2)
    }

    /** Every mod's recipes exist: Dawnstone comes out of the alloy smelter (Embers' Mixer and GT's LV mixer only). */
    @Mod.EventHandler
    public void loadComplete(FMLLoadCompleteEvent event) {
        MagicMaterials.afterRecipes();
        if (hasModule("confluence")) com.valier.magic.forgecraft.ForgeContent.loadComplete(); // 1.7: braces from GT's
                                                                                              // frames
        com.valier.magic.codex.ValierFieldNotes.append();
        com.valier.magic.codex.Codex.index(); // every school's research is registered
        if (hasModule("fairy")) com.valier.magic.fae.FaeRecipes.loadComplete(); // 1.8: after GT's recipe removals
        if (hasModule("fairy") && com.valier.magic.fae.mirror.Mirror.available())
            com.valier.magic.fae.mirror.Mirror.loadComplete(); // 1.8: a fairy for every bee species, every mod's
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new MagicCommand());
        for (Module m : modules) m.serverStarting(event);
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        com.valier.magic.worldgen.RetroSweep.INSTANCE.serverStarted(); // a sweep that was running carries on
        // BetterQuesting has loaded its database by now: check our quest line on the next tick
        if (Loader.isModLoaded("betterquesting"))
            com.valier.magic.compat.quests.QuestAutoInstall.INSTANCE.request("server start");
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        com.valier.magic.worldgen.RetroSweep.INSTANCE.serverStopped();
        RetroGen.INSTANCE.clear();
        ChunkMarkers.INSTANCE.clear();
        MagicScheduler.INSTANCE.clear();
    }
}
