package com.valier.magic.sorcery.block;

import java.util.ArrayList;

import net.minecraft.block.BlockFalling;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.item.ItemComponent;

/**
 * Aquamarine sand ore: sand next to water, from sea level a little down. Dug with a shovel; drops one to three
 * Aquamarine (Fortune adds up to one more per level). It falls like sand.
 */
public class BlockAquamarineOre extends BlockFalling {

    public BlockAquamarineOre() {
        super(net.minecraft.block.material.Material.sand);
        setHardness(0.8F);
        setStepSound(soundTypeSand);
        setHarvestLevel("shovel", 0);
        setBlockName("valiersorcery.aquamarine_ore");
        setBlockTextureName("valiermagic:sorcery/aquamarine_ore");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> out = new ArrayList<>();
        int n = 1 + world.rand.nextInt(3) + (fortune > 0 ? world.rand.nextInt(fortune + 1) : 0);
        out.add(ItemComponent.make(ItemComponent.AQUAMARINE, n));
        return out;
    }
}
