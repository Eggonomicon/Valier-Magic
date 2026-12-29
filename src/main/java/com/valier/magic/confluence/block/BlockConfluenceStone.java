package com.valier.magic.confluence.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.valier.magic.confluence.tile.TileConfluenceStone;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Confluence Stone, a circle's centre. Right-click with a heartstone to set it, with an item to lay it on the
 * stone,
 * empty-handed to take it back; sneak-right-click empty-handed to start or stop the rite. Redstone starts and stops
 * Vigils. Only the owner's team may use it.
 */
public class BlockConfluenceStone extends BlockContainer {

    @Override
    public boolean isOpaqueCube() {
        return false; // its model doesn't fill the cell
    }

    @Override
    public int getRenderType() {
        return com.valier.magic.confluence.ArtHooks.renderType();
    }

    private IIcon top, bottom;

    public BlockConfluenceStone() {
        super(Material.rock);
        setBlockName("valiermagic.confluence_stone");
        setLightOpacity(255); // light as the full cube it was
        useNeighborBrightness = true;
        setHardness(3f);
        setResistance(30f);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 1);
        setLightLevel(0.5f);
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return new TileConfluenceStone();
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase by, ItemStack stack) {
        if (!w.isRemote && by instanceof EntityPlayer p && w.getTileEntity(x, y, z) instanceof TileConfluenceStone s)
            s.placedBy(p);
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        if (w.isRemote) return true;
        if (w.getTileEntity(x, y, z) instanceof TileConfluenceStone s) s.activate(p);
        return true;
    }

    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block b) {
        if (!w.isRemote && w.getTileEntity(x, y, z) instanceof TileConfluenceStone s) s.neighborChanged();
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        if (!w.isRemote && w.getTileEntity(x, y, z) instanceof TileConfluenceStone s) {
            drop(w, x, y, z, s.getCentre());
            drop(w, x, y, z, s.getHeart());
            for (int i = 0; i < s.getSizeInventory(); i++) drop(w, x, y, z, s.getStackInSlot(i));
            s.setCentre(null);
            s.setHeart(null);
        }
        super.breakBlock(w, x, y, z, b, meta);
    }

    private static void drop(World w, int x, int y, int z, ItemStack s) {
        if (s != null) w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 1, z + 0.5, s.copy()));
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    @Override
    public int getComparatorInputOverride(World w, int x, int y, int z, int side) {
        return w.getTileEntity(x, y, z) instanceof TileConfluenceStone s && s.active() != null ? 15 : 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("valiermagic:confluence/confluence_stone_side");
        top = reg.registerIcon("valiermagic:confluence/confluence_stone_top");
        bottom = reg.registerIcon("valiermagic:confluence/confluence_stone_bottom");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == 1 ? top : side == 0 ? bottom : blockIcon;
    }
}
