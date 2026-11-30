package com.valier.magic.sorcery;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

import com.valier.magic.MagicGui;
import com.valier.magic.Module;
import com.valier.magic.sorcery.codex.KnowledgeMessage;
import com.valier.magic.sorcery.net.SkyMessage;
import com.valier.magic.sorcery.net.WandMessage;
import com.valier.magic.sorcery.sky.SkyEvents;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.relauncher.Side;

/**
 * The Sorcery school, loaded by name by {@link com.valier.magic.ValierMagic} and called in its load stages. Blocks and
 * items register under {@code valiermagic:}, settings come from {@code valiermagic.cfg} ({@code sorcery.*}), menus use
 * ids 50..99, messages go over {@code vm_sorcery}.
 */
public final class SorceryModule implements Module {

    @Override
    public String id() {
        return ValierSorcery.ID;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event, Configuration config) {
        SorceryConfig.load(config);
        com.valier.magic.sorcery.fallen.FallenStars.loadConfig(config); // 1.5
        ValierSorcery.proxy = makeProxy(event.getSide());
        com.valier.magic.sorcery.fluid.SorceryFluids.register(); // liquid starlight: fluid, block, bucket
        com.valier.magic.sorcery.fluid.StarFractions.register(); // 1.2: the Dawn, Dusk and Midnight Fractions
        SorceryBlocks.register();
        SorceryItems.register();
        com.valier.magic.sorcery.crops.SorceryCrops.preInit(); // 1.2: storage blocks' ore names, the CropsNH crops
        com.valier.magic.sorcery.alchemy.StarEffects.register(); // 1.2: the star elixirs' effects and boons
        com.valier.magic.sorcery.athanor.SorceryAthanor.register(); // 1.2: the lens hatch, Attunement Lattices
        com.valier.magic.sorcery.gear.SorceryGear.preInit(); // 1.3: the Star Vessel
        com.valier.magic.sorcery.automata.SorceryAutomata.preInit(); // 1.4: the Starlit Mote, the automaton anima
        com.valier.magic.sorcery.fallen.FallenStars.preInit(); // 1.5: the fallen star, Starfall Cinder
        com.valier.magic.sorcery.realm.RealmSky.preInit(); // 1.5: realm crystals, shards, the Realm Lens
        com.valier.magic.sorcery.realm.EngineStar.preInit(); // 1.5: the Celestial Regulator
        com.valier.magic.confluence.alchemy.Essences
            .setStarEffects(new com.valier.magic.sorcery.alchemy.SorceryStarEffects()); // Embers' elixirs call it
        com.valier.magic.sorcery.socket.SorcerySockets.register(); // Starlit Crystal on the core socket framework
        com.valier.magic.sorcery.socket.SorceryTraits.register(); // starlit on forged tools (replaces the Ember art's
                                                                  // fallback)
        ValierSorcery.NET.registerMessage(SkyMessage.Handler.class, SkyMessage.class, 0, Side.CLIENT);
        ValierSorcery.NET.registerMessage(WandMessage.Handler.class, WandMessage.class, 1, Side.CLIENT);
        ValierSorcery.NET.registerMessage(KnowledgeMessage.Handler.class, KnowledgeMessage.class, 2, Side.CLIENT);
        SkyEvents sky = new SkyEvents();
        MinecraftForge.EVENT_BUS.register(sky); // worlds unloading
        MinecraftForge.EVENT_BUS.register(new com.valier.magic.sorcery.machine.BlockRitualPedestal.Spawns());
        com.valier.magic.sorcery.perk.PlayerAttunement.Events perks = new com.valier.magic.sorcery.perk.PlayerAttunement.Events();
        MinecraftForge.EVENT_BUS.register(perks); // player attunement: hurt, dig
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(perks); // player attunement: ticks // lucerna
        FMLCommonHandler.instance()
            .bus()
            .register(sky); // logins, dimension changes, respawns
        FMLCommonHandler.instance()
            .bus()
            .register(new com.valier.magic.sorcery.item.WandScanner()); // held Resonating Wands, on player ticks
        com.valier.magic.sorcery.world.SorceryFeatures.register(); // the ores, run by the core (new and old chunks)
        com.valier.magic.sorcery.confluence.SorceryConfluence.preInit(config); // 1.1: star inlays, sky rites, bosses
        if (com.valier.magic.test.SelfTests.ENABLED) com.valier.magic.sorcery.test.SelfTest.register(); // sorcery.*
        MagicGui.register(50, 99, new SorceryGui());
        ValierSorcery.proxy.preInit(event);
    }

    @Override
    public void init(FMLInitializationEvent event) {
        com.valier.magic.sorcery.recipe.SorceryRecipes.registerCrafting();
        com.valier.magic.sorcery.confluence.SorceryConfluence.init();
        com.valier.magic.sorcery.alchemy.SorceryInfusions.register(); // 1.2: star-picked infusions
        com.valier.magic.sorcery.gear.SorceryGear.init(); // 1.3: armour sets, weapon abilities, gauntlet Forms
        com.valier.magic.sorcery.automata.SorceryAutomata.init(); // 1.4: anima recipe, spirit jobs, kinds, boons
        com.valier.magic.sorcery.fallen.FallenStars.init(); // 1.5: the dusk roll
        com.valier.magic.sorcery.realm.RealmSky.init(); // 1.5: the Realm Lens recipe, crystals on realm turf
        ValierSorcery.proxy.init(event);
        if (cpw.mods.fml.common.Loader.isModLoaded("Waila")) // what the blocks are doing (server data, players' lines)
            cpw.mods.fml.common.event.FMLInterModComms.sendMessage(
                "Waila",
                "register",
                "com.valier.magic.sorcery.compat.SorceryWailaProvider.callbackRegister");
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        com.valier.magic.sorcery.recipe.SorceryRecipes.registerMachines(); // GregTech machine recipes
        com.valier.magic.sorcery.confluence.SorceryConfluence.postInit(); // the Calling foci (GT assembler)
        if (cpw.mods.fml.common.Loader.isModLoaded("gregtech"))
            com.valier.magic.sorcery.socket.SorcerySockets.gregTechRecipes();
        com.valier.magic.sorcery.world.OreFeatures.resolveHosts();
        com.valier.magic.sorcery.crops.SorceryCrops.postInit(); // storage blocks, slivers, oreberry smelting
        com.valier.magic.sorcery.fluid.StarFractions.recipes(); // GT distillation of liquid starlight
        com.valier.magic.sorcery.athanor.SorceryAthanor.recipes(); // Distillation, Attunement Lattices, the hatch
        com.valier.magic.sorcery.codex.SorceryResearch.register(); // the codex's Basics and Sorcery tabs
    }

    @Override
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new SorceryCommand());
    }

    /** The client half by class name, so client-only classes are never loaded on a dedicated server. */
    private static CommonProxy makeProxy(Side side) {
        if (!side.isClient()) return new CommonProxy();
        try {
            return (CommonProxy) Class.forName("com.valier.magic.sorcery.client.ClientProxy")
                .newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Valier Sorcery's client half is missing", e);
        }
    }
}
