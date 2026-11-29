package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.item.ItemComponent;
import com.valier.magic.sorcery.item.ItemRockCrystal;
import com.valier.magic.sorcery.item.WandScanner;

/**
 * {@code vsorcery selftest items}: Rock Crystal properties, ore drops, and the Resonating Wand's ore scan (finds a
 * placed ore nearby, not one far away, and never loads a chunk).
 */
final class ItemTest {

    private ItemTest() {}

    static void run() {
        ItemStack s = ItemRockCrystal
            .withProps(new ItemStack(SorceryItems.rockCrystal), new ItemRockCrystal.Props(250, 70, 10));
        ItemRockCrystal.Props p = ItemRockCrystal.get(s);
        check(p != null && p.size == 250 && p.purity == 70 && p.cut == 10, "Rock Crystal properties survive NBT");
        ItemRockCrystal.Props big = new ItemRockCrystal.Props(999, 150, -5);
        check(
            big.size == ItemRockCrystal.CULTIVATED_MAX && big.purity == 100 && big.cut == 0,
            "properties are clamped to their ranges (size up to " + ItemRockCrystal.CULTIVATED_MAX
                + ", grown in a pool)");
        boolean ranges = true;
        Random r = new Random(5);
        for (int i = 0; i < 500; i++) {
            ItemRockCrystal.Props q = ItemRockCrystal.roll(r);
            ranges &= q.size >= 120 && q.size <= 320 && q.purity >= 25 && q.purity <= 85 && q.cut <= 15;
        }
        check(ranges, "freshly mined crystals: size 120..320, purity 25..85, cut 0..15");

        WorldServer w = DimensionManager.getWorld(0);
        ItemStack bare = new ItemStack(SorceryItems.rockCrystal);
        SorceryItems.rockCrystal.onUpdate(bare, w, null, 0, false);
        check(ItemRockCrystal.get(bare) != null, "a crystal without properties gets them in an inventory");

        ArrayList<ItemStack> drops = SorceryBlocks.rockCrystalOre.getDrops(w, 0, 5, 0, 0, 3);
        check(
            drops.size() == 1 && drops.get(0)
                .getItem() == SorceryItems.rockCrystal && ItemRockCrystal.get(drops.get(0)) != null,
            "Rock Crystal ore drops one crystal with properties, even with Fortune");
        int lo = 99, hi = 0;
        boolean aquaOnly = true;
        for (int i = 0; i < 200; i++) {
            ArrayList<ItemStack> d = SorceryBlocks.aquamarineOre.getDrops(w, 0, 60, 0, 0, 0);
            int n = 0;
            for (ItemStack x : d) {
                aquaOnly &= x.getItem() == SorceryItems.component && x.getItemDamage() == ItemComponent.AQUAMARINE;
                n += x.stackSize;
            }
            lo = Math.min(lo, n);
            hi = Math.max(hi, n);
        }
        check(aquaOnly && lo == 1 && hi == 3, "Aquamarine sand ore drops 1 to 3 Aquamarine (" + lo + ".." + hi + ")");

        // The wand's scan.
        int cx = SelfTest.CX + 4, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 3, cz - 3, cx + 3, cz + 3);
        int ox = (cx << 4) + 5, oz = (cz << 4) + 5, oy = 5;
        w.setBlock(ox, oy, oz, SorceryBlocks.rockCrystalOre, 0, 2);
        List<int[]> near = WandScanner.scan(w, ox + 3, oz - 2, SorceryConfig.wandRadius, 40);
        boolean found = false;
        for (int[] q : near) found |= q[0] == ox && q[1] == oy && q[2] == oz;
        check(found, "a held wand finds Rock Crystal ore 4 blocks away");
        List<int[]> far = WandScanner.scan(w, ox + 60, oz, SorceryConfig.wandRadius, 40);
        boolean foundFar = false;
        for (int[] q : far) foundFar |= q[0] == ox && q[2] == oz;
        check(!foundFar, "but not from 60 blocks away");
        int before = SelfTest.loadedChunks(w);
        List<int[]> nowhere = WandScanner.scan(w, 4_000_000, 4_000_000, SorceryConfig.wandRadius, 40);
        check(
            nowhere.isEmpty() && SelfTest.loadedChunks(w) == before,
            "scanning where nothing is loaded loads no chunk");
        w.setBlock(ox, oy, oz, Blocks.stone, 0, 2);
    }
}
