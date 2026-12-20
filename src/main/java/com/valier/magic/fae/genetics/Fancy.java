package com.valier.magic.fae.genetics;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockFlower;
import net.minecraft.block.BlockLilyPad;
import net.minecraft.block.BlockMushroom;
import net.minecraft.block.BlockReed;
import net.minecraft.block.BlockSapling;
import net.minecraft.block.BlockStem;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

/**
 * A fairy's fancy: the plant or thing it needs near its Bower (the design's ten traits). A Bower looks once, when it
 * is placed and when a block near it changes, and keeps which fancies its surroundings meet (a bit each), so a new
 * Sovereign needs no new look. In 1.8 every fancy is a vanilla or GTNH block (the table is in
 * {@code docs/FAIRIES-1.8.md}); Valier Magic 2.x read Verdance's plants here. Append-only.
 * <p>
 * The plain fancies (flowers, leaves, crops) are dominant; the named ones recessive, so crossing a fairy that wants
 * a rare thing with a common one breeds the need away.
 */
public enum Fancy {

    FLOWERS("flowers", true),
    LEAVES("leaves", true),
    CROPS("crops", true),
    MUSHROOMS("mushrooms", false),
    REEDS("reeds", false),
    GROVE("grove", false),
    FROST_FLOWER("frost_flower", false),
    NIGHT_BLOOM("night_bloom", false),
    SUN_DAISY("sun_daisy", false),
    EMBER_FERN("ember_fern", false),
    MOONPETAL("moonpetal", false),
    FAE_CAP("fae_cap", false),
    GLIMMER_MOSS("glimmer_moss", false),
    LEY_REED("ley_reed", false),
    CRYSTAL_SPROUT("crystal_sprout", false),
    VALE_LILY("vale_lily", false);

    public static final Fancy[] ALL = values();

    public final String key;
    public final boolean dominant;

    Fancy(String key, boolean dominant) {
        this.key = key;
        this.dominant = dominant;
    }

    /** The fancies the block with this metadata meets, a bit each. */
    public static int meets(Block b, int meta) {
        int m = 0;
        Material mat = b.getMaterial();
        if (mat == Material.air) return 0;
        boolean flower = b instanceof BlockFlower && !(b instanceof BlockSapling) && !(b instanceof BlockMushroom);
        boolean doubleFlower = b instanceof BlockDoublePlant && (meta & 7) != 2 && (meta & 7) != 3;
        if (flower || doubleFlower) m |= bit(FLOWERS) | bit(NIGHT_BLOOM);
        if (mat == Material.leaves) m |= bit(LEAVES);
        if (b instanceof BlockCrops || b instanceof BlockStem) m |= bit(CROPS);
        boolean mushroom = b instanceof BlockMushroom;
        if (mushroom) m |= bit(MUSHROOMS);
        if (mushroom || b == Blocks.brown_mushroom_block || b == Blocks.red_mushroom_block) m |= bit(FAE_CAP);
        boolean cane = b instanceof BlockReed, lily = b instanceof BlockLilyPad;
        if (cane || lily) m |= bit(REEDS) | bit(LEY_REED);
        if (lily) m |= bit(VALE_LILY);
        if (b instanceof BlockSapling) m |= bit(GROVE);
        // Frost: snow and ice. Sun: dandelion, sunflower. Moon: blue orchid, allium.
        if (b == Blocks.snow || b == Blocks.snow_layer || b == Blocks.ice || b == Blocks.packed_ice)
            m |= bit(FROST_FLOWER);
        if (b == Blocks.yellow_flower || (b instanceof BlockDoublePlant && (meta & 7) == 0)) m |= bit(SUN_DAISY);
        if (b == Blocks.red_flower && (meta == 1 || meta == 2)) m |= bit(MOONPETAL);
        // Ember: fire, netherrack, lava, magma-like stone.
        if (b == Blocks.fire || b == Blocks.netherrack
            || b == Blocks.lava
            || b == Blocks.flowing_lava
            || b == Blocks.glowstone) m |= bit(EMBER_FERN);
        // Moss: mossy cobblestone and bricks, vines.
        if (b == Blocks.mossy_cobblestone || b == Blocks.vine || (b == Blocks.stonebrick && meta == 1))
            m |= bit(GLIMMER_MOSS);
        // Crystal: quartz and glass.
        if (b == Blocks.quartz_block || b == Blocks.quartz_ore
            || b == Blocks.glass
            || b == Blocks.stained_glass
            || b == Blocks.glass_pane
            || b == Blocks.stained_glass_pane) m |= bit(CRYSTAL_SPROUT);
        return m;
    }

    public static int bit(Fancy f) {
        return 1 << f.ordinal();
    }

    /** Whether a Bower whose surroundings meet {@code mask} suits a fairy of fancy allele {@code f}. */
    public static boolean met(int f, int mask) {
        return f >= 0 && f < ALL.length && (mask & (1 << f)) != 0;
    }

    /** For the self-tests: the fancies the block at (x, y, z) meets. */
    public static int at(World w, int x, int y, int z) {
        return meets(w.getBlock(x, y, z), w.getBlockMetadata(x, y, z));
    }
}
