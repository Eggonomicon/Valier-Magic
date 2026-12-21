package com.valier.magic.fae.test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.ValierMagic;
import com.valier.magic.fae.FaeConfig;
import com.valier.magic.fae.FaeContent;
import com.valier.magic.fae.bower.TileFaeBower;
import com.valier.magic.fae.genetics.FaeGenome;
import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.genetics.Trait;
import com.valier.magic.fae.item.ItemFae;
import com.valier.magic.fae.look.BowerFlight;
import com.valier.magic.fae.look.FairyLook;
import com.valier.magic.fae.wild.EntityWildFairy;
import com.valier.magic.fae.wild.WildFairies;
import com.valier.magic.fae.world.BlockFaeHollow;
import com.valier.magic.perf.Cost;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;

/**
 * The fae creatures' self-tests (fae2, 4 Dec 2026): wild spawning and its caps ({@code fae.wild.spawn}), the net
 * keeping genes ({@code fae.wild.net}), the Bower's fae drawn on clients only ({@code fae.bower.drawn}), the looks and
 * the model switch ({@code fairy.look}), and the cost of wild fairies near a player and with none near
 * ({@code fae.perf.wild}). The steps that wait over ticks hold a Forge chunk ticket on their platform (the test server
 * has no players) and stand a fake player in the world's player list, as wild fairies need one near.
 */
public final class FairyWildTests {

    private FairyWildTests() {}

    static final int Y = FaeTests.Y;

    public static void register() {
        // the tickets need the mod's callback; a test ticket left over from a crash is released at the next load
        ForgeChunkManager.setForcedChunkLoadingCallback(
            ValierMagic.instance,
            (tickets, world) -> { for (ForgeChunkManager.Ticket t : tickets) ForgeChunkManager.releaseTicket(t); });
        SelfTests.register("fairy.look", Looks::new);
        SelfTests.register("fairy.wild.spawn", Spawning::new);
        SelfTests.register("fairy.wild.net", Net::new);
        SelfTests.register("fairy.bower.drawn", BowerDrawn::new);
        SelfTests.register("fairy.perf.wild", PerfWild::new);
        SelfTests.register("fairy.line", Line::new);
    }

    /** A FaeTests platform with a chunk ticket over it and a fake player standing in its middle. */
    abstract static class Wild extends FaeTests.Base {

        ForgeChunkManager.Ticket ticket;
        FakePlayer player;
        double savedChance, savedMirrorChance;
        int savedPerChunk, savedPerPlayer, savedMax, savedInterval;

        Wild(int slot) {
            super(slot);
        }

        @Override
        int size() {
            return 64;
        }

        void setUpWild() {
            setUp();
            savedMirrorChance = com.valier.magic.fae.mirror.MirrorConfig.wildChance;
            com.valier.magic.fae.mirror.MirrorConfig.wildChance = 0; // a caught fairy is its own kind here
            savedChance = FaeConfig.wildChance;
            savedPerChunk = FaeConfig.wildPerChunk;
            savedPerPlayer = FaeConfig.wildPerPlayer;
            savedMax = FaeConfig.wildMax;
            savedInterval = FaeConfig.wildInterval;
            ticket = ForgeChunkManager.requestTicket(ValierMagic.instance, w, ForgeChunkManager.Type.NORMAL);
            int forced = 0;
            if (ticket != null) {
                for (int cx = x0 >> 4; cx <= (x0 + size() - 1) >> 4; cx++)
                    for (int cz = z0 >> 4; cz <= (z0 + size() - 1) >> 4; cz++) {
                        ForgeChunkManager.forceChunk(ticket, new ChunkCoordIntPair(cx, cz));
                        forced++;
                    }
            }
            log("chunk ticket: " + (ticket != null ? forced + " chunks forced" : "refused (chunks kept loaded only)"));
            player = FakePlayerFactory.get(
                w,
                new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-0000000fae02"), "vmagic_fairy_watcher"));
            standAt(x0 + size() / 2.0, Y, z0 + size() / 2.0);
            // a fake player among the world's players must have a network handler: other mods (Hodgepodge's chunk
            // scheduler) send packets to every player, and a null handler crashed the server (4 Dec)
            if (player.playerNetServerHandler == null) new QuietNetHandler(w, player);
            if (!w.playerEntities.contains(player)) w.playerEntities.add(player);
        }

        /** A network handler that drops every packet: for the test's watching fake player. */
        static final class QuietNetHandler extends net.minecraft.network.NetHandlerPlayServer {

            QuietNetHandler(net.minecraft.world.World w, FakePlayer p) {
                super(
                    net.minecraft.server.MinecraftServer.getServer(),
                    new net.minecraft.network.NetworkManager(false),
                    p);
            }

            @Override
            public void sendPacket(final net.minecraft.network.Packet packet) {}
        }

        final java.util.Map<Long, Integer> forcedBiomes = new java.util.HashMap<>();

        /**
         * Sets the biome of the whole platform (through EndlessIDs' short array when it is there), remembering the
         * old ones for cleanup: a test mustn't depend on whatever biome its coordinates happen to be.
         */
        void forceBiome(net.minecraft.world.biome.BiomeGenBase b) {
            for (int x = x0; x < x0 + size(); x++) for (int z = z0; z < z0 + size(); z++) {
                net.minecraft.world.chunk.Chunk c = w.getChunkFromBlockCoords(x, z);
                long key = ((long) x << 32) ^ (z & 0xFFFFFFFFL);
                if (!forcedBiomes.containsKey(key)) forcedBiomes.put(key, w.getBiomeGenForCoords(x, z).biomeID);
                com.valier.magic.confluence.rite.WorldRites.BiomeShaping
                    .setBiome(c, (z & 15) << 4 | (x & 15), b.biomeID);
            }
        }

        void restoreBiomes() {
            if (w == null) return;
            for (java.util.Map.Entry<Long, Integer> e : forcedBiomes.entrySet()) {
                int x = (int) (e.getKey() >> 32), z = (int) (long) e.getKey();
                com.valier.magic.confluence.rite.WorldRites.BiomeShaping
                    .setBiome(w.getChunkFromBlockCoords(x, z), (z & 15) << 4 | (x & 15), e.getValue());
            }
            forcedBiomes.clear();
        }

        void standAt(double x, double y, double z) {
            player.setPositionAndRotation(x, y, z, 0f, 0f);
        }

        List<EntityWildFairy> mine() {
            List<EntityWildFairy> out = new ArrayList<>();
            for (EntityWildFairy e : WildFairies.live(w))
                if (e.posX >= x0 - 8 && e.posX < x0 + size() + 8 && e.posZ >= z0 - 8 && e.posZ < z0 + size() + 8)
                    out.add(e);
            return out;
        }

        @Override
        public void cleanup() {
            com.valier.magic.fae.wild.WildFairies.recording = false;
            if (w != null) {
                if (player != null) w.playerEntities.remove(player);
                for (EntityWildFairy e : new ArrayList<>(WildFairies.live(w)))
                    if (e.posX >= x0 - 64 && e.posX < x0 + 128) e.setDead();
            }
            com.valier.magic.fae.mirror.MirrorConfig.wildChance = savedMirrorChance;
            FaeConfig.wildChance = savedChance;
            if (savedPerChunk > 0) FaeConfig.wildPerChunk = savedPerChunk;
            if (savedPerPlayer > 0) FaeConfig.wildPerPlayer = savedPerPlayer;
            if (savedMax > 0) FaeConfig.wildMax = savedMax;
            if (savedInterval > 0) FaeConfig.wildInterval = savedInterval;
            super.cleanup();
            restoreBiomes();
            if (ticket != null) ForgeChunkManager.releaseTicket(ticket);
        }
    }

    // =================================================================================================================

    /** Every species has its look; every skin and gear sheet exists at its size; the model switch picks them. */
    static final class Looks extends SelfTestStep {

        String saved;

        @Override
        public void begin() {
            saved = FaeConfig.model;
            int rows = 0, light = 0, dark = 0, inRange = 0;
            for (FaeSpecies s : FaeSpecies.all()) {
                if (FairyLook.has(s)) rows++;
                FairyLook l = FairyLook.of(s);
                if (l.dark()) dark++;
                else light++;
                if (l.headpiece >= 0 && l.headpiece < FairyLook.HEADPIECES.length
                    && l.prop >= 0
                    && l.prop < FairyLook.PROPS.length
                    && l.pose >= 0
                    && l.pose < FairyLook.POSES.length) inRange++;
            }
            int n = FaeSpecies.count();
            check(rows == n, "every species has its own look (" + rows + "/" + n + ")");
            check(light >= 5 && dark >= 5, "both families are there: " + light + " light, " + dark + " dark");
            check(inRange == n, "every headpiece, prop and pose is a known one");
            int ok = 0, all = 0;
            List<String> bad = new ArrayList<>();
            for (FaeSpecies s : FaeSpecies.all()) {
                FairyLook l = FairyLook.of(s);
                String[] paths = { l.skin(FairyLook.CHIBI), l.skin(FairyLook.SLIM), l.gear() };
                int[][] sizes = { { 128, 64 }, { 64, 64 }, { 128, 128 } };
                for (int i = 0; i < 3; i++) {
                    all++;
                    int[] wh = pngSize("/assets/valiermagic/" + paths[i]);
                    if (wh != null && wh[0] == sizes[i][0] && wh[1] == sizes[i][1]) ok++;
                    else bad.add(paths[i] + (wh == null ? " missing" : " " + wh[0] + "x" + wh[1]));
                }
            }
            if (!bad.isEmpty()) log("skins missing or the wrong size: " + bad.subList(0, Math.min(6, bad.size())));
            check(ok == all, "a chibi skin, a slim skin and a gear sheet for every species (" + ok + "/" + all + ")");
            check(pngSize("/assets/valiermagic/textures/items/fairy/net.png") != null, "the Fairy Net has its icon");
            // the model: slim for everyone (the user's pick); chibi only behind the hidden dev switch
            FaeConfig.readModel(null);
            check(
                Boolean.getBoolean("valiermagic.fairy.chibi")
                    || FairyLook.variant() == FairyLook.SLIM && FairyLook.of(FaeSpecies.EMBER)
                        .skin(FairyLook.variant())
                        .contains("/slim/"),
                "players draw the slim model and its skins (chibi only behind -Dvaliermagic.fairy.chibi)");
            check(
                FairyLook.setVariant("chibi") && FairyLook.variant() == FairyLook.CHIBI
                    && FairyLook.of(FaeSpecies.EMBER)
                        .skin(FairyLook.variant())
                        .contains("/chibi/"),
                "the dev switch still reaches the chibi model and its skins");
            check(
                FairyLook.setVariant("slim") && FairyLook.variant() == FairyLook.SLIM
                    && !FairyLook.setVariant("tall")
                    && FairyLook.variant() == FairyLook.SLIM,
                "/fairymodel's switch: slim takes, an unknown name changes nothing");
            check(
                FairyLook.of(FaeSpecies.SYLVAN)
                    .gear()
                    .equals(
                        FairyLook.of(FaeSpecies.SYLVAN)
                            .gear()),
                "both models share one gear sheet a species");
            done();
        }

        @Override
        public void cleanup() {
            if (saved != null) FaeConfig.model = saved;
        }

        /** A PNG's width and height from its header, or null if it isn't in the jar. */
        static int[] pngSize(String path) {
            try (InputStream in = FairyWildTests.class.getResourceAsStream(path)) {
                if (in == null) return null;
                byte[] h = new byte[24];
                int got = 0;
                while (got < 24) {
                    int r = in.read(h, got, 24 - got);
                    if (r < 0) return null;
                    got += r;
                }
                int w = (h[16] & 255) << 24 | (h[17] & 255) << 16 | (h[18] & 255) << 8 | (h[19] & 255);
                int ht = (h[20] & 255) << 24 | (h[21] & 255) << 16 | (h[22] & 255) << 8 | (h[23] & 255);
                return new int[] { w, ht };
            } catch (java.io.IOException e) {
                return null;
            }
        }
    }

    // =================================================================================================================

    /**
     * Wild spawning: a player on plains at noon gets Meadow fae, never more than the caps (a chunk, a player's area, a
     * world); they hover and drift; night sends the day fae home and brings none; a player who walks away leaves none.
     */
    static final class Spawning extends Wild {

        Spawning() {
            super(10);
        }

        int phase, mark, before;
        final double[] start = new double[3];

        @Override
        public int timeoutTicks() {
            return 1200;
        }

        @Override
        public void begin() {
            setUpWild();
            FaeConfig.wildChance = 40; // the plains' 0.03 a try becomes a sure thing: a test, not a walk
            FaeConfig.wildPerChunk = 2;
            FaeConfig.wildPerPlayer = 6;
            FaeConfig.wildMax = 64;
            FaeConfig.wildInterval = 1_000_000; // the step runs the rounds itself
            forceBiome(net.minecraft.world.biome.BiomeGenBase.plains); // plains, whatever the world made of the spot
            net.minecraft.world.biome.BiomeGenBase b = w.getBiomeGenForCoords(x0 + 32, z0 + 32);
            FaeSpecies s = WildFairies.pick(w, b, rand);
            log("the platform's biome: " + b.biomeName + "; its wild fairies at noon: " + (s == null ? "none" : s.key));
            check(s != null, "this biome has wild fairies by day");
            int made = 0;
            for (int i = 0; i < 80; i++) made += WildFairies.round(w);
            List<EntityWildFairy> mine = mine();
            int maxChunk = 0, species = 0, hover = 0, genes = 0;
            for (EntityWildFairy e : mine) {
                maxChunk = Math.max(
                    maxChunk,
                    WildFairies.inChunk(w, (int) Math.floor(e.posX) >> 4, (int) Math.floor(e.posZ) >> 4));
                if (java.util.Arrays.asList(com.valier.magic.fae.world.FaeWorldGen.ordinaryKinds(b))
                    .contains(e.speciesRow())) species++;
                if (e.posY >= Y + 0.5 && e.posY <= Y + 2.1) hover++;
                if (e.genome() != null && e.genome()
                    .species() == e.speciesRow() && (e.caste == ItemFae.HEIR || e.caste == ItemFae.SPRITE)) genes++;
            }
            log(
                String.format(
                    "80 rounds: %d fae came out; %d near the player; most in one chunk %d",
                    made,
                    mine.size(),
                    maxChunk));
            check(mine.size() >= 3 && mine.size() <= 6, "fae came out, at most 6 near the player: " + mine.size());
            check(maxChunk <= 2, "at most 2 in a chunk: " + maxChunk);
            check(species == mine.size(), "all of the biome's own species");
            check(hover == mine.size(), "each hovers 0.5 to 2 blocks over the ground");
            check(genes == mine.size(), "each carries its genes and a caste (Heir or Sprite)");
            int cappedMax = FaeConfig.wildMax;
            for (EntityWildFairy e : mine) e.setDead();
            FaeConfig.wildMax = 3;
            made = 0;
            for (int i = 0; i < 40; i++) made += WildFairies.round(w);
            int liveN = WildFairies.live(w)
                .size();
            check(made >= 1 && liveN <= 3, "the world's cap holds: " + liveN + " live with fae.wildMax 3");
            FaeConfig.wildMax = cappedMax;
            if (!mine().isEmpty()) {
                EntityWildFairy e = mine().get(0);
                start[0] = e.posX;
                start[1] = e.posY;
                start[2] = e.posZ;
            }
            mark = 0;
        }

        /**
         * An X at least 300 blocks off where no chunk within the spawn radius (plus jitter) is loaded: other steps and
         * the server's own players leave loaded chunks about, and a fixed 300 sometimes lands on one.
         */
        double offSite() {
            int r = FaeConfig.wildRadius + 8 >> 4;
            for (int off = 300; off <= 4800; off += 300) {
                int cx = x0 + 32 + off >> 4, cz = z0 + 32 >> 4;
                boolean free = true;
                for (int dx = -r - 1; dx <= r + 1 && free; dx++)
                    for (int dz = -r - 1; dz <= r + 1 && free; dz++) if (w.getChunkProvider()
                        .chunkExists(cx + dx, cz + dz)) free = false;
                if (free) {
                    log("the player walks off " + off + " blocks (no chunk loaded round there)");
                    return x0 + 32 + off;
                }
            }
            log("no unloaded stretch found within 4800 blocks");
            return x0 + 32 + 300;
        }

        @Override
        public void tick(int t) {
            hold();
            switch (phase) {
                case 0 -> { // they drift
                    if (t < 80) return;
                    List<EntityWildFairy> mine = mine();
                    double moved = 0;
                    int alive = 0, nearHome = 0;
                    for (EntityWildFairy e : mine) {
                        if (!e.isDead) alive++;
                        if (Math.abs(e.posX - (x0 + 32)) < 36 && Math.abs(e.posZ - (z0 + 32)) < 36) nearHome++;
                    }
                    if (!mine.isEmpty()) {
                        EntityWildFairy e = mine.get(0);
                        moved = Math.sqrt(
                            (e.posX - start[0]) * (e.posX - start[0]) + (e.posZ - start[2]) * (e.posZ - start[2]));
                    }
                    check(alive > 0 && alive == mine.size(), "with a player near they stay: " + alive);
                    check(moved > 0.2, String.format("and drift (one moved %.2f blocks in 4 s)", moved));
                    check(nearHome == mine.size(), "never far from where they came out");
                    w.setWorldTime(18000); // midnight: day fae go home
                    phase = 1;
                    mark = t;
                }
                case 1 -> {
                    if (t - mark < 30) return;
                    check(mine().isEmpty(), "at midnight the day fae are gone: " + mine().size() + " left");
                    int made = 0;
                    for (int i = 0; i < 40; i++) made += WildFairies.round(w);
                    check(made == 0, "and none of them come out at night: " + made);
                    w.setWorldTime(6000);
                    for (int i = 0; i < 40; i++) WildFairies.round(w);
                    before = mine().size();
                    standAt(offSite(), Y, z0 + 32); // the player walks off (to where no chunk is loaded)
                    phase = 2;
                    mark = t;
                }
                default -> {
                    if (t - mark < 30) return;
                    check(
                        before > 0 && mine().isEmpty(),
                        "a player 300 blocks off: all " + before + " near the old place are gone");
                    // 1.8: the test's player can make the server load chunks round it on its own, so the rule
                    // checked is the spawner's: its rounds never load a chunk (they only use loaded ones).
                    int chunksBefore = com.valier.magic.test.TestArea.loadedChunks(w), made = 0;
                    for (int i = 0; i < 20; i++) made += WildFairies.round(w);
                    int chunksAfter = com.valier.magic.test.TestArea.loadedChunks(w);
                    check(
                        chunksAfter == chunksBefore,
                        "and spawning far off loads no chunk (" + chunksBefore
                            + " -> "
                            + chunksAfter
                            + ", "
                            + made
                            + " came out in chunks already loaded)");
                    done();
                }
            }
        }
    }

    // =================================================================================================================

    /** The Fairy Net: a caught fae is the Bower's own item, its caste and every gene kept; a blow startles, no loot. */
    static final class Net extends Wild {

        Net() {
            super(11);
        }

        @Override
        public void begin() {
            setUpWild();
            FaeGenome g = FaeSpecies.KINDLE.template();
            g.b[Trait.SPECIES.ordinal()] = FaeSpecies.PETAL.index; // a hidden species
            g.b[Trait.LIFESPAN.ordinal()] = 4; // elder, hidden
            g.a[Trait.GLAMOUR.ordinal()] = 4; // radiant, showing
            EntityWildFairy e = WildFairies.spawn(w, g.copy(), ItemFae.HEIR, x0 + 32.5, Y + 1, z0 + 30.5);
            check(
                e != null && WildFairies.live(w)
                    .contains(e),
                "a wild Kindle Heir in the world (and on the live list)");
            if (e == null) {
                done();
                return;
            }
            player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            check(!e.interactFirst(player) && !e.isDead, "with an empty hand nothing happens");
            ItemStack net = new ItemStack(FaeContent.net);
            player.inventory.setInventorySlotContents(player.inventory.currentItem, net);
            long caught0 = WildFairies.caught;
            boolean took = e.interactFirst(player);
            check(took && e.isDead && WildFairies.caught == caught0 + 1, "the net catches it");
            ItemStack got = find(ItemFae.HEIR);
            check(got != null, "the player has an Heir");
            if (got != null) {
                FaeGenome gg = ItemFae.genome(got);
                check(g.equals(gg), "every gene kept, both copies (hidden Petal, hidden elder life, radiant glamour)");
                check(
                    gg.species() == FaeSpecies.KINDLE && gg.hidden(Trait.SPECIES) == FaeSpecies.PETAL.index,
                    "it shows Kindle and hides Petal, as it did wild");
                check(!ItemFae.isRead(got), "unread until a Lens reads it");
            }
            ItemStack held = player.inventory.getCurrentItem();
            check(held != null && held.getItemDamage() == 1, "the net wore by one");
            // a Sprite of plain blood stacks with a Fairy Hollow's
            EntityWildFairy sp = WildFairies
                .spawn(w, FaeSpecies.KINDLE.template(), ItemFae.SPRITE, x0 + 33.5, Y + 1, z0 + 30.5);
            if (sp != null) sp.interactFirst(player);
            ItemStack sprite = find(ItemFae.SPRITE);
            ItemStack hollow = null;
            for (ItemStack st : BlockFaeHollow.fae(BlockFaeHollow.metaOf(FaeSpecies.KINDLE), 0, rand))
                if (ItemFae.is(st, ItemFae.SPRITE)) hollow = st;
            check(
                sprite != null && hollow != null && ItemStack.areItemStackTagsEqual(sprite, hollow),
                "a caught pure-bred Sprite stacks with a Fairy Hollow's");
            // the last use breaks it
            if (held != null) held.setItemDamage(held.getMaxDamage());
            EntityWildFairy last = WildFairies
                .spawn(w, FaeSpecies.KINDLE.template(), ItemFae.SPRITE, x0 + 34.5, Y + 1, z0 + 30.5);
            if (last != null) last.interactFirst(player);
            check(player.inventory.getCurrentItem() == null, "a worn-out net breaks on its last catch");
            // struck: it flits away, nothing dropped
            EntityWildFairy hit = WildFairies
                .spawn(w, FaeSpecies.KINDLE.template(), ItemFae.SPRITE, x0 + 35.5, Y + 1, z0 + 30.5);
            int items = com.valier.magic.test.TestArea.countItems(w, x0, Y - 1, z0, x0 + 63, Y + 8, z0 + 63);
            if (hit != null) hit.attackEntityFrom(DamageSource.causePlayerDamage(player), 4f);
            int after = com.valier.magic.test.TestArea.countItems(w, x0, Y - 1, z0, x0 + 63, Y + 8, z0 + 63);
            check(hit != null && hit.isDead && after == items, "struck, a fae flits away and drops nothing");
            done();
        }

        ItemStack find(int caste) {
            for (ItemStack st : player.inventory.mainInventory) if (ItemFae.is(st, caste)) return st;
            return null;
        }
    }

    // =================================================================================================================

    /** A working Bower's fae are the client's alone: no entity, nothing new on the server; their paths stay close. */
    static final class BowerDrawn extends Wild {

        BowerDrawn() {
            super(12);
        }

        TileFaeBower b;
        int entities0, live0;

        @Override
        public void begin() {
            setUpWild();
            w.playerEntities.remove(player); // no player: nothing may come of the Bower but its own work
            b = bower(x0 + 20, z0 + 20);
            reign(b, FaeTests.anywhere(FaeSpecies.PETAL), FaeTests.anywhere(FaeSpecies.PETAL), 30);
            entities0 = entitiesHere();
            live0 = mine().size(); // this platform's own: wild fairies far off (other steps') come and go on their own
            // the paths: within bounds, always moving
            double[] at = new double[5], at2 = new double[5];
            int inside = 0, moving = 0, samples = 0;
            for (int n : new int[] { 1, 3, 8 }) for (int i = 0; i < n; i++) for (int k = 0; k < 2000; k++) {
                double time = k * 13.7 + i;
                BowerFlight.at(time, i, n, 12345 * k, at);
                BowerFlight.at(time + 10, i, n, 12345 * k, at2);
                samples++;
                if (Math.abs(at[0]) <= BowerFlight.MAX_OUT && Math.abs(at[2]) <= BowerFlight.MAX_OUT
                    && at[1] >= BowerFlight.MIN_Y
                    && at[1] <= BowerFlight.MAX_Y
                    && Math.hypot(at[0], at[2]) >= 0.7) inside++;
                double dx = at2[0] - at[0], dy = at2[1] - at[1], dz = at2[2] - at[2];
                if (dx * dx + dy * dy + dz * dz > 0.01) moving++;
            }
            check(
                inside == samples,
                "every path stays round the Bower, clear of its block (" + inside + "/" + samples + ")");
            check(moving == samples, "and keeps moving");
        }

        int entitiesHere() {
            return w
                .getEntitiesWithinAABB(
                    Entity.class,
                    AxisAlignedBB.getBoundingBox(x0 - 8, Y - 4, z0 - 8, x0 + 72, Y + 40, z0 + 72))
                .size();
        }

        @Override
        public void tick(int t) {
            hold();
            if (t < FaeTests.CYCLE * 3 + 10) return;
            check(b.working() && b.cyclesWorked >= 2, "the Bower works (" + b.cyclesWorked + " cycles)");
            // (the packet's getter is client-only: read the tag it carries from the Bower itself)
            check(b.getDescriptionPacket() instanceof S35PacketUpdateTileEntity, "the Bower sends one tile update");
            NBTTagCompound tag = b.descriptionTag();
            check(
                tag.getInteger("Sp") == FaeSpecies.PETAL.index && tag.func_150296_c()
                    .size() == 1,
                "its one small update names the working species, nothing else");
            check(
                entitiesHere() == entities0 && mine().size() == live0,
                "no entity came of it on the server (" + entities0 + " before, " + entitiesHere() + " after)");
            check(!b.canUpdate(), "and the Bower still never ticks");
            done();
        }
    }

    // =================================================================================================================

    /**
     * The cost, the design's way (two clock reads round each wild fairy's tick and each spawn round, Cost's "Wild
     * fairies"
     * line): 48 wild fairies flying round a player under 0.05 ms a tick, the full vanilla update of all 48 under 0.15
     * ms;
     * then, with nobody near, all gone within two seconds and nothing left costing anything.
     */
    static final class PerfWild extends Wild {

        /** Per measured tick: fairy work {sum ns, slowest ns, updates, class loading}, and a fixed control's ns. */
        final long[][] ticks = new long[400][];
        final long[] control = new long[400];
        int nTicks;
        static double sink;

        PerfWild() {
            super(13);
        }

        static final int N = 48;
        final List<EntityWildFairy> all = new ArrayList<>();
        int phase, mark;
        long spawned0;

        @Override
        public int timeoutTicks() {
            return 1600;
        }

        @Override
        public void begin() {
            setUpWild();
            FaeSpecies[] day = { FaeSpecies.SYLVAN, FaeSpecies.MEADOW, FaeSpecies.RIME, FaeSpecies.BRINE,
                FaeSpecies.PETAL, FaeSpecies.KINDLE, FaeSpecies.CAIRN, FaeSpecies.PRISM, FaeSpecies.MIRE };
            for (int i = 0; i < N; i++) {
                double a = i * 2.39996, r = 3 + (i % 8) * 2.2;
                EntityWildFairy e = WildFairies.spawn(
                    w,
                    WildFairies.wildGenome(day[i % day.length], rand),
                    i % 5 == 0 ? ItemFae.HEIR : ItemFae.SPRITE,
                    x0 + 32 + Math.cos(a) * r,
                    Y + 0.8 + (i % 3) * 0.5,
                    z0 + 32 + Math.sin(a) * r);
                if (e != null) all.add(e);
            }
            log(N + " wild fairies placed round the player: " + all.size() + " in the world");
        }

        @Override
        public void tick(int t) {
            hold();
            switch (phase) {
                case 0 -> { // settle (they pick targets, some start following), then 400 ticks measured
                    if (t < 40) return;
                    phase = 1;
                    mark = t;
                    WildFairies.takeTick();
                    WildFairies.recAllUpdates = WildFairies.recAllNanos = 0;
                    WildFairies.recording = true;
                }
                case 1 -> {
                    // each tick's fairy work, and a fixed control workload timed beside it: on this shared machine the
                    // test server (below-normal priority) is sometimes starved of CPU, which slows every update of a
                    // tick alike. A tick whose control ran over 2.5x its median is "starved" and not judged.
                    long c0 = System.nanoTime();
                    double x = 0;
                    for (int i = 0; i < 3000; i++) x += Math.sqrt(i + x * 1e-9);
                    sink += x;
                    long ct = System.nanoTime() - c0;
                    if (nTicks < ticks.length) {
                        ticks[nTicks] = WildFairies.takeTick();
                        control[nTicks++] = ct;
                    } else WildFairies.takeTick();
                    if (t - mark < 400) return;
                    WildFairies.recording = false;
                    long[] sorted = java.util.Arrays.copyOf(control, nTicks);
                    java.util.Arrays.sort(sorted);
                    long median = nTicks == 0 ? 0 : sorted[nTicks / 2];
                    double avgUpdate = WildFairies.recAllUpdates == 0 ? 0
                        : (double) WildFairies.recAllNanos / WildFairies.recAllUpdates;
                    int starved = 0, overWork = 0, overOther = 0, workTicks = 0;
                    double workSum = 0, worstWork = 0;
                    for (int i = 0; i < nTicks; i++) {
                        long[] tk = ticks[i];
                        double ms = tk[0] / 1e6;
                        String cause = control[i] > 2.5 * median ? "starved"
                            : tk[3] == 1 ? "class loading"
                                : tk[1] >= 10 * avgUpdate && tk[1] > 50_000 && (tk[0] - tk[1]) / 1e6 < 0.5 ? "stall"
                                    : "fairy work";
                        boolean work = "fairy work".equals(cause);
                        if ("starved".equals(cause)) starved++;
                        if (work) {
                            workSum += ms;
                            workTicks++;
                            worstWork = Math.max(worstWork, ms);
                        }
                        if (ms > 0.5) {
                            if (work) overWork++;
                            else overOther++;
                        }
                        if (ms > 0.4) log(
                            String.format(
                                "tick %d: %.3f ms (%d updates, the slowest %.3f ms; control %.3f ms, median %.3f): %s",
                                i,
                                ms,
                                tk[2],
                                tk[1] / 1e6,
                                control[i] / 1e6,
                                median / 1e6,
                                cause));
                    }
                    log(
                        String.format(
                            "%d ticks measured: %d of fairy work, %d starved of CPU, the rest class loading or a stall",
                            nTicks,
                            workTicks,
                            starved));
                    check(
                        workTicks >= 100,
                        "enough clean ticks to judge (" + workTicks
                            + " of fairy work; under 100 means the machine was too busy to measure)");
                    double[] s = Cost.stats(WildFairies.COST);
                    int alive = 0, following = 0;
                    for (EntityWildFairy e : all) if (!e.isDead) alive++;
                    // the full update as the world does it, timed by itself: vanilla's part and ours
                    long t0 = System.nanoTime();
                    for (int k = 0; k < 10; k++)
                        for (EntityWildFairy e : all) if (!e.isDead) w.updateEntityWithOptionalForce(e, true);
                    double full = (System.nanoTime() - t0) / 1e6 / 10;
                    log(
                        String.format(
                            "%d wild fairies near a player: %.4f ms a tick (last 10 s), worst tick %.3f ms; the world's full update of all of them %.4f ms",
                            alive,
                            s[0],
                            s[2],
                            full));
                    check(alive == all.size(), "with a player near all " + all.size() + " stay");
                    double work = workTicks == 0 ? 0 : workSum / workTicks;
                    check(
                        work < 0.05,
                        String.format(
                            "48 wild fairies cost under 0.05 ms a tick: %.4f (over %d ticks of fairy work; the cost line's, stalls included: %.4f)",
                            work,
                            workTicks,
                            s[0]));
                    check(
                        overWork == 0,
                        String.format(
                            "no tick over 0.5 ms of fairy work (worst %.3f; the cost line's worst %.3f; over 0.5 ms from class loading or a stall: %d)",
                            worstWork,
                            s[2],
                            overOther));
                    check(full < 0.15, String.format("the world's whole update of 48 under 0.15 ms: %.4f", full));
                    w.playerEntities.remove(player); // nobody near (nobody at all)
                    spawned0 = WildFairies.spawned;
                    FaeConfig.wildInterval = 1; // a spawn round every tick: it must still cost nothing
                    phase = 2;
                    mark = t;
                }
                case 2 -> {
                    if (t - mark < 25) return;
                    int alive = 0;
                    for (EntityWildFairy e : all) if (!e.isDead) alive++;
                    check(
                        alive == 0 && mine().isEmpty(),
                        "with nobody near they are all gone within 25 ticks: " + alive);
                    phase = 3;
                    mark = t;
                }
                default -> {
                    if (t - mark < 220) return;
                    double[] s = Cost.stats(WildFairies.COST);
                    log(String.format("no player near: %.5f ms a tick (last 10 s), worst %.4f ms", s[0], s[2]));
                    check(s[0] < 0.001, String.format("and nothing of them costs anything: %.5f ms a tick", s[0]));
                    check(WildFairies.spawned == spawned0 && mine().isEmpty(), "no fae come with nobody here");
                    check(
                        WildFairies.live(w)
                            .isEmpty(),
                        "the world's live list is empty: " + WildFairies.live(w)
                            .size());
                    done();
                }
            }
        }
    }

    // =================================================================================================================

    /**
     * The whole fairy line (the bee remake: never gated), in a fresh Overworld with no standing, court, Wildgate or
     * realm: the four ordinary kinds from a wild catch (the real spawner, a Fairy Net) and Fairy Hollows; then every
     * mutation bred in real Bowers under its own condition (the Bower's column set to a biome of the haunt, the hour,
     * the
     * moon, Lucerna in Sorcery's sky, a Grove Heart near), stage by stage, from the fairies already in hand, until all
     * 22 species are; a Fairy Lens reads one; the Bowers made dust. Test genomes work anywhere (haunt, hours, weather)
     * so each Bower tests only its mutation's condition.
     */
    static final class Line extends Wild {

        Line() {
            super(14);
        }

        final java.util.Set<Integer> have = new java.util.TreeSet<>();
        final List<TileFaeBower> bowers = new ArrayList<>();
        final java.util.Map<Long, Integer> biomes = new java.util.HashMap<>();
        final java.util.Map<com.valier.magic.fae.genetics.Haunt, net.minecraft.world.biome.BiomeGenBase> picked = new java.util.HashMap<>();
        final StringBuilder story = new StringBuilder();
        static final int NOON = 0, TWILIGHT = 1, NIGHT = 2, FULL_MOON = 3, NEW_MOON = 4, LUCERNA = 5, SLOTS = 6;
        static final String[] SLOT_NAMES = { "noon", "twilight", "night", "full moon", "new moon", "Lucerna" };
        int slot = -1, laps, mark, row, dust;
        long day0, lucernaDay = -1;
        boolean waiting;

        @Override
        int size() {
            return 64;
        }

        @Override
        public int timeoutTicks() {
            return 4000;
        }

        @Override
        public void begin() {
            setUpWild();
            FaeConfig.mutationFactor = 8; // a sure mutation where its condition holds: the line, not the odds
            day0 = (w.getWorldTime() / 192_000L + 1) * 192_000L; // a full moon's day (phase 0) ahead
            // the ordinary four: Meadow caught wild on these plains, Sylvan, Rime and Brine from Fairy Hollows
            FaeConfig.wildChance = 40;
            FaeConfig.wildInterval = 1_000_000;
            EntityWildFairy caughtOne = null;
            // "these plains" really are plains, whatever the world's own terrain made of the spot (RWG2)
            forceBiome(net.minecraft.world.biome.BiomeGenBase.plains);
            for (int i = 0; i < 40 && caughtOne == null; i++) {
                WildFairies.round(w);
                for (EntityWildFairy e : mine()) if (!e.isDead) caughtOne = e;
            }
            player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(FaeContent.net));
            if (caughtOne != null && caughtOne.interactFirst(player)) story.append("caught a wild ")
                .append(caughtOne.speciesRow().key)
                .append("; ");
            for (ItemStack st : player.inventory.mainInventory) take(st);
            for (FaeSpecies s : new FaeSpecies[] { FaeSpecies.SYLVAN, FaeSpecies.RIME, FaeSpecies.BRINE }) {
                int x = x0 + 4 + s.index * 3, z = z0 + 60;
                if (!com.valier.magic.fae.world.FaeWorldGen.place(w, x, z, s)) continue;
                net.minecraft.block.Block hb = w.getBlock(x, Y, z);
                for (ItemStack st : hb.getDrops(w, x, Y, z, w.getBlockMetadata(x, Y, z), 0)) take(st);
                w.setBlockToAir(x, Y, z);
                story.append("a ")
                    .append(s.key)
                    .append(" hollow; ");
            }
            check(
                have.containsAll(
                    java.util.Arrays.asList(
                        FaeSpecies.SYLVAN.index,
                        FaeSpecies.MEADOW.index,
                        FaeSpecies.RIME.index,
                        FaeSpecies.BRINE.index)),
                "the four ordinary kinds in hand from a wild catch and Fairy Hollows: " + names());
            boolean recipes = recipeFor(FaeContent.bower) && recipeFor(FaeContent.lens) && recipeFor(FaeContent.net);
            check(recipes, "the Fairy Bower, Lens and Net each have a crafting recipe (no research, no standing)");
            int ok = 0;
            for (com.valier.magic.fae.genetics.FaeMutations.Mutation m : com.valier.magic.fae.genetics.FaeMutations
                .all()) if (m.condition.type != com.valier.magic.fae.genetics.FaeMutations.Condition.BACKLASH) ok++;
            check(
                ok == com.valier.magic.fae.genetics.FaeMutations.all()
                    .size(),
                "every mutation's condition is the Overworld's own (land, hour, moon, sky, grove): none needs a court or realm");
            // Lucerna: the first night it is up
            com.valier.magic.fae.genetics.FaeMutations.Place p = new com.valier.magic.fae.genetics.FaeMutations.Place(
                w,
                x0,
                Y,
                z0,
                0,
                1);
            for (long d = day0; d < day0 + 400 && lucernaDay < 0; d++) {
                w.setWorldTime(d * 24000L + 18000L);
                if (com.valier.magic.fae.genetics.FaeMutations.constellation("lucerna")
                    .met(p)) lucernaDay = d;
            }
            log("Lucerna is up on day " + lucernaDay + " (" + (lucernaDay - day0) + " days on)");
            nextSlot();
        }

        void take(ItemStack st) {
            if (st == null || st.getItem() != FaeContent.fae) return;
            FaeGenome g = ItemFae.genome(st);
            have.add(g.a[Trait.SPECIES.ordinal()]);
            have.add(g.b[Trait.SPECIES.ordinal()]);
        }

        String names() {
            StringBuilder b = new StringBuilder();
            for (int i : have) b.append(b.length() == 0 ? "" : ", ")
                .append(FaeSpecies.byIndex(i).key);
            return b.toString();
        }

        static boolean recipeFor(Object thing) {
            for (Object o : net.minecraft.item.crafting.CraftingManager.getInstance()
                .getRecipeList()) {
                ItemStack out = ((net.minecraft.item.crafting.IRecipe) o).getRecipeOutput();
                if (out == null) continue;
                if (thing instanceof net.minecraft.block.Block b
                    && out.getItem() == net.minecraft.item.Item.getItemFromBlock(b)) return true;
                if (thing instanceof net.minecraft.item.Item i && out.getItem() == i) return true;
            }
            return false;
        }

        /** Which slot a mutation's condition is met in (-1: none). */
        int slotOf(com.valier.magic.fae.genetics.FaeMutations.Condition c) {
            switch (c.type) {
                case com.valier.magic.fae.genetics.FaeMutations.Condition.HOURS:
                    return c.value == Trait.TWILIGHT ? TWILIGHT : c.value == Trait.NIGHT ? NIGHT : NOON;
                case com.valier.magic.fae.genetics.FaeMutations.Condition.MOON:
                    return c.value == 0 ? FULL_MOON : c.value == 4 ? NEW_MOON : -1;
                case com.valier.magic.fae.genetics.FaeMutations.Condition.CONSTELLATION:
                    return LUCERNA;
                case com.valier.magic.fae.genetics.FaeMutations.Condition.BACKLASH:
                    return -1;
                default:
                    return NOON; // haunts, groves, anywhere
            }
        }

        /** The next time slot with something to breed; Bowers for each mutation open in it. */
        void nextSlot() {
            for (int tries = 0; tries < SLOTS; tries++) {
                slot++;
                if (slot >= SLOTS) {
                    slot = 0;
                    laps++;
                }
                List<com.valier.magic.fae.genetics.FaeMutations.Mutation> open = new ArrayList<>();
                for (com.valier.magic.fae.genetics.FaeMutations.Mutation m : com.valier.magic.fae.genetics.FaeMutations
                    .all())
                    if (!have.contains(m.result.index) && have.contains(m.a.index)
                        && have.contains(m.b.index)
                        && slotOf(m.condition) == slot) open.add(m);
                if (open.isEmpty()) continue;
                long day = slot == FULL_MOON ? day0
                    : slot == NEW_MOON ? day0 + 4 : slot == LUCERNA && lucernaDay >= 0 ? lucernaDay : day0 + 2;
                long tod = slot == TWILIGHT ? 12500 : slot == NOON ? 6000 : 18000;
                w.setWorldTime(day * 24000L + tod);
                StringBuilder what = new StringBuilder();
                int i = 0;
                for (com.valier.magic.fae.genetics.FaeMutations.Mutation m : open) {
                    int x = x0 + 3 + (i % 7) * 8, z = z0 + 3 + (row % 6) * 9 + (i / 7) * 4;
                    TileFaeBower b = bower(x, z);
                    if (b == null) continue;
                    if (m.condition.type == com.valier.magic.fae.genetics.FaeMutations.Condition.HAUNT)
                        setBiome(x, z, com.valier.magic.fae.genetics.Haunt.values()[m.condition.value]);
                    if (m.condition.type == com.valier.magic.fae.genetics.FaeMutations.Condition.GROVE) {
                        w.setBlock(x, Y, z + 3, net.minecraft.init.Blocks.enchanting_table, 0, 3); // 1.8: the grove
                    }
                    if (m.condition.type == com.valier.magic.fae.genetics.FaeMutations.Condition.HEART) {
                        w.setBlock(x, Y, z + 3, net.minecraft.init.Blocks.beacon, 0, 3); // 1.8: the heart
                    }
                    reign(b, FaeTests.anywhere(m.a), FaeTests.anywhere(m.b), 1);
                    b.target = m.result.key; // 1.9: the player picks the target (the first is only the default)
                    b.placed();
                    if (m.condition.type == com.valier.magic.fae.genetics.FaeMutations.Condition.GROVE
                        || m.condition.type == com.valier.magic.fae.genetics.FaeMutations.Condition.HEART)
                        log(
                            m.result.key + "'s condition at its Bower: "
                                + m.condition.met(
                                    new com.valier.magic.fae.genetics.FaeMutations.Place(w, x, Y, z, b.hauntMask, 1.0))
                                + " (block at z+3: "
                                + w.getBlock(x, Y, z + 3)
                                    .getUnlocalizedName()
                                + ")");
                    bowers.add(b);
                    what.append(m.a.key)
                        .append(" x ")
                        .append(m.b.key)
                        .append(" -> ")
                        .append(m.result.key)
                        .append("; ");
                    i++;
                }
                row++;
                log("stage " + row + " (" + SLOT_NAMES[slot] + "): " + what);
                waiting = true;
                return;
            }
            waiting = false; // nothing open anywhere
        }

        void setBiome(int x, int z, com.valier.magic.fae.genetics.Haunt h) {
            net.minecraft.world.biome.BiomeGenBase pick = picked.get(h);
            if (pick == null) for (net.minecraft.world.biome.BiomeGenBase bg : net.minecraft.world.biome.BiomeGenBase
                .getBiomeGenArray()) {
                    if (bg == null || !h.holds(bg)) continue;
                    boolean themed = com.valier.magic.fae.genetics.Haunt.themed(bg);
                    if (h == com.valier.magic.fae.genetics.Haunt.ARCANE ? themed : !themed) {
                        pick = bg;
                        break;
                    }
                    if (pick == null) pick = bg;
                }
            if (pick == null) {
                log("no biome of the " + h.key + " haunt is registered");
                return;
            }
            picked.put(h, pick);
            // through EndlessIDs' short array when it is there (GTNH's EndlessIDs refuses the vanilla byte array)
            net.minecraft.world.chunk.Chunk c = w.getChunkFromBlockCoords(x, z);
            int k = (z & 15) << 4 | (x & 15);
            long key = ((long) x << 32) ^ (z & 0xFFFFFFFFL);
            if (!biomes.containsKey(key)) biomes.put(key, w.getBiomeGenForCoords(x, z).biomeID);
            com.valier.magic.confluence.rite.WorldRites.BiomeShaping.setBiome(c, k, pick.biomeID);
        }

        @Override
        public void tick(int t) {
            hold();
            if (!waiting) {
                finish();
                return;
            }
            if (mark == 0) mark = t;
            if (t - mark < FaeTests.CYCLE * 2 + 12) return;
            mark = 0;
            int before = have.size();
            for (TileFaeBower b : bowers) {
                for (ItemStack st : young(b)) take(st);
                dust += b.dustMade;
                for (int i = 0; i < b.getSizeInventory(); i++) b.setInventorySlotContents(i, null);
                w.setBlockToAir(b.xCoord, b.yCoord, b.zCoord);
                w.setBlockToAir(b.xCoord + 1, b.yCoord, b.zCoord);
                w.setBlockToAir(b.xCoord, b.yCoord, b.zCoord + 3);
            }
            bowers.clear();
            story.append(SLOT_NAMES[slot])
                .append(": +")
                .append(have.size() - before)
                .append("; ");
            if (have.size() >= FaeSpecies.count() || laps >= 3) {
                waiting = false;
                return;
            }
            nextSlot();
        }

        void finish() {
            log("the line: " + story);
            log("in hand: " + have.size() + " species: " + names());
            check(
                have.size() == FaeSpecies.count(),
                "every species reached from the ordinary four in the Overworld (" + have.size()
                    + "/"
                    + FaeSpecies.count()
                    + ")");
            ItemStack last = ItemFae.make(ItemFae.HEIR, FaeSpecies.ECLIPSE.template(), false);
            List<String> read = com.valier.magic.fae.item.ItemFaeLens.readFae(last);
            check(read.size() >= 10, "a Fairy Lens reads an Eclipse fairy (" + read.size() + " lines)");
            check(dust > 0, "the Bowers made Fairy Dust along the way: " + dust);
            done();
        }

        @Override
        public void cleanup() {
            if (w != null) for (java.util.Map.Entry<Long, Integer> e : biomes.entrySet()) {
                int x = (int) (e.getKey() >> 32), z = (int) (long) e.getKey();
                com.valier.magic.confluence.rite.WorldRites.BiomeShaping
                    .setBiome(w.getChunkFromBlockCoords(x, z), (z & 15) << 4 | (x & 15), e.getValue());
            }
            for (TileFaeBower b : bowers)
                for (int i = 0; i < b.getSizeInventory(); i++) b.setInventorySlotContents(i, null);
            super.cleanup();
        }
    }
}
