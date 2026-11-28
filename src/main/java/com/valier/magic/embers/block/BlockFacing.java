package com.valier.magic.embers.block;

import net.minecraft.block.material.Material;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * A model block attached to the face it was placed on: metadata = the side clicked (ForgeDirection ordinal), so the
 * block
 * points that way and its "back" is the block it sits on ({@link #behind}).
 */
public class BlockFacing extends BlockModelBase {

    private final float half, depth;
    private final int[] rx, ry;

    /**
     * @param half  half the width of its bounding box (0.5 = full)
     * @param depth how far it sticks out from the face (1 = full)
     */
    public BlockFacing(Material m, String name, String model, String particle, float half, float depth, int[] rx,
        int[] ry) {
        super(m, name, model, particle);
        this.half = half;
        this.depth = depth;
        this.rx = rx;
        this.ry = ry;
    }

    @Override
    public int onBlockPlaced(World w, int x, int y, int z, int side, float hx, float hy, float hz, int meta) {
        return side;
    }

    @Override
    public int rotX(int meta) {
        return rx[meta % 6];
    }

    @Override
    public int rotY(int meta) {
        return ry[meta % 6];
    }

    /** The block this one is attached to: {x, y, z}. */
    public static int[] behind(int x, int y, int z, int meta) {
        int[] d = DIRS[meta % 6];
        return new int[] { x - d[0], y - d[1], z - d[2] };
    }

    /** The block in front: {x, y, z}. */
    public static int[] front(int x, int y, int z, int meta, int n) {
        int[] d = DIRS[meta % 6];
        return new int[] { x + d[0] * n, y + d[1] * n, z + d[2] * n };
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess w, int x, int y, int z) {
        int meta = w.getBlockMetadata(x, y, z) % 6;
        float a = 0.5f - half, b = 0.5f + half;
        switch (meta) {
            case 0 -> setBlockBounds(a, 1 - depth, a, b, 1, b);
            case 1 -> setBlockBounds(a, 0, a, b, depth, b);
            case 2 -> setBlockBounds(a, a, 1 - depth, b, b, 1);
            case 3 -> setBlockBounds(a, a, 0, b, b, depth);
            case 4 -> setBlockBounds(1 - depth, a, a, 1, b, b);
            default -> setBlockBounds(0, a, a, depth, b, b);
        }
    }

    @Override
    public void setBlockBoundsForItemRender() {
        setBlockBounds(0, 0, 0, 1, 1, 1);
    }
}
