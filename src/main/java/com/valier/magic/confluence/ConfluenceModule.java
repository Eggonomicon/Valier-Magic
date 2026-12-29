package com.valier.magic.confluence;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.valier.magic.Module;
import com.valier.magic.confluence.rite.AreaEffects;
import com.valier.magic.confluence.rite.OreSeeding;
import com.valier.magic.confluence.rite.Vigils;
import com.valier.magic.confluence.rite.Workings;
import com.valier.magic.confluence.rite.WorldRites;
import com.valier.magic.confluence.rite.Worldbridge;
import com.valier.magic.test.SelfTests;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/**
 * Valier Magic 1.1, Confluence Circles: the ritual structure of both arts. A ring of ember and star inlays round a
 * Confluence Stone, with focus plinths, from ring I (5x5, LV) to the Grand Ring (21x21, UHV); a heartstone per GT age;
 * Workings, Vigils, Bindings and Callings from {@link ConfluenceRites} (Embers' and Sorcery's); Quintessence and the
 * Fusion Working; the Confluence Hatch for automation. Loaded after Embers and Sorcery.
 * <p>
 * Names: blocks and items {@code valiermagic:<name>}, icons {@code valiermagic:confluence/<texture>}, lang
 * {@code valiermagic.confluence.*} ({@code src/main/lang/confluence.lang}), config category {@code confluence},
 * self-tests {@code confluence.*}.
 */
public final class ConfluenceModule implements Module {

    public static final String ID = "confluence";
    public static final Logger LOG = LogManager.getLogger("ValierMagic/Confluence");
    public static CommonProxy proxy;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event, Configuration config) {
        proxy = makeProxy();
        ConfluenceConfig.load(config);
        com.valier.magic.confluence.realm.Realm.load(config); // 1.5
        ConfluenceContent.register();
        com.valier.magic.confluence.athanor.AthanorContent.register(); // 1.2
        com.valier.magic.confluence.alchemy.AlchemyContent.register();
        com.valier.magic.confluence.gear.GearContent.register(); // 1.3
        com.valier.magic.confluence.automata.AutomataContent.register(); // 1.4
        com.valier.magic.confluence.realm.Realm.register(); // 1.5
        com.valier.magic.confluence.delving.DelvingContent.register(config); // 1.6
        com.valier.magic.forgecraft.ForgeContent.register(config); // 1.7: Forgecraft
        MinecraftForge.EVENT_BUS.register(AreaEffects.EVENTS);
        if (SelfTests.ENABLED) com.valier.magic.confluence.test.ConfluenceTests.register();
        proxy.preInit();
    }

    @Override
    public void init(FMLInitializationEvent event) {
        registerRites();
        com.valier.magic.confluence.alchemy.EmbersInfusions.register();
        com.valier.magic.confluence.gear.GearContent.init();
        com.valier.magic.confluence.automata.AutomataContent.init();
        com.valier.magic.confluence.realm.Realm.init();
        com.valier.magic.confluence.delving.DelvingContent.init();
        com.valier.magic.forgecraft.ForgeContent.init();
        MinecraftForge.EVENT_BUS.register(com.valier.magic.confluence.alchemy.InfusionEvents.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(com.valier.magic.confluence.alchemy.InfusionEvents.INSTANCE);
        ConfluenceRecipes.crafting();
        com.valier.magic.confluence.athanor.AthanorRecipesEmbers.crafting();
        com.valier.magic.confluence.alchemy.AlchemyRecipes.crafting();
        // WAILA: the stone, plinths and hatch are Embers TileBases, so Embers' provider shows their lines
        if (Loader.isModLoaded("structurelib")) {
            com.valier.magic.confluence.compat.ConfluenceStructure.register();
            com.valier.magic.confluence.compat.AthanorStructure.register();
        }
        proxy.init();
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        ConfluenceRecipes.machines();
        com.valier.magic.confluence.athanor.AthanorRecipesEmbers.register();
        com.valier.magic.confluence.alchemy.AlchemyRecipes.athanor();
        com.valier.magic.confluence.codex.ConfluenceResearch.register();
        com.valier.magic.forgecraft.ForgeContent.postInit(); // 1.7
        if (Loader.isModLoaded("Thaumcraft")) com.valier.magic.confluence.compat.ThaumcraftAspects.register();
        proxy.postInit();
    }

    /** Embers' rites, in matching order. */
    static void registerRites() {
        ConfluenceRites.register(new Workings.Fusion());
        for (int t = 2; t <= Workings.LAST_HEARTSTONE; t++) ConfluenceRites.register(new Workings.Heartstone(t));
        ConfluenceRites.register(new Vigils.Hearthward());
        ConfluenceRites.register(new Vigils.Tempering());
        ConfluenceRites.register(new Vigils.Greening());
        ConfluenceRites.register(new Vigils.Lodestar());
        ConfluenceRites.register(new Vigils.Kindling());
        ConfluenceRites.register(new WorldRites.Veinsight());
        ConfluenceRites.register(new WorldRites.ConfluenceLink());
        ConfluenceRites.register(new Vigils.Stillness());
        ConfluenceRites.register(new Vigils.Sanctuary());
        ConfluenceRites.register(new WorldRites.Earthshaping());
        ConfluenceRites.register(new WorldRites.BiomeShaping());
        ConfluenceRites.register(new Vigils.EventideWatch());
        ConfluenceRites.register(new OreSeeding());
        ConfluenceRites.register(new Vigils.ConfluenceField());
        ConfluenceRites.register(new WorldRites.MobCalling());
        // 1.2: infusions
        ConfluenceRites.register(new com.valier.magic.confluence.alchemy.InfusionRites.Gear());
        ConfluenceRites.register(new com.valier.magic.confluence.alchemy.InfusionRites.Self());
        ConfluenceRites.register(new com.valier.magic.confluence.alchemy.InfusionRites.Unbinding());
        // 1.3
        ConfluenceRites.register(new com.valier.magic.confluence.gear.Homeward.Binding());
        // 1.4
        ConfluenceRites.register(new com.valier.magic.confluence.automata.CompanionRite());
        // 1.5
        ConfluenceRites.register(new Worldbridge());
        ConfluenceRites.register(new com.valier.magic.confluence.realm.AscensionRite());
    }

    private static CommonProxy makeProxy() {
        if (!FMLCommonHandler.instance()
            .getSide()
            .isClient()) return new CommonProxy();
        try {
            return (CommonProxy) Class.forName("com.valier.magic.confluence.client.ClientProxy")
                .getConstructor()
                .newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Valier Magic: Confluence client proxy", e);
        }
    }
}
