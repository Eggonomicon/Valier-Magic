package com.valier.magic.confluence.crops;

import java.util.ArrayList;
import java.util.List;

import com.valier.magic.ValierMagic;

import cpw.mods.fml.common.Loader;

/**
 * Valier Magic's CropsNH crops (1.2), a soft dependency: each school adds its crops here during preInit or init, and
 * they are registered in Valier Magic's postInit, only when CropsNH is loaded (it registers its own crops and mutations
 * in its postInit, which runs first: {@code after:cropsnh}). Nothing here touches a CropsNH class; the registrations
 * do, from classes that are only loaded when they run ({@code confluence.crops.cropsnh}).
 */
public final class ConfluenceCrops {

    public static final String CROPSNH = "cropsnh";

    private static final List<Runnable> CROPS = new ArrayList<>();
    private static final List<String> REGISTERED = new ArrayList<>();

    private ConfluenceCrops() {}

    /** Whether CropsNH is in the pack (so Valier Magic's crops exist). */
    public static boolean available() {
        return Loader.isModLoaded(CROPSNH);
    }

    /**
     * A school's crops: run once in postInit, only when CropsNH is loaded. Pass a lambda that calls a class touching
     * CropsNH ({@code () -> MyCrops.register()}), never a method reference to it: a method reference loads that class
     * when it is made, which fails without CropsNH.
     */
    public static void add(Runnable registration) {
        CROPS.add(registration);
    }

    /** Called from {@link ValierMagic}'s postInit, after every module's. */
    public static void postInit() {
        if (!available()) return;
        for (Runnable r : CROPS) {
            try {
                r.run();
            } catch (RuntimeException | LinkageError e) { // a CropsNH API change must not stop the pack loading
                ValierMagic.LOG.error("Valier Magic: a CropsNH crop could not be registered", e);
            }
        }
        ValierMagic.LOG.info("Valier Magic: {} CropsNH crops {}", REGISTERED.size(), REGISTERED);
    }

    /** Records a registered crop id (for the log and the self-tests). */
    public static void registered(String id) {
        REGISTERED.add(id);
    }

    /** The crop ids Valier Magic registered with CropsNH, in order. */
    public static List<String> registered() {
        return java.util.Collections.unmodifiableList(REGISTERED);
    }
}
