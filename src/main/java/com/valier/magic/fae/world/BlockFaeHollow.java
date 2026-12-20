package com.valier.magic.fae.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.item.ItemFae;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A Fairy Hollow: an old stump with a hollow where wild fairies live, placed by world-gen in the magical biomes (and,
 * rarely,
 * ordinary ones), the way players first find fae (the design: "common fae found in the magical biomes"; the Faewood's
 * "fae homes in hollow trees"). Breaking it frees its fae as items: one Heir and one to three Sprites of its species
 * (Fortune adds Sprites). The metadata is the species, through {@link #SPECIES}. No tile entity, never ticks.
 */
public class BlockFaeHollow extends Block {

    /** The hollow's species by metadata (append-only: saved in worlds). */
    public static final FaeSpecies[] SPECIES = { FaeSpecies.SYLVAN, FaeSpecies.MEADOW, FaeSpecies.RIME,
        FaeSpecies.BRINE, FaeSpecies.PETAL, FaeSpecies.GLOAMING, FaeSpecies.NOCTURNE, FaeSpecies.MIRE, FaeSpecies.GLINT,
        FaeSpecies.KINDLE, FaeSpecies.ARGENT, FaeSpecies.PRISM, FaeSpecies.CAIRN };

    @SideOnly(Side.CLIENT)
    IIcon side, top;

    public BlockFaeHollow() {
        super(Material.wood);
        setBlockName("valiermagic.fairy_hollow");
        setHardness(1.5f);
        setResistance(3f);
        setStepSound(soundTypeWood);
        setHarvestLevel("axe", 0);
    }

    public static FaeSpecies species(int meta) {
        return SPECIES[Math.max(0, Math.min(SPECIES.length - 1, meta))];
    }

    public static int metaOf(FaeSpecies s) {
        for (int i = 0; i < SPECIES.length; i++) if (SPECIES[i] == s) return i;
        return -1;
    }

    /** What breaking a hollow of this metadata frees: one Heir, one to three Sprites, more with Fortune. */
    public static List<ItemStack> fae(int meta, int fortune, Random r) {
        List<ItemStack> out = new ArrayList<>();
        FaeSpecies s = species(meta);
        out.add(ItemFae.make(ItemFae.HEIR, s.template(), false));
        ItemStack sprites = ItemFae.make(ItemFae.SPRITE, s.template(), false);
        sprites.stackSize = 1 + r.nextInt(3) + (fortune > 0 ? r.nextInt(fortune + 1) : 0);
        out.add(sprites);
        return out;
    }

    @Override
    public ArrayList<ItemStack> getDrops(World w, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> out = new ArrayList<>(fae(meta, fortune, w.rand));
        // 1.8: sometimes a pair of the bee mods' root species living here, as fairies (fae.mirror)
        if (com.valier.magic.fae.mirror.Mirror.available())
            out.addAll(com.valier.magic.fae.mirror.MirrorWild.hollowExtra(w, x, y, z, w.rand));
        return out;
    }

    @Override
    public boolean canSilkHarvest(World w, net.minecraft.entity.player.EntityPlayer p, int x, int y, int z, int meta) {
        return false;
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < SPECIES.length; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        side = reg.registerIcon("valiermagic:fairy/hollow_side");
        top = reg.registerIcon("valiermagic:fairy/hollow_top");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        return s < 2 ? top : side;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World w, int x, int y, int z, Random r) {
        if (r.nextInt(4) != 0) return;
        int c = species(w.getBlockMetadata(x, y, z)).glowColor;
        w.spawnParticle(
            "reddust",
            x + 0.2 + r.nextDouble() * 0.6,
            y + 0.8 + r.nextDouble() * 0.5,
            z + 0.2 + r.nextDouble() * 0.6,
            Math.max(0.01, ((c >> 16) & 255) / 255.0),
            ((c >> 8) & 255) / 255.0,
            (c & 255) / 255.0);
    }
}
