package com.valier.magic.fae.genetics;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

/**
 * The block a powered Bower (Arcane or Electric) needs straight under it for a mutation, as CropsNH asks for a block
 * under a crop: the powered Bowers ignore a fae's needs (haunt, fancy, hours, weather) and a mutation's own conditions
 * too, and this one block stands in for them. A block (any metadata when {@code meta} is -1) or an ore name.
 */
public final class Catalyst {

    public final Block block;
    public final int meta;
    public final String ore;

    private Catalyst(Block block, int meta, String ore) {
        this.block = block;
        this.meta = meta;
        this.ore = ore;
    }

    public static Catalyst of(Block b) {
        return b == null ? null : new Catalyst(b, -1, null);
    }

    public static Catalyst of(Block b, int meta) {
        return b == null ? null : new Catalyst(b, meta == OreDictionary.WILDCARD_VALUE ? -1 : meta, null);
    }

    public static Catalyst ore(String name) {
        return name == null || name.isEmpty() ? null : new Catalyst(null, -1, name);
    }

    /** Whether the block under (x, y, z) is this one. */
    public boolean under(World w, int x, int y, int z) {
        if (w == null || y <= 0 || !w.blockExists(x, y - 1, z)) return false;
        Block b = w.getBlock(x, y - 1, z);
        if (b == null || b == Blocks.air) return false;
        int m = w.getBlockMetadata(x, y - 1, z);
        if (block != null) {
            // By name too: GTNH mods swap some vanilla blocks (the Beacon, the Enchanting Table) for their own.
            boolean same = b == block || name(b).equals(name(block));
            if (!same && block == Blocks.redstone_lamp) same = b == Blocks.lit_redstone_lamp;
            return same && (meta < 0 || meta == m);
        }
        Item it = Item.getItemFromBlock(b);
        if (it == null) return false;
        ItemStack s = new ItemStack(it, 1, b.damageDropped(m));
        for (int id : OreDictionary.getOreIDs(s)) if (ore.equals(OreDictionary.getOreName(id))) return true;
        return false;
    }

    private static String name(Block b) {
        String n = b.getUnlocalizedName();
        return n == null ? "" : n;
    }

    /** A stack to show (NEI, the Bower's tooltip); null if nothing is registered under the ore name. */
    public ItemStack stack() {
        if (block != null) {
            Item it = Item.getItemFromBlock(block == Blocks.lit_redstone_lamp ? Blocks.redstone_lamp : block);
            return it == null ? null : new ItemStack(it, 1, Math.max(0, meta));
        }
        java.util.List<ItemStack> l = OreDictionary.getOres(ore);
        if (l == null || l.isEmpty()) return null;
        ItemStack s = l.get(0)
            .copy();
        if (s.getItemDamage() == OreDictionary.WILDCARD_VALUE) s.setItemDamage(0);
        return s;
    }

    /** Whether a held stack is this block (NEI: U on the block shows the mutations it unlocks). */
    public boolean matches(ItemStack s) {
        if (s == null || s.getItem() == null) return false;
        if (block != null) {
            Block b = Block.getBlockFromItem(s.getItem());
            if (b == Blocks.lit_redstone_lamp) b = Blocks.redstone_lamp;
            boolean same = b == block || b != null && b != Blocks.air && name(b).equals(name(block));
            return same && (meta < 0 || meta == s.getItemDamage());
        }
        for (int id : OreDictionary.getOreIDs(s)) if (ore.equals(OreDictionary.getOreName(id))) return true;
        return false;
    }

    /** The block's name, for text. */
    public String displayName() {
        ItemStack s = stack();
        if (s != null) {
            try {
                return s.getDisplayName();
            } catch (RuntimeException e) {
                // a mod's name lookup can fail on the server; fall through
            }
        }
        return block != null ? name(block) : ore;
    }

    public boolean same(Catalyst o) {
        return o != null && block == o.block && meta == o.meta && java.util.Objects.equals(ore, o.ore);
    }

    // ---- the native fae's table: one block per mutation condition
    /** The block a native fae mutation's condition maps to; null when it needs none (anywhere, backlash). */
    public static Catalyst forCondition(FaeMutations.Condition c) {
        if (c == null) return null;
        switch (c.type) {
            case FaeMutations.Condition.HAUNT:
                return forHaunt(c.value);
            case FaeMutations.Condition.HOURS:
                return c.value == Trait.NIGHT ? of(Blocks.obsidian)
                    : c.value == Trait.TWILIGHT ? of(Blocks.redstone_lamp) : of(Blocks.glowstone);
            case FaeMutations.Condition.MOON:
                return c.value == 4 ? of(Blocks.coal_block) : of(Blocks.quartz_block);
            case FaeMutations.Condition.CONSTELLATION:
                return ore("blockRockCrystal");
            case FaeMutations.Condition.GROVE:
                return of(Blocks.bookshelf);
            case FaeMutations.Condition.HEART:
                return of(Blocks.beacon);
            default:
                return null;
        }
    }

    static Catalyst forHaunt(int h) {
        if (h < 0 || h >= Haunt.ALL.length) return null;
        switch (Haunt.ALL[h]) {
            case WILDWOOD:
                return ore("logWood");
            case MEADOW:
                return of(Blocks.grass);
            case FEN:
                return of(Blocks.clay);
            case EMBER:
                return of(Blocks.netherrack);
            case FROST:
                return of(Blocks.packed_ice);
            case COAST:
                return of(Blocks.sand);
            case HIGHLAND:
                return of(Blocks.stonebrick);
            case ARCANE:
                return of(Blocks.lapis_block);
            default:
                return null;
        }
    }
}
