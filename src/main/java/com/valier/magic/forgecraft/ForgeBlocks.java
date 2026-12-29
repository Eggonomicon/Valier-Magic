package com.valier.magic.forgecraft;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The Grand Forge's blocks: the casing, the anvil core (one per tier) and the controller. */
public final class ForgeBlocks {

    private ForgeBlocks() {}

    /** A part of the forge: tells the forges near it when it is placed or broken. */
    public static class Part extends Block {

        @Override
        public boolean isOpaqueCube() {
            return false; // its model doesn't fill the cell
        }

        @Override
        public int getRenderType() {
            return com.valier.magic.confluence.ArtHooks.renderType();
        }

        public Part(String name, String texture) {
            super(Material.iron);
            setBlockName("valiermagic." + name);
            setLightOpacity(255); // light as the full cube it was
            useNeighborBrightness = true;
            setBlockTextureName("valiermagic:forgecraft/" + texture);
            setHardness(5f);
            setResistance(25f);
            setStepSound(soundTypeMetal);
            setHarvestLevel("pickaxe", 2);
        }

        @Override
        public void onBlockAdded(World w, int x, int y, int z) {
            GrandForgeIndex.partChanged(w, x, y, z);
        }

        @Override
        public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
            super.breakBlock(w, x, y, z, b, meta);
            GrandForgeIndex.partChanged(w, x, y, z);
        }
    }

    /** The Forge Anvil Core, its tier its damage value: HV, IV, LuV, ZPM, UEV (the forge's parallels). */
    public static final class Core extends Part {

        public static final String[] NAMES = { "hv", "iv", "luv", "zpm", "uev" };
        @SideOnly(Side.CLIENT)
        private IIcon[] icons;

        public Core() {
            super("forge_core", "forge_core_hv");
        }

        @Override
        public int damageDropped(int meta) {
            return meta;
        }

        @Override
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void getSubBlocks(Item i, CreativeTabs tab, List list) {
            for (int m = 0; m < NAMES.length; m++) list.add(new ItemStack(i, 1, m));
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister r) {
            icons = new IIcon[NAMES.length];
            for (int m = 0; m < NAMES.length; m++)
                icons[m] = r.registerIcon("valiermagic:forgecraft/forge_core_" + NAMES[m]);
            blockIcon = icons[0];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            return icons[Math.max(0, Math.min(NAMES.length - 1, meta))];
        }
    }

    public static final class CoreItem extends ItemBlock {

        public CoreItem(Block b) {
            super(b);
            setHasSubtypes(true);
            setMaxDamage(0);
        }

        @Override
        public int getMetadata(int d) {
            return d;
        }

        @Override
        public String getUnlocalizedName(ItemStack s) {
            return "tile.valiermagic.forge_core."
                + Core.NAMES[Math.max(0, Math.min(Core.NAMES.length - 1, s.getItemDamage()))];
        }

        @Override
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
            int m = Math.max(0, Math.min(TileGrandForge.PARALLELS.length - 1, s.getItemDamage()));
            lines.add(
                StatCollector.translateToLocalFormatted("valiermagic.forge.core.tip", TileGrandForge.PARALLELS[m]));
        }
    }

    /** The controller: faces the player who places it; the forge lies behind it. */
    public static final class Controller extends BlockContainer {

        @Override
        public boolean isOpaqueCube() {
            return false; // its model doesn't fill the cell
        }

        @Override
        public int getRenderType() {
            return com.valier.magic.confluence.ArtHooks.renderType();
        }

        @SideOnly(Side.CLIENT)
        private IIcon front, frontActive, side;

        public Controller() {
            super(Material.iron);
            setBlockName("valiermagic.grand_forge");
            setLightOpacity(255); // light as the full cube it was
            useNeighborBrightness = true;
            setHardness(5f);
            setResistance(25f);
            setStepSound(soundTypeMetal);
            setHarvestLevel("pickaxe", 2);
            setLightLevel(0.4f);
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) {
            return new TileGrandForge();
        }

        @Override
        public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase by, ItemStack s) {
            int l = MathHelper.floor_double(by.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
            int facing = l == 0 ? 2 : l == 1 ? 5 : l == 2 ? 3 : 4;
            w.setBlockMetadataWithNotify(x, y, z, facing, 2);
            if (w.getTileEntity(x, y, z) instanceof TileGrandForge t) {
                if (by instanceof EntityPlayer p) t.owner = p.getUniqueID();
                t.structureChanged();
            }
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister r) {
            front = r.registerIcon("valiermagic:forgecraft/grand_forge_controller");
            frontActive = r.registerIcon("valiermagic:forgecraft/grand_forge_controller_active");
            side = r.registerIcon("valiermagic:forgecraft/grand_forge_casing");
            blockIcon = side;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int s, int meta) {
            int f = meta >= 2 && meta <= 5 ? meta : 3;
            return s == f ? front : side;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(IBlockAccess w, int x, int y, int z, int s) {
            int meta = w.getBlockMetadata(x, y, z);
            int f = meta >= 2 && meta <= 5 ? meta : 3;
            if (s != f) return side;
            TileEntity te = w.getTileEntity(x, y, z);
            return te instanceof TileGrandForge g && g.running() ? frontActive : front;
        }
    }
}
