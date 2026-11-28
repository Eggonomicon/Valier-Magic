package com.valier.magic.embers.hybrid;

import java.util.function.Supplier;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.embers.block.BlockModelBase;
import com.valier.magic.embers.tile.TileInventory;

/**
 * A model block whose tile entity is a {@link TileInventory} worked by hand (right-click puts the held item in, an
 * empty
 * hand takes the output) and by pipes: the Socketing Table, the Rune Scribe, the Dawnstone Anvil.
 */
public class BlockHybrid extends BlockModelBase {

    private final Supplier<TileEntity> tile;

    public BlockHybrid(Material m, String name, String model, String particle, Supplier<TileEntity> tile) {
        super(m, name, model, particle);
        this.tile = tile;
    }

    @Override
    protected TileEntity tile(int meta) {
        return tile.get();
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        if (!w.isRemote && w.getTileEntity(x, y, z) instanceof HandUse h && h.use(p)) return true;
        return TileInventory.handClick(w, x, y, z, p);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileInventory inv) inv.dropAll();
        super.breakBlock(w, x, y, z, block, meta);
    }

    /** A tile entity with its own right-click use before the plain insert/take (the anvil's hammer). */
    public interface HandUse {

        /** Server side; true if it did something. */
        boolean use(EntityPlayer p);
    }
}
