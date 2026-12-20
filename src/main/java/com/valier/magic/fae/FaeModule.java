package com.valier.magic.fae;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.valier.magic.MagicGui;
import com.valier.magic.Module;
import com.valier.magic.fae.bower.BowerIndex;
import com.valier.magic.fae.bower.FaeClock;
import com.valier.magic.fae.world.FaeWorldGen;
import com.valier.magic.test.SelfTests;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * The fae, in place of bees (Valier: Birth of Magi-Tech, decision 16; phase 2's share: the Fairy Bower, the first
 * species and the Fairy Lens). A breeding art with Forestry's jobs, all scheduled, none ticking:
 * <ul>
 * <li><b>Genetics</b> ({@code genetics}): ten traits in two copies; species, mutations, haunts and fancies as
 * data.</li>
 * <li><b>The Bower</b> ({@code bower}): crowning, cycles, dust, young and boons, on one clock per world
 * ({@code FaeClock}); its fancy looked for only on placement and block events ({@code BowerIndex}).</li>
 * <li><b>Items</b> ({@code item}): the fae (Sovereign, Heir, Sprite), Fairy Dust per species, the Fairy Lens.</li>
 * <li><b>Finding them</b> ({@code world}): Fairy Hollows in the magical biomes; ({@code wild}) wild fairies near
 * players,
 * caught with a Fairy Net.</li>
 * <li><b>Their look</b> ({@code look}): light and dark families, a chibi and a slim model, drawn by the client only
 * ({@code client}): the wild fairies and the fae round a working Bower.</li>
 * </ul>
 * No Verdance in 1.8 (the fancies and the Lens use vanilla things). Names: blocks and items
 * {@code valiermagic:fae*}, lang {@code src/main/lang/fae.lang}, config {@code fae.*}, self-tests {@code fae.*}, menus
 * 160-169, Codex tab {@code fae}.
 */
public final class FaeModule implements Module {

    public static final String ID = "fairy";
    public static final Logger LOG = LogManager.getLogger("ValierMagic/Fairy");
    public static FaeProxy proxy = new FaeProxy();

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event, Configuration config) {
        FaeConfig.load(config);
        if (cpw.mods.fml.common.Loader.isModLoaded("Forestry")) com.valier.magic.fae.mirror.Mirror.config(config);
        if (FMLCommonHandler.instance()
            .getSide()
            .isClient()) {
            try {
                proxy = (FaeProxy) Class.forName("com.valier.magic.fae.client.FaeClientProxy")
                    .getConstructor()
                    .newInstance();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Valier Magic: fae client proxy", e);
            }
        }
        FaeContent.register();
        if (com.valier.magic.fae.mirror.Mirror.available()) com.valier.magic.fae.mirror.Mirror.register(FaeContent.TAB);
        MinecraftForge.EVENT_BUS.register(FaeClock.EVENTS);
        MinecraftForge.EVENT_BUS.register(BowerIndex.EVENTS);
        MinecraftForge.EVENT_BUS.register(com.valier.magic.fae.wild.WildFairies.EVENTS); // the live list (world load)
        FMLCommonHandler.instance()
            .bus()
            .register(com.valier.magic.fae.wild.WildFairies.EVENTS); // the spawn rounds (world ticks)
        MagicGui.register(FaeGui.FIRST, FaeGui.LAST, new FaeGui());
        if (SelfTests.ENABLED) com.valier.magic.fae.test.FaeTests.register();
        if (SelfTests.ENABLED && com.valier.magic.fae.mirror.Mirror.available())
            com.valier.magic.fae.mirror.MirrorTests.register();
        proxy.preInit();
    }

    @Override
    public void init(FMLInitializationEvent event) {
        FaeRecipes.crafting();
        if (com.valier.magic.fae.mirror.Mirror.available()) com.valier.magic.fae.mirror.Mirror.recipes();
        proxy.init();
        GameRegistry.registerWorldGenerator(new FaeWorldGen(), Integer.MAX_VALUE - 2);
        if (cpw.mods.fml.common.Loader.isModLoaded("Waila")) cpw.mods.fml.common.event.FMLInterModComms
            .sendMessage("Waila", "register", "com.valier.magic.fae.compat.FaeWailaProvider.callbackRegister");
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        if (cpw.mods.fml.common.Loader.isModLoaded("gregtech")) FaeGregTech.register();
        com.valier.magic.fae.codex.FaeResearch.register();
    }
}
