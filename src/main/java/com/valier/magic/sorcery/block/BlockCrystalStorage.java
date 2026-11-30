package com.valier.magic.sorcery.block;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.valier.magic.sorcery.SorceryItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Storage blocks (1.2): a Block of Aquamarine (nine Aquamarine) and a Block of Rock Crystal (nine Rock Crystals of any
 * size; it doesn't give them back). Ore names {@code blockAquamarine} and {@code blockRockCrystal}: Aquamarina and
 * Petrastra (CropsNH) need one under them to mature.
 */
public class BlockCrystalStorage extends Block {

    public static final int AQUAMARINE = 0, ROCK_CRYSTAL = 1;
    public static final String[] NAMES = { "aquamarine_block", "rock_crystal_block" };

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public BlockCrystalStorage() {
        super(Material.rock);
        setHardness(4.0F);
        setResistance(10.0F);
        setStepSound(soundTypeGlass);
        setHarvestLevel("pickaxe", 1);
        setBlockName("valiersorcery.crystal_storage");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < NAMES.length; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        icons = new IIcon[NAMES.length];
        for (int i = 0; i < NAMES.length; i++) icons[i] = reg.registerIcon("valiermagic:sorcery/" + NAMES[i]);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return icons[meta >= 0 && meta < NAMES.length ? meta : 0];
    }

    /** The item form: its name carries the kind. */
    public static class Item_ extends ItemBlock {

        public Item_(Block block) {
            super(block);
            setHasSubtypes(true);
            setMaxDamage(0);
        }

        @Override
        public int getMetadata(int damage) {
            return damage;
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            int m = stack.getItemDamage();
            return "tile.valiersorcery." + NAMES[m >= 0 && m < NAMES.length ? m : 0];
        }
    }
}
