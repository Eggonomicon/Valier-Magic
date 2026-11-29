package com.valier.magic.embers.luv;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

import com.valier.magic.embers.EmbersTier;

/**
 * The LuV age of Valier Embers (its Embers half): the Dawn Reactor (a starlight-cooled crystal burner, both arts),
 * socket tier VII (the tier-6 Socket Frame, from the assembly line), the HSS-G runes (Phasing, Rebirth), the Ember
 * Charger and Ember Cartridges, the LuV augments (Cinder Jet, Inflictor Gem) and every augment raised to LuV, and
 * forged tools of Dawnforged steel with two new tool kinds, the hammer and the excavator. Loaded by
 * {@link EmbersTier#loaded()}; its own lang part {@code embers_luv.lang}, config {@code embers.luv}, self-tests
 * {@code embers.luv.*}, research on the Ember tab (columns 40-42), NEI pages and a dev shot.
 */
public class LuvTier implements EmbersTier {

    public LuvTier() {}

    @Override
    public void register(Configuration config) {
        LuvConfig.load(config);
        LuvContent.register();
        MinecraftForge.EVENT_BUS.register(LuvEvents.INSTANCE);
    }

    @Override
    public void postInit() {
        LuvRecipes.register();
        LuvResearch.register();
    }

    @Override
    public void selfTests() {
        LuvTests.register();
    }

    @Override
    public void nei() {
        com.valier.magic.embers.nei.LuvNeiHandlers.register();
    }

    @Override
    public void devShots() {
        com.valier.magic.embers.luv.client.LuvDevShots.add();
    }
}
