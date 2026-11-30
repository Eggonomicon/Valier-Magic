package com.valier.magic.confluence.test;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.confluence.realm.Realm;
import com.valier.magic.confluence.realm.RealmBlocks;
import com.valier.magic.confluence.realm.RealmChunkProvider;
import com.valier.magic.confluence.realm.RealmFeatures;
import com.valier.magic.confluence.realm.RealmLayout;
import com.valier.magic.confluence.realm.RealmProvider;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

/**
 * The Confluence Realm's self-test (1.5): {@code confluence.realm}. The dimension is registered and free; the layout's
 * isles and rivers; a chunk built from the layout; the realm world loaded: always midnight, no respawning, the Gate
 * isle with its Return Gate and the springs; a gate with no Grand Ring refuses; where a player came from is kept; and
 * the realm unloads again with nobody in it.
 */
public final class RealmTests {

    private RealmTests() {}

    public static void register() {
        SelfTests.register("confluence.realm", Main::new);
    }

    static final class Main extends SelfTestStep {

        WorldServer realm;
        int[] a;

        @Override
        public void begin() {
            check(
                Realm.registered && DimensionManager.isDimensionRegistered(Realm.dimension)
                    && DimensionManager.getProviderType(Realm.dimension) == Realm.dimension,
                "the realm's dimension " + Realm.dimension + " is registered");
            int heartTop = RealmLayout.HEART.surface(0, 0);
            check(
                RealmLayout.ISLES.size() == 29 && Math.abs(heartTop - RealmLayout.HEART.top) <= 2
                    && RealmLayout.GATE.surface(RealmLayout.GATE.x, RealmLayout.GATE.z) > 0,
                "29 isles; the Heart isle's top near " + RealmLayout.HEART.top
                    + " ("
                    + RealmLayout.ISLES.size()
                    + ", "
                    + heartTop
                    + ")");
            int rivers = 0;
            for (int x = -200; x < 200; x += 4)
                for (int z = -200; z < 200; z += 4) if (RealmLayout.river(x, z)) rivers++;
            check(rivers > 50 && rivers < 4000, "ember rivers run through the floor (" + rivers + " of 10000 samples)");
            Block[] blocks = new Block[65536];
            byte[] metas = new byte[65536];
            RealmChunkProvider.fill(0, 0, blocks, metas);
            int top = (0 * 16 + 0) * 256 + heartTop;
            check(
                blocks[top] == RealmBlocks.stone && metas[top] == RealmBlocks.TURF && blocks[top + 1] == null,
                "the Heart isle's turf at (0, " + heartTop + ", 0)");
            Block[] far = new Block[65536];
            RealmChunkProvider.fill(40, 40, far, new byte[65536]);
            boolean empty = true;
            for (Block b : far) if (b != null) empty = false;
            check(empty, "past the floor there is nothing");

            // the realm world
            long springs0 = RealmFeatures.springs;
            realm = MinecraftServer.getServer()
                .worldServerForDimension(Realm.dimension);
            check(
                RealmProvider.isRealm(realm) && realm.provider.calculateCelestialAngle(6000, 0) == 0.5f
                    && !realm.provider.canRespawnHere(),
                "the realm loads: always midnight, no respawning there");
            a = RealmLayout.arrival();
            int[] g = RealmLayout.returnGate();
            for (int cx = (g[0] >> 4) - 1; cx <= (g[0] >> 4) + 1; cx++)
                for (int cz = (g[2] >> 4) - 1; cz <= (g[2] >> 4) + 1; cz++) realm.getChunkProvider()
                    .loadChunk(cx, cz);
            check(realm.getBlock(a[0], a[1] - 1, a[2]) == RealmBlocks.stone, "the Gate isle is there to arrive on");
            check(
                realm.getBlock(g[0], g[1], g[2]) == RealmBlocks.gate && realm.getBlockMetadata(g[0], g[1], g[2]) == 1,
                "the Return Gate stands on it");
            int sx = RealmLayout.HEART.x + RealmLayout.HEART.radius / 3;
            for (int cx = (sx >> 4) - 1; cx <= (sx >> 4) + 1; cx++)
                for (int cz = -1; cz <= 1; cz++) realm.getChunkProvider()
                    .loadChunk(cx, cz);
            int sTop = RealmLayout.HEART.surface(sx, 0);
            check(
                realm.getBlock(sx, sTop, 0) == com.valier.magic.confluence.quintessence.Quintessence.block,
                "a Quintessence spring on the Heart isle");
            int vx = 0, vz = 0;
            boolean found = false;
            for (int cx = -6; cx <= 6 && !found; cx++) for (int cz = -6; cz <= 6 && !found; cz++)
                if (com.valier.magic.confluence.realm.EmberVent.ventAt(cx, cz)) {
                    vx = cx;
                    vz = cz;
                    found = true;
                }
            if (found) {
                for (int cx = vx - 1; cx <= vx + 1; cx++)
                    for (int cz = vz - 1; cz <= vz + 1; cz++) realm.getChunkProvider()
                        .loadChunk(cx, cz);
                int bx = (vx << 4) + 8, bz = (vz << 4) + 8;
                net.minecraft.tileentity.TileEntity te = realm.getTileEntity(bx, RealmLayout.FLOOR, bz);
                boolean refills = false;
                if (te instanceof com.valier.magic.confluence.realm.EmberVent.TileEmberVent v) {
                    v.removeEmber(v.getEmber(), false);
                    v.work(realm.getTotalWorldTime());
                    refills = v.getEmber() > 0;
                }
                check(
                    realm.getBlock(bx, RealmLayout.FLOOR, bz) == com.valier.magic.confluence.realm.EmberVent.vent
                        && refills,
                    "an ember vent in the riverbed refills itself");
            } else check(false, "an ember vent near the middle");
            int[] alt = RealmFeatures.altarAt(com.valier.magic.confluence.realm.RealmAltars.CINDER);
            for (int cx = (alt[0] >> 4) - 1; cx <= (alt[0] >> 4) + 1; cx++)
                for (int cz = (alt[2] >> 4) - 1; cz <= (alt[2] >> 4) + 1; cz++) realm.getChunkProvider()
                    .loadChunk(cx, cz);
            check(
                realm.getBlock(alt[0], alt[1], alt[2]) == com.valier.magic.confluence.realm.RealmAltars.altar
                    && realm.getBlockMetadata(alt[0], alt[1], alt[2]) == 0,
                "the Cinder warden's altar stands on its isle");
            check(
                com.valier.magic.sorcery.confluence.boss.ConfluenceBosses.def("cinder_warden_realm") != null
                    && com.valier.magic.sorcery.confluence.boss.ConfluenceBosses.def("forge_warden_realm") != null
                    && com.valier.magic.sorcery.confluence.boss.ConfluenceBosses.def("the_gyre") != null
                    && com.valier.magic.sorcery.confluence.boss.ConfluenceBosses.def("dim_warden") != null,
                "the realm's four bosses are in the boss framework");
            FakePlayer caller = FakePlayerFactory.get(
                TestArea.overworld(),
                new GameProfile(UUID.fromString("00000000-0000-4000-8000-0000000a7503"), "[RealmCaller]"));
            net.minecraft.item.ItemStack cluster = new net.minecraft.item.ItemStack(
                com.valier.magic.confluence.ConfluenceContent.cluster);
            long called0 = com.valier.magic.confluence.realm.RealmBosses.called;
            String why = com.valier.magic.confluence.realm.RealmBosses
                .call(realm, alt[0], alt[1], alt[2], "cinder_warden_realm", caller, cluster);
            com.valier.magic.sorcery.confluence.boss.EntityConfluenceBoss warden = com.valier.magic.sorcery.confluence.boss.ConfluenceBosses
                .aliveAt(realm, alt[0], alt[1], alt[2]);
            check(
                why == null && warden != null
                    && cluster.stackSize == 0
                    && com.valier.magic.confluence.realm.RealmBosses.called == called0 + 1,
                "a Quintessence cluster at the altar calls the Warden of Cinders (" + why + ")");
            if (warden != null) warden.setDead();
            String team = "test:realm";
            com.valier.magic.confluence.realm.RealmAltars ra = com.valier.magic.confluence.realm.RealmAltars.get();
            ra.forgetForTests(team);
            ra.setKey(team, 0);
            ra.setKey(team, 1);
            boolean shut = !ra.unlocked(team);
            String last = ra.setKey(team, 2);
            check(
                shut && ra.unlocked(team) && "valiermagic.realm.lock.open".equals(last),
                "three Warden Keys in the Heart Lock open the Heart for the team");
            ra.forgetForTests(team);
            check(
                com.valier.magic.confluence.realm.RealmAltars.onHeart(0, 112, 0)
                    && !com.valier.magic.confluence.realm.RealmAltars.onHeart(a[0], a[1], a[2]),
                "the seal covers the Heart isle and not the Gate isle");

            // gates and return points
            FakePlayer p = FakePlayerFactory.get(
                TestArea.overworld(),
                new GameProfile(UUID.fromString("00000000-0000-4000-8000-0000000a7501"), "[Realm]"));
            WorldServer o = TestArea.overworld();
            check(Realm.ringFor(o, 20000 * 16, 64, 1300 * 16) == null, "a gate with no Grand Ring finds none");
            Realm.setReturn(p, 0, 12.5, 70, -3.5);
            double[] r = Realm.getReturn(p);
            check(r != null && r[0] == 0 && r[1] == 12.5 && r[3] == -3.5, "where a player came from is kept");

            // Ascension
            java.util.List<Object> tokens = com.valier.magic.confluence.realm.Ascension.tokens();
            check(tokens.size() >= 8, "every boss trophy is a token of Ascension (" + tokens.size() + ")");
            java.util.List<net.minecraft.item.ItemStack> on = new java.util.ArrayList<>();
            for (Object t : tokens) {
                if (t instanceof net.minecraft.item.ItemStack st) on.add(st.copy());
                else if (t instanceof String ore) {
                    java.util.List<net.minecraft.item.ItemStack> l = net.minecraftforge.oredict.OreDictionary
                        .getOres(ore);
                    if (!l.isEmpty()) on.add(
                        l.get(0)
                            .copy());
                }
            }
            com.valier.magic.confluence.IRite asc = com.valier.magic.confluence.ConfluenceRites
                .get("confluence.ascension");
            net.minecraft.item.ItemStack sigil = new net.minecraft.item.ItemStack(
                com.valier.magic.confluence.ConfluenceContent.sigil,
                1,
                17);
            check(
                asc != null && asc.matches(sigil, on),
                "the sigil and every token match Ascension (" + on.size() + ")");
            if (!on.isEmpty()) on.remove(0);
            check(asc != null && !asc.matches(sigil, on), "... one token short, it doesn't");
            FakePlayer up = FakePlayerFactory.get(
                TestArea.overworld(),
                new GameProfile(UUID.fromString("00000000-0000-4000-8000-0000000a7502"), "[Ascendant]"));
            boolean first = com.valier.magic.confluence.realm.Ascension.ascend(up),
                again = com.valier.magic.confluence.realm.Ascension.ascend(up);
            check(
                first && !again
                    && com.valier.magic.confluence.realm.Ascension.isAscended(up.getUniqueID())
                    && up.capabilities.allowFlying,
                "a player ascends once, for good, and may fly");
            net.minecraftforge.event.entity.living.LivingFallEvent fall = new net.minecraftforge.event.entity.living.LivingFallEvent(
                up,
                20);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(fall);
            check(fall.isCanceled(), "an Ascendant takes no fall damage");
            com.valier.magic.confluence.realm.Ascension.forgetForTests(up);
        }

        @Override
        public void tick(int t) {
            if (t == 2) DimensionManager.unloadWorld(Realm.dimension);
            if (t == 80) {
                check(DimensionManager.getWorld(Realm.dimension) == null, "with nobody in it, the realm unloads");
                done();
            }
        }

        @Override
        public int timeoutTicks() {
            return 200;
        }
    }
}
