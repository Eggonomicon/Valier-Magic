package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;
import static com.valier.magic.sorcery.test.SelfTest.log;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;

import com.mojang.authlib.GameProfile;
import com.valier.magic.codex.Codex;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.fluid.SorceryFluids;
import com.valier.magic.sorcery.item.ItemRockCrystal;
import com.valier.magic.sorcery.machine.BlockEndgameMachine;
import com.valier.magic.sorcery.machine.TileAstralNexus;
import com.valier.magic.sorcery.machine.TileAttunementAltar;
import com.valier.magic.sorcery.machine.TileCelestialEngine;
import com.valier.magic.sorcery.machine.TileSkyField;
import com.valier.magic.sorcery.perk.PlayerAttunement;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.sorcery.sky.Discovery;
import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;
import com.valier.magic.sorcery.socket.SorcerySockets;

/**
 * {@code vmagic selftest sorcery.endgame}: UIV to UXV (the last tier). The Astral Nexus attunes by day under a roof to
 * a constellation
 * not in tonight's sky, four times as fast. The Celestial Engine takes only liquid starlight and rests with nothing to
 * power. A warm Firmament Ward makes a roofed gatherer drink a full sky by day; cold, nothing. A warm Throne of Stars
 * doubles gathering in reach and gives a nearby player all five great perks at level 10; a second Throne in the world
 * won't stay.
 */
final class EndgameTest {

    private EndgameTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 122, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 3, cz - 3, cx + 3, cz + 3);
        int x = (cx << 4) + 8, y = 150, z = (cz << 4) + 8;
        long time = w.getWorldTime(), base = (time / 24000L) * 24000L;
        List<int[]> placed = new ArrayList<>();
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-00000000e2d0"), "vsorcery_sovereign"));
        p.getEntityData()
            .removeTag(EntityPlayer.PERSISTED_NBT_TAG);
        try {
            w.setWorldTime(base + 6000); // noon
            // The Astral Nexus, under a roof, by day.
            put(w, x, y + 2, z, Blocks.stone, 0, placed);
            put(w, x, y, z, SorceryBlocks.attunementAltar, 1, placed);
            TileAttunementAltar nexus = (TileAttunementAltar) w.getTileEntity(x, y, z);
            check(nexus instanceof TileAstralNexus, "meta 1 of the Attunement Altar is the Astral Nexus");
            Codex.force(p, "sorcery.looking_glass");
            Constellation away = null;
            for (Constellation c : Constellations.ALL) if (!Discovery.tonight(w)
                .contains(c)) away = c;
            if (away == null) away = Constellations.ALL.get(15);
            Discovery.discover(p, away);
            w.playerEntities.add(p);
            nexus.setInventorySlotContents(
                TileAttunementAltar.INPUT,
                ItemRockCrystal.withProps(SorcerySockets.crystal(4), new ItemRockCrystal.Props(500, 90, 40)));
            nexus.setAttuner(p);
            nexus.target = away.index;
            nexus.addEmber(8000, false);
            int calls = 0;
            while (nexus.getStackInSlot(TileAttunementAltar.OUTPUT) == null && calls < 200) {
                nexus.starlight.setStarlight(4000);
                nexus.work(w.getTotalWorldTime());
                calls++;
            }
            check(
                nexus.getStackInSlot(TileAttunementAltar.OUTPUT) != null
                    && nexus.getStackInSlot(TileAttunementAltar.OUTPUT)
                        .getItem() == SorceryItems.gems[away.index]
                    && nexus.getStackInSlot(TileAttunementAltar.OUTPUT)
                        .getItemDamage() == 4
                    && calls == TileAttunementAltar.TICKS / TileAttunementAltar.STEP / 4,
                "by day under a roof it attunes an EV crystal to " + away.name
                    + " (not in tonight's sky), four times as fast ("
                    + calls
                    + " seconds)");
            for (int i = 0; i < 2; i++) nexus.setInventorySlotContents(i, null);

            // The Celestial Engine.
            put(w, x + 3, y, z, SorceryBlocks.endgame, BlockEndgameMachine.ENGINE, placed);
            TileCelestialEngine engine = (TileCelestialEngine) w.getTileEntity(x + 3, y, z);
            check(
                engine.fill(
                    ForgeDirection.UP,
                    new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, 1000),
                    true) == 0 && engine.fill(ForgeDirection.UP, SorceryFluids.stack(10000), true) == 10000,
                "the Celestial Engine takes liquid starlight, not water");
            engine.work(w.getTotalWorldTime());
            check(
                engine.tank.getFluidAmount() == 10000 && engine.euOut == 0,
                "with nothing to power beside it, it burns nothing");
            check(
                com.valier.magic.sorcery.machine.TileCelestialEngine.VOLTS == gregtech.api.enums.GTValues.V[12],
                "it sends UMV (" + com.valier.magic.sorcery.machine.TileCelestialEngine.VOLTS
                    + " V, GregTech's V[12] "
                    + gregtech.api.enums.GTValues.V[12]
                    + ")");

            // The Firmament Ward: a roofed table at noon.
            put(w, x - 3, y + 2, z, Blocks.stone, 0, placed);
            put(w, x - 3, y, z, SorceryBlocks.luminousTable, 0, placed);
            double before = Gathering.rate(w, SkyEvents.seed(w), x - 3, y, z, 1);
            put(w, x - 6, y, z, SorceryBlocks.endgame, BlockEndgameMachine.WARD, placed);
            TileSkyField ward = (TileSkyField) w.getTileEntity(x - 6, y, z);
            ward.work(w.getTotalWorldTime());
            check(
                !ward.active && Gathering.rate(w, SkyEvents.seed(w), x - 3, y, z, 1) == before,
                "a cold Ward does nothing");
            ward.addEmber(1000, false);
            ward.work(w.getTotalWorldTime());
            double warded = Gathering.rate(w, SkyEvents.seed(w), x - 3, y, z, 1);
            check(
                before == 0 && ward.active && warded >= 1.0,
                String.format("a warm Ward: the roofed table at noon drinks a full sky (%.2f a tick)", warded));
            ward.ember.setEmber(0);
            ward.work(w.getTotalWorldTime());

            // The Throne of Stars.
            w.setWorldTime(base + 18000);
            for (int yy = y; yy < 256; yy++) w.setBlockToAir(x + 6, yy, z + 6);
            double open = Gathering.rate(w, SkyEvents.seed(w), x + 6, y, z + 6, 1);
            put(w, x + 10, y, z + 10, SorceryBlocks.endgame, BlockEndgameMachine.THRONE, placed);
            SorceryBlocks.endgame.onBlockPlacedBy(w, x + 10, y, z + 10, p, null);
            TileSkyField throne = (TileSkyField) w.getTileEntity(x + 10, y, z + 10);
            throne.addEmber(1000, false);
            throne.work(w.getTotalWorldTime());
            double doubled = Gathering.rate(w, SkyEvents.seed(w), x + 6, y, z + 6, 1);
            check(
                open > 0 && Math.abs(doubled - 2 * open) < 1e-9,
                String.format("a warm Throne doubles gathering in reach (%.3f -> %.3f)", open, doubled));
            p.setPosition(x + 8.5, y, z + 8.5);
            check(
                PlayerAttunement.level(p) == PlayerAttunement.MAX_LEVEL,
                "a player near it carries the great perks at level 10");
            ThroneTeams.run(w, x, y, z, p, placed);
            throne.ember.setEmber(0);
            throne.work(w.getTotalWorldTime());
            log("endgame checks done");
        } finally {
            w.playerEntities.remove(p);
            for (int i = placed.size() - 1; i >= 0; i--)
                w.setBlockToAir(placed.get(i)[0], placed.get(i)[1], placed.get(i)[2]);
            for (Object o : w.getEntitiesWithinAABB(
                net.minecraft.entity.item.EntityItem.class,
                net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 14, y - 2, z - 14, x + 14, y + 4, z + 14)))
                ((net.minecraft.entity.item.EntityItem) o).setDead();
            w.setWorldTime(time);
            p.getEntityData()
                .removeTag(EntityPlayer.PERSISTED_NBT_TAG);
        }
    }

    static void put(WorldServer w, int x, int y, int z, net.minecraft.block.Block b, int meta, List<int[]> placed) {
        w.setBlock(x, y, z, b, meta, 3);
        placed.add(new int[] { x, y, z });
    }
}
