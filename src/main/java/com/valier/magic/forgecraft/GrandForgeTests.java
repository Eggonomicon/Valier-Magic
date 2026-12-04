package com.valier.magic.forgecraft;

import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.athanor.AthanorHatches;
import com.valier.magic.confluence.athanor.AthanorShape;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Self-tests for the Grand Forge and Forgecraft's cost (1.7), chunk 1890, 1340:
 * <ul>
 * <li>{@code forge.grand}: the structure (casings, the core, the Athanor's hatches), assembling a tool from its buses
 * at one parallel (HV) and two (IV), repairing, a fold waiting for a lens hatch, and waiting for a pattern.</li>
 * <li>{@code forge.perf}: 64 players in full trait sets ticked for a second, against 0.05 ms a tick; 16 forges at 16
 * parallels, against 0.1 ms a tick.</li>
 * </ul>
 */
final class GrandForgeTests {

    private GrandForgeTests() {}

    static void register() {
        SelfTests.register("forge.grand", Grand::new);
        SelfTests.register("forge.perf", Perf::new);
    }

    static final int CX = 1890, CZ = 1340;

    /** Builds a Grand Forge facing north at (x, y, z) with item buses in and out and an ember hatch; its controller. */
    static TileGrandForge build(WorldServer w, int x, int y, int z, int coreMeta) {
        w.setBlock(x, y, z, ForgeContent.forgeController, 2, 3);
        int n = 0;
        for (AthanorShape.Cell c : AthanorShape.cells(false)) {
            int[] o = AthanorShape.offset(c, 2);
            int bx = x + o[0], by = y + o[1], bz = z + o[2];
            if (c.part == AthanorShape.Part.AIR) w.setBlock(bx, by, bz, ForgeContent.forgeCore, coreMeta, 3);
            else if (c.u == 0 && n < 3) w.setBlock(bx, by, bz, AthanorContent.hatch, new int[] { 0, 1, 4 }[n++], 3);
            else w.setBlock(bx, by, bz, ForgeContent.forgeCasing, 0, 3);
        }
        TileGrandForge t = (TileGrandForge) w.getTileEntity(x, y, z);
        t.checkStructure();
        return t;
    }

    static <T> T hatch(WorldServer w, TileGrandForge t, Class<T> c, boolean output) {
        for (AthanorShape.Cell cell : AthanorShape.cells(false)) {
            int[] o = AthanorShape.offset(cell, 2);
            Object te = w.getTileEntity(t.xCoord + o[0], t.yCoord + o[1], t.zCoord + o[2]);
            if (c.isInstance(te)) {
                if (te instanceof AthanorHatches.Bus b && b.output != output) continue;
                return c.cast(te);
            }
        }
        return null;
    }

    static int count(AthanorHatches.Bus b, ItemStack want) {
        int n = 0;
        for (int i = 0; i < b.getSizeInventory(); i++) {
            ItemStack s = b.getStackInSlot(i);
            if (s != null && s.getItem() == want.getItem()) n += s.stackSize;
        }
        return n;
    }

    static final class Grand extends SelfTestStep {

        WorldServer w;
        int x0, z0, y = 8, phase, t0;
        TileGrandForge forge;
        AthanorHatches.Bus in, out;

        @Override
        public int timeoutTicks() {
            return 1200;
        }

        @Override
        public void begin() {
            w = TestArea.overworld();
            TestArea.keepLoaded(w, CX - 1, CZ - 1, CX + 1, CZ + 1);
            x0 = (CX << 4) + 8;
            z0 = (CZ << 4) + 8;
            TestArea.clear(w, x0 - 6, y, z0 - 6, x0 + 6, y + 6, z0 + 6);
            forge = build(w, x0, y, z0, 0);
            check(forge.formed() && forge.parallels() == 1, "the Grand Forge forms round an HV core: 1 at a time");
            in = hatch(w, forge, AthanorHatches.Bus.class, false);
            out = hatch(w, forge, AthanorHatches.Bus.class, true);
            AthanorHatches.EmberHatch ember = hatch(w, forge, AthanorHatches.EmberHatch.class, false);
            check(in != null && out != null && ember != null, "with the Athanor's buses and ember hatch");
            ember.addEmber(ember.getEmberCapacity(), false);
            // no pattern yet
            in.insert(ToolParts.make(0, "Steel"), false);
            forge.work(w.getTotalWorldTime());
            check("valiermagic.forge.grand.why.pattern".equals(forge.waiting), "without a Forge Pattern it waits");
            in.insert(ItemForgePattern.of(ItemForgePattern.ASSEMBLE), false);
            in.insert(ToolParts.make(0, "Steel"), false);
            in.insert(ToolParts.make(ToolParts.BINDING, "Steel"), false);
            in.insert(ToolParts.make(ToolParts.BINDING, "Steel"), false);
            in.insert(ToolParts.make(ToolParts.HANDLE, "Steel"), false);
            in.insert(ToolParts.make(ToolParts.HANDLE, "Steel"), false);
            forge.work(w.getTotalWorldTime());
            check(forge.running() && forge.steps == 1, "assembling: one step at HV");
            t0 = 0;
        }

        @Override
        public void tick(int t) {
            TestArea.keepLoaded(w, CX - 1, CZ - 1, CX + 1, CZ + 1);
            forge.work(w.getTotalWorldTime());
            if (phase == 0) {
                if (forge.running() && t < 300) return;
                check(count(out, new ItemStack(ForgedTools.TOOLS[0])) == 1, "a forged pickaxe came out");
                // the IV core: two at once
                w.setBlockMetadataWithNotify(forge.coreAt().posX, forge.coreAt().posY, forge.coreAt().posZ, 1, 3);
                forge.checkStructure();
                check(forge.parallels() == 2, "an IV core: 2 at once");
                in.insert(ToolParts.make(1, "Steel"), false);
                in.insert(ToolParts.make(ToolParts.BINDING, "Steel"), false);
                in.insert(ToolParts.make(ToolParts.HANDLE, "Steel"), false);
                int before = forge.steps;
                forge.work(w.getTotalWorldTime() + 1);
                check(forge.steps - before == 2, "the two waiting heads go in one run");
                phase = 1;
                t0 = t;
                return;
            }
            if (phase == 1) {
                if (forge.running() && t - t0 < 300) return;
                check(
                    count(out, new ItemStack(ForgedTools.TOOLS[0])) == 2
                        && count(out, new ItemStack(ForgedTools.TOOLS[1])) == 1,
                    "a pickaxe and an axe more");
                // repair: a worn tool and steel plates
                for (int i = 0; i < in.getSizeInventory(); i++) in.setInventorySlotContents(i, null);
                in.insert(ItemForgePattern.of(ItemForgePattern.REPAIR), false);
                ItemStack worn = ForgedTools.make(0, "Steel", "Steel", "Steel");
                ForgedTools.use(worn, ForgedTools.maxUses(worn) - 1, null);
                in.insert(worn, false);
                in.insert(ForgeTests.first("plateSteel"), false);
                in.insert(ForgeTests.first("plateSteel"), false);
                forge.work(w.getTotalWorldTime() + 2);
                check(forge.running(), "repairing with plates");
                phase = 2;
                t0 = t;
                return;
            }
            if (phase == 2) {
                if (forge.running() && t - t0 < 300) return;
                boolean repaired = false;
                for (int i = 0; i < out.getSizeInventory(); i++) {
                    ItemStack s = out.getStackInSlot(i);
                    if (ForgedTools.isTool(s) && ForgedTools.damage(s) > 0
                        && ForgedTools.damage(s) < ForgedTools.maxUses(s) - 1) repaired = true;
                }
                check(repaired, "a tool came out mended");
                // a fold without a lens hatch
                for (int i = 0; i < in.getSizeInventory(); i++) in.setInventorySlotContents(i, null);
                in.insert(ItemForgePattern.of(ItemForgePattern.FOLD), false);
                in.insert(ToolParts.make(ToolParts.PLATING_CHEST, "Steel"), false);
                forge.work(w.getTotalWorldTime() + 3);
                check(
                    "valiermagic.forge.grand.why.lens".equals(forge.waiting),
                    "a fold waits for a Starlight Lens Hatch");
                done();
            }
        }

        @Override
        public void cleanup() {
            if (w != null) {
                TestArea.killEntities(w, x0 - 8, y - 2, z0 - 8, x0 + 8, y + 8, z0 + 8);
                TestArea.clear(w, x0 - 6, y, z0 - 6, x0 + 6, y + 6, z0 + 6);
            }
        }
    }

    /** 16 steel heads, rings and rods into a bus. */
    static void fill(AthanorHatches.Bus in) {
        ItemStack heads = ToolParts.make(0, "Steel"), rings = ForgeTests.first("ringSteel"),
            rods = ForgeTests.first("stickSteel");
        heads.stackSize = 16;
        in.insert(heads, false);
        if (rings != null) {
            rings.stackSize = 16;
            in.insert(rings, false);
        }
        if (rods != null) {
            rods.stackSize = 16;
            in.insert(rods, false);
        }
    }

    static final class Perf extends SelfTestStep {

        @Override
        public void begin() {
            WorldServer w = TestArea.overworld();
            int x0 = (CX << 4) + 8, z0 = (CZ << 4) + 8, y = 20;
            TestArea.keepLoaded(w, CX - 1, CZ - 1, CX + 1, CZ + 1);
            // 64 players in full sets with traits (Dense and Heatproof plates, Sanctified and Lustrous fittings)
            FakePlayer[] ps = new FakePlayer[64];
            for (int i = 0; i < ps.length; i++) {
                ps[i] = FakePlayerFactory.get(
                    w,
                    new GameProfile(
                        UUID.fromString(String.format("00000000-0000-4000-8000-0000000f%04d", i)),
                        "[ForgePerf" + i + "]"));
                for (int t = 0; t < 4; t++) ps[i].inventory.armorInventory[3 - t] = ForgedGear.armour(
                    ToolParts.make(ToolParts.PLATING_HELMET + t, "Tungsten"),
                    ItemLining.of(ItemLining.WOOL),
                    ToolParts.make(ToolParts.FITTINGS, "Silver"));
            }
            check(
                ps[0].inventory.armorInventory[2] != null
                    && !ForgedGear.stats(ps[0].inventory.armorInventory[2]).actives.isEmpty(),
                "64 players wear tungsten sets with traits");
            for (int tick = 0; tick < 400; tick++) for (FakePlayer p : ps) { // warm, as a running server is
                p.ticksExisted = tick;
                ForgeEvents.INSTANCE.playerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
            }
            long ns = 0;
            for (int tick = 0; tick < 20; tick++) for (FakePlayer p : ps) {
                p.ticksExisted = tick;
                TickEvent.PlayerTickEvent e = new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p);
                long a = System.nanoTime();
                ForgeEvents.INSTANCE.playerTick(e);
                ns += System.nanoTime() - a;
            }
            double ms = ns / 20.0 / 1e6;
            log("64 players' trait-and-mark checks: " + String.format("%.4f", ms) + " ms a tick");
            check(
                ms < 0.05,
                "64 players in full trait sets cost under 0.05 ms a tick (" + String.format("%.4f", ms) + ")");
            for (FakePlayer p : ps) for (int t = 0; t < 4; t++) p.inventory.armorInventory[t] = null;
            // one forge at 16 parallels, its run timed; 16 such forges each run once every forgeTicks
            TestArea.clear(w, x0 - 6, y, z0 - 6, x0 + 6, y + 6, z0 + 6);
            TileGrandForge f = build(w, x0, y, z0, 4);
            check(f.parallels() == 16, "a UEV core: 16 at once");
            AthanorHatches.Bus in = hatch(w, f, AthanorHatches.Bus.class, false);
            AthanorHatches.EmberHatch ember = hatch(w, f, AthanorHatches.EmberHatch.class, false);
            ember.addEmber(ember.getEmberCapacity(), false);
            in.insert(ItemForgePattern.of(ItemForgePattern.ASSEMBLE), false);
            for (int warm = 0; warm < 40; warm++) { // runs untimed first: a server in play is warm
                fill(in);
                f.work(w.getTotalWorldTime() + warm);
                f.finishNow();
            }
            fill(in);
            long a = System.nanoTime();
            f.work(w.getTotalWorldTime());
            double run = (System.nanoTime() - a) / 1e6;
            double perTick = 16 * run / Math.max(1, ForgeConfig.forgeTicks);
            log(
                "a 16-parallel run: " + String.format("%.3f", run)
                    + " ms; 16 forges: "
                    + String.format("%.4f", perTick)
                    + " ms a tick");
            check(f.steps == 41 * 16, "16 tools started in each run (" + f.steps + " in 41)");
            check(
                perTick < 0.1,
                "16 forges at 16 parallels cost under 0.1 ms a tick (" + String.format("%.4f", perTick) + ")");
            TestArea.killEntities(w, x0 - 8, y - 2, z0 - 8, x0 + 8, y + 8, z0 + 8);
            TestArea.clear(w, x0 - 6, y, z0 - 6, x0 + 6, y + 6, z0 + 6);
            TestArea.fill(w, x0 - 6, y - 1, z0 - 6, x0 + 6, y - 1, z0 + 6, Blocks.air, 0);
            done();
        }
    }
}
