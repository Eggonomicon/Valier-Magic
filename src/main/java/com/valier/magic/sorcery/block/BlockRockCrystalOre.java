package com.valier.magic.sorcery.block;

import java.util.ArrayList;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.item.ItemRockCrystal;

/**
 * Rock Crystal ore: deep in natural stone near bedrock. Needs an iron pickaxe. Drops one Rock Crystal with fresh,
 * random properties (Fortune doesn't add more, as in Astral Sorcery).
 */
public class BlockRockCrystalOre extends Block {

    public BlockRockCrystalOre() {
        super(Material.rock);
        setHardness(3.0F);
        setResistance(5F);
        setStepSound(soundTypePiston);
        setHarvestLevel("pickaxe", 2);
        setLightLevel(0.2F);
        setBlockName("valiersorcery.rock_crystal_ore");
        setBlockTextureName("valiermagic:sorcery/rock_crystal_ore");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> out = new ArrayList<>();
        out.add(ItemRockCrystal.rollNew(world.rand));
        return out;
    }

    @Override
    public int getExpDrop(net.minecraft.world.IBlockAccess world, int meta, int fortune) {
        return 2 + new Random().nextInt(4);
    }
}
