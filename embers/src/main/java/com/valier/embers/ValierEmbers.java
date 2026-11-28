package com.valier.embers;

import java.io.File;

import net.minecraftforge.common.MinecraftForge;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.valier.embers.entity.EmbersEntities;
import com.valier.embers.net.EmbersNet;
import com.valier.embers.recipe.EmbersRecipes;
import com.valier.embers.test.EmbersSelfTests;
import com.valier.embers.world.EmberDensity;
import com.valier.embers.world.SmallRuinFeature;
import com.valier.magic.test.SelfTests;
import com.valier.magic.worldgen.Features;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.network.NetworkRegistry;

/**
 * Valier Embers, the Embers school of Valier Magic: a 1.7.10 rewrite of Embers Rekindled (MIT) for GTNH. Ember is dug
 * near bedrock with the Ember Bore, burnt in the Ember Activator and sent with emitters and receptors; the Melter,
 * Stamper and Mixer Centrifuge work GregTech metals. Its world generation (Small Ruins with an Ancient Golem) runs
 * through the Valier Magic core, inside GregTech's world generation and by retro-gen for old chunks.
 */
@Mod(
    modid = ValierEmbers.MODID,
    name = "Valier Embers",
    version = Tags.VERSION,
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "required-after:valiermagic;required-after:gregtech;after:serverutilities")
public class ValierEmbers {

    public static final String MODID = "valierembers";
    public static final Logger LOG = LogManager.getLogger("ValierEmbers");

    @Mod.Instance(MODID)
    public static ValierEmbers instance;

    @SidedProxy(clientSide = "com.valier.embers.client.ClientProxy", serverSide = "com.valier.embers.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        EmbersConfig.load(new File(event.getModConfigurationDirectory(), "valierembers.cfg"));
        Content.register();
        EmbersEntities.register();
        EmbersNet.register();
        Features.register(new SmallRuinFeature());
        FMLCommonHandler.instance()
            .bus()
            .register(EmberDensity.EVENTS);
        MinecraftForge.EVENT_BUS.register(EmberDensity.EVENTS);
        if (SelfTests.ENABLED) EmbersSelfTests.register();
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        EmbersRecipes.crafting();
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new EmbersGui());
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        EmbersRecipes.machines(); // after GregTech has filled the ore dictionary and its fluids
        EmbersEntities.spawns();
        proxy.postInit(event);
    }
}
