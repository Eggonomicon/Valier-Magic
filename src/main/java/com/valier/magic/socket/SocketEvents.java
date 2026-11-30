package com.valier.magic.socket;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.perf.Cost;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * The one place socket effects run: one handler per Forge event, which looks only at the item involved (the held tool,
 * the worn armour) and does nothing more for equipment without sockets. Every socketed type runs with its total power,
 * then every active set with its members' average power. Use also adds heat: a block broken 1, a hit dealt 1, a hit
 * taken 1 per heat-bearing armour piece.
 */
public final class SocketEvents {

    public static final SocketEvents INSTANCE = new SocketEvents();

    /** Set while a socket effect is dealing its own damage, so that damage doesn't trigger effects again. */
    private static boolean busy;

    private SocketEvents() {}

    public static boolean busy() {
        return busy;
    }

    /** Effects that deal damage of their own wrap it in this, so it doesn't set off socket effects again. */
    public static void quietly(Runnable r) {
        boolean was = busy;
        busy = true;
        try {
            r.run();
        } finally {
            busy = was;
        }
    }

    @SubscribeEvent
    public void breakSpeed(PlayerEvent.BreakSpeed e) {
        ItemStack held = e.entityPlayer.getCurrentEquippedItem();
        List<SocketHosts.Active> act = SocketHosts.effects(held);
        if (act.isEmpty()) return;
        float speed = e.newSpeed;
        for (SocketHosts.Active a : act)
            speed = a.effect.breakSpeed(e.entityPlayer, held, e.block, e.metadata, speed, a.power);
        e.newSpeed = speed;
    }

    /** Right-click in the air with a host in hand (the server fires this for the use-item packet). */
    @SubscribeEvent
    public void use(net.minecraftforge.event.entity.player.PlayerInteractEvent e) {
        if (e.action != net.minecraftforge.event.entity.player.PlayerInteractEvent.Action.RIGHT_CLICK_AIR
            || e.entityPlayer.worldObj.isRemote) return;
        ItemStack held = e.entityPlayer.getCurrentEquippedItem();
        if (!SocketHosts.hasHeat(held)) return;
        long t0 = Cost.start();
        for (SocketHosts.Active a : SocketHosts.effects(held)) a.effect.use(e.entityPlayer, held, a.power);
        Cost.add("Sockets", t0);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void harvest(BlockEvent.HarvestDropsEvent e) {
        EntityPlayer p = e.harvester;
        if (p == null || e.world.isRemote) return;
        ItemStack held = p.getCurrentEquippedItem();
        if (!SocketHosts.hasHeat(held)) return;
        long t0 = Cost.start();
        for (SocketHosts.Active a : SocketHosts.effects(held)) a.effect.harvest(p, held, e, a.power);
        if (e.block.getBlockHardness(e.world, e.x, e.y, e.z) > 0) SocketHosts.addHeat(held, 1);
        Cost.add("Sockets", t0);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void hurt(LivingHurtEvent e) {
        if (busy || e.entityLiving.worldObj.isRemote) return;
        long t0 = Cost.start();
        // dealt: melee by a player with the host in hand
        if (e.source.getEntity() instanceof EntityPlayer p && e.source.getSourceOfDamage() == p) {
            ItemStack held = p.getCurrentEquippedItem();
            if (SocketHosts.hasHeat(held)) {
                float dmg = e.ammount;
                for (SocketHosts.Active a : SocketHosts.effects(held))
                    dmg = a.effect.attack(p, held, e.entityLiving, dmg, a.power);
                e.ammount = dmg;
                SocketHosts.addHeat(held, 1);
            }
        }
        // taken: by a player wearing hosts
        if (e.entityLiving instanceof EntityPlayer p) {
            for (ItemStack armour : p.inventory.armorInventory) {
                if (!SocketHosts.hasHeat(armour)) continue;
                float dmg = e.ammount;
                for (SocketHosts.Active a : SocketHosts.effects(armour))
                    dmg = a.effect.defend(p, armour, e.source, dmg, a.power);
                e.ammount = dmg;
                SocketHosts.addHeat(armour, 1);
            }
            final LivingHurtEvent ev = e;
            extraHosts(p, host -> {
                float dmg = ev.ammount;
                for (SocketHosts.Active a : SocketHosts.effects(host))
                    dmg = a.effect.defend(p, host, ev.source, dmg, a.power);
                ev.ammount = dmg;
                SocketHosts.addHeat(host, 1);
            });
        }
        Cost.add("Sockets", t0);
    }

    /** Self-tests: tick hook calls made. */
    public static long ticked;

    /**
     * Hosts a player has out in the world that count as worn while out (1.4: the Companion Bell while its companion
     * is out, an escort automaton's own stack): each gives the host stack for a player, or null.
     */
    public static final java.util.List<java.util.function.Function<EntityPlayer, ItemStack>> EXTRA_HOSTS = new java.util.concurrent.CopyOnWriteArrayList<>();

    static void extraHosts(EntityPlayer p, java.util.function.Consumer<ItemStack> each) {
        for (java.util.function.Function<EntityPlayer, ItemStack> f : EXTRA_HOSTS) {
            ItemStack s = f.apply(p);
            if (s != null && SocketHosts.hasHeat(s)) each.accept(s);
        }
    }

    /**
     * Once a second per player (offset by entity id, so players spread over the second): {@link SocketEffect#tick} for
     * the held host and each worn armour host. Equipment without sockets costs one cached lookup. Registered on the FML
     * bus.
     */
    @SubscribeEvent
    public void playerTick(cpw.mods.fml.common.gameevent.TickEvent.PlayerTickEvent e) {
        if (e.phase != cpw.mods.fml.common.gameevent.TickEvent.Phase.END || e.player.worldObj.isRemote
            || (e.player.ticksExisted + e.player.getEntityId()) % 20 != 0) return;
        tickHosts(e.player);
    }

    /** One tick pass over a player's held and worn hosts (also called by the self-tests). */
    public static void tickHosts(EntityPlayer p) {
        long t0 = Cost.start();
        ItemStack held = p.getCurrentEquippedItem();
        if (SocketHosts.hasHeat(held)) for (SocketHosts.Active a : SocketHosts.effects(held)) {
            a.effect.tick(p, held, false, a.power);
            ticked++;
        }
        for (ItemStack armour : p.inventory.armorInventory) {
            if (!SocketHosts.hasHeat(armour)) continue;
            for (SocketHosts.Active a : SocketHosts.effects(armour)) {
                a.effect.tick(p, armour, true, a.power);
                ticked++;
            }
        }
        extraHosts(p, host -> {
            for (SocketHosts.Active a : SocketHosts.effects(host)) {
                a.effect.tick(p, host, true, a.power);
                ticked++;
            }
        });
        Cost.add("Sockets", t0);
    }

    /** "Constellations: A, B (70% each)". */
    static String extrasLine(SocketType primary, List<SocketType> extras, double share) {
        StringBuilder names = new StringBuilder(StatCollector.translateToLocal(primary.nameKey));
        for (SocketType t : extras) names.append(", ")
            .append(StatCollector.translateToLocal(t.nameKey));
        return StatCollector
            .translateToLocalFormatted("valiermagic.socket.constellations", names, Math.round(share * 100));
    }

    /** Player's computer only (the event only fires there). */
    @SubscribeEvent
    public void tooltip(ItemTooltipEvent e) {
        ItemStack s = e.itemStack;
        List<String> lines = e.toolTip;
        SocketType asGem = SocketTypes.of(s);
        if (asGem != null) {
            int tier = SocketHosts.tierOf(s);
            int xp = s.hasTagCompound() ? s.getTagCompound()
                .getInteger(SocketHosts.XP) : 0;
            int grade = SocketPower.gradeFor(xp);
            double q = s.getItem() instanceof ISocketable is ? is.quality(s) : 1.0;
            lines.add(
                EnumChatFormatting.GOLD + StatCollector.translateToLocalFormatted(
                    "valiermagic.socket.gem",
                    StatCollector.translateToLocal("valiermagic.socket.kind." + asGem.kind.name()),
                    SocketPower.tierName(tier),
                    SocketPower.gradeName(grade)));
            List<SocketType> extras = SocketTypes.extras(s);
            double share = SocketTypes.share(1 + extras.size());
            lines.add(
                EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                    "valiermagic.socket.power",
                    String.format("%.2f", SocketPower.tierBase(tier) * SocketPower.gradeMult(grade) * q * share)));
            if (!extras.isEmpty()) lines.add(EnumChatFormatting.AQUA + extrasLine(asGem, extras, share));
        }
        if (!SocketHosts.hasHeat(s)) return;
        int lv = SocketHosts.level(s), max = SocketHosts.maxSlots(s);
        if (lv < max) lines.add(
            EnumChatFormatting.GOLD + StatCollector.translateToLocalFormatted(
                SocketHosts.canTemper(s) ? "valiermagic.socket.host.ready" : "valiermagic.socket.host",
                lv,
                SocketHosts.heat(s),
                SocketHosts.heatToTemper(lv)));
        else if (max < SocketHosts.maxSlotsEver(s)) lines.add(
            EnumChatFormatting.GOLD + StatCollector.translateToLocalFormatted("valiermagic.socket.host.raise", lv));
        else lines
            .add(EnumChatFormatting.GOLD + StatCollector.translateToLocalFormatted("valiermagic.socket.host.max", lv));
        List<SocketHosts.Socketed> gems = SocketHosts.gems(s);
        StringBuilder tiers = new StringBuilder();
        for (int i = 0; i < SocketHosts.slots(s); i++) {
            if (i > 0) tiers.append(' ');
            tiers.append(SocketPower.tierName(SocketHosts.socketTier(s, i)));
        }
        lines.add(
            EnumChatFormatting.GRAY
                + StatCollector
                    .translateToLocalFormatted("valiermagic.socket.slots", gems.size(), SocketHosts.slots(s), max)
                + (tiers.length() > 0 ? " [" + tiers + "]" : ""));
        for (SocketHosts.Socketed g : gems) {
            lines.add(
                EnumChatFormatting.YELLOW + " "
                    + StatCollector.translateToLocal(g.type.nameKey)
                    + " ("
                    + SocketPower.tierName(g.tier)
                    + ", "
                    + SocketPower.gradeName(g.grade)
                    + ") x"
                    + String.format("%.2f", g.power));
            if (!g.extras.isEmpty()) lines.add(
                EnumChatFormatting.AQUA + "  " + extrasLine(g.type, g.extras, SocketTypes.share(1 + g.extras.size())));
        }
        for (SocketHosts.Active a : SocketHosts.effects(s)) {
            if (a.set != null) lines.add(
                EnumChatFormatting.LIGHT_PURPLE + " "
                    + StatCollector.translateToLocalFormatted(
                        "valiermagic.socket.set",
                        StatCollector.translateToLocal(a.set.nameKey()),
                        String.format("%.2f", a.power)));
            a.effect.tooltip(s, a.power, lines);
        }
    }
}
