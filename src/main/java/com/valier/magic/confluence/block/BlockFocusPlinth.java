package com.valier.magic.confluence.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.valier.magic.confluence.CircleIndex;
import com.valier.magic.confluence.tile.TilePlinth;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** A focus plinth: a short pillar on the ring that holds one focus. Right-click to set or take its item. */
public class BlockFocusPlinth extends BlockContainer {

    private IIcon top;

    public BlockFocusPlinth() {
        super(Material.rock);
        setBlockName("valiermagic.focus_plinth");
        setHardness(1.5f);
        setResistance(10f);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 0);
        setBlockBounds(0.1875f, 0, 0.1875f, 0.8125f, 0.75f, 0.8125f);
        setLightOpacity(0);
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return new TilePlinth();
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
        return com.valier.magic.confluence.ArtHooks.renderType();
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        if (w.isRemote) return true;
        if (!(w.getTileEntity(x, y, z) instanceof TilePlinth pl)) return false;
        ItemStack held = p.getHeldItem();
        if (pl.item() != null) {
            if (!p.inventory.addItemStackToInventory(pl.item())) p.dropPlayerItemWithRandomChoice(pl.item(), false);
            pl.setItem(null);
        } else if (held != null) {
            pl.setItem(held.splitStack(1));
            if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
        }
        p.inventory.markDirty();
        return true;
    }

    @Override
    public void onBlockAdded(World w, int x, int y, int z) {
        super.onBlockAdded(w, x, y, z);
        CircleIndex.ringBlockChanged(w, x, y, z);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        if (!w.isRemote && w.getTileEntity(x, y, z) instanceof TilePlinth pl && pl.item() != null)
            w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 1, z + 0.5, pl.item()));
        super.breakBlock(w, x, y, z, b, meta);
        CircleIndex.ringBlockChanged(w, x, y, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("valiermagic:confluence/focus_plinth");
        top = reg.registerIcon("valiermagic:confluence/focus_plinth_top");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side < 2 ? top : blockIcon;
    }
}
