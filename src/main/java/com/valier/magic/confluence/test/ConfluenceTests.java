package com.valier.magic.confluence.test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.EnderTeleportEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.mojang.authlib.GameProfile;
import com.valier.magic.codex.Codex;
import com.valier.magic.confluence.ClaimCheck;
import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.ConfluenceRites;
import com.valier.magic.confluence.IRite;
import com.valier.magic.confluence.RingShape;
import com.valier.magic.confluence.Teams;
import com.valier.magic.confluence.compat.ConfluenceStructure;
import com.valier.magic.confluence.item.ItemConfluenceFocus;
import com.valier.magic.confluence.item.ItemHeartstone;
import com.valier.magic.confluence.quintessence.Quintessence;
import com.valier.magic.confluence.rite.AreaEffects;
import com.valier.magic.confluence.rite.OreSeeding;
import com.valier.magic.confluence.rite.Vigils;
import com.valier.magic.confluence.rite.Workings;
import com.valier.magic.confluence.rite.WorldRites;
import com.valier.magic.confluence.tile.TileConfluenceHatch;
import com.valier.magic.confluence.tile.TileConfluenceStone;
import com.valier.magic.confluence.tile.TilePlinth;
import com.valier.magic.perf.Cost;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.Materials;
import gregtech.api.enums.StoneType;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.common.ores.OreManager;

/**
 * Confluence Circles' self-tests, in the flat test world from chunk 1300, 1300:
 * <ul>
 * <li>{@code confluence.circle}: the ring layout (half ember, half star, plinths, joints), the ring check from ring I
 * to
 * the Grand Ring (wrong joints and grades refused), a broken inlay noticed without scanning, heartstones capped by the
 * ring, StructureLib building each ring the stone accepts, one active circle a chunk, WAILA lines, research, aspects
 * and the boss trophies the heartstones take.</li>
 * <li>{@code confluence.quintessence}: Fusion (16 ember and 1 starlight per mB, a batch, the next one by itself), GT's
 * Fluid Solidifier and Extractor at 100%, a crystal by hand, a heartstone Working finished, and one that fizzles when a
 * focus is taken (half the foci lost, the centre kept, a Ward Focus taking the blow).</li>
 * <li>{@code confluence.hatch}: a heartstone Working laid out and started from a Confluence Hatch, its result out of
 * the hatch, crystals melted into the stone.</li>
 * <li>{@code confluence.wards}: Hearthward and the Eventide Watch refuse spawns, Stillness slows monsters and stops
 * teleports, Sanctuary cuts the team's damage, Kindling speeds Embers machines.</li>
 * <li>{@code confluence.land}: Greening, Lodestar, Tempering, Earthshaping (level and fill), Biome Shaping.</li>
 * <li>{@code confluence.link}: Confluence Link carries items and fluid; the Confluence Field shares a stone's
 * stores.</li>
 * <li>{@code confluence.calls}: the mob Calling, Ore Seeding, Veinsight.</li>
 * <li>{@code confluence.claims}: Earthshaping, Biome Shaping and the Calling change nothing in another team's claim,
 * and
 * work in the owner's.</li>
 * <li>{@code confluence.perf}: 64 running circles (48 Hearthwards, 16 Greenings) cost under 0.2 ms a tick.</li>
 * </ul>
 */
public final class ConfluenceTests {

    private ConfluenceTests() {}

    public static void register() {
        SelfTests.register("confluence.circle", Circle::new);
        SelfTests.register("confluence.quintessence", Quint::new);
        SelfTests.register("confluence.hatch", Hatch::new);
        SelfTests.register("confluence.wards", Wards::new);
        SelfTests.register("confluence.land", Land::new);
        SelfTests.register("confluence.link", Link::new);
        SelfTests.register("confluence.calls", Calls::new);
        SelfTests.register("confluence.claims", Claims::new);
        SelfTests.register("confluence.vt", Vt::new);
        SelfTests.register("confluence.perf", Perf::new);
        AthanorTests.register(); // 1.2
        ElixirTests.register();
        InfusionTests.register();
        GearTests.register(); // 1.3
        DelvingTests.register(); // 1.6
        com.valier.magic.forgecraft.ForgeTests.register(); // 1.7
        LanternTests.register(); // 1.4
        AutomataTests.register();
        RealmTests.register(); // 1.5
        CatalystTests.register();
        EngineTests.register();
    }

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-0000000c0f11");
    static final String TEAM = "team:confluence-test";

    /** Base: a step in its own chunk, a stone floor at y - 1, cleared afterwards. */
    abstract static class CStep extends SelfTestStep {

        WorldServer w;
        final int cx, cz, half;
        int x0, z0, y = 4;
        final List<TileConfluenceStone> stones = new ArrayList<>();

        CStep(int cx, int cz, int half) {
            this.cx = cx;
            this.cz = cz;
            this.half = half;
        }

        int chunkReach() {
            return (half >> 4) + 2;
        }

        @Override
        public final void begin() throws Exception {
            w = TestArea.overworld();
            TestArea.keepLoaded(w, cx - chunkReach(), cz - chunkReach(), cx + chunkReach(), cz + chunkReach());
            x0 = (cx << 4) + 8;
            z0 = (cz << 4) + 8;
            TestArea.clear(w, x0 - half, y, z0 - half, x0 + half, y + 24, z0 + half);
            TestArea.fill(w, x0 - half, y - 1, z0 - half, x0 + half, y - 1, z0 + half, Blocks.stone, 0);
            TestArea.killEntities(w, x0 - half, y - 2, z0 - half, x0 + half, y + 24, z0 + half);
            Teams.TEST_TEAMS.put(OWNER, TEAM);
            setUp();
        }

        abstract void setUp() throws Exception;

        @Override
        public void tick(int t) throws Exception {
            TestArea.keepLoaded(w, cx - chunkReach(), cz - chunkReach(), cx + chunkReach(), cz + chunkReach());
            step(t);
        }

        void step(int t) throws Exception {}

        @Override
        public void cleanup() {
            for (TileConfluenceStone s : stones) if (!s.isInvalid()) s.stopRite();
            if (w != null) {
                TestArea.killEntities(w, x0 - half, y - 2, z0 - half, x0 + half, y + 24, z0 + half);
                TestArea.clear(w, x0 - half, y, z0 - half, x0 + half, y + 24, z0 + half);
            }
            Teams.TEST_TEAMS.clear();
            ClaimCheck.TEST_CLAIMS.clear();
        }

        TileConfluenceStone stone(int x, int z) {
            w.setBlock(x, y, z, ConfluenceContent.stone, 0, 3);
            TileConfluenceStone s = (TileConfluenceStone) w.getTileEntity(x, y, z);
            s.owner = OWNER;
            s.ownerName = "ConfluenceTest";
            stones.add(s);
            return s;
        }

        /** Lays bands 1..n round (x, z), each cell the right block. */
        void ring(int x, int z, int n) {
            Block star = ConfluenceContent.starInlay();
            for (RingShape.Cell c : RingShape.upTo(n)) {
                int bx = x + c.dx, bz = z + c.dz;
                switch (c.kind) {
                    case EMBER:
                        w.setBlock(bx, y, bz, ConfluenceContent.emberInlay, c.grade() - 1, 3);
                        break;
                    case STAR:
                        w.setBlock(bx, y, bz, star, c.grade() - 1, 3);
                        break;
                    case PLINTH:
                        w.setBlock(bx, y, bz, ConfluenceContent.plinth, 0, 3);
                        break;
                    default:
                        w.setBlock(bx, y, bz, ConfluenceContent.joint, c.jointMeta(), 3);
                }
            }
        }

        /** A stone with ring n, heartstone of age t, its stores full. */
        TileConfluenceStone circle(int x, int z, int n, int t) {
            ring(x, z, n);
            TileConfluenceStone s = stone(x, z);
            s.setHeart(((ItemHeartstone) ConfluenceContent.heartstone).ofTier(t));
            s.checkRing();
            fillStores(s);
            return s;
        }

        void fillStores(TileConfluenceStone s) {
            s.addEmber(s.getEmberCapacity(), false);
            s.starlightStore()
                .setStarlight(
                    s.starlightStore()
                        .getMaxStarlight());
            s.quintTank()
                .fill(
                    Quintessence.stack(
                        s.quintTank()
                            .getCapacity()),
                    true);
        }

        ItemStack sigil(String name) {
            for (int i = 0; i < ConfluenceContent.SIGILS.length; i++)
                if (ConfluenceContent.SIGILS[i].equals(name)) return new ItemStack(ConfluenceContent.sigil, 1, i);
            throw new IllegalArgumentException(name);
        }

        /** Puts these items on the stone's plinths, in ring order. */
        void foci(TileConfluenceStone s, ItemStack... items) {
            List<ChunkCoordinates> p = s.plinths();
            for (int i = 0; i < items.length; i++) plinth(p.get(i)).setItem(items[i]);
        }

        TilePlinth plinth(ChunkCoordinates p) {
            return (TilePlinth) w.getTileEntity(p.posX, p.posY, p.posZ);
        }

        int itemsOnPlinths(TileConfluenceStone s) {
            int n = 0;
            for (ChunkCoordinates p : s.plinths()) if (plinth(p).item() != null) n++;
            return n;
        }

        /** Starts the rite the stone selects; checks it started. */
        boolean start(TileConfluenceStone s, String what) {
            String why = s.tryStart(null);
            check(why == null, what + " starts" + (why == null ? "" : " (refused: " + why + ")"));
            return why == null;
        }

        FakePlayer player(String name, UUID id) {
            FakePlayer p = FakePlayerFactory.get(w, new GameProfile(id, "[" + name + "]"));
            if (p.playerNetServerHandler == null) new net.minecraft.network.NetHandlerPlayServer(
                net.minecraft.server.MinecraftServer.getServer(),
                new net.minecraft.network.NetworkManager(false),
                p);
            p.inventory.clearInventory(null, -1);
            return p;
        }

        static ItemStack ore(String name) {
            List<ItemStack> l = OreDictionary.getOres(name);
            if (l.isEmpty()) return null;
            ItemStack s = l.get(0)
                .copy();
            s.stackSize = 1;
            if (s.getItemDamage() == OreDictionary.WILDCARD_VALUE) s.setItemDamage(0);
            return s;
        }

        int outputCount(TileConfluenceStone s, net.minecraft.item.Item item) {
            int n = 0;
            for (int i = 0; i < TileConfluenceStone.OUT; i++) {
                ItemStack st = s.getStackInSlot(i);
                if (st != null && st.getItem() == item) n += st.stackSize;
            }
            return n;
        }
    }

    // ------------------------------------------------------------------------------------------------ circle

    static final class Circle extends CStep {

        TileConfluenceStone s;
        int checksBefore;

        Circle() {
            super(1300, 1300, 40);
        }

        @Override
        void setUp() {
            // the layout
            for (int b = 1; b <= RingShape.MAX_RING; b++) {
                int[] n = new int[4];
                for (RingShape.Cell c : RingShape.band(b)) n[c.kind.ordinal()]++;
                check(
                    n[0] == n[1] && n[0] > 0 && n[2] == RingShape.PLINTHS[b] && n[3] == (b >= 2 ? 8 : 0),
                    "band " + b + ": " + n[0] + " ember, " + n[1] + " star, " + n[2] + " plinths, " + n[3] + " joints");
            }
            check(
                ConfluenceContent.starInlay() != null,
                "a star inlay block is there ("
                    + (ConfluenceContent.testStarInlay != null ? "the test stand-in" : "Sorcery's")
                    + ")");
            // ring I, with the hill over it dug away: the test world is a real one, and the inlays must see the sky
            TestArea.clear(w, x0 - 6, y + 25, z0 - 6, x0 + 6, w.getHeight() - 1, z0 + 6);
            ring(x0, z0, 1);
            s = stone(x0, z0);
            s.checkRing();
            check(s.ring() == 1, "ring I is complete (ring " + s.ring() + ")");
            check(
                s.starInlays() == 4 && s.openStarInlays() == 4,
                "ring I has 4 star inlays under the sky (" + s.starInlays() + ", " + s.openStarInlays() + " open)");
            s.setHeart(((ItemHeartstone) ConfluenceContent.heartstone).ofTier(8));
            check(s.heartTier() == 2, "a UV heartstone in ring I runs at MV (tier " + s.heartTier() + ")");
            check(Math.abs(s.power(1) - 1.6) < 1e-9, "power a tier up is 1.6");
            // a broken inlay is noticed through the ring block, not a scan
            checksBefore = s.ringChecks;
            RingShape.Cell e = null;
            for (RingShape.Cell c : RingShape.band(1)) if (c.kind == RingShape.Kind.EMBER) e = c;
            w.setBlockToAir(x0 + e.dx, y, z0 + e.dz);
        }

        @Override
        void step(int t) {
            if (t == 5) {
                check(
                    s.ring() == 0 && s.ringChecks > checksBefore,
                    "a broken inlay breaks the ring (ring " + s
                        .ring() + ", checks " + checksBefore + " -> " + s.ringChecks + ")");
                ring(x0, z0, 1);
            } else if (t == 10) {
                check(s.ring() == 1, "the mended ring counts again");
                ring(x0, z0, 5);
                s.checkRing();
                check(s.ring() == 5, "rings I to V make the Grand Ring (ring " + s.ring() + ")");
                check(s.heartTier() == 8, "the UV heartstone runs at UV in the Grand Ring");
                // a wrong joint on band 2 stops the ring at I
                for (RingShape.Cell c : RingShape.band(2)) if (c.kind == RingShape.Kind.JOINT) {
                    w.setBlock(x0 + c.dx, y, z0 + c.dz, ConfluenceContent.joint, 3, 3);
                    break;
                }
                s.checkRing();
                check(s.ring() == 1, "a wrong joint on band 2 leaves ring I (ring " + s.ring() + ")");
                ring(x0, z0, 5);
                // a first-grade ember inlay on band 3 is refused
                for (RingShape.Cell c : RingShape.band(3)) if (c.kind == RingShape.Kind.EMBER) {
                    w.setBlock(x0 + c.dx, y, z0 + c.dz, ConfluenceContent.emberInlay, 0, 3);
                    break;
                }
                s.checkRing();
                check(s.ring() == 2, "band 3 needs second-grade inlays (ring " + s.ring() + ")");
                ring(x0, z0, 5);
                s.checkRing();
                // WAILA
                NBTTagCompound d = new NBTTagCompound();
                s.wailaData(d);
                List<String> lines = new ArrayList<>();
                s.wailaLines(d, lines, true);
                check(lines.size() >= 4, "WAILA lines: " + lines);
            } else if (t == 12) {
                structureLib();
                oneAChunk();
                staleTile();
                content();
                done();
            }
        }

        void structureLib() {
            if (!ConfluenceStructure.registered) {
                check(false, "StructureLib registered the rings");
                return;
            }
            int sx = x0 + 24, sz = z0;
            TileConfluenceStone t = stone(sx, sz);
            com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing found = null;
            for (com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing f : new com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing[] {
                ConfluenceStructure.facing,
                com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing.SOUTH_NORMAL_NONE,
                com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing.NORTH_NORMAL_NONE,
                com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing.EAST_NORMAL_NONE,
                com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing.WEST_NORMAL_NONE,
                com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing.SOUTH_NORMAL_HORIZONTAL,
                com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing.NORTH_NORMAL_HORIZONTAL,
                com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing.EAST_NORMAL_HORIZONTAL,
                com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing.WEST_NORMAL_HORIZONTAL }) {
                TestArea.clear(w, sx - 11, y, sz - 11, sx + 11, y + 2, sz + 11);
                w.setBlock(sx, y, sz, ConfluenceContent.stone, 0, 3);
                t = (TileConfluenceStone) w.getTileEntity(sx, y, sz);
                stones.add(t);
                boolean built = ConfluenceStructure.build(t, new ItemStack(ConfluenceContent.stone, 3), false, f);
                t.checkRing();
                int[] n = new int[5];
                for (int dx = -7; dx <= 7; dx++) for (int dz = -7; dz <= 7; dz++) {
                    Block b = w.getBlock(sx + dx, y, sz + dz);
                    if (b == ConfluenceContent.emberInlay) n[0]++;
                    else if (b == ConfluenceContent.starInlay()) n[1]++;
                    else if (b == ConfluenceContent.plinth) n[2]++;
                    else if (b == ConfluenceContent.joint) n[3]++;
                    else if (!b.isAir(w, sx + dx, y, sz + dz)) n[4]++;
                }
                int off = 0;
                for (int dx = -7; dx <= 7; dx++) for (int dz = -7; dz <= 7; dz++)
                    for (int dy = 1; dy <= 14; dy++) if (!w.isAirBlock(sx + dx, y + dy, sz + dz)) off++;
                log(
                    "StructureLib " + f
                        + ": built "
                        + built
                        + ", ring "
                        + t.ring()
                        + ", stone kept "
                        + (w.getTileEntity(sx, y, sz) == t)
                        + ", ember/star/plinth/joint/other at its level "
                        + java.util.Arrays.toString(n)
                        + ", blocks above "
                        + off);
                if (t.ring() == 3) {
                    found = f;
                    break;
                }
            }
            check(found != null, "StructureLib builds ring III the stone accepts (facing " + found + ")");
            if (found != null && found != ConfluenceStructure.facing) {
                log("StructureLib facing should be " + found + " (was " + ConfluenceStructure.facing + ")");
                ConfluenceStructure.facing = found;
            }
            if (found != null) {
                TestArea.clear(w, sx - 11, y, sz - 11, sx + 11, y + 2, sz + 11);
                w.setBlock(sx, y, sz, ConfluenceContent.stone, 0, 3);
                t = (TileConfluenceStone) w.getTileEntity(sx, y, sz);
                stones.add(t);
                ConfluenceStructure.build(t, new ItemStack(ConfluenceContent.stone, 5), false, found);
                t.checkRing();
                check(t.ring() == 5, "StructureLib builds the Grand Ring (ring " + t.ring() + ")");
            }
        }

        void oneAChunk() {
            // two ring I circles in one chunk (x0 +-4 stay in the chunk)
            int ax = x0 - 4, az = z0 - 36, bx = x0 + 4, bz = z0 - 28; // one chunk
            TestArea.clear(w, ax - 3, y, az - 3, bx + 3, y + 2, bz + 3);
            TileConfluenceStone a = circle(ax, az, 1, 1), b = circle(bx, bz, 1, 1);
            a.setCentre(sigil("hearthward"));
            b.setCentre(sigil("hearthward"));
            start(a, "Hearthward on the first circle of a chunk");
            String why = b.tryStart(null);
            check("valiermagic.confluence.why.chunk".equals(why), "a second circle in that chunk waits (" + why + ")");
            a.stopRite();
            start(b, "the second circle once the first stops");
            b.stopRite();
            check(a.coven() == 0, "no coven with nobody in the ring");
        }

        /** 1.1.1: a stale copy of a stone (its chunk reloaded under it) never runs; the reloaded stone does. */
        void staleTile() {
            int scx = cx + 9, scz = cz; // outside what this step keeps loaded
            int sx = (scx << 4) + 8, sz = (scz << 4) + 8;
            w.theChunkProviderServer.loadChunk(scx, scz);
            w.setBlock(sx, y, sz, ConfluenceContent.stone, 0, 3);
            TileConfluenceStone old = (TileConfluenceStone) w.getTileEntity(sx, y, sz);
            check(old != null && old.isWorkerValid(), "a placed stone may run");
            boolean gone = TestArea.unloadChunk(w, scx, scz);
            w.theChunkProviderServer.loadChunk(scx, scz);
            TileConfluenceStone fresh = (TileConfluenceStone) w.getTileEntity(sx, y, sz);
            check(
                gone && fresh != null && fresh != old,
                "the chunk unloaded and came back with a new stone (" + gone + ")");
            check(!old.isWorkerValid() && fresh.isWorkerValid(), "the stale copy may not run; the reloaded stone may");
            w.setBlockToAir(sx, y, sz);
        }

        void content() {
            check(
                Codex.get("confluence.circles") != null && Codex.get("confluence.heartstone_ev") != null
                    && Codex.get("confluence.hearthward") != null,
                "research on the Confluence tab");
            int rites = 0;
            for (IRite r : ConfluenceRites.all()) if (r.id()
                .startsWith("confluence.")) rites++;
            // 1.1's 16 rites and the heartstone Workings, 1.2's three infusion Workings, 1.3's Homeward
            check(
                rites == 16 + Workings.LAST_HEARTSTONE - 1 + 3 + 1 + 1 + 2
                    && ConfluenceRites.get("confluence.homeward") != null
                    && ConfluenceRites.get("confluence.worldbridge") != null
                    && ConfluenceRites.get("confluence.ascension") != null
                    && ConfluenceRites.get("confluence.companion") != null
                    && ConfluenceRites.get("confluence.infusion") != null
                    && ConfluenceRites.get("confluence.self_infusion") != null
                    && ConfluenceRites.get("confluence.unbinding") != null,
                "Embers' rites registered: " + rites);
            if (Loader.isModLoaded("Thaumcraft")) check(
                com.valier.magic.confluence.compat.ThaumcraftAspects
                    .has(net.minecraft.item.Item.getItemFromBlock(ConfluenceContent.stone), 0),
                "Thaumcraft aspects on the Confluence Stone");
            boolean trophies = GameRegistry.findItem("valiermagic", "boss_trophy") != null;
            if (trophies) {
                List<String> missing = new ArrayList<>();
                for (String t : Workings.TROPHY) if (t != null && OreDictionary.getOres(t)
                    .isEmpty()) missing.add(t);
                check(missing.isEmpty(), "every heartstone's boss trophy is in the ore dictionary " + missing);
            } else log("Sorcery's boss trophies are not in this build yet: the heartstone trophy check waits");
            List<String> badOre = new ArrayList<>();
            for (int t = 2; t <= Workings.LAST_HEARTSTONE; t++) for (String o : new String[] { Workings.CIRCUIT[t],
                Workings.workingPlate(t), "plate" + Workings.ALLOY[t] })
                if (OreDictionary.getOres(o)
                    .isEmpty()) badOre.add(o);
            if (OreDictionary.getOres("trophyGyre").isEmpty()) badOre.add("trophyGyre");
            for (int t = 12; t <= 13; t++) {
                String id = t == 12 ? "confluence.heartstone_umv" : "confluence.heartstone_uxv";
                Workings.Heartstone hs = (Workings.Heartstone) ConfluenceRites.get(id);
                check(hs != null && hs.minRing() == 5 && hs.tier() == t - 1 && hs.foci().size() == 5,
                    id + " requires the Grand Ring, the preceding stone and five foci");
                if (hs != null && hs.foci().size() == 5) {
                    Object focus = hs.foci().get(4);
                    check(t == 12 ? focus instanceof ItemStack shard
                            && shard.getItem() == GameRegistry.findItem("valiermagic", "realm_shard")
                            && shard.getItem() != null : "trophyGyre".equals(focus),
                        id + " needs its own realm focus");
                }
            }
            check(badOre.isEmpty(), "every heartstone Working's circuit and plates exist " + badOre);
            log("deep ties that fell back to light: " + com.valier.magic.confluence.CrossMod.FELL_BACK);
            // the cross-mod path: the EV heartstone takes Void Metal on the deep path, twice the Quintessence on light
            Workings.Heartstone ev = (Workings.Heartstone) ConfluenceRites.get("confluence.heartstone_ev");
            boolean hasVoid = ev.foci()
                .contains("plateVoid");
            int q = ev.quintessence(null);
            if (ConfluenceConfig.deep() && !OreDictionary.getOres("plateVoid")
                .isEmpty())
                check(
                    hasVoid && q == 800,
                    "deep path: the EV heartstone takes Void Metal and 800 mB (" + hasVoid + ", " + q + ")");
            else check(
                !hasVoid && q == 1600,
                "light path: the EV heartstone takes twice the Quintessence instead (" + hasVoid + ", " + q + ")");
        }
    }

    // ------------------------------------------------------------------------------------------------ Quintessence

    static final class Quint extends CStep {

        TileConfluenceStone fusion, work, fizz;
        double e0, s0;

        Quint() {
            super(1310, 1300, 24);
        }

        @Override
        void setUp() {
            fusion = circle(x0, z0, 1, 1);
            fusion.quintTank()
                .setFluid(null);
            fusion.setCentre(sigil("fusion"));
            e0 = fusion.getEmber();
            s0 = fusion.starlightStore()
                .getStarlight();
            start(fusion, "the Fusion Working");
            check(
                Math.abs(e0 - fusion.getEmber() - 144 * 16) < 1e-6 && Math.abs(
                    s0 - fusion.starlightStore()
                        .getStarlight() - 144)
                    < 1e-6,
                "a batch takes 2,304 ember and 144 starlight (" + (e0 - fusion.getEmber())
                    + ", "
                    + (s0 - fusion.starlightStore()
                        .getStarlight())
                    + ")");
            // GT recipes
            boolean solid = false, extract = false;
            for (GTRecipe r : RecipeMaps.fluidSolidifierRecipes.getAllRecipes())
                if (r.mOutputs != null && r.mOutputs.length > 0
                    && r.mOutputs[0] != null
                    && r.mOutputs[0].getItem() == ConfluenceContent.crystal
                    && r.mFluidInputs.length > 0
                    && r.mFluidInputs[0].getFluid() == Quintessence.fluid
                    && r.mFluidInputs[0].amount == 144) solid = true;
            for (GTRecipe r : RecipeMaps.fluidExtractionRecipes.getAllRecipes())
                if (r.mInputs != null && r.mInputs.length > 0
                    && r.mInputs[0] != null
                    && r.mInputs[0].getItem() == ConfluenceContent.crystal
                    && r.mFluidOutputs.length > 0
                    && r.mFluidOutputs[0].amount == 144) extract = true;
            check(solid && extract, "GT sets 144 mB into a crystal and melts it back (" + solid + ", " + extract + ")");
            // a crystal by hand
            int q0 = fusion.quintTank()
                .getFluidAmount();
            FakePlayer p = player("ConfluenceTest", OWNER);
            p.inventory.setInventorySlotContents(0, new ItemStack(ConfluenceContent.crystal, 2));
            p.inventory.currentItem = 0;
            fusion.activate(p);
            check(
                fusion.quintTank()
                    .getFluidAmount() == q0 + 144,
                "a crystal by hand melts into 144 mB");
            // a heartstone Working, and one that fizzles
            work = heartWorking(x0 - 12, z0);
            fizz = heartWorking(x0 + 12, z0);
            if (fizz != null)
                foci(fizz, plate("Aluminium"), plate("Aluminium"), plate("Duskmetal"), plate("Duskmetal"));
        }

        static ItemStack plate(String m) {
            return ore("plate" + m);
        }

        TileConfluenceStone heartWorking(int x, int z) {
            TileConfluenceStone s = circle(x, z, 1, 1);
            ItemStack circuit = ore("circuitGood");
            if (circuit == null || plate("Aluminium") == null || plate("Duskmetal") == null) {
                check(false, "the MV heartstone Working's items exist");
                return null;
            }
            s.setCentre(circuit);
            foci(s, plate("Aluminium"), plate("Aluminium"), plate("Duskmetal"), plate("Duskmetal"));
            start(s, "the MV heartstone Working");
            return s;
        }

        @Override
        void step(int t) {
            if (t == 40 && fizz != null) {
                // take one focus mid-way: a fizzle (no Ward Focus here, so the team takes the blow)
                plinth(
                    fizz.plinths()
                        .get(0)).setItem(null);
                check(
                    fizz.workingFociCount() == 4 && !fizz.fociIntact(),
                    "the stone sees the focus gone (started with " + fizz.workingFociCount()
                        + ", intact "
                        + fizz.fociIntact()
                        + ", in the index "
                        + com.valier.magic.confluence.CircleIndex.near(w, fizz.xCoord, y, fizz.zCoord, 10)
                            .contains(fizz)
                        + ")");
            }
            if (t > 40 && t < 45 && fizz != null) log("fizzle watch t=" + t + ": active " + fizz.active());
            if (t == 45 && fizz != null) {
                check(fizz.active() == null, "taking a focus fizzles the Working");
                check(fizz.getCentre() != null, "a fizzle keeps the centre item");
                int left = itemsOnPlinths(fizz);
                check(left == 2, "a fizzle loses half the foci (3 left on the plinths, " + left + " after)");
            }
            if (t == ConfluenceConfig.fusionTicks + 5) {
                check(
                    fusion.quintTank()
                        .getFluidAmount() >= 144 + 144,
                    "Fusion fills 144 mB a batch (" + fusion.quintTank()
                        .getFluidAmount() + " mB)");
                check("confluence.fusion".equals(fusion.active()), "Fusion starts the next batch by itself");
                fusion.stopRite();
            }
            if (t == ConfluenceConfig.workTicks + 10) {
                if (work != null) {
                    check(outputCount(work, ConfluenceContent.heartstone) == 1, "the Working makes an MV heartstone");
                    check(
                        itemsOnPlinths(work) == 0 && work.getCentre() == null,
                        "the Working takes its centre and foci");
                }
                done();
            }
        }

        @Override
        public int timeoutTicks() {
            return ConfluenceConfig.workTicks + 200;
        }
    }

    // ------------------------------------------------------------------------------------------------ hatch

    static final class Hatch extends CStep {

        TileConfluenceStone s;
        TileConfluenceHatch h;

        Hatch() {
            super(1320, 1300, 12);
        }

        @Override
        void setUp() {
            s = circle(x0, z0, 1, 1);
            w.setBlock(x0, y - 1, z0, ConfluenceContent.hatch, 0, 3);
            h = (TileConfluenceHatch) w.getTileEntity(x0, y - 1, z0);
            check(h.stone() == s && TileConfluenceHatch.near(s) == h, "the hatch finds its stone");
            s.quintTank()
                .setFluid(Quintessence.stack(0));
            s.quintTank()
                .setFluid(null);
            h.setInventorySlotContents(0, new ItemStack(ConfluenceContent.crystal, 2));
            h.setInventorySlotContents(1, ore("circuitGood"));
            ItemStack al = ore("plateAluminium"), du = ore("plateDuskmetal");
            al.stackSize = 2;
            du.stackSize = 2;
            h.setInventorySlotContents(2, al);
            h.setInventorySlotContents(3, du);
        }

        @Override
        void step(int t) {
            if (t == 10) {
                check(
                    s.quintTank()
                        .getFluidAmount() == 288 - 200, // two crystals melted in; the MV Working took 200 mB
                    "crystals in the hatch melt into the stone, then pay the Working (" + s.quintTank()
                        .getFluidAmount() + " mB)");
                check(
                    "confluence.heartstone_mv".equals(s.active()) && h.started == 1,
                    "the hatch laid out and started the MV heartstone Working (" + s.active() + ")");
            }
            if (t == ConfluenceConfig.workTicks + 30) {
                int n = 0;
                for (int i = TileConfluenceHatch.IN; i < TileConfluenceHatch.IN + TileConfluenceHatch.OUT; i++) {
                    ItemStack st = h.getStackInSlot(i);
                    if (st != null && st.getItem() == ConfluenceContent.heartstone && st.getItemDamage() == 1) n++;
                }
                check(n == 1, "the MV heartstone comes out of the hatch");
                done();
            }
        }

        @Override
        public int timeoutTicks() {
            return ConfluenceConfig.workTicks + 200;
        }
    }

    // ------------------------------------------------------------------------------------------------ wards

    static final class Wards extends CStep {

        TileConfluenceStone s;
        EntityZombie zombie;

        Wards() {
            super(1330, 1300, 24);
        }

        @Override
        void setUp() {
            s = circle(x0, z0, 5, 9);
            s.setCentre(sigil("hearthward"));
            start(s, "Hearthward");
            check(spawnDenied(x0 + 20, z0), "Hearthward refuses a monster spawn within reach");
            check(!spawnDenied(x0 + 200, z0), "... but not far away");
            s.stopRite();
            check(!spawnDenied(x0 + 20, z0), "the ward ends with the Vigil");
            s.setCentre(sigil("eventide_watch"));
            start(s, "the Eventide Watch");
            check(spawnDenied(x0 + 60, z0), "the Eventide Watch reaches 60 blocks");
            s.stopRite();
            // Kindling
            s.setCentre(sigil("kindling"));
            start(s, "Kindling");
            TileEntity te = new TileEntity();
            te.setWorldObj(w);
            te.xCoord = x0 + 12;
            te.yCoord = y;
            te.zCoord = z0;
            check(
                Math.abs(com.valier.magic.embers.tile.Accelerators.kindling(te) - ConfluenceConfig.kindlingFactor)
                    < 1e-9,
                "Kindling speeds an Embers machine within reach");
            s.stopRite();
            // Sanctuary
            s.setCentre(sigil("sanctuary"));
            start(s, "Sanctuary");
            FakePlayer p = player("ConfluenceTest", OWNER);
            p.setPosition(x0 + 5.5, y, z0 + 5.5);
            LivingHurtEvent ev = new LivingHurtEvent(p, DamageSource.generic, 10f);
            AreaEffects.EVENTS.hurt(ev); // straight to the handler: other mods' hurt hooks talk to the fake player
            check(
                Math.abs(ev.ammount - 10f * (1 - ConfluenceConfig.sanctuaryCut)) < 1e-4,
                "Sanctuary cuts the team's damage (" + ev.ammount + ")");
            s.stopRite();
            // Stillness
            zombie = new EntityZombie(w);
            zombie.setPosition(x0 + 13.5, y, z0 + 0.5);
            w.spawnEntityInWorld(zombie);
            s.setCentre(sigil("stillness"));
            start(s, "Stillness");
        }

        boolean spawnDenied(int x, int z) {
            EntityZombie zb = new EntityZombie(w);
            zb.setPosition(x + 0.5, y, z + 0.5);
            LivingSpawnEvent.CheckSpawn e = new LivingSpawnEvent.CheckSpawn(zb, w, x + 0.5f, y, z + 0.5f);
            MinecraftForge.EVENT_BUS.post(e);
            return e.getResult() == Event.Result.DENY;
        }

        @Override
        void step(int t) {
            if (t == 30) {
                check(zombie.isPotionActive(Potion.moveSlowdown), "Stillness slows a monster within reach");
                EntityEnderman em = new EntityEnderman(w);
                em.setPosition(x0 + 14.5, y, z0 + 0.5);
                EnderTeleportEvent te = new EnderTeleportEvent(em, x0 + 40, y, z0, 0);
                MinecraftForge.EVENT_BUS.post(te);
                check(te.isCanceled(), "Stillness stops a monster teleporting");
                s.stopRite();
                done();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ land

    static final class Land extends CStep {

        TileConfluenceStone green, lode, temper, shape, biome;
        int farmX, farmZ;
        long ticks0;

        Land() {
            super(1340, 1300, 44);
        }

        @Override
        void setUp() {
            // Greening: ring I, MV heartstone, wheat round it
            green = circle(x0 - 30, z0 - 30, 1, 2);
            farmX = x0 - 30 + 4;
            farmZ = z0 - 30 - 6;
            for (int dx = 0; dx < 8; dx++) for (int dz = 0; dz < 4; dz++) {
                w.setBlock(farmX + dx, y - 1, farmZ + dz, Blocks.farmland, 7, 3);
                w.setBlock(farmX + dx, y, farmZ + dz, Blocks.wheat, 0, 3);
            }
            ticks0 = Vigils.Greening.ticksGiven;
            green.setCentre(sigil("greening"));
            start(green, "Greening");
            // Lodestar
            lode = circle(x0 + 30, z0 - 30, 1, 2);
            lode.setCentre(sigil("lodestar"));
            start(lode, "Lodestar");
            for (int i = 0; i < 3; i++) {
                EntityItem e = new EntityItem(
                    w,
                    x0 + 30 + 6.5,
                    y + 0.2,
                    z0 - 30 + 0.5 + i,
                    new ItemStack(Items.apple, 2));
                e.delayBeforeCanPickup = 0;
                w.spawnEntityInWorld(e);
            }
            // Tempering
            temper = circle(x0 + 30, z0 + 30, 1, 1);
            ItemStack sword = new ItemStack(Items.iron_sword);
            SocketHosts.enableHeat(sword);
            foci(temper, sword);
            temper.setCentre(sigil("tempering"));
            start(temper, "Tempering");
            // Earthshaping: ring III, LuV heartstone, a pile to level at the first column inside the reach
            shape = circle(x0 - 30, z0 + 30, 3, 6);
            int r = shape.reach(6);
            for (int dy = 1; dy <= 3; dy++) w.setBlock(x0 - 30, y + dy, z0 + 30 - r, Blocks.dirt, 0, 3);
            ItemStack f = new ItemStack(ConfluenceContent.focus, 1, ItemConfluenceFocus.SHAPING);
            foci(shape, f);
            shape.setCentre(sigil("earthshaping"));
            start(shape, "Earthshaping (level)");
        }

        @Override
        void step(int t) {
            if (t == 30) {
                check(
                    outputCount(lode, Items.apple) == 6,
                    "Lodestar pulls dropped items into the stone (" + outputCount(lode, Items.apple) + ")");
                ItemStack sw = plinth(
                    temper.plinths()
                        .get(0)).item();
                check(
                    sw != null && SocketHosts.heat(sw) > 0,
                    "Tempering fills a socket host with heat (" + (sw == null ? -1 : SocketHosts.heat(sw)) + ")");
                int r = shape.reach(6);
                boolean gone = w.isAirBlock(x0 - 30, y + 1, z0 + 30 - r) && w.isAirBlock(x0 - 30, y + 3, z0 + 30 - r);
                check(gone, "Earthshaping levels a pile in its reach");
                check(
                    outputCount(shape, net.minecraft.item.Item.getItemFromBlock(Blocks.dirt)) == 3,
                    "... into the stone");
                shape.stopRite();
                lode.stopRite();
                temper.stopRite();
                // Earthshaping fill: a hole, cobblestone in the hatch
                for (int dy = 1; dy <= 3; dy++) w.setBlockToAir(x0 - 30, y - dy, z0 + 30 - r);
                w.setBlock(x0 - 30, y - 1, z0 + 30, ConfluenceContent.hatch, 0, 3);
                TileConfluenceHatch h = (TileConfluenceHatch) w.getTileEntity(x0 - 30, y - 1, z0 + 30);
                h.setInventorySlotContents(5, new ItemStack(Blocks.cobblestone, 8));
                ItemStack f = new ItemStack(ConfluenceContent.focus, 1, ItemConfluenceFocus.SHAPING);
                ItemConfluenceFocus.tag(f)
                    .setBoolean("Fill", true);
                foci(shape, f);
                start(shape, "Earthshaping (fill)");
                // Biome Shaping: ring IV, ZPM heartstone
                biome = circle(x0, z0, 4, 7);
            }
            if (t == 32) {
                ItemStack bf = new ItemStack(ConfluenceContent.focus, 1, ItemConfluenceFocus.BIOME);
                ItemConfluenceFocus.tag(bf)
                    .setInteger("Biome", net.minecraft.world.biome.BiomeGenBase.mushroomIsland.biomeID);
                foci(biome, bf);
                biome.setCentre(sigil("biome_shaping"));
                start(biome, "Biome Shaping");
            }
            if (t == 60) {
                int r = shape.reach(6);
                check(
                    w.getBlock(x0 - 30, y - 1, z0 + 30 - r) == Blocks.cobblestone
                        && w.getBlock(x0 - 30, y - 3, z0 + 30 - r) == Blocks.cobblestone,
                    "Earthshaping fills a hole with blocks from the hatch");
                shape.stopRite();
                int br = biome.reach(7);
                log(
                    "watch: now " + com.valier.magic.perf.MagicScheduler.INSTANCE.now()
                        + ", slipped "
                        + com.valier.magic.perf.MagicScheduler.INSTANCE.slipped
                        + "; biome runs "
                        + biome.runs
                        + " steps "
                        + biome.steps
                        + " last "
                        + biome.lastRun
                        + "; shape runs "
                        + shape.runs
                        + " steps "
                        + shape.steps
                        + " last "
                        + shape.lastRun);
                log(
                    "biome watch: active " + biome.active()
                        + ", cursor "
                        + biome.riteData()
                            .getInteger("Cur")
                        + ", columns changed "
                        + WorldRites.BiomeShaping.changed
                        + ", reach "
                        + br
                        + ", biome there "
                        + w.getBiomeGenForCoords(x0, z0 - br).biomeName);
                check(
                    w.getBiomeGenForCoords(x0, z0 - br).biomeID
                        == net.minecraft.world.biome.BiomeGenBase.mushroomIsland.biomeID,
                    "Biome Shaping changes the first column in reach");
                biome.stopRite();
            }
            if (t == 800) {
                check(
                    Vigils.Greening.ticksGiven > ticks0,
                    "Greening gives crops extra growth (" + (Vigils.Greening.ticksGiven - ticks0) + " ticks)");
                done();
            }
        }

        @Override
        public int timeoutTicks() {
            return 1000;
        }
    }

    // ------------------------------------------------------------------------------------------------ link and field

    static final class Link extends CStep {

        TileConfluenceStone a, b, field, needy;
        long items0, fluid0;

        Link() {
            super(1350, 1300, 36);
        }

        @Override
        void setUp() {
            a = circle(x0 - 16, z0, 2, 4);
            b = circle(x0 + 16, z0, 2, 4);
            ItemStack f = new ItemStack(ConfluenceContent.focus, 1, ItemConfluenceFocus.LINK);
            FakePlayer p = player("ConfluenceTest", OWNER);
            ConfluenceContent.focus.onItemUseFirst(f, p, w, b.xCoord, b.yCoord, b.zCoord, 1, 0, 0, 0);
            foci(a, f);
            a.setCentre(sigil("confluence_link"));
            items0 = WorldRites.ConfluenceLink.items;
            fluid0 = WorldRites.ConfluenceLink.fluid;
            start(a, "the Confluence Link");
            a.setInventorySlotContents(TileConfluenceStone.OUT, new ItemStack(Items.diamond, 5));
            int took = a.fill(
                net.minecraftforge.common.util.ForgeDirection.UP,
                new FluidStack(FluidRegistry.WATER, 4000),
                true);
            check(took == 4000, "a linking stone takes other fluids to send");
            // the Field
            field = circle(x0, z0 - 24, 5, 9);
            field.setCentre(sigil("confluence_field"));
            start(field, "the Confluence Field");
            needy = stone(x0, z0 + 24);
        }

        @Override
        void step(int t) {
            if (t == 30) {
                check(outputCount(b, Items.diamond) == 5, "the link carries items to the other stone");
                check(
                    b.linkOut.getFluidAmount() == 4000,
                    "the link carries fluid (" + b.linkOut.getFluidAmount() + " mB)");
                a.stopRite();
                double e0 = field.getEmber();
                check(needy.drain(100, 10, 0, false), "a stone in the Field draws on the Field's stores");
                check(Math.abs(e0 - field.getEmber() - 100) < 1e-6, "... from the Field's stone");
                field.stopRite();
                check(!needy.drain(100, 10, 0, true), "... and not once the Field stops");
                done();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ calls

    static final class Calls extends CStep {

        TileConfluenceStone call, seed;
        long called0, seeded0;

        Calls() {
            super(1360, 1300, 44);
        }

        @Override
        void setUp() {
            y = 12;
            TestArea.fill(w, x0 - half, 4, z0 - half, x0 + half, y - 1, z0 + half, Blocks.stone, 0);
            call = circle(x0 - 24, z0, 3, 5);
            ItemStack lens = new ItemStack(ConfluenceContent.focus, 1, ItemConfluenceFocus.SOUL_LENS);
            ItemConfluenceFocus.tag(lens)
                .setString("Mob", "Zombie");
            foci(call, lens);
            call.setCentre(sigil("calling"));
            called0 = WorldRites.MobCalling.called;
            start(call, "the Calling");
            // Ore Seeding: a copper ore bound by hand
            seed = circle(x0 + 20, z0, 4, 8);
            boolean placed = OreManager
                .setOreForWorldGen(w, x0 + 20, y - 4, z0 + 12, StoneType.Stone, Materials.Copper, false);
            check(placed, "a copper ore to bind the focus to");
            ItemStack f = new ItemStack(ConfluenceContent.focus, 1, ItemConfluenceFocus.ORE);
            FakePlayer p = player("ConfluenceTest", OWNER);
            ConfluenceContent.focus.onItemUseFirst(f, p, w, x0 + 20, y - 4, z0 + 12, 1, 0, 0, 0);
            check(
                f.hasTagCompound() && f.getTagCompound()
                    .hasKey("Block"),
                "the Ore Seed Focus takes the ore");
            foci(seed, f);
            seed.setCentre(sigil("ore_seeding"));
            seeded0 = OreSeeding.seeded;
            start(seed, "Ore Seeding");
            // Veinsight (a Binding: done at once)
            TileConfluenceStone v = circle(x0, z0 + 30, 2, 3);
            v.setCentre(sigil("veinsight"));
            WorldRites.Veinsight.lastFound = -1;
            start(v, "Veinsight");
            if (Loader.isModLoaded("visualprospecting")) check(
                WorldRites.Veinsight.lastFound >= 0,
                "Veinsight asks VisualProspecting for veins (" + WorldRites.Veinsight.lastFound + ")");
            check(v.active() == null, "a Binding ends at once");
        }

        @Override
        public void cleanup() {
            super.cleanup();
            if (w != null) TestArea.clear(w, x0 - half, 4, z0 - half, x0 + half, y - 1, z0 + half);
        }

        @Override
        void step(int t) {
            if (t == 30) {
                check(WorldRites.MobCalling.called > called0, "the Calling calls a monster");
                int zombies = w
                    .getEntitiesWithinAABB(
                        EntityZombie.class,
                        net.minecraft.util.AxisAlignedBB
                            .getBoundingBox(x0 - 44, y - 2, z0 - 20, x0 - 4, y + 4, z0 + 20))
                    .size();
                check(zombies >= 1, "... of the lens's kind, near the circle (" + zombies + ")");
                call.stopRite();
            }
            if (t == 30 + ConfluenceConfig.oreSeedEvery * 6) {
                check(
                    OreSeeding.seeded > seeded0,
                    "Ore Seeding grows ore into the stone (" + (OreSeeding.seeded - seeded0) + ")");
                seed.stopRite();
                done();
            }
        }

        @Override
        public int timeoutTicks() {
            return 60 + ConfluenceConfig.oreSeedEvery * 8;
        }
    }

    // ------------------------------------------------------------------------------------------------ claims

    static final class Claims extends CStep {

        TileConfluenceStone shape, call;
        long called0;
        int r;

        Claims() {
            super(1370, 1300, 40);
        }

        @Override
        void setUp() {
            shape = circle(x0, z0, 3, 6);
            r = shape.reach(6);
            int bz = z0 - r;
            for (int dy = 1; dy <= 2; dy++) w.setBlock(x0, y + dy, bz, Blocks.dirt, 0, 3);
            ClaimCheck.TEST_CLAIMS.put(w.provider.dimensionId + ":" + (x0 >> 4) + ":" + (bz >> 4), "team:someone-else");
            check(!shape.canChange(x0, y + 1, bz), "the circle may not change another team's claim");
            ClaimCheck.TEST_CLAIMS.put(w.provider.dimensionId + ":" + (x0 >> 4) + ":" + ((bz >> 4) + 3), TEAM);
            check(shape.canChange(x0, y + 1, ((bz >> 4) + 3) << 4), "... but may change the owner's own claim");
            foci(shape, new ItemStack(ConfluenceContent.focus, 1, ItemConfluenceFocus.SHAPING));
            shape.setCentre(sigil("earthshaping"));
            start(shape, "Earthshaping next to a claim");
            // the Calling with every chunk round it claimed by another team
            call = circle(x0 + 20, z0 + 20, 3, 5);
            for (int ccx = ((x0 + 20) >> 4) - 2; ccx <= ((x0 + 20) >> 4) + 2; ccx++)
                for (int ccz = ((z0 + 20) >> 4) - 2; ccz <= ((z0 + 20) >> 4) + 2; ccz++)
                    ClaimCheck.TEST_CLAIMS.put(w.provider.dimensionId + ":" + ccx + ":" + ccz, "team:someone-else");
            ItemStack lens = new ItemStack(ConfluenceContent.focus, 1, ItemConfluenceFocus.SOUL_LENS);
            ItemConfluenceFocus.tag(lens)
                .setString("Mob", "Zombie");
            foci(call, lens);
            call.setCentre(sigil("calling"));
            called0 = WorldRites.MobCalling.called;
            start(call, "the Calling in another team's land");
        }

        @Override
        void step(int t) {
            if (t == 30) {
                check(
                    w.getBlock(x0, y + 1, z0 - r) == Blocks.dirt && w.getBlock(x0, y + 2, z0 - r) == Blocks.dirt,
                    "Earthshaping leaves another team's claim alone");
                check(WorldRites.MobCalling.called == called0, "the Calling calls nothing in another team's claim");
                shape.stopRite();
                call.stopRite();
                done();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ Valier Tweaks

    /**
     * Valier pipes and barrels with the circle: a Barrel Controller feeds Quintessence Crystals to the Confluence Hatch
     * (Request from Provide), a pipe takes a Working's result out of the hatch into a barrel, and a fluid pipe carries
     * Quintessence from one stone into another.
     */
    static final class Vt extends CStep {

        TileConfluenceStone s, a, b;
        TileConfluenceHatch h;
        TileEntity crystalBarrel, outBarrel;
        boolean skip;

        Vt() {
            super(1380, 1300, 20);
        }

        @Override
        void setUp() throws Exception {
            if (!com.valier.magic.compat.ValierTweaks.loaded()) {
                log("Valier Tweaks is not loaded: skipped");
                skip = true;
                done();
                return;
            }
            s = circle(x0, z0, 1, 1);
            s.quintTank()
                .setFluid(null);
            w.setBlock(x0 + 1, y, z0, ConfluenceContent.hatch, 0, 3);
            h = (TileConfluenceHatch) w.getTileEntity(x0 + 1, y, z0);
            // crystals: barrel -> controller -> pipe (Provide / Request) -> hatch -> the stone's tank
            TileEntity p1 = com.valier.magic.compat.ValierTweaks.pipe(w, x0 + 1, y + 1, z0, false, 0, OWNER);
            com.valier.magic.compat.ValierTweaks.barrelController(w, x0 + 1, y + 2, z0);
            crystalBarrel = com.valier.magic.compat.ValierTweaks.barrel(w, x0 + 1, y + 3, z0, 0, OWNER);
            check(
                com.valier.magic.compat.ValierTweaks.seed(crystalBarrel, new ItemStack(ConfluenceContent.crystal, 4))
                    == 4
                    && com.valier.magic.compat.ValierTweaks
                        .face(p1, net.minecraftforge.common.util.ForgeDirection.UP, "PROVIDE", null, 0)
                    && com.valier.magic.compat.ValierTweaks.face(
                        p1,
                        net.minecraftforge.common.util.ForgeDirection.DOWN,
                        "REQUEST",
                        new ItemStack(ConfluenceContent.crystal),
                        2),
                "the hatch's pipe face requests crystals from a Barrel Controller (its barrel holds 4)");
            // results: hatch output -> pipe -> barrel
            h.offerOutput(new ItemStack(ConfluenceContent.heartstone, 1, 1));
            TileEntity p2 = com.valier.magic.compat.ValierTweaks.pipe(w, x0 + 1, y, z0 - 1, false, 0, OWNER);
            outBarrel = com.valier.magic.compat.ValierTweaks.barrel(w, x0 + 1, y + 1, z0 - 1, 0, OWNER);
            check(
                com.valier.magic.compat.ValierTweaks.seed(outBarrel, new ItemStack(ConfluenceContent.heartstone, 1, 1))
                    == 1
                    && com.valier.magic.compat.ValierTweaks
                        .face(p2, net.minecraftforge.common.util.ForgeDirection.SOUTH, "EXTRACT", null, 0)
                    && com.valier.magic.compat.ValierTweaks
                        .face(p2, net.minecraftforge.common.util.ForgeDirection.UP, "INSERT", null, 0),
                "a pipe pulls the hatch's results into a barrel");
            // fluid: stone a's Quintessence -> fluid pipe -> stone b
            a = stone(x0 + 10, z0);
            a.quintTank()
                .fill(Quintessence.stack(4000), true);
            TileEntity p3 = com.valier.magic.compat.ValierTweaks.pipe(w, x0 + 10, y, z0 + 1, true, 0, OWNER);
            w.setBlock(x0 + 10, y + 1, z0 + 1, ConfluenceContent.stone, 0, 3);
            b = (TileConfluenceStone) w.getTileEntity(x0 + 10, y + 1, z0 + 1);
            stones.add(b);
            check(
                com.valier.magic.compat.ValierTweaks
                    .face(p3, net.minecraftforge.common.util.ForgeDirection.NORTH, "EXTRACT", null, 0)
                    && com.valier.magic.compat.ValierTweaks
                        .face(p3, net.minecraftforge.common.util.ForgeDirection.UP, "INSERT", null, 0),
                "a fluid pipe pulls Quintessence from one stone into another");
        }

        @Override
        void step(int t) throws Exception {
            if (skip || t < 200) return;
            check(
                s.quintTank()
                    .getFluidAmount() >= 288,
                "crystals from the Barrel Controller melt into the stone (" + s.quintTank()
                    .getFluidAmount() + " mB)");
            long out = com.valier.magic.compat.ValierTweaks.count(outBarrel, ConfluenceContent.heartstone);
            check(out == 2, "the hatch's result went into the barrel (" + out + ")");
            check(
                b.quintTank()
                    .getFluidAmount() > 0,
                "Quintessence flowed through the pipe (" + b.quintTank()
                    .getFluidAmount() + " mB)");
            done();
        }

        @Override
        public void cleanup() {
            super.cleanup();
            if (w != null) TestArea.clear(w, x0 - half, y, z0 - half, x0 + half, y + 6, z0 + half);
        }
    }

    // ------------------------------------------------------------------------------------------------ perf

    static final class Perf extends CStep {

        Perf() {
            super(1400, 1400, 72);
        }

        @Override
        int chunkReach() {
            return 6;
        }

        @Override
        void setUp() {
            int n = 0;
            for (int i = 0; i < 8; i++) for (int j = 0; j < 8; j++) {
                int x = ((cx - 4 + i) << 4) + 8, z = ((cz - 4 + j) << 4) + 8;
                TileConfluenceStone s = circle(x, z, 1, 2);
                s.setCentre(sigil(n < 48 ? "hearthward" : "greening"));
                if (s.tryStart(null) == null) n++;
            }
            check(n == 64, "64 circles running (" + n + ")");
        }

        @Override
        void step(int t) {
            if (t == 300) {
                double[] c = Cost.stats("Confluence Circles");
                log(
                    String.format(
                        "perf: 64 circles: %.4f ms a tick (10 s), %.4f (minute), worst %.3f ms",
                        c[0],
                        c[1],
                        c[2]));
                check(c[0] < 0.2, String.format("64 running circles cost under 0.2 ms a tick (%.4f)", c[0]));
                done();
            }
        }

        @Override
        public int timeoutTicks() {
            return 400;
        }
    }
}
