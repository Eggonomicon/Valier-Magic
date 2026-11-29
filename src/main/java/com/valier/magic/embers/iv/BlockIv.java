package com.valier.magic.embers.iv;

import java.util.function.Supplier;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.embers.hybrid.BlockHybrid;
import com.valier.magic.embers.tile.TileBase;

/**
 * An IV model block ({@link BlockHybrid}); with {@code faces} its model turns away from the side it was placed against
 * (the Beam Cannon), else it stands upright. Facing metadata is that side with its lowest bit flipped
 * ({@link #side}), so metadata 0, the item's, points up. Remembers who placed it.
 */
public class BlockIv extends BlockHybrid {

    private final boolean faces;

    public BlockIv(String name, String model, String particle, Supplier<TileEntity> tile, boolean faces) {
        super(Material.iron, name, model, particle, tile);
        this.faces = faces;
        setHardness(5f);
    }

    @Override
    public int onBlockPlaced(World w, int x, int y, int z, int side, float hx, float hy, float hz, int meta) {
        return faces ? side ^ 1 : meta;
    }

    /** The side a facing block was placed against (its barrel points that way): metadata with the low bit flipped. */
    public static int side(int meta) {
        return (meta % 6) ^ 1;
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        if (placer instanceof EntityPlayer p && w.getTileEntity(x, y, z) instanceof TileBase t)
            t.owner = p.getUniqueID();
    }

    @Override
    public int rotX(int meta) {
        return faces ? FACE_X[side(meta)] : 0;
    }

    @Override
    public int rotY(int meta) {
        return faces ? FACE_Y[side(meta)] : 0;
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }
}
