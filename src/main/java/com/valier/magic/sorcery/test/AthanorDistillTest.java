package com.valier.magic.sorcery.test;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.athanor.AthanorHatches;
import com.valier.magic.confluence.athanor.AthanorMode;
import com.valier.magic.confluence.athanor.AthanorRecipe;
import com.valier.magic.confluence.athanor.AthanorRecipes;
import com.valier.magic.confluence.athanor.AthanorRecipesEmbers;
import com.valier.magic.confluence.athanor.AthanorShape;
import com.valier.magic.confluence.athanor.TileAthanor;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.athanor.SorceryAthanor;
import com.valier.magic.sorcery.athanor.TileLensHatch;
import com.valier.magic.sorcery.athanor.TileStarRetort;
import com.valier.magic.sorcery.fluid.StarFractions;
import com.valier.magic.sorcery.item.ItemConstellationPaper;
import com.valier.magic.sorcery.item.ItemRockCrystal;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.TestArea;

/**
 * {@code sorcery.athanor} (1.2): Sorcery's part of the Athanor on a real one (LV coils... HV coils, under the night
 * sky): the Starlight Lens Hatch gathers starlight under the open night sky (not under a roof) and the Athanor counts
 * it
 * as its starlight hatch; Distillation makes Aevitas salts from Rock Crystals (the paper stays) and four from 250 mB of
 * the Dawn Fraction; by day it waits; the Star Retort distils by itself; every star aspect has its Distillation and
 * Attunement Lattice recipes.
 */
final class AthanorDistillTest extends SelfTestStep {

    WorldServer w;
    final int cx = SelfTest.CX + 44, cz = SelfTest.CZ + 20, y = 200;
    int x0, z0;
    long time0;
    TileAthanor t;
    AthanorHatches.Bus in, out;
    AthanorHatches.Tank fin;
    TileLensHatch lens;
    double star0;
    int phase, mark;
    final List<int[]> placed = new ArrayList<>();

    @Override
    public int timeoutTicks() {
        return 1400;
    }

    @Override
    public void begin() {
        w = TestArea.overworld();
        TestArea.keepLoaded(w, cx - 2, cz - 2, cx + 2, cz + 2);
        x0 = (cx << 4) + 8;
        z0 = (cz << 4) + 8;
        time0 = w.getWorldTime();
        TestArea.clear(w, x0 - 8, y, z0 - 8, x0 + 8, 255, z0 + 8);
        TestArea.fill(w, x0 - 8, y - 1, z0 - 8, x0 + 8, y - 1, z0 + 8, Blocks.stone, 0);
        w.setWorldTime(time0 - Math.floorMod(time0, 24000L) + 18000); // midnight
        com.valier.magic.sorcery.test.SkyTest.clearWeather(w);

        // recipes: two Distillation and thirteen Lattice recipes for each star aspect
        int distill = 0, lattices = 0;
        for (AthanorRecipe r : AthanorRecipes.of(AthanorMode.DISTILLATION))
            if (r.id.startsWith("sorcery.distill.")) distill++;
        for (AthanorRecipe r : AthanorRecipes.of(AthanorMode.CONJUNCTION))
            if (r.id.startsWith("sorcery.lattice.")) lattices++;
        check(
            distill == 32,
            "32 Distillation recipes, a crystal and a fraction for each star aspect (" + distill + ")");
        check(lattices == 16 * 13, "an Attunement Lattice recipe for each star aspect and age (" + lattices + ")");
        check(
            AthanorRecipes.get("sorcery.distill.gelu").minCoil == 3
                && AthanorRecipes.get("sorcery.distill.aevitas").minCoil == 1,
            "the minor four need an HV coil, the major five an LV one");

        // an Athanor with HV coils and Sorcery's lens hatch on top
        w.setBlock(x0, y, z0, AthanorContent.controller, 2, 3);
        List<int[]> casings = new ArrayList<>();
        for (AthanorShape.Cell c : AthanorShape.cells(false)) {
            int[] o = AthanorShape.offset(c, 2);
            int bx = x0 + o[0], by = y + o[1], bz = z0 + o[2];
            switch (c.part) {
                case COIL -> w.setBlock(bx, by, bz, AthanorContent.coil, 2, 3);
                case AIR -> w.setBlockToAir(bx, by, bz);
                default -> {
                    w.setBlock(bx, by, bz, AthanorContent.casing, 0, 3);
                    casings.add(new int[] { bx, by, bz, c.u });
                }
            }
        }
        int bottom = 0, top = 0;
        for (int[] c : casings) {
            if (c[3] == 0 && bottom < 2) {
                w.setBlock(c[0], c[1], c[2], AthanorContent.hatch, bottom, 3);
                TileEntity te = w.getTileEntity(c[0], c[1], c[2]);
                if (bottom == 0) in = (AthanorHatches.Bus) te;
                else out = (AthanorHatches.Bus) te;
                bottom++;
            } else if (c[3] > 0 && top < 2) {
                if (top == 0) {
                    w.setBlock(c[0], c[1], c[2], AthanorContent.hatch, 2, 3);
                    fin = (AthanorHatches.Tank) w.getTileEntity(c[0], c[1], c[2]);
                } else {
                    w.setBlock(c[0], c[1], c[2], SorceryAthanor.lensHatch, 0, 3);
                    lens = (TileLensHatch) w.getTileEntity(c[0], c[1], c[2]);
                }
                top++;
            }
        }
        t = (TileAthanor) w.getTileEntity(x0, y, z0);
        t.checkStructure();
        check(
            t.formed() && t.coilTier() == 3 && lens != null && t.lensHatch() != null,
            "an Athanor with HV coils forms and takes the Starlight Lens Hatch as its starlight hatch");
        check(t.skyAboveLens(), "...whose lens sees the sky");

        // the lens hatch's sky
        lens.store.setStarlight(0);
        lens.gather();
        check(lens.lastSky > 0 && lens.store.getStarlight() > 0, "at midnight the lens hatch gathers starlight");
        TileLensHatch.skyForTests = false; // from here the lens holds only what it is given, so a run's draw counts
        lens.store.setStarlight(10000);
        star0 = lens.store.getStarlight();

        // Distillation: two crystals and an Aevitas paper, circuit 3
        in.setInventorySlotContents(0, gregtech.api.util.GTUtility.getIntegratedCircuit(3));
        // crystals don't stack: one in each of two slots
        for (int slot : new int[] { 1, 3 }) in.setInventorySlotContents(
            slot,
            ItemRockCrystal.withProps(new ItemStack(SorceryItems.rockCrystal), new ItemRockCrystal.Props(100, 50, 0)));
        in.setInventorySlotContents(2, ItemConstellationPaper.of(Constellations.byName("aevitas")));
        t.wake();
    }

    @Override
    public void tick(int tick) {
        TestArea.keepLoaded(w, cx - 2, cz - 2, cx + 2, cz + 2);
        int salts = count(out, AthanorRecipesEmbers.salt(Aspect.AEVITAS, 1));
        switch (phase) {
            case 0 -> {
                if (tick == 10) {
                    check(
                        "sorcery.distill.aevitas".equals(t.running()),
                        "Distillation of Aevitas starts at night (" + t.running() + ", " + t.waiting + ")");
                    phase = 1;
                    mark = tick;
                }
            }
            case 1 -> { // both crystals distilled (in parallel or one after the other)
                if (salts < 2 && tick - mark < 600) return;
                check(salts == 2, "two Aevitas salts from two crystals (" + salts + ")");
                check(in.getStackInSlot(1) == null && in.getStackInSlot(3) == null, "the crystals were used");
                check(
                    in.getStackInSlot(2) != null && in.getStackInSlot(2)
                        .getItem() == SorceryItems.constellationPaper,
                    "the Constellation Paper stays");
                double drawn = star0 - lens.store.getStarlight();
                check(
                    Math.abs(drawn - 2 * SorceryAthanor.DISTILL_STARLIGHT) < 1,
                    "the two runs took " + 2 * SorceryAthanor.DISTILL_STARLIGHT
                        + " starlight from the lens hatch ("
                        + drawn
                        + ")");
                fin.fill(ForgeDirection.UP, StarFractions.stack(StarFractions.dawn, SorceryAthanor.FRACTION_MB), true);
                t.wake();
                phase = 2;
                mark = tick;
            }
            case 2 -> { // the fraction
                if (salts < 6 && tick - mark < 400) return;
                check(
                    salts == 6 && fin.tank.getFluidAmount() == 0,
                    "four more from 250 mB of the Dawn Fraction (" + salts + ")");
                w.setWorldTime(time0 - Math.floorMod(time0, 24000L) + 30000); // the next noon
                in.setInventorySlotContents(1, new ItemStack(SorceryItems.rockCrystal, 1));
                t.wake();
                phase = 3;
                mark = tick;
            }
            case 3 -> { // by day it waits
                if (tick - mark < 40) return;
                check(
                    t.running() == null && "valiersorcery.athanor.why.day".equals(t.waiting),
                    "by day Distillation waits (" + t.waiting + ")");
                retort();
                done();
            }
            default -> {}
        }
    }

    /** The Star Retort by itself, at midnight, worked by hand (each call is a second). */
    void retort() {
        w.setWorldTime(time0 - Math.floorMod(time0, 24000L) + 18000);
        int rx = x0 + 6, rz = z0;
        w.setBlock(rx, y, rz, SorceryAthanor.retort, 0, 3);
        placed.add(new int[] { rx, y, rz });
        TileStarRetort r = (TileStarRetort) w.getTileEntity(rx, y, rz);
        r.setInventorySlotContents(TileStarRetort.PAPER, ItemConstellationPaper.of(Constellations.byName("vicio")));
        r.setInventorySlotContents(TileStarRetort.INPUT, new ItemStack(SorceryItems.rockCrystal));
        r.store.setStarlight(1000);
        for (int i = 0; i < TileStarRetort.TICKS / TileStarRetort.STEP; i++) r.work(w.getTotalWorldTime());
        ItemStack o = r.getStackInSlot(TileStarRetort.OUTPUT);
        check(
            o != null && o.isItemEqual(AthanorRecipesEmbers.salt(Aspect.VICIO, 1))
                && r.getStackInSlot(TileStarRetort.INPUT) == null,
            "the Star Retort distils a Vicio salt from a crystal in 20 s (" + r.waiting + ")");
        r.setInventorySlotContents(TileStarRetort.PAPER, ItemConstellationPaper.of(Constellations.byName("gelu")));
        r.setInventorySlotContents(TileStarRetort.INPUT, new ItemStack(SorceryItems.rockCrystal));
        r.work(w.getTotalWorldTime());
        check("paper".equals(r.waiting), "it leaves the minor constellations to the Athanor (" + r.waiting + ")");
        // WAILA: both show their starlight; the Retort says why it waits
        java.util.List<String> lensLines = new java.util.ArrayList<>(), retortLines = new java.util.ArrayList<>();
        com.valier.magic.sorcery.compat.SorceryWaila.lines(
            SorceryAthanor.lensHatch,
            0,
            com.valier.magic.sorcery.compat.SorceryWaila.data(lens),
            lensLines,
            false);
        com.valier.magic.sorcery.compat.SorceryWaila
            .lines(SorceryAthanor.retort, 0, com.valier.magic.sorcery.compat.SorceryWaila.data(r), retortLines, false);
        check(
            lensLines.size() >= 2 && retortLines.size() >= 2,
            "WAILA shows the lens hatch " + lensLines + " and the Retort " + retortLines);
    }

    static int count(IInventory inv, ItemStack want) {
        int n = 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null && s.isItemEqual(want)) n += s.stackSize;
        }
        return n;
    }

    @Override
    public void cleanup() {
        TileLensHatch.skyForTests = true;
        if (w == null) return;
        for (int[] p : placed) if (w.getTileEntity(p[0], p[1], p[2]) instanceof IInventory inv)
            for (int i = 0; i < inv.getSizeInventory(); i++) inv.setInventorySlotContents(i, null);
        TestArea.clear(w, x0 - 8, y, z0 - 8, x0 + 8, y + 10, z0 + 8);
        w.setWorldTime(time0);
    }
}
