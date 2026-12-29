package com.valier.magic.confluence.block;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.valier.magic.confluence.CircleIndex;
import com.valier.magic.confluence.IInlay;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A thin floor piece of a circle's ring, level with the stone: Embers' ember inlays (two grades) and the alloy ring
 * joints (four alloys). Placing or breaking one tells the stones around it to check their rings.
 */
public class BlockRingPart extends Block implements IInlay {

    @Override
    public int getRenderType() {
        return com.valier.magic.confluence.ArtHooks.renderType();
    }

    private final String[] textures;
    private final int art;
    private final float height;
    private IIcon[] icons;

    /** {@code art}: {@link IInlay#EMBER} for inlays (meta = grade - 1), 0 for joints (no art). */
    public BlockRingPart(String name, int art, float height, String... textures) {
        super(Material.rock);
        this.art = art;
        this.height = height;
        this.textures = textures;
        setBlockName("valiermagic." + name);
        setHardness(1.5f);
        setResistance(10f);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 0);
        setLightOpacity(0);
        setBlockBounds(0, 0, 0, 1, height, 1);
        if (art == EMBER) setLightLevel(0.25f);
    }

    @Override
    public int art(IBlockAccess w, int x, int y, int z) {
        return art;
    }

    @Override
    public int grade(IBlockAccess w, int x, int y, int z) {
        return art == 0 ? 0 : w.getBlockMetadata(x, y, z) + 1;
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
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) {
        return AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + height, z + 1);
    }

    @Override
    public boolean shouldSideBeRendered(IBlockAccess w, int x, int y, int z, int side) {
        return side == 1 || super.shouldSideBeRendered(w, x, y, z, side);
    }

    @Override
    public boolean canPlaceBlockAt(World w, int x, int y, int z) {
        return super.canPlaceBlockAt(w, x, y, z) && World.doesBlockHaveSolidTopSurface(w, x, y - 1, z);
    }

    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block b) {
        if (!World.doesBlockHaveSolidTopSurface(w, x, y - 1, z)) {
            dropBlockAsItem(w, x, y, z, w.getBlockMetadata(x, y, z), 0);
            w.setBlockToAir(x, y, z);
        }
    }

    @Override
    public void onBlockAdded(World w, int x, int y, int z) {
        CircleIndex.ringBlockChanged(w, x, y, z);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        super.breakBlock(w, x, y, z, b, meta);
        CircleIndex.ringBlockChanged(w, x, y, z);
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        for (int i = 0; i < textures.length; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        icons = new IIcon[textures.length];
        for (int i = 0; i < textures.length; i++) icons[i] = reg.registerIcon("valiermagic:confluence/" + textures[i]);
        blockIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return icons[Math.min(meta, icons.length - 1)];
    }
}
