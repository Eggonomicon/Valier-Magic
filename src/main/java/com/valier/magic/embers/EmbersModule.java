package com.valier.magic.embers;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.valier.magic.MagicGui;
import com.valier.magic.Module;
import com.valier.magic.ValierMagic;
import com.valier.magic.embers.entity.EmbersEntities;
import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.embers.recipe.EmbersRecipes;
import com.valier.magic.embers.test.EmbersSelfTests;
import com.valier.magic.embers.world.EmberDensity;
import com.valier.magic.embers.world.SmallRuinFeature;
import com.valier.magic.test.SelfTests;
import com.valier.magic.worldgen.Features;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLInterModComms;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/**
 * The Embers school of Valier Magic: a 1.7.10 rewrite of Embers Rekindled (MIT) for GTNH. Ember is dug near bedrock
 * with the Ember Bore, burnt in the Ember Activator and sent with emitters and receptors; the Melter, Stamper and Mixer
 * Centrifuge work GregTech metals; the Ember Dynamo and Kindler join GregTech power. Its world generation (Small Ruins
 * with an Ancient Golem) runs through the core, inside GregTech's world generation and by retro-gen for old chunks.
 * <p>
 * Names: blocks and items {@code valiermagic:<name>}, tile entities {@code valiermagic.<name>}, icons
 * {@code valiermagic:embers/<texture>}, models {@code models/block/embers/}, sounds {@code valiermagic:embers.<event>},
 * lang {@code valiermagic.embers.*}, config categories {@code embers.*}, network channel {@code vm_embers}, entity ids
 * 0-19, GUI ids 0-49.
 */
public final class EmbersModule implements Module {

    public static final String ID = "embers";
    public static final String DOMAIN = ValierMagic.MODID;
    /** Prefix of the school's JSON block models: {@code JsonModels.get(DOMAIN, MODELS + name)}. */
    public static final String MODELS = "embers/";
    /** Prefix of the school's sound events. */
    public static final String SOUND = DOMAIN + ":embers.";
    public static final String CHANNEL = "vm_embers";
    public static final int GUI_FIRST = 0, GUI_LAST = 49;
    public static final Logger LOG = LogManager.getLogger("ValierMagic/Embers");

    public static CommonProxy proxy;

    /** {@code textures/<folder>/embers/<name>.png} in the mod's assets. */
    public static ResourceLocation texture(String folder, String name) {
        return new ResourceLocation(DOMAIN, "textures/" + folder + "/embers/" + name + ".png");
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event, Configuration config) {
        proxy = makeProxy();
        EmbersConfig.load(config);
        Content.register();
        for (EmbersTier t : EmbersTier.loaded()) t.register(config); // the ages after HV, each in its own package
        EmbersEntities.register();
        EmbersNet.register();
        Features.register(new SmallRuinFeature());
        FMLCommonHandler.instance()
            .bus()
            .register(EmberDensity.EVENTS);
        MinecraftForge.EVENT_BUS.register(EmberDensity.EVENTS);
        MinecraftForge.EVENT_BUS.register(com.valier.magic.embers.codex.EmbersTriggers.INSTANCE);
        if (SelfTests.ENABLED) {
            EmbersSelfTests.register();
            for (EmbersTier t : EmbersTier.loaded()) t.selfTests();
        }
        proxy.preInit(event);
    }

    @Override
    public void init(FMLInitializationEvent event) {
        EmbersRecipes.crafting();
        for (EmbersTier t : EmbersTier.loaded()) t.init();
        MagicGui.register(GUI_FIRST, GUI_LAST, new EmbersGui());
        // WAILA: the provider class is only loaded by WAILA, so Valier Magic runs without it
        if (Loader.isModLoaded("Waila")) FMLInterModComms
            .sendMessage("Waila", "register", "com.valier.magic.embers.compat.EmbersWailaProvider.callbackRegister");
        proxy.init(event);
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        EmbersRecipes.machines(); // after GregTech has filled the ore dictionary and its fluids
        com.valier.magic.embers.codex.EmbersResearch.register(); // the research map's Ember and Confluence tabs
        for (EmbersTier t : EmbersTier.loaded()) t.postInit();
        com.valier.magic.embers.codex.EmbersCodexPages.register(); // multiblocks, machine recipes, forged pages
        EmbersEntities.spawns();
        proxy.postInit(event);
    }

    /** The client helper on a player's computer (renderers, particles, HUD, Codex), else the plain server one. */
    private static CommonProxy makeProxy() {
        if (!FMLCommonHandler.instance()
            .getSide()
            .isClient()) return new CommonProxy();
        try {
            return (CommonProxy) Class.forName("com.valier.magic.embers.client.ClientProxy")
                .getConstructor()
                .newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Valier Magic: Embers client proxy", e);
        }
    }
}
