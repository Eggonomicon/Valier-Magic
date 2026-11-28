package com.valier.magic.embers.ev;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

import com.valier.magic.embers.EmbersTier;

import cpw.mods.fml.common.FMLCommonHandler;

/**
 * The EV age of Valier Embers: the Celestial Socket Frame (socket tier V), the augments raised to EV and four new ones
 * (Eldritch Insignia, Intelligent Apparatus, Focal Lens, Shifting Scales), the titanium runes (Flight Step,
 * Stillness), alchemy (Exchange Tablet, Alchemy Pedestals, Aspect Ash), the Crystal Cell and Ember Injector, the
 * Wildfire Core and the machine accelerators (Combustion Chamber, Catalytic Plug), Ashen armour, the Blazing Ray and
 * the Cinder Staff. Loaded by {@link EmbersTier#loaded()}.
 */
public class EvTier implements EmbersTier {

    public EvTier() {}

    @Override
    public void register(Configuration config) {
        EvConfig.load(config);
        EvContent.register();
        MinecraftForge.EVENT_BUS.register(EvEvents.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(EvEvents.INSTANCE);
    }

    @Override
    public void postInit() {
        EvRecipes.register();
        EvResearch.register();
    }

    @Override
    public void selfTests() {
        EvTests.register();
    }

    @Override
    public void nei() {
        com.valier.magic.embers.nei.EvNeiHandlers.register();
    }

    @Override
    public void devShots() {
        com.valier.magic.embers.ev.client.EvDevShots.add();
    }
}
