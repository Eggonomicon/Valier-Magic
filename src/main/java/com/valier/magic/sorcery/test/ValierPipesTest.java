package com.valier.magic.sorcery.test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.compat.ValierTweaks;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.item.ItemComponent;
import com.valier.magic.test.SelfTestStep;

/**
 * {@code vmagic selftest sorcery.valier} (needs Valier Tweaks; skipped without it): a Luminous Crafting Table crafts
 * Starlit Parchment, and a Valier item pipe under it pulls the result out of its bottom into a Valier barrel; a second
 * pipe fills the table's pattern cells from a barrel of paper. The table spreads the paper over its four paper cells,
 * crafts until the paper runs out, remembers the pattern in the emptied cells, and starts again when the barrel is
 * refilled.
 */
final class ValierPipesTest extends SelfTestStep {

    static final UUID OWNER = UUID.fromString("5e1f7e57-0000-4000-8000-0000000071be");
    WorldServer w;
    int x, y = 120, z;
    TileLuminousTable table;
    TileEntity outBarrel, paperBarrel;
    final List<int[]> placed = new ArrayList<>();
    boolean skip, spreadChecked;
    long time;
    int phase, phaseAt;
    static final int[] PAPER = { 1, 3, 5, 7 };

    @Override
    public void begin() throws Exception {
        if (!ValierTweaks.loaded()) {
            log("Valier Tweaks is not loaded: skipped");
            skip = true;
            done();
            return;
        }
        w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 70, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        x = (cx << 4) + 8;
        z = (cz << 4) + 8;
        time = w.getWorldTime();
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
            for (int yy = y - 2; yy <= y + 2; yy++) w.setBlockToAir(x + dx, yy, z + dz);
        w.setBlock(x, y, z, SorceryBlocks.luminousTable);
        placed.add(new int[] { x, y, z });
        table = (TileLuminousTable) w.getTileEntity(x, y, z);
        // The pattern, one set laid by hand; the pipe from the paper barrel tops up the paper cells.
        table.setInventorySlotContents(1, new ItemStack(Items.paper));
        table.setInventorySlotContents(3, new ItemStack(Items.paper));
        table.setInventorySlotContents(5, new ItemStack(Items.paper));
        table.setInventorySlotContents(7, new ItemStack(Items.paper));
        table.setInventorySlotContents(4, ItemComponent.make(ItemComponent.AQUAMARINE, 8));
        table.starlight = table.maxStarlight();

        // Out: a pipe under the table, pulling from its bottom into a barrel east of the pipe.
        TileEntity out = ValierTweaks.pipe(w, x, y - 1, z, false, 0, OWNER);
        placed.add(new int[] { x, y - 1, z });
        outBarrel = ValierTweaks.barrel(w, x + 1, y - 1, z, 0, OWNER);
        placed.add(new int[] { x + 1, y - 1, z });
        boolean outFaces = ValierTweaks.face(out, ForgeDirection.UP, "EXTRACT", null, 0)
            && ValierTweaks.face(out, ForgeDirection.EAST, "INSERT", null, 0);
        // In: a barrel of paper west of the table, a pipe between them pushing paper into the table's side.
        paperBarrel = ValierTweaks.barrel(w, x - 2, y, z, 0, OWNER);
        placed.add(new int[] { x - 2, y, z });
        ValierTweaks.seed(paperBarrel, new ItemStack(Items.paper, 12)); // with the 4 laid by hand: 4 crafts
        TileEntity in = ValierTweaks.pipe(w, x - 1, y, z, false, 0, OWNER);
        placed.add(new int[] { x - 1, y, z });
        boolean inFaces = ValierTweaks.face(in, ForgeDirection.WEST, "EXTRACT", null, 0)
            && ValierTweaks.face(in, ForgeDirection.EAST, "INSERT", null, 0);
        check(
            outFaces && inFaces,
            "Valier pipes set up: out from the table's bottom to a barrel, paper from a barrel into the table");
    }

    @Override
    public void tick(int t) throws Exception {
        if (skip) return;
        SelfTest.load(w, (x >> 4) - 1, (z >> 4) - 1, (x >> 4) + 1, (z >> 4) + 1);
        w.setWorldTime(6000);
        table.starlight = table.maxStarlight(); // starlight isn't what this step tests
        table.updateEntity(); // a world without players stops ticking tiles after a minute; the pipes run on their own
                              // timer
        int min = Integer.MAX_VALUE, max = 0, sum = 0;
        for (int c : PAPER) {
            ItemStack p = table.getStackInSlot(c);
            int n = p == null ? 0 : p.stackSize;
            min = Math.min(min, n);
            max = Math.max(max, n);
            sum += n;
        }
        if (!spreadChecked && sum > 4) {
            spreadChecked = true;
            check(
                max - min <= 1,
                "the table spread the piped paper evenly over its four paper cells (" + min + ".." + max + ")");
        }
        long parchment = ValierTweaks.count(outBarrel, SorceryItems.component);
        if (phase == 0) { // until the paper runs out
            boolean out = sum == 0 && ValierTweaks.count(paperBarrel, Items.paper) == 0;
            if (!out && t < 1000) {
                phaseAt = t;
                return;
            }
            if (t < phaseAt + 60) return; // the last parchment still in the pipe
            check(
                parchment >= 16,
                "16 paper made 4 crafts; the parchment went through the pipe into the barrel (" + parchment + ")");
            boolean remembered = true;
            for (int c : PAPER) {
                ItemStack g = table.ghost(c);
                remembered &= table.getStackInSlot(c) == null && g != null && g.getItem() == Items.paper;
            }
            check(remembered, "the emptied paper cells remember the pattern");
            ValierTweaks.seed(paperBarrel, new ItemStack(Items.paper, 8));
            phase = 1;
            phaseAt = t;
            first = parchment;
        } else if (phase == 1) { // refilled: the pipe fills the remembered cells, crafting starts again
            if (parchment < first + 4 && t < phaseAt + 600) return;
            check(
                parchment >= first + 4,
                "after the barrel was refilled, the pipe filled the remembered cells and the table crafted again ("
                    + first
                    + " -> "
                    + parchment
                    + ")");
            phase = 2;
            phaseAt = t;
        } else if (sum == 0 && t >= phaseAt + 100 || t >= phaseAt + 400) { // the 8 paper: two crafts, then empty
            ItemStack paper = new ItemStack(Items.paper);
            table.clearGhost(1);
            check(
                table.ghost(1) == null && !table.canInsertItem(1, paper, 2) && table.canInsertItem(3, paper, 2),
                "clicking an emptied cell forgets it: pipes may no longer fill it, but still the others");
            done();
        }
    }

    long first;

    @Override
    public int timeoutTicks() {
        return 1800;
    }

    @Override
    public void cleanup() {
        if (w == null) return;
        if (table != null) for (int i = 0; i < table.getSizeInventory(); i++) table.setInventorySlotContents(i, null);
        for (int i = placed.size() - 1; i >= 0; i--) {
            int[] b = placed.get(i);
            w.setBlockToAir(b[0], b[1], b[2]);
        }
        w.setWorldTime(time);
    }
}
