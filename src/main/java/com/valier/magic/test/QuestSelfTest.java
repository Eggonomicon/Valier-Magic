package com.valier.magic.test;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collection;
import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * {@code core.quests}: the Valier Magic quest line in the server's BetterQuesting database (installed with
 * {@code tools/install_quests.py}, then {@code /bq_admin default load}). Every quest is there under its fixed id
 * (UUIDv5 of {@code valiermagic:quest:<key>}); every prerequisite, ours and GTNH's (Welcome to Steam, LV, MV, HV),
 * resolves; and a test player with the items completes a retrieval quest. BetterQuesting is read by reflection, so the
 * mod builds and runs without it.
 */
final class QuestSelfTest extends SelfTestStep {

    /** The Ember chapter, Steam to HV (quests/embers.json). */
    static final String[] KEYS = { "embers.codex", "embers.caminite", "embers.first_bore", "embers.ember_crystals",
        "embers.gauge", "embers.activator", "embers.network", "embers.copper_cell", "embers.melter", "embers.stamper",
        "embers.mixer", "embers.dawnstone_anvil", "embers.superheater", "embers.lv.dynamo", "embers.lv.bridge",
        "embers.lv.kindled_crystal", "embers.lv.socketing_table", "embers.lv.rune_scribe", "embers.mv.starforge",
        "embers.mv.tuned_frame", "embers.mv.mantle_jar", "embers.mv.caster_orb", "embers.hv.inferno_forge",
        "embers.hv.resonant_frame" };

    /** RFC 4122 name-based UUID, version 5 (SHA-1), in the URL namespace, as Python's uuid.uuid5(NAMESPACE_URL, s). */
    static UUID uuid5(String name) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-1");
            UUID ns = UUID.fromString("6ba7b811-9dad-11d1-80b4-00c04fd430c8");
            byte[] b = new byte[16];
            for (int i = 0; i < 8; i++) {
                b[i] = (byte) (ns.getMostSignificantBits() >>> (56 - 8 * i));
                b[8 + i] = (byte) (ns.getLeastSignificantBits() >>> (56 - 8 * i));
            }
            sha.update(b);
            sha.update(name.getBytes(StandardCharsets.UTF_8));
            byte[] h = sha.digest();
            h[6] = (byte) (h[6] & 0x0f | 0x50);
            h[8] = (byte) (h[8] & 0x3f | 0x80);
            long hi = 0, lo = 0;
            for (int i = 0; i < 8; i++) {
                hi = hi << 8 | (h[i] & 0xff);
                lo = lo << 8 | (h[8 + i] & 0xff);
            }
            return new UUID(hi, lo);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static UUID quest(String key) {
        return uuid5("valiermagic:quest:" + key);
    }

    @Override
    public void begin() throws Exception {
        check(
            "7dc9ae2c-d835-586d-a5e8-c4abc1bfe4c4".equals(uuid5("valiermagic:quest:test.codex.quest").toString()),
            "quest ids follow the generator's rule (UUIDv5, URL namespace)");
        if (!Loader.isModLoaded("betterquesting")) {
            log("BetterQuesting isn't loaded: nothing more to check");
            done();
            return;
        }
        Object db = Class.forName("betterquesting.questing.QuestDatabase")
            .getField("INSTANCE")
            .get(null);
        Method get = db.getClass()
            .getMethod("get", Object.class);
        int found = 0;
        for (String k : KEYS) if (get.invoke(db, quest(k)) != null) found++;
        if (found == 0) {
            log(
                "NOTE the quest line isn't installed on this server (tools/install_quests.py <server>, then /bq_admin default load)");
            done();
            return;
        }
        check(
            found == KEYS.length,
            "every Valier Magic quest is in the quest database (" + found + "/" + KEYS.length + ")");

        // prerequisites, ours and GTNH's
        boolean resolve = true;
        StringBuilder missing = new StringBuilder();
        for (String k : KEYS) {
            Object q = get.invoke(db, quest(k));
            if (q == null) continue;
            Collection<?> req = (Collection<?>) q.getClass()
                .getMethod("getRequirements")
                .invoke(q);
            for (Object r : req) if (get.invoke(db, r) == null) {
                resolve = false;
                missing.append(' ')
                    .append(k)
                    .append("->")
                    .append(r);
            }
        }
        check(resolve, "every prerequisite resolves to a quest in the database" + missing);
        Object codex = get.invoke(db, quest("embers.codex"));
        Collection<?> codexReq = (Collection<?>) codex.getClass()
            .getMethod("getRequirements")
            .invoke(codex);
        check(
            codexReq.contains(new UUID(0, 44)) && codexReq.contains(new UUID(0, 13)),
            "the first quest requires GTNH's Welcome to Steam and And So It Begins' quest");
        Object hv = get.invoke(db, quest("embers.hv.inferno_forge"));
        Collection<?> hvReq = (Collection<?>) hv.getClass()
            .getMethod("getRequirements")
            .invoke(hv);
        check(hvReq.contains(new UUID(0, 160)), "the HV column requires GTNH's Tier 3 (HV) quest");

        // a test player completes "Caminite" (a retrieval of Caminite Bricks) once the codex quest is done
        WorldServer w = TestArea.overworld();
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("00000000-0000-4000-8000-00000000b0e5"), "[VMagicQuests]"));
        UUID pid = p.getUniqueID();
        // BetterQuesting syncs to the player: give the test player a connection that goes nowhere
        if (p.playerNetServerHandler == null) new net.minecraft.network.NetHandlerPlayServer(
            net.minecraft.server.MinecraftServer.getServer(),
            new net.minecraft.network.NetworkManager(false),
            p);
        Object caminite = get.invoke(db, quest("embers.caminite"));
        Class<?> iq = Class.forName("betterquesting.api.questing.IQuest");
        Method setComplete = iq.getMethod("setComplete", UUID.class, long.class),
            isComplete = iq.getMethod("isComplete", UUID.class),
            detect = iq.getMethod("detect", net.minecraft.entity.player.EntityPlayer.class),
            reset = iq.getMethod("resetUser", UUID.class, boolean.class);
        try {
            setComplete.invoke(codex, pid, w.getTotalWorldTime());
            boolean before = (Boolean) isComplete.invoke(caminite, pid);
            p.inventory.mainInventory[0] = new ItemStack(GameRegistry.findBlock("valiermagic", "caminite_bricks"), 4);
            boolean unlocked = (Boolean) iq.getMethod("isUnlocked", UUID.class)
                .invoke(caminite, pid);
            boolean submit = (Boolean) iq.getMethod("canSubmit", net.minecraft.entity.player.EntityPlayer.class)
                .invoke(caminite, p);
            detect.invoke(caminite, p);
            boolean after = (Boolean) isComplete.invoke(caminite, pid);
            // diagnostics: BQ's id for the player, and each task's own state
            Object qid = Class.forName("betterquesting.api.api.QuestingAPI")
                .getMethod("getQuestingUUID", net.minecraft.entity.player.EntityPlayer.class)
                .invoke(null, p);
            StringBuilder tasks = new StringBuilder();
            Object taskDb = iq.getMethod("getTasks")
                .invoke(caminite);
            for (Object entry : (Collection<?>) taskDb.getClass()
                .getMethod("getEntries")
                .invoke(taskDb)) {
                Object task = entry.getClass()
                    .getMethod("getValue")
                    .invoke(entry);
                tasks.append(' ')
                    .append(
                        task.getClass()
                            .getSimpleName())
                    .append('=')
                    .append(
                        task.getClass()
                            .getMethod("isComplete", UUID.class)
                            .invoke(task, pid));
            }
            if (!after) log("quest diagnostics: questing id " + qid + " (player " + pid + "), tasks" + tasks);
            check(
                !before && after,
                "a player holding 4 Caminite Bricks completes the Caminite quest (unlocked " + unlocked
                    + ", can submit "
                    + submit
                    + ", codex done "
                    + isComplete.invoke(codex, pid)
                    + ")");
        } finally {
            p.inventory.mainInventory[0] = null;
            reset.invoke(caminite, pid, true);
            reset.invoke(codex, pid, true);
        }
        done();
    }
}
