package com.valier.magic.embers.uev;

import net.minecraftforge.common.config.Configuration;

import com.valier.magic.embers.EmbersTier;

/**
 * The UEV age of Valier Embers (GT tier 10): the Heart of the Forge (the last ember source, an Ancient Motive Core
 * reawakened in a cradle of Starforged Frames, burning Heartfire Catalysts), the Confluence Crown (the Embers half: a
 * tier-10 helmet host that wakes with four hybrid sets on the other armour), socket tier XI (the tier-10 Socket
 * Frame), the infinity runes (Genesis, Ending), two UEV augments and the Genesis Cycle set, the Starforged Jar, every
 * augment raised to UEV, and for forged tools Starforged Infinity parts and the Grandhammer of the Confluence. Loaded
 * by {@link EmbersTier#loaded()}.
 * <p>
 * Its own files: lang {@code embers_uev.lang}, config {@code embers.uev}, self-tests {@code embers.uev.*}, research on
 * the Ember tab (columns 72 to 76), the NEI page of the Heart's catalyst, the dev shot {@code embers-uev-1-scene.png}.
 */
public class UevTier implements EmbersTier {

    public UevTier() {}

    @Override
    public void register(Configuration config) {
        UevConfig.load(config);
        UevContent.register();
    }

    @Override
    public void postInit() {
        UevRecipes.register();
        UevResearch.register();
    }

    @Override
    public void selfTests() {
        UevTests.register();
    }

    @Override
    public void nei() {
        com.valier.magic.embers.nei.UevNeiHandlers.register();
    }

    @Override
    public void devShots() {
        com.valier.magic.embers.uev.client.UevDevShots.add();
    }
}
