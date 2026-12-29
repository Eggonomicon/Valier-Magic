package com.valier.magic.sorcery.athanor;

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

import com.valier.magic.sorcery.SorceryItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Star Retort's block ({@link TileStarRetort}). By hand: right-click with a Rock Crystal or a Constellation Paper
 * to
 * put it in; with an empty hand take the salts, or, sneaking, the paper.
 */
public class BlockStarRetort extends BlockContainer {

    @Override
    public int getRenderType() {
        return com.valier.magic.confluence.ArtHooks.renderType();
    }

    @SideOnly(Side.CLIENT)
    private IIcon top, side, bottom;

    public BlockStarRetort() {
        super(Material.glass);
        setHardness(1.5F);
        setStepSound(soundTypeGlass);
        setBlockName("valiersorcery.star_retort");
        setCreativeTab(SorceryItems.TAB);
        setLightLevel(0.3F);
    }

    /** 1.5: the placer's team Engine tops the Retort up with starlight. */
    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, net.minecraft.entity.EntityLivingBase by,
        net.minecraft.item.ItemStack s) {
        super.onBlockPlacedBy(w, x, y, z, by, s);
        if (!w.isRemote && by instanceof net.minecraft.entity.player.EntityPlayer p
            && w.getTileEntity(x, y, z) instanceof TileStarRetort t) {
            t.owner = p.getUniqueID();
            t.markDirty();
        }
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return new TileStarRetort();
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        if (w.isRemote) return true;
        if (!(w.getTileEntity(x, y, z) instanceof TileStarRetort r)) return false;
        ItemStack held = p.getHeldItem();
        if (held != null) {
            int slot = held.getItem() == SorceryItems.rockCrystal ? TileStarRetort.INPUT
                : held.getItem() == SorceryItems.constellationPaper ? TileStarRetort.PAPER : -1;
            if (slot < 0 || r.getStackInSlot(slot) != null) return false;
            r.setInventorySlotContents(slot, held.splitStack(1));
            if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
            return true;
        }
        int slot = p.isSneaking() ? TileStarRetort.PAPER : TileStarRetort.OUTPUT;
        ItemStack s = r.getStackInSlot(slot);
        if (s == null) return false;
        r.setInventorySlotContents(slot, null);
        if (!p.inventory.addItemStackToInventory(s)) p.dropPlayerItemWithRandomChoice(s, false);
        return true;
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        if (w.getTileEntity(x, y, z) instanceof TileStarRetort r) for (int i = 0; i < r.getSizeInventory(); i++) {
            ItemStack s = r.getStackInSlot(i);
            if (s != null) w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.5, z + 0.5, s));
        }
        super.breakBlock(w, x, y, z, b, meta);
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        top = reg.registerIcon("valiermagic:sorcery/star_retort_top");
        side = reg.registerIcon("valiermagic:sorcery/star_retort_side");
        bottom = reg.registerIcon("valiermagic:sorcery/star_retort_bottom");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        return s == 1 ? top : s == 0 ? bottom : side;
    }
}
