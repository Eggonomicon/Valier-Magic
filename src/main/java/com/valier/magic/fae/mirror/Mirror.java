package com.valier.magic.fae.mirror;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.oredict.RecipeSorter;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * The mirror's entry points, called by the fairy module only when Forestry is loaded (it is always in GTNH; without it
 * this package is never touched, so no Forestry class loads).
 */
public final class Mirror {

    private Mirror() {}

    public static final Logger LOG = LogManager.getLogger("ValierMagic/FairyMirror");

    public static boolean available() {
        return Loader.isModLoaded("Forestry") && MirrorConfig.enabled;
    }

    public static void config(Configuration c) {
        MirrorConfig.load(c);
    }

    /** Pre-init: the item. */
    public static void register(net.minecraft.creativetab.CreativeTabs tab) {
        MirrorFairies.item = new ItemMirrorFairy();
        MirrorFairies.item.setCreativeTab(tab);
        GameRegistry.registerItem(MirrorFairies.item, "mirror_fairy");
    }

    /** Init: glamouring a bee into its fairy. */
    public static void recipes() {
        GameRegistry.addRecipe(new GlamourRecipe());
        RecipeSorter.register(
            "valiermagic:fairy_glamour",
            GlamourRecipe.class,
            RecipeSorter.Category.SHAPELESS,
            "after:minecraft:shapeless");
    }

    /** Load complete: every bee species, from every mod, gets its fairy. */
    public static void loadComplete() {
        long t = System.nanoTime();
        MirrorFairies.collect();
        LOG.info(
            "Mirrored {} bee species as fairies ({} roots) in {} ms",
            MirrorFairies.species()
                .size(),
            MirrorFairies.rootUids()
                .size(),
            (System.nanoTime() - t) / 1_000_000);
    }
}
