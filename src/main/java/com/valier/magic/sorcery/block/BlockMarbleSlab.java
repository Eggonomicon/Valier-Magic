package com.valier.magic.sorcery.block;

import java.util.Random;

import net.minecraft.block.BlockSlab;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Marble brick slabs: one class for the half slab and the double slab, as vanilla does. */
public class BlockMarbleSlab extends BlockSlab {

    public BlockMarbleSlab(boolean isDouble) {
        super(isDouble, Material.rock);
        setHardness(1.5F);
        setResistance(10F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 0);
        setBlockName("valiersorcery.marble_slab");
        if (!isDouble) {
            setCreativeTab(SorceryItems.TAB);
            useNeighborBrightness = true;
        }
    }

    @Override
    public String func_150002_b(int meta) { // getFullSlabName
        return getUnlocalizedName();
    }

    @Override
    public Item getItemDropped(int meta, Random rand, int fortune) {
        return Item.getItemFromBlock(SorceryBlocks.marbleSlab);
    }

    @Override
    protected ItemStack createStackedBlock(int meta) {
        return new ItemStack(SorceryBlocks.marbleSlab, 2, 0);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getItem(World world, int x, int y, int z) {
        return Item.getItemFromBlock(SorceryBlocks.marbleSlab);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {}

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int face, int meta) {
        return SorceryBlocks.marble.getIcon(face, SorceryBlocks.marble.meta("bricks"));
    }
}
