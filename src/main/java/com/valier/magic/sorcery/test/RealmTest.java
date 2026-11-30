package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.Random;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.confluence.realm.Realm;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.athanor.SorceryAthanor;
import com.valier.magic.sorcery.athanor.TileLensHatch;
import com.valier.magic.sorcery.athanor.TileStarRetort;
import com.valier.magic.sorcery.item.ItemConstellationPaper;
import com.valier.magic.sorcery.realm.RealmSky;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.sorcery.sky.Discovery;
import com.valier.magic.sorcery.sky.SkyDims;
import com.valier.magic.sorcery.sky.Starlight;

/**
 * {@code sorcery.realm} (1.5): the Confluence Realm is starlit, every constellation is up, the moon is full and the
 * starlight 1.5 times the Overworld's; realm crystals grow on its turf; a crystal gives a shard and grows it back; a
 * Realm Lens lets a lens hatch gather and a Star Retort distil any aspect at any hour, roofed or not.
 */
final class RealmTest {

    private RealmTest() {}

    static void run() {
        // the realm itself (Embers' dimension)
        check(Realm.registered, "the realm's dimension is registered (" + Realm.dimension + ")");
        if (Realm.registered) {
            if (DimensionManager.getWorld(Realm.dimension) == null) DimensionManager.initDimension(Realm.dimension);
            WorldServer r = DimensionManager.getWorld(Realm.dimension);
            check(r != null && SkyDims.isStarlit(r.provider), "the realm is starlit");
            if (r != null) {
                check(
                    Discovery.tonight(r)
                        .size() == 16,
                    "every constellation is up in the realm");
                double sky = Starlight.sky(r);
                check(
                    Math.abs(sky - 1.5) < 0.05,
                    String.format("the realm's sky gives 1.5 times a full night (%.2f)", sky));
            }
        }

        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 150, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
            w.setBlock(x + dx, y - 1, z + dz, Blocks.stone);
            for (int yy = y; yy < y + 5; yy++) w.setBlockToAir(x + dx, yy, z + dz);
        }
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-000000009ea6"), "vsorcery_realm"));
        ItemStack[] inv = p.inventory.mainInventory.clone();
        try {
            for (int i = 0; i < p.inventory.mainInventory.length; i++) p.inventory.mainInventory[i] = null;
            // a crystal: a shard, then it grows it back
            w.setBlock(x, y, z, RealmSky.crystal, 0, 3);
            RealmSky.crystal.onBlockActivated(w, x, y, z, p, 1, 0.5F, 0.5F, 0.5F);
            RealmSky.crystal.onBlockActivated(w, x, y, z, p, 1, 0.5F, 0.5F, 0.5F);
            int shards = 0;
            for (ItemStack s : p.inventory.mainInventory)
                if (s != null && s.getItem() == RealmSky.shard) shards += s.stackSize;
            check(shards == 1 && w.getBlockMetadata(x, y, z) == 1, "a crystal gives one shard, then is spent");
            Random rnd = new Random(3);
            for (int i = 0; i < 400 && w.getBlockMetadata(x, y, z) == 1; i++)
                RealmSky.crystal.updateTick(w, x, y, z, rnd);
            check(w.getBlockMetadata(x, y, z) == 0, "...and grows another");
            check(
                w.getBlock(x, y, z) == RealmSky.crystal && RealmSky.crystal.getBlockHardness(w, x, y, z) < 0,
                "it can't be mined");

            // a Realm Lens on a lens hatch under a roof, by day or night
            w.setBlock(x + 3, y, z, SorceryAthanor.lensHatch, 0, 3);
            w.setBlock(x + 3, y + 1, z, RealmSky.lens, 0, 3);
            w.setBlock(x + 3, y + 2, z, Blocks.stone, 0, 3);
            TileLensHatch h = (TileLensHatch) w.getTileEntity(x + 3, y, z);
            h.gather();
            check(
                RealmSky.under(w, x + 3, y, z)
                    && Math.abs(h.lastSky - RealmSky.RATE * 20 * TileLensHatch.SKY_RATE) < 1e-6,
                "a lens hatch under a Realm Lens gathers the realm's starlight, roofed (" + h.lastSky + ")");

            // a Star Retort under a Realm Lens distils any aspect at any hour
            w.setBlock(x - 3, y, z, SorceryAthanor.retort, 0, 3);
            w.setBlock(x - 3, y + 1, z, RealmSky.lens, 0, 3);
            w.setBlock(x - 3, y + 2, z, Blocks.stone, 0, 3);
            TileStarRetort rt = (TileStarRetort) w.getTileEntity(x - 3, y, z);
            rt.setInventorySlotContents(
                TileStarRetort.PAPER,
                ItemConstellationPaper.of(Constellations.byName("armara")));
            rt.setInventorySlotContents(TileStarRetort.INPUT, new ItemStack(SorceryItems.rockCrystal));
            long time0 = w.getWorldTime();
            w.setWorldTime(time0 - Math.floorMod(time0, 24000L) + 6000); // noon: no stars in the sky
            try {
                for (int i = 0; i < TileStarRetort.TICKS / TileStarRetort.STEP + 10; i++)
                    rt.work(w.getTotalWorldTime());
            } finally {
                w.setWorldTime(time0);
            }
            check(
                rt.getStackInSlot(TileStarRetort.OUTPUT) != null,
                "a Star Retort under a Realm Lens distils Armara at noon, roofed (" + rt.waiting + ")");
            // last, so the checks above run whatever the realm's generator does: crystals on the Heart isle's turf
            WorldServer r = Realm.registered ? DimensionManager.getWorld(Realm.dimension) : null;
            if (r != null) {
                int crystals = 0;
                try {
                    SelfTest.load(r, -4, -4, 4, 4);
                    for (int cx2 = -48; cx2 < 48; cx2++) for (int cz2 = -48; cz2 < 48; cz2++)
                        for (int cy = 100; cy < 130; cy++) if (r.getBlock(cx2, cy, cz2) == RealmSky.crystal) crystals++;
                } catch (RuntimeException e) {
                    check(false, "the realm's chunks generate (" + e + ")");
                }
                check(crystals > 0, "realm crystals grow on the Heart isle (" + crystals + ")");
            }
        } finally {
            p.inventory.mainInventory = inv;
            for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++)
                for (int yy = y - 1; yy < y + 5; yy++) w.setBlockToAir(x + dx, yy, z + dz);
        }
    }
}
