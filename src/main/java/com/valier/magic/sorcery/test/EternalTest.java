package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;
import static com.valier.magic.sorcery.test.SelfTest.log;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Research;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.material.MagicMaterial;
import com.valier.magic.material.MagicMaterials;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.altar.EternalCraft;
import com.valier.magic.sorcery.altar.TileCelestialAltar;

/**
 * {@code vmagic selftest sorcery.eternal}: the Eternal step (UV) on the Celestial Crafting Altar. A forged pickaxe at
 * Reinforced III, ringed by four UV circuits, two UV Field Generators and two Eventide plates, becomes Eternal: it
 * draws 32,000 starlight and 16,000 ember over a minute, a little each tick, pausing without either and keeping its
 * progress. A tool at Reinforced II doesn't start; the Eternal tool is mended, never wears, and keeps it through a
 * head swap; the codex has Eternal Tools after the Ember art's reinforcement.
 */
final class EternalTest {

    private EternalTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 130, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        long time = w.getWorldTime();
        List<int[]> placed = new ArrayList<>();
        try {
            Research r = Codex.get("sorcery.eternal_tools");
            check(
                r != null && r.requires()
                    .contains("confluence.part_reinforcing")
                    && r.requires()
                        .contains("basics.uv"),
                "the codex has Eternal Tools, after the Ember art's reinforcement, at UV");

            ItemStack pick = ForgedTools.make(0, "Steel", "Steel", "Steel");
            ItemStack r2 = pick;
            for (int lvl = 1; r2 != null && lvl <= 2; lvl++) r2 = ForgedTools.withReinforcement(r2, lvl);
            ItemStack r3 = r2 == null ? null : ForgedTools.withReinforcement(r2, 3);
            check(
                r3 != null && ForgedTools.reinforcement(r3) == ForgedTools.MAX_REINFORCED,
                "a Steel pickaxe woven to Reinforced III");
            if (r3 == null) return;
            ForgedTools.use(r3, 40, null); // worn a little, to see it mended
            int worn = ForgedTools.damage(r3);

            ItemStack[] grid = EternalCraft.lay(r3);
            check(
                grid != null,
                "the Eternal grid can be laid (UV circuits, Field Generators, " + EternalCraft.plate() + ")");
            if (grid == null) return;
            check(EternalCraft.matches(grid), "the pattern matches around the Reinforced III tool");
            ItemStack[] notYet = EternalCraft.lay(r2);
            check(!EternalCraft.matches(notYet), "a tool at Reinforced II doesn't fit");

            // the altar with its pillars, by day (so the sky adds nothing and the costs show plainly)
            for (int yy = y; yy < 256; yy++) w.setBlockToAir(x, yy, z);
            w.setBlock(x, y, z, SorceryBlocks.celestialAltar);
            placed.add(new int[] { x, y, z });
            ItemStack star = MagicMaterials.get(MagicMaterial.STARMETAL, gregtech.api.enums.OrePrefixes.block, 1);
            if (star == null) {
                check(false, "there is a block of Starmetal for the pillars");
                return;
            }
            Block starBlock = Block.getBlockFromItem(star.getItem());
            int pillar = SorceryBlocks.marble.meta("pillar");
            for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4) {
                w.setBlock(x + dx, y, z + dz, SorceryBlocks.marble, pillar, 3);
                w.setBlock(x + dx, y + 1, z + dz, SorceryBlocks.marble, pillar, 3);
                w.setBlock(x + dx, y + 2, z + dz, starBlock, star.getItemDamage(), 3);
                for (int dy = 0; dy < 3; dy++) placed.add(new int[] { x + dx, y + dy, z + dz });
            }
            w.setWorldTime((time / 24000L) * 24000L + 6000);
            TileCelestialAltar a = (TileCelestialAltar) w.getTileEntity(x, y, z);
            check(a.checkPillars(), "the altar stands in its pillars");
            for (int i = 0; i < 9; i++) a.setInventorySlotContents(i, grid[i]);

            // no ember: it waits, no progress
            a.starlight = TileCelestialAltar.BUFFER;
            for (int i = 0; i < 10; i++) a.updateEntity();
            check(
                a.eternal && "ember".equals(a.eternalWaiting) && a.progress == 0,
                "without ember it waits (" + a.eternalWaiting + "), no progress");

            // ember and starlight: it works, pauses when the starlight runs out, and goes on when fed
            a.addEmber(EternalCraft.EMBER, false);
            double fed = TileCelestialAltar.BUFFER, emberIn = EternalCraft.EMBER;
            int ticks = 0, pauses = 0;
            while (a.getStackInSlot(TileCelestialAltar.OUTPUT) == null && ticks < 3 * EternalCraft.TICKS) {
                a.updateEntity();
                ticks++;
                if ("starlight".equals(a.eternalWaiting)) {
                    pauses++;
                    int at = a.progress;
                    a.updateEntity();
                    ticks++;
                    if (a.progress != at) break; // it must not move on without starlight
                    fed += TileCelestialAltar.BUFFER - a.starlight;
                    a.starlight = TileCelestialAltar.BUFFER; // a collector tops it up
                }
            }
            ItemStack out = a.getStackInSlot(TileCelestialAltar.OUTPUT);
            double usedStar = fed - a.starlight, usedEmber = emberIn - a.ember.getEmber();
            check(
                out != null && ForgedTools.isUnbreakable(out),
                "a minute of work later the pickaxe is Eternal (" + ticks + " ticks)");
            check(
                pauses >= 1,
                "it paused when the altar's 16,000 ran out, and went on when topped up (" + pauses + " pause(s))");
            check(
                Math.abs(usedStar - EternalCraft.STARLIGHT) < 1 && Math.abs(usedEmber - EternalCraft.EMBER) < 1,
                "it drew 32,000 starlight and 16,000 ember (" + Math.round(usedStar)
                    + ", "
                    + Math.round(usedEmber)
                    + ")");
            boolean emptied = a.getStackInSlot(EternalCraft.TOOL) == null;
            for (int i : EternalCraft.CIRCUITS)
                emptied &= a.getStackInSlot(i) == null || a.getStackInSlot(i).stackSize == grid[i].stackSize - 1;
            check(emptied, "the tool left the grid and one of each ring item was used");
            if (out == null) return;
            check(
                ForgedTools.damage(out) == 0 && worn > 0 && !ForgedTools.isBroken(out),
                "it came out mended (wear " + worn + " -> 0)");
            ForgedTools.use(out, 500, null);
            check(ForgedTools.damage(out) == 0, "an Eternal tool doesn't wear");
            ItemStack head = com.valier.magic.embers.forged.ToolParts
                .make(com.valier.magic.embers.forged.ToolParts.HEAD_PICKAXE, "Titanium");
            ItemStack swapped = out.copy();
            ItemStack oldHead = ForgedTools.swap(swapped, head); // in place; gives back the old head
            check(
                oldHead != null && ForgedTools.isUnbreakable(swapped),
                "it stays Eternal through a head swap (the whole tool is)");
            check(
                ForgedTools.withEternal(out) == null,
                "an Eternal tool can't be made Eternal again (the altar won't start on it)");
            log("eternal checks done");
        } finally {
            for (int[] b : placed) w.setBlockToAir(b[0], b[1], b[2]);
            w.setWorldTime(time);
        }
    }
}
