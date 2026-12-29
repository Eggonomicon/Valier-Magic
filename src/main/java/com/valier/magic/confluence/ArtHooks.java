package com.valier.magic.confluence;

import java.util.function.Consumer;

import net.minecraft.tileentity.TileEntity;

/**
 * What the common side knows of the art models of the Starlight and Confluence blocks: their render type, and a call
 * for a multiblock's controller when its formed state may have changed. Both do nothing on a server.
 */
public final class ArtHooks {

    private ArtHooks() {}

    /** The client's render type for these blocks; -1 until the client registers it. */
    public static int renderId = -1;

    /** A plain cube where there is no client. */
    public static int renderType() {
        return renderId >= 0 ? renderId : 0;
    }

    /** A controller's formed state arrived, or it went away. The client sets this. */
    public static Consumer<TileEntity> formed = te -> {};

    /** A controller's chunk unloaded. */
    public static Consumer<TileEntity> gone = te -> {};
}
