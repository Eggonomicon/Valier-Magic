package com.valier.magic.embers.iv;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

import com.valier.magic.embers.EmbersTier;

import cpw.mods.fml.common.FMLCommonHandler;

/**
 * The IV age of Valier Embers: the Ember Turbine (ember to EU at IV), Archaic Geysers in the Nether and the Geyser Tap,
 * the Beam Cannon, the Grandhammer and Tyrfing, the tier-5 Socket Frame (socket tier VI, at the Celestial Socketing
 * Altar), the augments raised to IV, the tungstensteel runes (Sight, Anchoring) and Astralite forged parts with the
 * astral trait. Loaded by {@link EmbersTier#loaded()}.
 * <p>
 * Its own files: lang {@code embers_iv.lang}, config {@code embers.iv}, self-tests {@code embers.iv.*}, research on the
 * Ember tab (columns 32-36), NEI pages for the turbine and the tap, the dev shot {@code embers-iv-1-scene}.
 */
public class IvTier implements EmbersTier {

    public IvTier() {}

    @Override
    public void register(Configuration config) {
        IvConfig.load(config);
        IvContent.register();
        MinecraftForge.EVENT_BUS.register(IvEvents.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(IvEvents.INSTANCE);
    }

    @Override
    public void postInit() {
        IvRecipes.register();
        IvResearch.register();
    }

    @Override
    public void selfTests() {
        IvTests.register();
    }

    @Override
    public void nei() {
        com.valier.magic.embers.nei.IvNeiHandlers.register();
    }

    @Override
    public void devShots() {
        com.valier.magic.embers.iv.client.IvDevShots.add();
    }
}
