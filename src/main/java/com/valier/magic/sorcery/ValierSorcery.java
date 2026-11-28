package com.valier.magic.sorcery;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;

/**
 * Valier Sorcery's shared handles inside the one {@code valiermagic} mod: its log, its network channel and its side
 * proxy. The school itself starts in {@link SorceryModule}.
 * <p>
 * Valier Sorcery is the starlight school of Valier Magic, a GTNH-tuned remake of Astral Sorcery's mechanics for
 * Minecraft 1.7.10, based on Astral Sorcery by HellFirePvP (code) and wiiv (art):
 * https://github.com/HellFirePvP/AstralSorcery. Its code, textures and texts are original Valier work; see
 * NOTICE-ASTRAL.txt.
 */
public final class ValierSorcery {

    private ValierSorcery() {}

    /** The school's id: config category prefix ({@code sorcery.*}), asset folder, self-test prefix. */
    public static final String ID = "sorcery";
    public static final Logger LOG = LogManager.getLogger("ValierMagic/Sorcery");
    /** Sorcery's own channel; the core and Embers have theirs. */
    public static final SimpleNetworkWrapper NET = NetworkRegistry.INSTANCE.newSimpleChannel("vm_sorcery");
    /** The client's or the server's half, made by {@link SorceryModule} for the side it runs on. */
    public static CommonProxy proxy = new CommonProxy();
}
