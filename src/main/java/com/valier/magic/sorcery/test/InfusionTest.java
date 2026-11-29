package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;

import com.mojang.authlib.GameProfile;
import com.valier.magic.codex.Codex;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolStats;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.socket.SocketEffect;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.fluid.SorceryFluids;
import com.valier.magic.sorcery.machine.TileAttunementAltar;
import com.valier.magic.sorcery.machine.TileCrystalPool;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Discovery;
import com.valier.magic.sorcery.sky.SkyFields;
import com.valier.magic.sorcery.socket.SorceryTraits;
import com.valier.magic.sorcery.socket.StarlitCrystalEffect;

/**
 * {@code vmagic selftest sorcery.infusion}: the Starlight art's traits on the Ember art's forged tools.
 * <ul>
 * <li>Sorcery's starlit replaces the Ember art's fallback; its strength follows Sorcery's sky: nothing by day, the
 * night sky's under the open sky, a full sky under a Ward even underground, doubled near a Throne.</li>
 * <li>The Attunement Altar attunes a forged head to a constellation in tonight's sky (trait {@code sorcery.gem.<name>}
 * at the altar's level, the gem's effect), turns a GT rod into an attuned handle, and refuses a head with no room; the
 * Astral Nexus attunes at its higher level.</li>
 * <li>The Crystal Growth Pool soaks starlit into a part, a level per 250 mB, up to its cap, then lets it out.</li>
 * <li>An assembled tool carries the traits, and its starlit mines faster at night than by day.</li>
 * </ul>
 */
final class InfusionTest {

    private InfusionTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 126, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 2, cz - 1, cx + 2, cz + 1);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        long time = w.getWorldTime();
        long base = (time / 24000L) * 24000L;
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-00000000a780"), "vsorcery_infuser"));
        AttunementTest.clear(p);
        List<int[]> placed = new ArrayList<>();
        SkyFields.Field ward = null;
        try {
            // ---- starlit: Sorcery's own, on Sorcery's sky
            SocketEffect starlit = ToolTraits.effect(SorceryTraits.STARLIT);
            check(
                starlit != null && !ToolTraits.isFallback(SorceryTraits.STARLIT)
                    && starlit.getClass()
                        .getName()
                        .startsWith("com.valier.magic.sorcery."),
                "sorcery.starlit is the Starlight art's own, not the Ember art's fallback");

            SkyTest.clearWeather(w);
            for (int yy = y; yy < 256; yy++) w.setBlockToAir(x, yy, z);
            p.setPosition(x + 0.5, y + 1, z + 0.5);
            w.setWorldTime(base + 6000);
            double day = StarlitCrystalEffect.strength(p);
            w.setWorldTime(base + 18000);
            double night = StarlitCrystalEffect.strength(p);
            check(day == 0 && night > 0, "starlit strength: nothing by day, " + fmt(night) + " at midnight");
            w.setBlock(x, y + 3, z, Blocks.stone);
            placed.add(new int[] { x, y + 3, z });
            double roofed = StarlitCrystalEffect.strength(p);
            final int wx = x, wy = y, wz = z;
            ward = new SkyFields.Field() {

                @Override
                public boolean covers(World ww, int xx, int yy, int zz) {
                    return ww == w && Math.abs(xx - wx) <= 4 && Math.abs(yy - wy) <= 4 && Math.abs(zz - wz) <= 4;
                }

                @Override
                public boolean throne() {
                    return false;
                }
            };
            SkyFields.add(ward);
            double warded = StarlitCrystalEffect.strength(p);
            SkyFields.remove(ward);
            ward = null;
            check(
                roofed == 0 && warded == SkyFields.FULL,
                "under a roof nothing; under a Firmament Ward a full sky (" + fmt(warded) + ")");
            w.setBlockToAir(x, y + 3, z);

            // ---- the Attunement Altar attunes a forged head
            Constellation c = Discovery.tonight(w)
                .get(0);
            Codex.force(p, "sorcery.attunement");
            Codex.force(p, "sorcery.looking_glass");
            Discovery.discover(p, c);
            w.playerEntities.add(p);
            w.setBlock(x, y, z, SorceryBlocks.attunementAltar);
            placed.add(new int[] { x, y, z });
            TileAttunementAltar a = (TileAttunementAltar) w.getTileEntity(x, y, z);
            ItemStack head = ToolParts.make(ToolParts.HEAD_PICKAXE, "Steel");
            check(TileAttunementAltar.attunable(head), "a forged head goes on the altar");
            a.setInventorySlotContents(TileAttunementAltar.INPUT, head);
            a.setAttuner(p);
            a.addEmber(8000, false);
            a.starlight.addStarlight(4000, false);
            ItemStack out = runAltar(a, w);
            String id = SorceryTraits.attunedId(c);
            check(
                out != null && ToolParts.isPartItem(out)
                    && ToolTraits.level(out, id) == SorceryTraits.ALTAR_LEVEL
                    && a.getStackInSlot(TileAttunementAltar.INPUT) == null,
                "a minute of night later the head is attuned to " + c.name
                    + " ("
                    + id
                    + ", level "
                    + (out == null ? 0 : ToolTraits.level(out, id))
                    + ")");
            check(
                ToolTraits.effect(id) != null
                    && ToolTraits.effect(id) == com.valier.magic.socket.SocketTypes.get(id).effect,
                "the attuned trait acts as " + c.name + "'s gem");
            com.valier.magic.codex.Research r = Codex.get("sorcery.part_attunement");
            check(
                r != null && r.requires()
                    .contains("confluence.material_traits") && Codex.get("sorcery.starlit_infusion") != null,
                "the codex has Attuned Parts (after the Confluence's material traits) and Starlit Infusion");
            a.setInventorySlotContents(TileAttunementAltar.OUTPUT, null);

            // a head with no room waits; a GT rod becomes an attuned handle
            ItemStack etched = ToolTraits.with(ToolParts.make(ToolParts.HEAD_AXE, "Steel"), "embers.kindling", 1);
            a.setInventorySlotContents(TileAttunementAltar.INPUT, etched);
            a.work(w.getTotalWorldTime());
            check(
                "part_full".equals(a.waiting) && a.progress == 0,
                "a head that already holds a trait has no room: it waits (" + a.waiting + ")");
            a.setInventorySlotContents(TileAttunementAltar.INPUT, null);
            ItemStack rod = gregtech.api.util.GTOreDictUnificator
                .get(gregtech.api.enums.OrePrefixes.stick, gregtech.api.enums.Materials.Steel, 2);
            ItemStack handle = null;
            if (rod != null) {
                a.setInventorySlotContents(TileAttunementAltar.INPUT, rod);
                a.addEmber(8000, false);
                a.starlight.addStarlight(4000, false);
                handle = runAltar(a, w);
                ItemStack left = a.getStackInSlot(TileAttunementAltar.INPUT);
                check(
                    handle != null && ToolParts.kind(handle) == ToolParts.HANDLE
                        && ToolParts.isPartItem(handle)
                        && ToolTraits.level(handle, id) == SorceryTraits.ALTAR_LEVEL
                        && left != null
                        && left.stackSize == 1,
                    "a GregTech steel rod becomes an attuned forged handle, one at a time");
                a.setInventorySlotContents(TileAttunementAltar.OUTPUT, null);
                a.setInventorySlotContents(TileAttunementAltar.INPUT, null);
            }

            // the Astral Nexus: its higher level, by day too
            w.setBlock(x + 2, y, z, SorceryBlocks.attunementAltar, 1, 3);
            placed.add(new int[] { x + 2, y, z });
            TileAttunementAltar nexus = (TileAttunementAltar) w.getTileEntity(x + 2, y, z);
            w.setWorldTime(base + 6000);
            nexus.setInventorySlotContents(TileAttunementAltar.INPUT, ToolParts.make(ToolParts.BINDING, "Steel"));
            nexus.setAttuner(p);
            nexus.target = c.index;
            nexus.addEmber(8000, false);
            nexus.starlight.addStarlight(4000, false);
            ItemStack binding = runAltar(nexus, w);
            check(
                binding != null && ToolTraits.level(binding, id) == SorceryTraits.NEXUS_LEVEL,
                "the Astral Nexus attunes a binding by day, at level " + SorceryTraits.NEXUS_LEVEL);
            w.setWorldTime(base + 18000);

            // ---- the Crystal Growth Pool soaks starlit into a part
            w.setBlock(x - 2, y, z, SorceryBlocks.luvMachine, 0, 3);
            placed.add(new int[] { x - 2, y, z });
            TileCrystalPool pool = (TileCrystalPool) w.getTileEntity(x - 2, y, z);
            pool.fill(ForgeDirection.UP, SorceryFluids.stack(16000), true);
            ItemStack sword = ToolParts.make(ToolParts.HEAD_SWORD, "Steel");
            check(
                TileCrystalPool.growable(sword) && pool.canInsertItem(0, sword, 1),
                "a forged head goes into the pool");
            pool.setInventorySlotContents(0, sword);
            int fluid0 = pool.tank.getFluidAmount();
            pool.grow();
            check(
                SorceryTraits.starlit(pool.crystal()) == 1 && fluid0 - pool.tank.getFluidAmount() == 250,
                "one growth step: starlit level 1 for 250 mB");
            check(!pool.canExtractItem(0, pool.crystal(), 0), "it stays in until it has soaked all it can");
            for (int i = 0; i < 10; i++) pool.grow();
            ItemStack soaked = pool.crystal();
            check(
                SorceryTraits.starlit(soaked) == SorceryTraits.POOL_MAX
                    && fluid0 - pool.tank.getFluidAmount() == 250 * SorceryTraits.POOL_MAX
                    && TileCrystalPool.fullyGrown(soaked)
                    && pool.canExtractItem(0, soaked, 0),
                "it stops at starlit " + SorceryTraits.POOL_MAX
                    + " ("
                    + (fluid0 - pool.tank.getFluidAmount())
                    + " mB) and lets the part out below");
            check(
                !TileCrystalPool.growable(out) || TileCrystalPool.fullyGrown(out),
                "an attuned head has no room to soak starlit");

            // ---- an assembled tool carries the traits
            ItemStack tool = ForgedTools
                .assemble(out, binding, handle != null ? handle : ToolParts.make(ToolParts.HANDLE, "Steel"));
            ToolStats st = tool == null ? null : ForgedTools.stats(tool);
            check(
                st != null && st.traits.containsKey(id),
                "a pickaxe from the attuned head and binding carries " + id
                    + " (power "
                    + (st == null || !st.traits.containsKey(id) ? "-" : fmt(st.traits.get(id)))
                    + ")");
            ItemStack blade = ForgedTools.assemble(
                soaked,
                ToolParts.make(ToolParts.BINDING, "Steel"),
                ToolParts.make(ToolParts.HANDLE, "Steel"));
            ToolStats bs = blade == null ? null : ForgedTools.stats(blade);
            Double power = bs == null ? null : bs.traits.get(SorceryTraits.STARLIT);
            check(power != null && power > 0, "a sword from the soaked head is starlit (power " + fmt(power) + ")");
            if (power != null) {
                w.setWorldTime(base + 18000);
                float atNight = starlit.breakSpeed(p, blade, Blocks.stone, 0, 1F, power);
                w.setWorldTime(base + 6000);
                float byDay = starlit.breakSpeed(p, blade, Blocks.stone, 0, 1F, power);
                check(
                    atNight > 1F && byDay == 1F,
                    "starlit mining speed x" + fmt(atNight) + " at midnight, x" + fmt(byDay) + " by day");
            }
        } finally {
            if (ward != null) SkyFields.remove(ward);
            w.playerEntities.remove(p);
            for (int[] b : placed) w.setBlockToAir(b[0], b[1], b[2]);
            w.setWorldTime(time);
            AttunementTest.clear(p);
        }
    }

    /** Works the altar until its output fills (up to 300 steps); its output, or null. */
    private static ItemStack runAltar(TileAttunementAltar a, WorldServer w) {
        for (int i = 0; i < 300 && a.getStackInSlot(TileAttunementAltar.OUTPUT) == null; i++) {
            a.work(w.getTotalWorldTime());
            if (a.ember.getEmber() < 1000) a.addEmber(4000, false);
            if (a.starlight.getStarlight() < 1000) a.starlight.addStarlight(2000, false);
        }
        return a.getStackInSlot(TileAttunementAltar.OUTPUT);
    }

    private static String fmt(Object d) {
        return d == null ? "-" : String.format("%.2f", ((Number) d).doubleValue());
    }
}
