package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.confluence.ConfluenceRites;
import com.valier.magic.confluence.IRite;
import com.valier.magic.sorcery.automata.StarJobs;
import com.valier.magic.sorcery.confluence.ItemRiteFocus;
import com.valier.magic.sorcery.confluence.SorceryConfluence;
import com.valier.magic.sorcery.confluence.rites.SorceryRites;
import com.valier.magic.sorcery.fallen.FallenStars;
import com.valier.magic.sorcery.fallen.TileFallenStar;

/**
 * {@code sorcery.fallen} (1.5): Fallen Stars land only on open, dry, solid ground and never next to another star; a
 * star burns a bare hand, gives Starfall Cinder to one with Fire Resistance or once quenched, and fades on time; fake
 * players never roll. Timeless Vigil: its focus calls it, it owes three times vanilla's growth, and a growth tick
 * grows.
 */
final class FallenTest {

    private FallenTest() {}

    static int cinder(FakePlayer p) {
        int n = 0;
        for (ItemStack s : p.inventory.mainInventory)
            if (s != null && s.getItem() == FallenStars.cinder) n += s.stackSize;
        return n;
    }

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 146, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 4, cz - 4, cx + 4, cz + 4);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8, R = 52;
        for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) {
            w.setBlock(x + dx, y - 1, z + dz, Blocks.stone, 0, 2);
            for (int yy = y; yy < y + 3; yy++)
                if (!w.isAirBlock(x + dx, yy, z + dz)) w.setBlock(x + dx, yy, z + dz, Blocks.air, 0, 2);
        }
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-000000009ea5"), "vsorcery_fallen"));
        new net.minecraft.network.NetHandlerPlayServer(
            net.minecraft.server.MinecraftServer.getServer(),
            new net.minecraft.network.NetworkManager(false),
            p);
        p.setPosition(x + 0.5, y, z + 0.5);
        ItemStack[] inv = p.inventory.mainInventory.clone();
        try {
            for (int i = 0; i < p.inventory.mainInventory.length; i++) p.inventory.mainInventory[i] = null;
            // where a star may land
            int[] s1 = FallenStars.spot(w, p, x + 20, z);
            check(s1 != null && s1[1] == y, "a star may land on open stone ground");
            w.setBlock(x + 20, y, z + 6, Blocks.water, 0, 2);
            check(FallenStars.spot(w, p, x + 20, z + 6) == null, "...never on water");
            w.setBlock(x + 20, y, z + 6, Blocks.air, 0, 2);
            w.setBlock(x + 24, y + 2, z, Blocks.stone, 0, 2);
            check(
                FallenStars.spot(w, p, x + 24, z) != null && FallenStars.spot(w, p, x + 24, z)[1] == y + 3,
                "...on top of what is there, never inside it");
            w.setBlock(x + 24, y + 2, z, Blocks.air, 0, 2);
            long before = FallenStars.landed;
            FallenStars.land(w, s1[0], s1[1], s1[2]);
            check(
                w.getBlock(s1[0], s1[1], s1[2]) == FallenStars.block && FallenStars.landed == before + 1
                    && w.getTileEntity(s1[0], s1[1], s1[2]) instanceof TileFallenStar t
                    && t.fades == w.getTotalWorldTime() + FallenStars.fadeTicks,
                "a landed star glows, due to fade in ten minutes");
            check(FallenStars.spot(w, p, s1[0] + 3, s1[2]) == null, "no star lands beside another");
            java.util.List<String> tip = new java.util.ArrayList<>();
            com.valier.magic.sorcery.compat.SorceryWaila.lines(
                FallenStars.block,
                0,
                com.valier.magic.sorcery.compat.SorceryWaila.data(w.getTileEntity(s1[0], s1[1], s1[2])),
                tip,
                false);
            check(
                tip.size() == 2 && tip.get(1)
                    .contains("10"),
                "looking at it tells how to take it and when it fades " + tip);

            // taking it
            FallenStars.block.onBlockActivated(w, s1[0], s1[1], s1[2], p, 1, 0.5F, 0.5F, 0.5F);
            check(
                w.getBlock(s1[0], s1[1], s1[2]) == FallenStars.block && cinder(p) == 0 && p.isBurning(),
                "bare-handed it burns, and stays");
            p.extinguish();
            p.addPotionEffect(new PotionEffect(Potion.fireResistance.id, 200, 0));
            FallenStars.block.onBlockActivated(w, s1[0], s1[1], s1[2], p, 1, 0.5F, 0.5F, 0.5F);
            int got = cinder(p);
            check(
                w.isAirBlock(s1[0], s1[1], s1[2]) && got >= 2 && got <= 4,
                "with Fire Resistance it gives 2 to 4 Starfall Cinder (" + got + ")");
            p.removePotionEffect(Potion.fireResistance.id);
            FallenStars.land(w, x - 20, y, z);
            boolean cooled = false;
            for (com.valier.magic.confluence.gear.ConfluenceForces.QuenchTarget q : com.valier.magic.confluence.gear.ConfluenceForces.QUENCH_TARGETS)
                cooled |= q.quench(w, x - 20, y, z);
            check(cooled, "a Quench cast cools a star (through the Quench Force's targets)");
            FallenStars.block.onBlockActivated(w, x - 20, y, z, p, 1, 0.5F, 0.5F, 0.5F);
            check(w.isAirBlock(x - 20, y, z) && cinder(p) > got, "...and then a bare hand takes it");

            // fading
            FallenStars.land(w, x, y, z - 20);
            TileFallenStar t = (TileFallenStar) w.getTileEntity(x, y, z - 20);
            t.fades = w.getTotalWorldTime() - 1;
            long faded = FallenStars.faded;
            t.work(0);
            check(w.isAirBlock(x, y, z - 20) && FallenStars.faded == faded + 1, "a star fades when its time is up");

            // falling near a player
            int[] at = FallenStars.fallNear(w, p, new Random(7));
            boolean near = false;
            if (at != null) {
                double dx = at[0] + 0.5 - p.posX, dz = at[2] + 0.5 - p.posZ, d = Math.sqrt(dx * dx + dz * dz);
                near = d >= FallenStars.minDistance - 1 && d <= FallenStars.maxDistance + 1
                    && w.getBlock(at[0], at[1], at[2]) == FallenStars.block;
                w.setBlockToAir(at[0], at[1], at[2]);
            }
            check(near, "a star falls 16 to 48 blocks from its player");
            FallenStars.resetForTests();
            check(FallenStars.rollForTests(w, 1.0) == 0, "fake players never roll for a star");

            // Timeless Vigil
            List<ItemStack> none = Arrays.asList(null, null, null, null);
            IRite r = ConfluenceRites
                .match(new ItemStack(SorceryConfluence.focus, 1, ItemRiteFocus.meta("timeless_focus")), none);
            check(
                r != null && "sorcery.timeless_vigil".equals(r.id()) && r.tier() == 11,
                "the Timeless Focus calls the Vigil (UIV)");
            int cols = 129 * 129;
            double vanilla = (cols + 63) / 64 * 20 * 3.0 / 4096.0;
            check(
                Math.abs(SorceryRites.timelessOwed(cols) - 3 * vanilla) < 1e-9,
                String.format(
                    "it owes three times vanilla's growth (%.2f ticks a pass)",
                    SorceryRites.timelessOwed(cols)));
            w.setBlock(x + 5, y - 1, z + 5, Blocks.farmland, 7, 2);
            w.setBlock(x + 5, y, z + 5, Blocks.wheat, 0, 2);
            w.setBlock(x + 5, y + 2, z + 5, Blocks.glowstone, 0, 2);
            for (int i = 0; i < 400 && w.getBlockMetadata(x + 5, y, z + 5) == 0; i++)
                StarJobs.growTick(w, x + 5, y, z + 5);
            check(w.getBlockMetadata(x + 5, y, z + 5) > 0, "a growth tick grows wheat");
        } finally {
            p.inventory.mainInventory = inv;
            p.extinguish();
            p.clearActivePotions();
            p.playerNetServerHandler = null;
            for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) for (int yy = y - 1; yy < y + 4; yy++)
                if (!w.isAirBlock(x + dx, yy, z + dz)) w.setBlock(x + dx, yy, z + dz, Blocks.air, 0, 2);
        }
    }
}
