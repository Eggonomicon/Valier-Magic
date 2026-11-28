package com.valier.magic.codex;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * BetterQuesting to codex: when a player completes a quest, research can unlock. Valier Magic's own quests (ids are
 * UUIDv5 of {@code valiermagic:quest:<key>} in the URL namespace, as {@code tools/build_quests.py} makes them) fire the
 * codex event {@code quest.<key>}; GTNH's old numbered quests ({@code UUID(0, n)}) fire {@code quest.gtnh.<n>}; any
 * quest also fires {@code quest.<uuid>}. Research names them with {@link Unlock#quest} and {@link Unlock#gtnhQuest}.
 * Only touched when BetterQuesting is loaded.
 */
public final class QuestBridge {

    /** RFC 4122 URL namespace. */
    static final UUID NAMESPACE_URL = UUID.fromString("6ba7b811-9dad-11d1-80b4-00c04fd430c8");
    static final Map<UUID, String> KEYS = new HashMap<>();
    static boolean registered;

    private QuestBridge() {}

    static void register() {
        if (registered) return;
        registered = true;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new QuestBridge.Listener());
    }

    /** Called by {@link Codex#index()}: the quest ids of every {@code quest.<key>} unlock. */
    static void index() {
        KEYS.clear();
        for (String key : Codex.BY_EVENT.keySet()) {
            if (!key.startsWith("quest.") || key.startsWith("quest.gtnh.")) continue;
            String k = key.substring("quest.".length());
            KEYS.put(questId(k), k);
        }
    }

    /** The BetterQuesting id of Valier Magic quest {@code key}: UUIDv5(URL namespace, "valiermagic:quest:" + key). */
    public static UUID questId(String key) {
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            sha1.update(toBytes(NAMESPACE_URL));
            sha1.update(("valiermagic:quest:" + key).getBytes(StandardCharsets.UTF_8));
            byte[] h = sha1.digest();
            h[6] = (byte) ((h[6] & 0x0f) | 0x50); // version 5
            h[8] = (byte) ((h[8] & 0x3f) | 0x80); // IETF variant
            long msb = 0, lsb = 0;
            for (int i = 0; i < 8; i++) msb = (msb << 8) | (h[i] & 0xff);
            for (int i = 8; i < 16; i++) lsb = (lsb << 8) | (h[i] & 0xff);
            return new UUID(msb, lsb);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static byte[] toBytes(UUID u) {
        byte[] b = new byte[16];
        long msb = u.getMostSignificantBits(), lsb = u.getLeastSignificantBits();
        for (int i = 0; i < 8; i++) b[i] = (byte) (msb >>> (56 - 8 * i));
        for (int i = 0; i < 8; i++) b[8 + i] = (byte) (lsb >>> (56 - 8 * i));
        return b;
    }

    /** Server: {@code player} completed these quests. */
    public static void completed(EntityPlayer player, Collection<UUID> quests) {
        for (UUID q : quests) {
            if (q.getMostSignificantBits() == 0) Codex.event(player, "quest.gtnh." + q.getLeastSignificantBits());
            String key = KEYS.get(q);
            if (key != null) Codex.event(player, "quest." + key);
            Codex.event(player, "quest." + q);
        }
    }

    static EntityPlayerMP online(UUID id) {
        MinecraftServer s = MinecraftServer.getServer();
        if (s == null || s.getConfigurationManager() == null) return null;
        for (Object o : s.getConfigurationManager().playerEntityList) {
            EntityPlayerMP p = (EntityPlayerMP) o;
            if (p.getUniqueID()
                .equals(id)) return p;
        }
        return null;
    }

    /** The BetterQuesting event listener (its own class, so BQ's types load only with BQ). */
    public static final class Listener {

        @SubscribeEvent
        public void quest(betterquesting.api.events.QuestEvent e) {
            if (e.getType() != betterquesting.api.events.QuestEvent.Type.COMPLETED || e.getQuestIDs() == null) return;
            EntityPlayerMP p = online(e.getPlayerID());
            if (p != null) completed(p, e.getQuestIDs());
        }
    }
}
