package com.valier.magic.embers.uiv;

import net.minecraftforge.common.config.Configuration;

import com.valier.magic.embers.EmbersTier;

/**
 * The UIV age of Valier Embers (GT tier 11), the Embers half: the Ember Lattice (wireless ember between stores in any
 * dimension, a per-owner pool on the overworld, as GregTech's wireless EU), the Chrono Forge (hosts to their seventh
 * and eighth levels), socket tier XII (the tier-11 Socket Frame), the transcendent runes (Stillfall, Kindling), two UIV
 * augments (Lattice Link, Chrono Charm), every augment raised to UIV, the Transcendent Ember Jar, and for forged tools
 * Transcendent Sunsteel's timeless trait. Loaded by {@link EmbersTier#loaded()}.
 * <p>
 * Its own files: lang {@code embers_uiv.lang}, config {@code embers.uiv}, self-tests {@code embers.uiv.*} (chunks 920
 * to 932, 900 to 912), research on the Ember tab (columns 80 to 84), the NEI page of the Chrono Forge's tempers, the
 * dev shot {@code embers-uiv-1-scene.png}.
 */
public class UivTier implements EmbersTier {

    public UivTier() {}

    @Override
    public void register(Configuration config) {
        UivConfig.load(config);
        UivContent.register();
    }

    @Override
    public void postInit() {
        UivRecipes.register();
        UivResearch.register();
    }

    @Override
    public void selfTests() {
        UivTests.register();
    }

    @Override
    public void nei() {
        com.valier.magic.embers.nei.UivNeiHandlers.register();
    }

    @Override
    public void devShots() {
        com.valier.magic.embers.uiv.client.UivDevShots.add();
    }
}
