package com.valier.magic.embers.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A block drawn from an Embers JSON model by the client's model renderer ({@code client.RenderModelBlock}). Subclasses
 * say
 * which model and rotation each metadata value uses (1.12 blockstate rotations: x then y, in degrees).
 */
public class BlockModelBase extends Block {

    /** The model renderer's id, set by the client proxy (stays -1 on a server). */
    public static int renderId = -1;

    private final String model, particle;

    public BlockModelBase(Material m, String name, String model, String particle) {
        super(m);
        this.model = model;
        this.particle = particle;
        setBlockName("valiermagic." + name);
        setHardness(2.5f);
        setResistance(15f);
        setStepSound(m == Material.rock ? soundTypeStone : soundTypeMetal);
        setHarvestLevel("pickaxe", 0);
    }

    /** Model name for a metadata value. */
    public String model(int meta) {
        return model;
    }

    public int rotX(int meta) {
        return 0;
    }

    public int rotY(int meta) {
        return 0;
    }

    /** Every model this block can use (loaded at client start). */
    public String[] models() {
        return new String[] { model };
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("valiermagic:embers/" + particle);
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return renderId;
    }

    /** Tells the machine a neighbour changed (redstone, a new block): it wakes and refreshes what it caches. */
    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block neighbour) {
        if (w.isRemote) return;
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof com.valier.magic.embers.tile.TileBase b) b.neighborChanged();
    }

    /** Tile entity for this metadata, or null. */
    protected TileEntity tile(int meta) {
        return null;
    }

    @Override
    public boolean hasTileEntity(int meta) {
        return tile(meta) != null;
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        return tile(meta);
    }

    /** ForgeDirection offsets by ordinal (down, up, north, south, west, east). */
    public static final int[][] DIRS = { { 0, -1, 0 }, { 0, 1, 0 }, { 0, 0, -1 }, { 0, 0, 1 }, { -1, 0, 0 },
        { 1, 0, 0 } };

    /** Emitter/receptor/dial blockstates: the model points up; facing = the side it was placed on. */
    protected static final int[] FACE_X = { 180, 0, 90, 90, 90, 90 }, FACE_Y = { 0, 0, 0, 180, 270, 90 };
}
