package com.valier.magic.embers.hv;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.StatCollector;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.socket.SocketEffect;
import com.valier.magic.socket.SocketHosts;

import gregtech.common.ores.OreInfo;
import gregtech.common.ores.OreManager;

/**
 * Batch 3 (HV) socket effects: three augments (Resonating Bell, Winding Gears, Rocket Booster), two stainless runes
 * (Lumen, Tracking) and the five hybrid sets, each pairing an Embers socketable with one of Sorcery's constellation
 * gems. Everything is capped and, where it acts on the world, respects claims (blocks are broken as the player).
 */
public final class HvEffects {

    private HvEffects() {}

    static String tr(String key, Object... args) {
        return "  " + StatCollector.translateToLocalFormatted("valiermagic.embers." + key, args);
    }

    /** Set lines use the core's set keys: {@code valiermagic.socket.set.embers.<key>}. */
    static String trSet(String key, Object... args) {
        return "  " + StatCollector.translateToLocalFormatted("valiermagic.socket.set.embers." + key, args);
    }

    /** Has {@code cooldown} ticks passed since the last time for this player? Records now if so. */
    static boolean ready(Map<EntityPlayer, Long> last, EntityPlayer p, int cooldown) {
        long now = p.worldObj.getTotalWorldTime();
        Long l = last.get(p);
        if (l != null && now - l < cooldown) return false;
        last.put(p, now);
        return true;
    }

    // ---------------------------------------------------------------- augments

    /**
     * Resonating Bell: right-click the air to ring it; it names the nearest ore within 6 + power blocks (at most 12).
     */
    public static final class ResonatingBell implements SocketEffect {

        private final Map<EntityPlayer, Long> last = new WeakHashMap<>();
        /** Self-tests: the last result (ores counted). */
        public int lastCount = -1;

        public static int radius(double power) {
            return (int) Math.min(12, 6 + power);
        }

        @Override
        public void use(EntityPlayer p, ItemStack host, double power) {
            if (!ready(last, p, com.valier.magic.socket.SocketCooldowns.scaled(host, 60))) return;
            int r = radius(power), px = (int) Math.floor(p.posX), py = (int) Math.floor(p.posY),
                pz = (int) Math.floor(p.posZ);
            World w = p.worldObj;
            int count = 0, bx = 0, by = 0, bz = 0;
            double best = Double.MAX_VALUE;
            for (int x = px - r; x <= px + r; x++) for (int z = pz - r; z <= pz + r; z++) {
                if (!w.blockExists(x, py, z)) continue;
                for (int y = Math.max(1, py - r); y <= Math.min(255, py + r); y++) {
                    Block b = w.getBlock(x, y, z);
                    if (b.isAir(w, x, y, z) || !OreManager.isOre(b, w.getBlockMetadata(x, y, z))
                        .orElse(false)) continue;
                    count++;
                    double d = (x - px) * (x - px) + (y - py) * (y - py) + (z - pz) * (z - pz);
                    if (d < best) {
                        best = d;
                        bx = x;
                        by = y;
                        bz = z;
                    }
                }
            }
            lastCount = count;
            w.playSoundAtEntity(p, "random.orb", 0.6f, 1.8f);
            if (count == 0) {
                p.addChatComponentMessage(new ChatComponentTranslation("valiermagic.embers.bell.none", r));
                return;
            }
            Block b = w.getBlock(bx, by, bz);
            String name = new ItemStack(b, 1, b.getDamageValue(w, bx, by, bz)).getDisplayName();
            p.addChatComponentMessage(
                new ChatComponentTranslation(
                    "valiermagic.embers.bell.found",
                    count,
                    name,
                    (int) Math.round(Math.sqrt(best)),
                    bx,
                    by,
                    bz));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("augment.resonating_bell.tip", radius(power)));
        }
    }

    /**
     * Winding Gears (worn): jump higher (Jump Boost, up to II) and take less fall damage (20% x power, at most 80%).
     */
    public static final class WindingGears implements SocketEffect {

        public static double fallCut(double power) {
            return Math.min(0.8, 0.2 * power);
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (!worn || p instanceof net.minecraftforge.common.util.FakePlayer) return;
            int amp = (int) Math.min(1, Math.floor(power / 3));
            p.addPotionEffect(new PotionEffect(Potion.jump.id, 30, amp, true));
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            return source == DamageSource.fall ? (float) (damage * (1 - fallCut(power))) : damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("augment.winding_gears.tip", Math.round(100 * fallCut(power))));
        }
    }

    /** Rocket Booster: right-click the air to dash where you look, for {@code rocketEmber} ember from Mantle Jars. */
    public static final class RocketBooster implements SocketEffect {

        private final Map<EntityPlayer, Long> last = new WeakHashMap<>();
        /** Self-tests: dashes made. */
        public int dashes;

        public static double speed(double power) {
            return Math.min(2.5, 1.0 + 0.2 * power);
        }

        @Override
        public void use(EntityPlayer p, ItemStack host, double power) {
            if (!ready(last, p, com.valier.magic.socket.SocketCooldowns.scaled(host, 40))) return;
            if (!EmberItems.take(p, EmbersConfig.rocketEmber, false)) return;
            Vec3 look = p.getLookVec();
            double s = speed(power);
            p.motionX = look.xCoord * s;
            p.motionY = Math.max(0.3, look.yCoord * s * 0.6);
            p.motionZ = look.zCoord * s;
            p.fallDistance = 0;
            p.velocityChanged = true; // sends the new motion to the player's client
            p.worldObj.playSoundAtEntity(p, "fireworks.launch", 0.7f, 1.2f);
            dashes++;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("augment.rocket_booster.tip", String.format("%.1f", speed(power)), EmbersConfig.rocketEmber));
        }
    }

    // ---------------------------------------------------------------- runes

    /** Rune of Lumen: in the dark (light 7 or less) mining is faster and blows hit undead harder, 8% x power each. */
    public static final class Lumen implements SocketEffect {

        public static double bonus(double power) {
            return Math.min(0.8, 0.08 * power);
        }

        static boolean dark(Entity e) {
            int x = (int) Math.floor(e.posX), y = (int) Math.floor(e.posY + e.getEyeHeight()),
                z = (int) Math.floor(e.posZ);
            return e.worldObj.getBlockLightValue(x, y, z) <= 7;
        }

        @Override
        public float breakSpeed(EntityPlayer p, ItemStack host, Block block, int meta, float speed, double power) {
            return dark(p) ? (float) (speed * (1 + bonus(power))) : speed;
        }

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            return target.isEntityUndead() ? (float) (damage * (1 + bonus(power))) : damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("rune.lumen.effect", Math.round(100 * bonus(power))));
        }
    }

    /** Rune of Tracking: each hit on the same creature within 3 s adds 5% x power damage, up to 5 hits. */
    public static final class Tracking implements SocketEffect {

        private final Map<EntityPlayer, long[]> marks = new WeakHashMap<>(); // {target id, hits, last tick}

        public static double perHit(double power) {
            return Math.min(0.2, 0.05 * power);
        }

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            long now = p.worldObj.getTotalWorldTime();
            long[] m = marks.get(p);
            if (m == null || m[0] != target.getEntityId() || now - m[2] > 60)
                m = new long[] { target.getEntityId(), 0, now };
            float out = (float) (damage * (1 + perHit(power) * m[1]));
            m[1] = Math.min(5, m[1] + 1);
            m[2] = now;
            marks.put(p, m);
            return out;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("rune.tracking.effect", Math.round(100 * perHit(power))));
        }
    }

    // ---------------------------------------------------------------- hybrid sets (Embers + a constellation gem)

    /** Forgefire (Superheater + Fornax): heat from use x2. */
    public static final class Forgefire implements SocketEffect {

        @Override
        public double heatMultiplier(ItemStack host, double power) {
            return 2.0;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(trSet("forgefire.tip"));
        }
    }

    /**
     * Starbore (Blasting Core + Evorsio): breaking a GregTech ore also breaks the same ore touching it, up to 2 + power
     * more blocks (at most 12), as the player (claims, tool wear and drops as usual).
     */
    public static final class Starbore implements SocketEffect {

        private static boolean busy;
        /** Self-tests: extra ores broken. */
        public int veined;

        public static int extra(double power) {
            return (int) Math.min(12, 2 + power);
        }

        @Override
        public void harvest(EntityPlayer p, ItemStack host, BlockEvent.HarvestDropsEvent e, double power) {
            // a player with no connection (another mod's fake player) can't break blocks through Forge's hooks
            if (busy || !(p instanceof EntityPlayerMP mp) || mp.playerNetServerHandler == null || e.drops == null)
                return;
            // the ore block is already gone when drops are handed out: its material comes from what it dropped
            Object mat = null;
            for (ItemStack d : e.drops) {
                gregtech.api.objects.ItemData data = gregtech.api.util.GTOreDictUnificator.getAssociation(d);
                if (data != null && data.mPrefix != null
                    && data.mPrefix.name()
                        .startsWith("ore")
                    && data.mMaterial != null) {
                    mat = data.mMaterial.mMaterial;
                    break;
                }
            }
            if (mat == null) return;
            World w = e.world;
            busy = true;
            try {
                int left = extra(power);
                ArrayDeque<int[]> queue = new ArrayDeque<>();
                queue.add(new int[] { e.x, e.y, e.z });
                java.util.HashSet<Long> seen = new java.util.HashSet<>();
                seen.add(key(e.x, e.y, e.z));
                while (!queue.isEmpty() && left > 0) {
                    int[] c = queue.poll();
                    for (int dx = -1; dx <= 1 && left > 0; dx++)
                        for (int dy = -1; dy <= 1 && left > 0; dy++) for (int dz = -1; dz <= 1 && left > 0; dz++) {
                            int x = c[0] + dx, y = c[1] + dy, z = c[2] + dz;
                            if (!seen.add(key(x, y, z)) || !w.blockExists(x, y, z)) continue;
                            OreInfo<?> info = OreManager.getOreInfo(w, x, y, z);
                            if (info == null) continue;
                            boolean same;
                            try {
                                same = info.material == mat;
                            } finally {
                                info.release();
                            }
                            if (same && mp.theItemInWorldManager.tryHarvestBlock(x, y, z)) {
                                veined++;
                                left--;
                                queue.add(new int[] { x, y, z });
                            }
                        }
                }
            } finally {
                busy = false;
            }
        }

        private static long key(int x, int y, int z) {
            return ((long) x & 0x3FFFFFF) << 38 | ((long) y & 0xFFF) << 26 | ((long) z & 0x3FFFFFF);
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(trSet("starbore.tip", extra(power)));
        }
    }

    /** Emberward (Rune of Warding + Armara): whoever strikes the wearer burns for 1 + power/2 seconds (at most 5). */
    public static final class Emberward implements SocketEffect {

        public static int seconds(double power) {
            return (int) Math.min(5, 1 + power / 2);
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            Entity a = source.getEntity();
            if (a instanceof EntityLivingBase l && a != p && !(a instanceof EntityPlayer)) l.setFire(seconds(power));
            return damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(trSet("emberward.tip", seconds(power)));
        }
    }

    /** Comet (Caster Orb + Ulteria): a short burst of speed with each right-click in the air. */
    public static final class Comet implements SocketEffect {

        @Override
        public void use(EntityPlayer p, ItemStack host, double power) {
            if (p instanceof net.minecraftforge.common.util.FakePlayer) return;
            p.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 40, (int) Math.min(2, power / 3), true));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(trSet("comet.tip"));
        }
    }

    /**
     * Kindled Growth (Kindled Crystal + Pelotrum): once a second, a crop within 3 blocks may grow (5% x power, at most
     * 50%).
     */
    public static final class KindledGrowth implements SocketEffect {

        /** Self-tests: growth ticks given. */
        public int grown;

        public static double chance(double power) {
            return Math.min(0.5, 0.05 * power);
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            World w = p.worldObj;
            if (w.rand.nextDouble() >= chance(power)) return;
            int px = (int) Math.floor(p.posX), py = (int) Math.floor(p.posY), pz = (int) Math.floor(p.posZ);
            for (int i = 0; i < 6; i++) {
                int x = px + w.rand.nextInt(7) - 3, y = py + w.rand.nextInt(3) - 1, z = pz + w.rand.nextInt(7) - 3;
                if (!w.blockExists(x, y, z)) continue;
                Block b = w.getBlock(x, y, z);
                if (b instanceof BlockCrops) {
                    b.updateTick(w, x, y, z, w.rand);
                    grown++;
                    return;
                }
            }
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(trSet("kindled_growth.tip", Math.round(100 * chance(power))));
        }
    }

    /** True if the host has any socket raised to HV or higher (socket tier IV). */
    public static boolean hasResonantSocket(ItemStack host) {
        return SocketHosts.highestSocketTier(host) >= 3;
    }
}
