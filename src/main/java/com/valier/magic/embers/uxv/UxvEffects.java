package com.valier.magic.embers.uxv;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolStats;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.socket.SocketCooldowns;
import com.valier.magic.socket.SocketEffect;
import com.valier.magic.socket.SocketEvents;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketPower;

/**
 * The UXV socket effects: the runes of Nova, Hearth and Eternity, and three forged-tool traits (Starmatter Eventide's
 * starmatter, Confluent Magmatter's confluent, and the confluence core's, which carries every other trait). At UXV a
 * socketable's power is near 1.6^13 = 450 (times grade and host), so every effect is capped far below what that power
 * would give unchecked, and none of them stands in for a GT machine.
 */
public final class UxvEffects {

    private UxvEffects() {}

    static String tr(String key, Object... args) {
        return "  " + StatCollector.translateToLocalFormatted("valiermagic.embers.uxv." + key, args);
    }

    static String pct(double f) {
        return String.valueOf(Math.round(f * 100));
    }

    // ---------------------------------------------------------------- runes

    /**
     * Rune of Nova: the host charges for {@code novaCharge} ticks (shortened by a Rune of Aeon), and its next blow
     * bursts: up to {@code novaTargets} other monsters within {@code novaRadius} blocks of the target take a share of
     * it ({@code novaPerPower} a point, at most {@code novaCap}). Never players or animals.
     */
    public static final class Nova implements SocketEffect {

        private final Map<EntityPlayer, Long> last = new WeakHashMap<>();
        /** Self-tests: bursts and monsters hit. */
        public int bursts, hit;

        public static double share(double power) {
            return Math.min(UxvConfig.novaCap, Math.max(0, UxvConfig.novaPerPower * power));
        }

        /** Is the host charged for this player (no burst within the charge time)? */
        public boolean charged(EntityPlayer p, ItemStack host) {
            Long l = last.get(p);
            return l == null
                || p.worldObj.getTotalWorldTime() - l >= SocketCooldowns.scaled(host, UxvConfig.novaCharge);
        }

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            if (UxvConfig.novaTargets <= 0 || !charged(p, host)) return damage;
            last.put(p, p.worldObj.getTotalWorldTime());
            final float splash = (float) (damage * share(power));
            double r = UxvConfig.novaRadius;
            @SuppressWarnings("unchecked")
            List<Entity> near = target.worldObj.getEntitiesWithinAABBExcludingEntity(
                target,
                AxisAlignedBB.getBoundingBox(
                    target.posX - r,
                    target.posY - 2,
                    target.posZ - r,
                    target.posX + r,
                    target.posY + 3,
                    target.posZ + r));
            int n = 0;
            for (Entity e : near) {
                if (n >= UxvConfig.novaTargets) break;
                if (!(e instanceof EntityLivingBase l) || !(e instanceof IMob) || e == p || l.isDead) continue;
                SocketEvents.quietly(() -> l.attackEntityFrom(DamageSource.causePlayerDamage(p), splash));
                n++;
            }
            bursts++;
            hit += n;
            if (n > 0) p.worldObj.playSoundAtEntity(target, "random.explode", 0.5f, 1.4f);
            return damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                tr(
                    "rune.nova.effect",
                    Math.round(UxvConfig.novaCharge / 20.0),
                    pct(share(power)),
                    UxvConfig.novaTargets));
        }
    }

    /**
     * Rune of Hearth: while its host has heat (it holds some, or is tempered to its last level), the wearer or holder
     * regains health ({@code hearthPerPower} a point, at most {@code hearthHealCap} a second) and, for every
     * {@code hearthHpPerFood} of that, a point of food. Once a second per player, however many Hearth hosts.
     */
    public static final class Hearth implements SocketEffect {

        private final Map<EntityPlayer, Long> last = new WeakHashMap<>();
        private final Map<EntityPlayer, Double> food = new WeakHashMap<>();
        /** Self-tests: health and food given. */
        public double healed;
        public int fed;

        public static double heal(double power) {
            return Math.min(UxvConfig.hearthHealCap, Math.max(0, UxvConfig.hearthPerPower * power));
        }

        /** Does the host have heat: some held, or tempered as far as it goes? */
        public static boolean warm(ItemStack host) {
            return SocketHosts.hasHeat(host)
                && (SocketHosts.heat(host) > 0 || SocketHosts.level(host) >= SocketHosts.maxSlots(host));
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (!warm(host) || p.isDead) return;
            long now = p.worldObj.getTotalWorldTime();
            Long l = last.get(p);
            if (l != null && now - l < 20) return; // once a second per player
            last.put(p, now);
            double h = heal(power);
            if (h <= 0) return;
            if (p.getHealth() < p.getMaxHealth()) {
                float before = p.getHealth();
                p.heal((float) h);
                healed += p.getHealth() - before;
            }
            if (p.getFoodStats()
                .needFood()) {
                double f = food.getOrDefault(p, 0.0) + h / UxvConfig.hearthHpPerFood;
                if (f >= 1) {
                    int pts = (int) Math.floor(f);
                    p.getFoodStats()
                        .addStats(pts, 0f);
                    fed += pts;
                    f -= pts;
                }
                food.put(p, f);
            }
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                tr("rune.hearth.effect", String.format("%.2f", heal(power)), Math.round(UxvConfig.hearthHpPerFood)));
        }
    }

    /**
     * Rune of Eternity: the host's other socketables lose no growth when it is tempered (what a tempering took is given
     * back at the next tick) and grow faster: what they grew since the last tick is raised by {@code eternityPerPower}
     * a point, at most {@code eternityCap}. Works once a second for the held or worn host; each socketable remembers
     * its growth under {@code EtXp}.
     */
    public static final class Eternity implements SocketEffect {

        public static final String MARK = "EtXp", LEVEL_MARK = "EtLv";
        /** Self-tests: growth given back and added. */
        public int restored, grown;

        public static double boost(double power) {
            return Math.min(UxvConfig.eternityCap, Math.max(0, UxvConfig.eternityPerPower * power));
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            apply(host, power);
        }

        /** One pass over the host's socketables (also called by the self-tests). */
        public void apply(ItemStack host, double power) {
            NBTTagCompound t = SocketHosts.tag(host);
            if (t == null) return;
            int lv = t.getInteger(SocketHosts.LEVEL);
            int tempers = t.hasKey(LEVEL_MARK) ? Math.max(0, lv - t.getInteger(LEVEL_MARK)) : 0;
            t.setInteger(LEVEL_MARK, lv);
            double b = boost(power);
            NBTTagList gems = t.getTagList(SocketHosts.GEMS, 10);
            boolean gradeChanged = false;
            for (int i = 0; i < gems.tagCount(); i++) {
                NBTTagCompound g = gems.getCompoundTagAt(i);
                if (UxvContent.ETERNITY_ID.equals(g.getString(SocketHosts.ID))) continue;
                int xp = g.getInteger(SocketHosts.XP);
                if (!g.hasKey(MARK)) {
                    g.setInteger(MARK, xp);
                    continue;
                }
                int mark = g.getInteger(MARK);
                if (tempers > 0) {
                    // what each tempering took (a share of what it held then, by how much it keeps): given back
                    double kept = g.hasKey(SocketHosts.KEPT) ? Math.max(0, Math.min(1, g.getDouble(SocketHosts.KEPT)))
                        : 1.0;
                    double left = 1 - SocketHosts.TEMPER_XP_LOSS * (1 - kept);
                    if (left > 0 && left < 1) {
                        double was = xp;
                        for (int k = 0; k < tempers; k++) was /= left;
                        int back = (int) Math.round(was) - xp;
                        if (back > 0) {
                            xp += back;
                            restored += back;
                        }
                    }
                }
                if (xp > mark && b > 0) {
                    int extra = (int) Math.floor((xp - mark) * b);
                    xp += extra;
                    grown += extra;
                }
                g.setInteger(SocketHosts.XP, xp);
                g.setInteger(MARK, xp);
                int grade = SocketPower.gradeFor(xp);
                if (grade != g.getInteger(SocketHosts.GRADE)) {
                    g.setInteger(SocketHosts.GRADE, grade);
                    gradeChanged = true;
                }
            }
            if (gradeChanged) t.setTag(SocketHosts.GEMS, gems.copy()); // a new list: its power is worked out again
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("rune.eternity.effect", pct(boost(power))));
        }
    }

    // ---------------------------------------------------------------- forged-tool traits

    /**
     * Starmatter (Starmatter Eventide parts): the weight of a star behind each blow: up to {@code starmatterCap} more
     * damage ({@code starmatterPerPower} a point), in full against foes of 200 health or more and less against weaker
     * ones (nothing at 20). Costs nothing.
     */
    public static final class Starmatter implements SocketEffect {

        public static double bonus(double power) {
            return Math.min(UxvConfig.starmatterCap, Math.max(0, UxvConfig.starmatterPerPower * power));
        }

        /** 0..1: how strong the target is (its health over 20, up to 200). */
        public static double weight(EntityLivingBase target) {
            return Math.max(0, Math.min(1, (target.getMaxHealth() - 20) / 180.0));
        }

        @Override
        public float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
            double w = weight(target);
            return w <= 0 ? damage : (float) (damage * (1 + bonus(power) * w));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector
                    .translateToLocalFormatted("valiermagic.tool_trait.embers.starmatter.tip", pct(bonus(power))));
        }
    }

    /**
     * Confluent (Confluent Magmatter parts): every trait in one tool strengthens the rest: the tool digs and hits
     * {@code confluentStep} faster and harder for each other trait it carries, at most {@code confluentCap}.
     */
    public static final class Confluent implements SocketEffect {

        public static double bonus(ItemStack host) {
            ToolStats st = ForgedTools.stats(host);
            int others = st == null ? 0 : Math.max(0, st.traits.size() - 1);
            return Math.min(UxvConfig.confluentCap, UxvConfig.confluentStep * others);
        }

        @Override
        public float breakSpeed(EntityPlayer player, ItemStack host, Block block, int meta, float speed, double power) {
            return (float) (speed * (1 + bonus(host)));
        }

        @Override
        public float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
            return (float) (damage * (1 + bonus(host)));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.tool_trait.embers.confluent.tip",
                    pct(UxvConfig.confluentStep),
                    pct(UxvConfig.confluentCap),
                    pct(bonus(host))));
        }
    }

    /**
     * The confluence core (kind 13, the Last Hammer's): every other registered forged trait runs in the tool too, each
     * with {@code lastHammerTraitPower} (or the core's own power, if lower), so each trait's own caps hold; together
     * they raise mining speed by at most {@code lastHammerSpeedCap} and a blow by at most {@code lastHammerDamageCap}.
     * Traits a part of their own carries (another core's charge) do nothing here; traits the tool already carries are
     * not run twice.
     */
    public static final class Confluence implements SocketEffect {

        /** Self-tests: member hook calls made. */
        public long calls;
        private List<String> members;
        private int membersOf = -1;

        /** Every registered trait it carries: all but itself and the cores' own traits. */
        public List<String> members() {
            if (members != null && membersOf == ToolTraits.ids()
                .size()) return members;
            List<String> l = new ArrayList<>();
            java.util.Set<String> cores = new java.util.HashSet<>();
            for (ToolParts.Core c : ToolParts.cores()) cores.add(c.traitId);
            for (String id : ToolTraits.ids()) if (!cores.contains(id)) l.add(id);
            members = Collections.unmodifiableList(l);
            membersOf = ToolTraits.ids()
                .size();
            return members;
        }

        /** The traits it runs in this tool now (those the tool doesn't carry already), with their effects. */
        List<SocketEffect> running(ItemStack host) {
            ToolStats st = ForgedTools.stats(host);
            List<SocketEffect> l = new ArrayList<>();
            for (String id : members()) {
                if (st != null && st.traits.containsKey(id)) continue;
                SocketEffect e = ToolTraits.effect(id);
                if (e != null && e != this) l.add(e);
            }
            return l;
        }

        public static double memberPower(double power) {
            return Math.max(0, Math.min(UxvConfig.lastHammerTraitPower, power));
        }

        @Override
        public float breakSpeed(EntityPlayer player, ItemStack host, Block block, int meta, float speed, double power) {
            double pw = memberPower(power);
            float s = speed;
            for (SocketEffect e : running(host)) {
                s = e.breakSpeed(player, host, block, meta, s, pw);
                calls++;
            }
            return (float) Math.max(Math.min(s, speed * (1 + UxvConfig.lastHammerSpeedCap)), Math.min(s, speed));
        }

        @Override
        public void harvest(EntityPlayer player, ItemStack host, BlockEvent.HarvestDropsEvent e, double power) {
            double pw = memberPower(power);
            for (SocketEffect m : running(host)) {
                m.harvest(player, host, e, pw);
                calls++;
            }
        }

        @Override
        public float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
            double pw = memberPower(power);
            float d = damage;
            for (SocketEffect e : running(host)) {
                d = e.attack(player, host, target, d, pw);
                calls++;
            }
            return (float) Math.max(Math.min(d, damage * (1 + UxvConfig.lastHammerDamageCap)), Math.min(d, damage));
        }

        @Override
        public void use(EntityPlayer player, ItemStack host, double power) {
            double pw = memberPower(power);
            for (SocketEffect e : running(host)) {
                e.use(player, host, pw);
                calls++;
            }
        }

        @Override
        public void tick(EntityPlayer player, ItemStack host, boolean worn, double power) {
            double pw = memberPower(power);
            for (SocketEffect e : running(host)) {
                e.tick(player, host, worn, pw);
                calls++;
            }
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.tool_trait.embers.confluence.tip",
                    members().size(),
                    Math.round(memberPower(power)),
                    pct(UxvConfig.lastHammerSpeedCap),
                    pct(UxvConfig.lastHammerDamageCap)));
        }
    }
}
