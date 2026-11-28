package com.valier.magic;

import net.minecraftforge.common.config.Configuration;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;

/**
 * One school of Valier Magic (Embers, Sorcery), called by {@link ValierMagic} in its own load stages. There is only one
 * mod, {@code valiermagic}: a school registers its blocks and items under it (registry names
 * {@code valiermagic:<name>},
 * unique across schools), reads its settings from the shared {@code valiermagic.cfg} (categories {@code <id>.*}),
 * registers its GUIs with {@link MagicGui} in its own id range and its self-test steps with the core runner. A school
 * that needs client-only code (renderers, screens) makes its own client helper object in {@link #preInit}, by class
 * name, only on the client.
 */
public interface Module {

    /** Short name: {@code embers}, {@code sorcery}. Also the config category and asset folder. */
    String id();

    /** Blocks, items, tile entities, entities, network messages, world-gen features, self-test steps. */
    void preInit(FMLPreInitializationEvent event, Configuration config);

    /** Crafting recipes, GUIs, renderers. */
    default void init(FMLInitializationEvent event) {}

    /** Recipes that need GregTech's ore dictionary and fluids; cross-school links. */
    default void postInit(FMLPostInitializationEvent event) {}

    default void serverStarting(FMLServerStartingEvent event) {}
}
