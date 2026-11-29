package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;
import static com.valier.magic.sorcery.test.SelfTest.log;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import cpw.mods.fml.common.Loader;

/**
 * {@code vmagic selftest sorcery.quests}: the Starlight chapter (quests/starlight.json, installed with
 * tools/install_quests.py and /bq_admin default load) as BetterQuesting holds it. All 31 quests are there under their
 * fixed ids, every prerequisite resolves (GTNH's tier quests too), and each age's first quest rewards that age's GTNH
 * loot bag tier (LV 4 ... UV 43, UHV 44, more UHV bags above) and Dark Wizard coins, as GTNH's own tier quests do.
 * Without BetterQuesting, or with the line not installed, it notes so and checks nothing more.
 */
final class QuestTest {

    private QuestTest() {}

    static final String[] KEYS = { "discovery", "wand", "crystals", "table", "starlit_crystal", "generator1",
        "lightwell", "starmetal", "looking_glass", "altar", "ember_lens", "attunement", "resonant", "gem", "ritual",
        "part_attunement", "celestial_altar", "generator4", "network", "pool", "observatory", "starlit_infusion",
        "sigil", "gateway", "eternal", "array", "world_gate", "nexus", "engine", "ward", "throne" };

    /** Each age's first quest: key, loot bag tier, bags, coin, coins (as tools/gen_quests_starlight.py gives). */
    static final Object[][] FIRSTS = { { "discovery", 4, 1, "dreamcraft:CoinDarkWizard", 10 },
        { "lightwell", 5, 1, "dreamcraft:CoinDarkWizard", 15 }, { "attunement", 6, 1, "dreamcraft:CoinDarkWizardI", 5 },
        { "celestial_altar", 7, 1, "dreamcraft:CoinDarkWizardII", 2 },
        { "network", 8, 1, "dreamcraft:CoinDarkWizardII", 5 }, { "pool", 41, 2, "dreamcraft:CoinDarkWizardIII", 1 },
        { "sigil", 42, 2, "dreamcraft:CoinDarkWizardIII", 3 }, { "gateway", 43, 2, "dreamcraft:CoinDarkWizardIV", 1 },
        { "array", 44, 2, "dreamcraft:CoinDarkWizardIV", 2 }, { "world_gate", 44, 3, "dreamcraft:CoinDarkWizardIV", 3 },
        { "nexus", 44, 3, "dreamcraft:CoinDarkWizardIV", 4 }, { "engine", 44, 4, "dreamcraft:CoinDarkWizardIV", 5 },
        { "throne", 44, 5, "dreamcraft:CoinDarkWizardIV", 8 } };

    static void run() {
        check(
            "7dc9ae2c-d835-586d-a5e8-c4abc1bfe4c4".equals(uuid5("valiermagic:quest:test.codex.quest").toString()),
            "quest ids follow the generator's rule (UUIDv5, URL namespace)");
        if (!Loader.isModLoaded("betterquesting")) {
            log("BetterQuesting isn't loaded: nothing to check");
            return;
        }
        try {
            Object db = Class.forName("betterquesting.questing.QuestDatabase")
                .getField("INSTANCE")
                .get(null);
            Method get = db.getClass()
                .getMethod("get", Object.class);
            int found = 0;
            for (String k : KEYS) if (get.invoke(db, id(k)) != null) found++;
            if (found == 0) {
                log(
                    "NOTE the Starlight chapter isn't installed on this server (tools/install_quests.py <server>, then /bq_admin default load)");
                return;
            }
            check(
                found == KEYS.length,
                "every Starlight quest is in the quest database (" + found + "/" + KEYS.length + ")");

            int unresolved = 0;
            for (String k : KEYS) {
                Object q = get.invoke(db, id(k));
                if (q == null) continue;
                Object req = q.getClass()
                    .getMethod("getRequirements")
                    .invoke(q); // a Set<UUID> in this BetterQuesting, an array in older ones
                Iterable<?> reqs = req instanceof Iterable ? (Iterable<?>) req
                    : java.util.Arrays.asList((Object[]) req);
                for (Object r : reqs) if (get.invoke(db, r) == null) unresolved++;
            }
            check(unresolved == 0, "every prerequisite resolves, GTNH's tier quests too (" + unresolved + " missing)");

            int right = 0;
            StringBuilder wrong = new StringBuilder();
            for (Object[] f : FIRSTS) {
                Object q = get.invoke(db, id((String) f[0]));
                List<NBTTagCompound> items = q == null ? new ArrayList<>() : rewardItems(q);
                boolean bag = false, coin = false;
                for (NBTTagCompound i : items) {
                    String iid = i.getString("id");
                    if ("enhancedlootbags:lootbag".equals(iid) && i.getShort("Damage") == (Integer) f[1]
                        && count(i) == (Integer) f[2]) bag = true;
                    if (f[3].equals(iid) && count(i) == (Integer) f[4]) coin = true;
                }
                if (bag && coin) right++;
                else wrong.append(' ')
                    .append(f[0]);
            }
            check(
                right == FIRSTS.length,
                "each age's first quest gives that age's GTNH loot bag tier and Dark Wizard coins (" + right
                    + "/13"
                    + (wrong.length() > 0 ? "; wrong:" + wrong : "")
                    + ")");
        } catch (Exception e) {
            check(false, "reading the quest database failed: " + e);
        }
    }

    static UUID id(String key) {
        return uuid5("valiermagic:quest:starlight." + key);
    }

    private static int count(NBTTagCompound i) {
        return i.hasKey("Count") ? i.getInteger("Count") : 1;
    }

    /** The items in a quest's rewards, read from the quest's own NBT (the "rewards" part only). */
    static List<NBTTagCompound> rewardItems(Object quest) throws Exception {
        NBTTagCompound tag = new NBTTagCompound();
        Method write = null;
        for (Method m : quest.getClass()
            .getMethods())
            if (m.getName()
                .equals("writeToNBT") && m.getParameterTypes().length == 1
                && m.getParameterTypes()[0] == NBTTagCompound.class) write = m;
        if (write == null) throw new NoSuchMethodException("writeToNBT(NBTTagCompound) on " + quest.getClass());
        Object out = write.invoke(quest, tag);
        if (out instanceof NBTTagCompound) tag = (NBTTagCompound) out;
        List<NBTTagCompound> items = new ArrayList<>();
        for (Object k : tag.func_150296_c()) {
            String key = (String) k;
            if (key.toLowerCase()
                .startsWith("reward")) collect(tag.getTag(key), items);
        }
        return items;
    }

    private static void collect(NBTBase t, List<NBTTagCompound> into) {
        if (t instanceof NBTTagCompound) {
            NBTTagCompound c = (NBTTagCompound) t;
            if (c.hasKey("id", 8) && c.hasKey("Damage")) into.add(c);
            for (Object k : c.func_150296_c()) collect(c.getTag((String) k), into);
        } else if (t instanceof NBTTagList) {
            NBTTagList l = (NBTTagList) t;
            if (l.func_150303_d() == 10) for (int i = 0; i < l.tagCount(); i++) collect(l.getCompoundTagAt(i), into);
        }
    }

    /** RFC 4122 name-based UUID, version 5, URL namespace (as tools/build_quests.py and core.quests). */
    static UUID uuid5(String name) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-1");
            UUID ns = UUID.fromString("6ba7b811-9dad-11d1-80b4-00c04fd430c8");
            byte[] nsb = new byte[16];
            for (int i = 0; i < 8; i++) {
                nsb[i] = (byte) (ns.getMostSignificantBits() >>> (8 * (7 - i)));
                nsb[8 + i] = (byte) (ns.getLeastSignificantBits() >>> (8 * (7 - i)));
            }
            sha.update(nsb);
            sha.update(name.getBytes(StandardCharsets.UTF_8));
            byte[] h = sha.digest();
            h[6] = (byte) ((h[6] & 0x0f) | 0x50);
            h[8] = (byte) ((h[8] & 0x3f) | 0x80);
            long msb = 0, lsb = 0;
            for (int i = 0; i < 8; i++) msb = (msb << 8) | (h[i] & 0xff);
            for (int i = 8; i < 16; i++) lsb = (lsb << 8) | (h[i] & 0xff);
            return new UUID(msb, lsb);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
