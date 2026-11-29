package com.valier.magic.sorcery.machine;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.sorcery.SorceryItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Lightwell block. Right-click with a rock crystal or aquamarine: one goes in. With an empty bucket: a bucket of
 * liquid starlight, if it holds 1000 mB. With an empty hand: what it holds.
 */
public class BlockLightwell extends BlockContainer implements com.valier.magic.sorcery.machine.StarModel.Block {

    @Override
    public String starModel(int meta) {
        return "lightwell";
    }

    @Override
    public int getRenderType() {
        return com.valier.magic.sorcery.machine.StarModel.renderType();
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @SideOnly(Side.CLIENT)
    private IIcon top, side, bottom;

    public BlockLightwell() {
        super(Material.rock);
        setHardness(2.5F);
        setResistance(15F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 1);
        setLightLevel(0.5F);
        setBlockName("valiersorcery.lightwell");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileLightwell();
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer player, int s, float hx, float hy,
        float hz) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileLightwell)) return false;
        TileLightwell well = (TileLightwell) te;
        ItemStack held = player.getHeldItem();
        if (w.isRemote) return held == null || TileLightwell.chargeOf(held) > 0 || held.getItem() == Items.bucket;
        if (held != null && TileLightwell.chargeOf(held) > 0 && well.isItemValidForSlot(0, held)) {
            ItemStack one = held.splitStack(1);
            ItemStack in = well.getStackInSlot(0);
            if (in == null) well.setInventorySlotContents(0, one);
            else {
                in.stackSize++;
                well.setInventorySlotContents(0, in);
            }
            return true;
        }
        if (held != null && held.getItem() == Items.bucket) {
            FluidStack drained = well.drain(ForgeDirection.UNKNOWN, FluidContainerRegistry.BUCKET_VOLUME, false);
            if (drained != null && drained.amount == FluidContainerRegistry.BUCKET_VOLUME) {
                ItemStack full = FluidContainerRegistry.fillFluidContainer(drained, new ItemStack(Items.bucket));
                if (full != null) {
                    well.drain(ForgeDirection.UNKNOWN, FluidContainerRegistry.BUCKET_VOLUME, true);
                    if (--held.stackSize <= 0)
                        player.inventory.setInventorySlotContents(player.inventory.currentItem, full);
                    else if (!player.inventory.addItemStackToInventory(full))
                        player.dropPlayerItemWithRandomChoice(full, false);
                }
            }
            return true;
        }
        if (held == null) {
            player.addChatMessage(
                new ChatComponentTranslation(
                    "valiersorcery.lightwell.status",
                    well.tank.getFluidAmount(),
                    TileLightwell.TANK,
                    well.charge,
                    well.getStackInSlot(0) == null ? 0 : well.getStackInSlot(0).stackSize));
            return true;
        }
        return false;
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileLightwell) {
            ItemStack s = ((TileLightwell) te).getStackInSlotOnClosing(0);
            if (s != null) w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.8, z + 0.5, s));
        }
        super.breakBlock(w, x, y, z, block, meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        top = reg.registerIcon("valiermagic:sorcery/lightwell_top");
        side = reg.registerIcon("valiermagic:sorcery/lightwell_side");
        bottom = reg.registerIcon("valiermagic:sorcery/lightwell_bottom");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int face, int meta) {
        return face == 1 ? top : face == 0 ? bottom : side;
    }
}
