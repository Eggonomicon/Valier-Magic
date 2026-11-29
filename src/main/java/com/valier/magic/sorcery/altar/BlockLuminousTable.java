package com.valier.magic.sorcery.altar;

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

import com.valier.magic.sorcery.SorceryGui;
import com.valier.magic.sorcery.SorceryItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Luminous Crafting Table: Astral Sorcery's first altar. It gathers starlight at night under open sky and crafts
 * its recipes with it. Right-click opens its 3 x 3 grid.
 */
public class BlockLuminousTable extends BlockContainer implements com.valier.magic.sorcery.machine.StarModel.Block {

    @Override
    public String starModel(int meta) {
        return "luminous_table";
    }

    // ---- drawn from its 3D model (StarModel)
    /** Client: sparks of starlight rise from a working table (near players only; no server cost). */
    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public void randomDisplayTick(net.minecraft.world.World w, int x, int y, int z, java.util.Random r) {
        net.minecraft.tileentity.TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileLuminousTable)) return;
        int s = ((TileLuminousTable) te).clientState;
        if ((s & com.valier.magic.sorcery.machine.StarModel.WORKING) == 0) return;
        for (int i = 0; i < 3; i++) w.spawnParticle(
            "fireworksSpark",
            x + 0.2 + r.nextDouble() * 0.6,
            y + 0.95,
            z + 0.2 + r.nextDouble() * 0.6,
            (r.nextDouble() - 0.5) * 0.02,
            0.04 + r.nextDouble() * 0.03,
            (r.nextDouble() - 0.5) * 0.02);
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

    public BlockLuminousTable() {
        super(Material.rock);
        setHardness(3.0F);
        setResistance(15F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 1);
        setLightLevel(0.3F);
        setBlockName("valiersorcery.luminous_table");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileLuminousTable();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hx, float hy,
        float hz) {
        if (player.isSneaking()) return false;
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileLuminousTable) ((TileLuminousTable) te).setCrafter(player);
            player.openGui(com.valier.magic.ValierMagic.instance, SorceryGui.TABLE, world, x, y, z);
        }
        return true;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileLuminousTable && placer instanceof EntityPlayer)
            ((TileLuminousTable) te).setCrafter((EntityPlayer) placer);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, net.minecraft.block.Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileLuminousTable) {
            TileLuminousTable t = (TileLuminousTable) te;
            for (int i = 0; i < t.getSizeInventory(); i++) {
                ItemStack s = t.getStackInSlotOnClosing(i);
                if (s != null) world.spawnEntityInWorld(new EntityItem(world, x + 0.5, y + 0.8, z + 0.5, s));
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    @Override
    public int getComparatorInputOverride(World world, int x, int y, int z, int side) {
        TileEntity te = world.getTileEntity(x, y, z);
        return te instanceof TileLuminousTable ? ((TileLuminousTable) te).comparator() : 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        top = reg.registerIcon("valiermagic:sorcery/luminous_table_top");
        side = reg.registerIcon("valiermagic:sorcery/luminous_table_side");
        bottom = reg.registerIcon("valiermagic:sorcery/luminous_table_bottom");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int face, int meta) {
        return face == 1 ? top : face == 0 ? bottom : side;
    }
}
