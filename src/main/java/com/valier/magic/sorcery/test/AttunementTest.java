package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;
import static com.valier.magic.sorcery.test.SelfTest.log;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.codex.Codex;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.item.ItemRockCrystal;
import com.valier.magic.sorcery.machine.TileAttunementAltar;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.sorcery.sky.Discovery;
import com.valier.magic.sorcery.socket.ItemConstellationGem;
import com.valier.magic.sorcery.socket.SorcerySockets;

/**
 * {@code vmagic selftest sorcery.attunement}: the Attunement Altar under the open night sky. Cold (no ember) it does
 * nothing; fed ember and starlight it attunes a Resonant crystal to a constellation in tonight's sky that its attuner
 * knows, in a minute, using 4,000 ember, and makes that constellation's gem keeping the crystal's size, purity and cut
 * (and the research Constellation Gems lights for the attuner). It waits by day, for a constellation not in tonight's
 * sky, or for an attuner who knows none; without ember an attunement slips back. Pipes may only put crystals in from
 * the top and sides and take gems from below. All 16 gems are GEM socketables. 64 working altars cost little.
 */
final class AttunementTest {

    private AttunementTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 86, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 3, cz - 1, cx + 3, cz + 1);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        long time = w.getWorldTime();
        long base = (time / 24000L) * 24000L;
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-00000000a77e"), "vsorcery_attuner"));
        FakePlayer q = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-00000000a77f"), "vsorcery_novice"));
        clear(p);
        clear(q);
        List<int[]> placed = new ArrayList<>();
        try {
            int gems = 0;
            for (Constellation c : Constellations.ALL) {
                SocketType t = SocketTypes.get(ItemConstellationGem.socketId(c));
                if (t != null && t.kind == SocketKind.GEM && t.item == SorceryItems.gems[c.index]) gems++;
            }
            check(gems == 16, "all 16 constellation gems are GEM socketables (" + gems + ")");

            SkyTest.clearWeather(w);
            w.setWorldTime(base + 18000);
            Constellation c = Discovery.tonight(w)
                .get(0);
            Codex.force(p, "sorcery.attunement");
            Codex.force(p, "sorcery.looking_glass");
            Discovery.discover(p, c);
            w.playerEntities.add(p); // the altar finds its attuner among the world's players
            for (int yy = y; yy < 256; yy++) w.setBlockToAir(x, yy, z);
            w.setBlock(x, y, z, SorceryBlocks.attunementAltar);
            placed.add(new int[] { x, y, z });
            TileAttunementAltar a = (TileAttunementAltar) w.getTileEntity(x, y, z);
            ItemStack crystal = ItemRockCrystal
                .withProps(SorcerySockets.crystal(3), new ItemRockCrystal.Props(320, 70, 18));
            a.setInventorySlotContents(TileAttunementAltar.INPUT, crystal);
            a.setAttuner(p);
            a.work(w.getTotalWorldTime());
            check(
                "ember".equals(a.waiting) && a.progress == 0,
                "cold, without ember, it does nothing (" + a.waiting + ")");
            check(a.constellation() == c, "it turns to " + c.name + ", in tonight's sky and known to its attuner");

            a.addEmber(8000, false);
            a.starlight.addStarlight(4000, false);
            int calls = 0;
            while (a.getStackInSlot(TileAttunementAltar.OUTPUT) == null && calls < 200) {
                a.work(w.getTotalWorldTime());
                calls++;
            }
            ItemStack gem = a.getStackInSlot(TileAttunementAltar.OUTPUT);
            ItemRockCrystal.Props props = ItemRockCrystal.get(gem);
            check(
                gem != null && gem.getItem() == SorceryItems.gems[c.index] && gem.getItemDamage() == 3,
                "a minute of night later: an HV " + c.name + " gem (" + calls + " seconds)");
            check(
                props != null && props.size == 320 && props.purity == 70 && props.cut == 18,
                "it keeps the crystal's size, purity and cut");
            check(
                Math.abs(8000 - a.ember.getEmber() - TileAttunementAltar.EMBER_COST) < 1,
                "it used 4,000 ember (" + (int) (8000 - a.ember.getEmber()) + ")");
            check(a.getStackInSlot(TileAttunementAltar.INPUT) == null, "the crystal was used");
            check(Codex.knows(p, "sorcery.constellation_gems"), "the attuner learned the research Constellation Gems");
            SocketType t = SocketTypes.of(gem);
            check(t != null && t.id.equals("sorcery.gem." + c.name), "the gem is the socketable sorcery.gem." + c.name);

            // 1.3: a piece of Confluence gear (here a forged tool) takes a lattice's aspect, at the lattice's age
            a.setInventorySlotContents(TileAttunementAltar.OUTPUT, null);
            ItemStack tool = com.valier.magic.embers.forged.ForgedTools.make(0, "Steel", "Steel", "Steel");
            check(
                tool != null && com.valier.magic.confluence.gear.ConfluenceGear.isGear(tool),
                "a forged steel tool counts as Confluence gear");
            a.setInventorySlotContents(TileAttunementAltar.INPUT, tool);
            a.work(w.getTotalWorldTime());
            check("lattice".equals(a.waiting), "gear waits for an Attunement Lattice (" + a.waiting + ")");
            com.valier.magic.confluence.alchemy.Aspect ca = com.valier.magic.confluence.alchemy.Aspect.byId(c.name);
            a.setInventorySlotContents(
                TileAttunementAltar.LATTICE,
                com.valier.magic.sorcery.athanor.SorceryAthanor.lattice(3, ca));
            a.addEmber(8000, false);
            a.starlight.addStarlight(4000, false);
            calls = 0;
            while (a.getStackInSlot(TileAttunementAltar.OUTPUT) == null && calls < 200) {
                a.work(w.getTotalWorldTime());
                calls++;
            }
            ItemStack attuned = a.getStackInSlot(TileAttunementAltar.OUTPUT);
            check(
                attuned != null && com.valier.magic.confluence.gear.ConfluenceGear.attunement(attuned) == ca
                    && com.valier.magic.confluence.gear.ConfluenceGear.attunementLevel(attuned) == 3
                    && a.getStackInSlot(TileAttunementAltar.LATTICE) == null,
                "the forged tool is attuned to " + c.name + " at level 3, and the lattice was used");
            a.setInventorySlotContents(TileAttunementAltar.OUTPUT, null);

            // Pipes.
            check(
                a.canInsertItem(0, SorcerySockets.crystal(3), 1) && !a.canInsertItem(0, SorcerySockets.crystal(3), 0)
                    && !a.canInsertItem(0, SorcerySockets.crystal(2), 1)
                    && a.canExtractItem(1, gem, 0)
                    && !a.canExtractItem(1, gem, 2),
                "pipes put Resonant crystals in from the top and sides, take gems from below, nothing else");
            a.setInventorySlotContents(TileAttunementAltar.OUTPUT, null);

            // Waiting: by day, not tonight, unknown, and slipping back when cold.
            a.setInventorySlotContents(TileAttunementAltar.INPUT, SorcerySockets.crystal(3));
            w.setWorldTime(base + 6000);
            a.work(w.getTotalWorldTime());
            check("day".equals(a.waiting), "by day it waits for the night (" + a.waiting + ")");
            w.setWorldTime(base + 18000);
            Constellation away = null;
            for (Constellation k : Constellations.ALL) if (!Discovery.tonight(w)
                .contains(k)) away = k;
            if (away != null) {
                a.target = away.index;
                a.work(w.getTotalWorldTime());
                check(
                    "not_tonight".equals(a.waiting),
                    away.name + " is not in tonight's sky: it waits (" + a.waiting + ")");
                a.target = -1;
            }
            w.playerEntities.add(q);
            a.setAttuner(q);
            a.work(w.getTotalWorldTime());
            check(
                "unknown".equals(a.waiting),
                "an attuner who knows no constellation in the sky gets nothing (" + a.waiting + ")");
            a.setAttuner(p);
            for (int i = 0; i < 10; i++) a.work(w.getTotalWorldTime());
            int warm = a.progress;
            a.ember.setEmber(0);
            for (int i = 0; i < 4; i++) a.work(w.getTotalWorldTime());
            check(
                warm > 0 && a.progress < warm,
                "gone cold, the attunement slips back (" + warm + " -> " + a.progress + ")");
            for (int i = 0; i < 2; i++) a.setInventorySlotContents(i, null);

            // Perf: 64 working altars.
            List<TileAttunementAltar> many = new ArrayList<>();
            for (int i = 0; i < 64; i++) {
                int ax = x - 24 + (i % 16) * 3, az = z + 6 + (i / 16) * 3;
                for (int yy = y; yy < 256; yy++) w.setBlockToAir(ax, yy, az);
                w.setBlock(ax, y, az, SorceryBlocks.attunementAltar);
                placed.add(new int[] { ax, y, az });
                TileAttunementAltar m = (TileAttunementAltar) w.getTileEntity(ax, y, az);
                m.setInventorySlotContents(TileAttunementAltar.INPUT, SorcerySockets.crystal(3));
                m.setAttuner(p);
                m.addEmber(8000, false);
                many.add(m);
            }
            long t0 = System.nanoTime();
            for (int round = 0; round < 20; round++) for (TileAttunementAltar m : many) m.work(w.getTotalWorldTime());
            double perCall = (System.nanoTime() - t0) / 1e6 / (20 * 64);
            // An altar works once a second, so 64 altars cost 64 calls a second: per tick that is 64 / 20 calls.
            double perTick = perCall * 64 / 20;
            log(String.format("64 altars: %.4f ms a call, about %.4f ms a tick", perCall, perTick));
            check(perTick < 0.5, String.format("64 working altars cost %.3f ms a tick (under 0.5)", perTick));
            for (TileAttunementAltar m : many) for (int i = 0; i < 2; i++) m.setInventorySlotContents(i, null);
        } finally {
            w.playerEntities.remove(p);
            w.playerEntities.remove(q);
            for (int[] b : placed) w.setBlockToAir(b[0], b[1], b[2]);
            w.setWorldTime(time);
            clear(p);
            clear(q);
        }
    }

    static void clear(EntityPlayer p) {
        p.getEntityData()
            .removeTag(EntityPlayer.PERSISTED_NBT_TAG);
    }
}
