package com.valier.magic.embers.ev;

import java.util.function.Supplier;

import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.embers.hybrid.BlockHybrid;

/**
 * An EV model block worked by hand and by pipes ({@link BlockHybrid}); with {@code faces} its model turns to the side
 * it was placed against (the Catalytic Plug: metadata = that side), else it stands upright.
 */
public class BlockEv extends BlockHybrid {

    private final boolean faces;

    public BlockEv(String name, String model, String particle, Supplier<TileEntity> tile, boolean faces) {
        super(Material.iron, name, model, particle, tile);
        this.faces = faces;
        setHardness(3.5f);
    }

    @Override
    public int onBlockPlaced(World w, int x, int y, int z, int side, float hx, float hy, float hz, int meta) {
        return faces ? side : meta;
    }

    @Override
    public int rotX(int meta) {
        return faces ? FACE_X[meta % 6] : 0;
    }

    @Override
    public int rotY(int meta) {
        return faces ? FACE_Y[meta % 6] : 0;
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }
}
