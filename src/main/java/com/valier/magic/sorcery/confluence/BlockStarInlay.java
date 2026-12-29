package com.valier.magic.sorcery.confluence;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.sorcery.SorceryItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Star inlays ({@code valiermagic:star_inlay}): thin floor tiles of starlight that make up the star half of a
 * Confluence Circle's ring, with Embers' ember inlays in alternating arcs. Two grades: Rock Crystal (meta 0, LV) and
 * Starmetal (meta 1, HV, for the larger rings). They rest on a solid block, glow faintly and have no collision box.
 * The circle's ring check asks {@link #art} and {@link #grade}.
 */
public class BlockStarInlay extends Block implements com.valier.magic.confluence.IInlay {

    @Override
    public int getRenderType() {
        return com.valier.magic.confluence.ArtHooks.renderType();
    }

    public static final String[] GRADES = { "rock_crystal", "starmetal" };
    public static final int ART_STAR = 2;

    @SideOnly(Side.CLIENT)
    private IIcon[] top;
    @SideOnly(Side.CLIENT)
    private IIcon side;

    public BlockStarInlay() {
        super(Material.rock);
        setHardness(1.0f);
        setResistance(5f);
        setLightLevel(0.25f);
        setStepSound(soundTypeGlass);
        setBlockName("valiermagic.star_inlay");
        setCreativeTab(SorceryItems.TAB);
        setBlockBounds(0f, 0f, 0f, 1f, 1f / 16f, 1f);
    }

    /** Inlay art: always star (the ember half is Embers' block). */
    @Override
    public int art(IBlockAccess w, int x, int y, int z) {
        return ART_STAR;
    }

    /** 1 = Rock Crystal, 2 = Starmetal. */
    @Override
    public int grade(IBlockAccess w, int x, int y, int z) {
        return Math.min(GRADES.length, w.getBlockMetadata(x, y, z) + 1);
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
        return null; // walk over it
    }

    @Override
    public boolean canPlaceBlockAt(World w, int x, int y, int z) {
        return super.canPlaceBlockAt(w, x, y, z) && w.isSideSolid(x, y - 1, z, ForgeDirection.UP);
    }

    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block changed) {
        if (!w.isSideSolid(x, y - 1, z, ForgeDirection.UP)) {
            dropBlockAsItem(w, x, y, z, w.getBlockMetadata(x, y, z), 0);
            w.setBlockToAir(x, y, z);
        }
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    public boolean shouldSideBeRendered(IBlockAccess w, int x, int y, int z, int s) {
        return s == 1 || super.shouldSideBeRendered(w, x, y, z, s);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < GRADES.length; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        top = new IIcon[GRADES.length];
        for (int i = 0; i < GRADES.length; i++)
            top[i] = reg.registerIcon("valiermagic:sorcery/confluence/star_inlay_" + GRADES[i]);
        side = reg.registerIcon("valiermagic:sorcery/confluence/star_inlay_side");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        return s <= 1 ? top[meta >= 0 && meta < GRADES.length ? meta : 0] : side;
    }

    /** Item form with one name per grade. */
    public static class ItemStarInlay extends ItemBlock {

        public ItemStarInlay(Block b) {
            super(b);
            setHasSubtypes(true);
            setMaxDamage(0);
        }

        @Override
        public int getMetadata(int meta) {
            return meta;
        }

        @Override
        public String getUnlocalizedName(ItemStack s) {
            int m = s.getItemDamage();
            return "tile.valiermagic.star_inlay." + GRADES[m >= 0 && m < GRADES.length ? m : 0];
        }
    }
}
