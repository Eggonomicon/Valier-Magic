package com.valier.magic.embers.uxv;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import com.valier.magic.perf.Cost;
import com.valier.magic.socket.SocketEvents;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketSet;
import com.valier.magic.socket.SocketSets;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The Confluence Ascendant's four-piece bonus. Worn as four, with every piece holding a socketable of every family
 * (an augment, a rune and a gem; a family nothing in the build makes is not asked for), the pieces wake every
 * registered hybrid set ({@link SocketSets}: a set naming socketables of both arts, an Embers augment or rune beside a
 * gem), whether or not the set's members exist in this build. Sets already active in the player's own hosts are not
 * woken twice.
 * <ul>
 * <li><b>Capped:</b> a woken set runs with {@code ascendantShare} of the pieces' mean socket power, at most
 * {@code ascendantSetPower}, below what a real set of UXV members gives, and the sets' own caps still hold. Together
 * the woken sets raise a blow dealt by at most {@code ascendantAttackCap}, take at most {@code ascendantDefendCap} off
 * one taken and raise mining speed by at most {@code ascendantSpeedCap}.</li>
 * <li><b>Hooks:</b> their worn and combat effects (blows dealt and taken, mining speed, the once-a-second tick) run,
 * with the chestpiece as their host. Harvest effects (vein mining and the like) only run from a real set in a
 * tool.</li>
 * <li><b>Performance:</b> four armour slots are looked at per event; the hybrid sets are listed once.</li>
 * </ul>
 */
public final class Ascendant {

    public static final Ascendant EVENTS = new Ascendant();
    /** Self-tests: woken-set hook calls made. */
    public static long calls;

    private Ascendant() {}

    private static List<SocketSet> hybrid;
    private static int hybridOf = -1;

    /**
     * Every registered hybrid set: a member that is an Embers augment or rune ({@code embers.*}) and one that is a gem
     * (a Sorcery socketable, {@code sorcery.*}, or a GEM such as the Kindled Crystal). Listed once (again if more sets
     * are registered).
     */
    public static List<SocketSet> hybridSets() {
        List<SocketSet> all = SocketSets.all();
        if (hybrid != null && hybridOf == all.size()) return hybrid;
        List<SocketSet> l = new ArrayList<>();
        for (SocketSet s : all) if (isHybrid(s)) l.add(s);
        hybrid = Collections.unmodifiableList(l);
        hybridOf = all.size();
        return hybrid;
    }

    public static boolean isHybrid(SocketSet s) {
        boolean embers = false, gem = false;
        for (String id : s.typeIds) {
            SocketType t = SocketTypes.get(id);
            if (id.startsWith("sorcery.") || t != null && t.kind == SocketKind.GEM) gem = true;
            else if (id.startsWith("embers.")) embers = true;
        }
        return embers && gem;
    }

    // ---- the pieces

    /** The families a piece must hold: augment, rune and gem, less any family nothing in the build makes. */
    static Set<SocketKind> needed() {
        Set<SocketKind> k = EnumSet.noneOf(SocketKind.class);
        for (SocketType t : SocketTypes.all()) k.add(t.kind);
        return k;
    }

    private static Set<SocketKind> needed;

    private static Set<SocketKind> neededCached() {
        if (needed == null || needed.size() < 3) needed = needed();
        return needed;
    }

    /** Does this piece hold a socketable of every family? */
    public static boolean families(ItemStack piece) {
        if (piece == null || !(piece.getItem() instanceof ItemConfluenceArmor)) return false;
        Set<SocketKind> have = EnumSet.noneOf(SocketKind.class);
        for (SocketHosts.Socketed g : SocketHosts.gems(piece)) have.add(g.type.kind);
        return have.containsAll(neededCached());
    }

    /** The families a piece still lacks, by name ("" when it has them all). */
    public static String familyNames(ItemStack piece) {
        Set<SocketKind> have = EnumSet.noneOf(SocketKind.class);
        for (SocketHosts.Socketed g : SocketHosts.gems(piece)) have.add(g.type.kind);
        StringBuilder b = new StringBuilder();
        for (SocketKind k : neededCached()) {
            if (have.contains(k)) continue;
            if (b.length() > 0) b.append(", ");
            b.append(StatCollector.translateToLocal("valiermagic.socket.kind." + k.name()));
        }
        return b.toString();
    }

    /** Is the player wearing all four pieces? */
    public static boolean wearsAll(EntityPlayer p) {
        ItemStack[] a = p.inventory.armorInventory;
        for (int i = 0; i < 4; i++) if (a[i] == null || !(a[i].getItem() instanceof ItemConfluenceArmor)) return false;
        return true;
    }

    /** All four worn, each holding every family, none resting: the sets wake. */
    public static boolean awake(EntityPlayer p) {
        if (p == null || !wearsAll(p)) return false;
        for (ItemStack piece : p.inventory.armorInventory)
            if (!families(piece) || !SocketHosts.socketsWork(piece)) return false;
        return true;
    }

    /** The power a woken set runs with: a share of the pieces' mean socket power, capped. */
    public static double power(EntityPlayer p) {
        double sum = 0;
        int n = 0;
        for (ItemStack piece : p.inventory.armorInventory) for (SocketHosts.Socketed g : SocketHosts.gems(piece)) {
            sum += g.power;
            n++;
        }
        if (n == 0) return 0;
        return Math.max(0, Math.min(UxvConfig.ascendantSetPower, UxvConfig.ascendantShare * sum / n));
    }

    /** The hybrid sets the pieces wake for this player now (none if not awake): those not already active. */
    public static List<SocketSet> woken(EntityPlayer p) {
        if (!awake(p)) return Collections.emptyList();
        Map<SocketSet, Boolean> active = new IdentityHashMap<>();
        for (ItemStack piece : p.inventory.armorInventory)
            for (SocketHosts.Active a : SocketHosts.effects(piece)) if (a.set != null) active.put(a.set, Boolean.TRUE);
        ItemStack held = p.getCurrentEquippedItem();
        for (SocketHosts.Active a : SocketHosts.effects(held)) if (a.set != null) active.put(a.set, Boolean.TRUE);
        List<SocketSet> l = new ArrayList<>();
        for (SocketSet s : hybridSets()) if (!active.containsKey(s)) l.add(s);
        return l;
    }

    /** The chestpiece: the host the woken sets run on. */
    static ItemStack host(EntityPlayer p) {
        return p.inventory.armorInventory[2];
    }

    // ---- the hooks

    /** A blow dealt by an awake player, raised by the woken sets (capped). */
    public static float attack(EntityPlayer p, net.minecraft.entity.EntityLivingBase target, float damage) {
        List<SocketSet> sets = woken(p);
        if (sets.isEmpty()) return damage;
        double pw = power(p);
        ItemStack host = host(p);
        float d = damage;
        for (SocketSet s : sets) {
            d = s.bonus.attack(p, host, target, d, pw);
            calls++;
        }
        return (float) Math.max(Math.min(d, damage * (1 + UxvConfig.ascendantAttackCap)), Math.min(d, damage));
    }

    /** A blow taken by an awake player, cut by the woken sets (capped). */
    public static float defend(EntityPlayer p, net.minecraft.util.DamageSource source, float damage) {
        List<SocketSet> sets = woken(p);
        if (sets.isEmpty()) return damage;
        double pw = power(p);
        ItemStack host = host(p);
        float d = damage;
        for (SocketSet s : sets) {
            d = s.bonus.defend(p, host, source, d, pw);
            calls++;
        }
        return (float) Math.min(damage, Math.max(d, damage * (1 - UxvConfig.ascendantDefendCap)));
    }

    /** Mining speed of an awake player, raised by the woken sets (capped). */
    public static float breakSpeed(EntityPlayer p, net.minecraft.block.Block block, int meta, float speed) {
        List<SocketSet> sets = woken(p);
        if (sets.isEmpty()) return speed;
        double pw = power(p);
        ItemStack host = host(p);
        float s0 = speed, sp = speed;
        for (SocketSet s : sets) {
            sp = s.bonus.breakSpeed(p, host, block, meta, sp, pw);
            calls++;
        }
        return (float) Math.max(Math.min(sp, s0 * (1 + UxvConfig.ascendantSpeedCap)), Math.min(sp, s0));
    }

    /** The woken sets' once-a-second effects (worn), for an awake player; returns how many ran. */
    public static int tick(EntityPlayer p) {
        List<SocketSet> sets = woken(p);
        if (sets.isEmpty()) return 0;
        double pw = power(p);
        ItemStack host = host(p);
        for (SocketSet s : sets) {
            s.bonus.tick(p, host, true, pw);
            calls++;
        }
        return sets.size();
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void hurt(LivingHurtEvent e) {
        if (SocketEvents.busy() || e.entityLiving.worldObj.isRemote) return;
        long t0 = Cost.start();
        if (e.source.getEntity() instanceof EntityPlayer p && e.source.getSourceOfDamage() == p && wearsAll(p))
            e.ammount = attack(p, e.entityLiving, e.ammount);
        if (e.entityLiving instanceof EntityPlayer p && wearsAll(p)) e.ammount = defend(p, e.source, e.ammount);
        Cost.add("Sockets", t0);
    }

    @SubscribeEvent
    public void breakSpeed(PlayerEvent.BreakSpeed e) {
        if (wearsAll(e.entityPlayer)) e.newSpeed = breakSpeed(e.entityPlayer, e.block, e.metadata, e.newSpeed);
    }

    /** Once a second per player, as the socket tick hook. Registered on the FML bus. */
    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote
            || (e.player.ticksExisted + e.player.getEntityId()) % 20 != 0
            || !wearsAll(e.player)) return;
        long t0 = Cost.start();
        tick(e.player);
        Cost.add("Sockets", t0);
    }
}
