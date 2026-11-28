package com.valier.magic.embers.bridge;

import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.block.BlockModelBase;

/** The two ember-starlight bridge blocks: Starfire Hearth (starlight to ember) and Ember Prism (ember to starlight). */
public class BlockBridge extends BlockModelBase {

    private final boolean hearth;

    private BlockBridge(String name, String model, String particle, boolean hearth) {
        super(Material.iron, name, model, particle);
        this.hearth = hearth;
    }

    public static BlockBridge hearth() {
        return new BlockBridge("starfire_hearth", "starfire_hearth", "crystal_grower", true);
    }

    public static BlockBridge prism() {
        return new BlockBridge("ember_prism", "ember_prism", "beam_splitter_center", false);
    }

    @Override
    protected TileEntity tile(int meta) {
        return hearth ? new TileStarfireHearth() : new TileEmberPrism();
    }
}
