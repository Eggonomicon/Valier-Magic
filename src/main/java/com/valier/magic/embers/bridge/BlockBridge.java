package com.valier.magic.embers.bridge;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.embers.block.BlockModelBase;
import com.valier.magic.embers.tile.TileInventory;

/**
 * The two ember-starlight bridge blocks: Starfire Hearth (starlight to ember, and Rock Crystals kindled by hand or
 * pipe)
 * and Ember Prism (ember to starlight).
 */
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

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        return hearth && TileInventory.handClick(w, x, y, z, p);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        if (w.getTileEntity(x, y, z) instanceof TileInventory inv) inv.dropAll();
        super.breakBlock(w, x, y, z, block, meta);
    }
}
