package com.valier.magic.sorcery.perk;

import java.util.UUID;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import com.valier.magic.codex.Codex;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.sorcery.sky.Discovery;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Player attunement (ZPM, Astral's perks): a player attuned to one of the five great constellations gains its perk,
 * growing with their attunement level (1 to {@value #MAX_LEVEL}), earned by time under the open night sky while
 * attuned (a point a minute; level n needs {@value #POINTS_PER_LEVEL} x n points). Kept in the player's persisted NBT
 * under {@value #KEY}. The perks, per level:
 * <ul>
 * <li>aevitas: heals 0.1 health a second; armara: takes 2.5% less damage; discidia: deals 3% more damage;</li>
 * <li>evorsio: digs 5% faster; vicio: moves 2% faster.</li>
 * </ul>
 */
public final class PlayerAttunement {

    public static final String KEY = "ValierMagic.Attunement";
    public static final int MAX_LEVEL = 10, POINTS_PER_LEVEL = 30;
    static final UUID SPEED = UUID.fromString("5e1f7e57-a77e-4000-8000-00000000f1c0");

    private PlayerAttunement() {}

    static NBTTagCompound data(EntityPlayer p) {
        NBTTagCompound e = p.getEntityData();
        if (!e.hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10))
            e.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        NBTTagCompound persisted = e.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!persisted.hasKey(KEY, 10)) persisted.setTag(KEY, new NBTTagCompound());
        return persisted.getCompoundTag(KEY);
    }

    /** The constellation {@code p} is attuned to, or null. */
    public static Constellation of(EntityPlayer p) {
        NBTTagCompound d = data(p);
        return d.hasKey("Constellation") ? Constellations.byName(d.getString("Constellation")) : null;
    }

    public static int points(EntityPlayer p) {
        return data(p).getInteger("Points");
    }

    /** Level 0..MAX_LEVEL from points: level n needs POINTS_PER_LEVEL x n(n+1)/2 points in all. */
    public static int level(EntityPlayer p) {
        if (nearThrone(p)) return MAX_LEVEL; // the Throne of Stars: every great perk at its height
        if (of(p) == null) return 0;
        int pts = points(p), lvl = 0;
        while (lvl < MAX_LEVEL && pts >= POINTS_PER_LEVEL * (lvl + 1) * (lvl + 2) / 2) lvl++;
        return Math.max(1, lvl);
    }

    /**
     * Server: attunes {@code p} to {@code c} (a great constellation in tonight's sky that they have discovered); a new
     * constellation starts again from level 1. Returns false if it can't.
     */
    public static boolean attune(EntityPlayer p, Constellation c) {
        if (c == null || c.kind != Constellation.Kind.MAJOR || !Discovery.knows(p, c)) return false;
        NBTTagCompound d = data(p);
        if (!c.name.equals(d.getString("Constellation"))) {
            d.setString("Constellation", c.name);
            d.setInteger("Points", 0);
        }
        applySpeed(p);
        Codex.event(p, "sorcery.attuned_player");
        Codex.event(p, "sorcery.attuned_player." + c.name);
        return true;
    }

    /** Server: forgets the attunement. */
    public static void clear(EntityPlayer p) {
        NBTTagCompound e = p.getEntityData()
            .getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        e.removeTag(KEY);
        applySpeed(p);
    }

    /** Adds {@code n} points (time under the night sky). */
    public static void addPoints(EntityPlayer p, int n) {
        int before = level(p);
        data(p).setInteger("Points", points(p) + n);
        int after = level(p);
        if (after > before) {
            p.addChatMessage(new ChatComponentTranslation("valiersorcery.attune.level", after));
            applySpeed(p);
        }
    }

    /** Whether {@code p} has the perk of {@code name}: attuned to it, or near a working Throne of Stars (all five). */
    static boolean is(EntityPlayer p, String name) {
        Constellation c = of(p);
        return c != null && c.name.equals(name) || nearThrone(p);
    }

    static boolean nearThrone(EntityPlayer p) {
        return com.valier.magic.sorcery.sky.SkyFields.nearThrone(
            p.worldObj,
            net.minecraft.util.MathHelper.floor_double(p.posX),
            net.minecraft.util.MathHelper.floor_double(p.posY),
            net.minecraft.util.MathHelper.floor_double(p.posZ));
    }

    /** Vicio's perk as a movement speed modifier (0 when not attuned to vicio). */
    static void applySpeed(EntityPlayer p) {
        IAttributeInstance a = p.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        if (a == null) return;
        AttributeModifier old = a.getModifier(SPEED);
        if (old != null) a.removeModifier(old);
        if (is(p, "vicio")) a.applyModifier(new AttributeModifier(SPEED, "Vicio attunement", 0.02 * level(p), 2));
    }

    /** The perks' event handlers (registered on both buses by the Sorcery module). */
    public static final class Events {

        @SubscribeEvent
        public void tick(TickEvent.PlayerTickEvent e) {
            if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote) return;
            EntityPlayer p = e.player;
            if ((p.ticksExisted + p.getEntityId()) % 20 != 0 || of(p) == null && !nearThrone(p)) return;
            if (is(p, "aevitas") && p.getHealth() < p.getMaxHealth()) p.heal(0.1F * level(p));
            if ((p.ticksExisted + p.getEntityId()) % 1200 == 0 && Discovery.seesStars(p)) addPoints(p, 1);
        }

        @SubscribeEvent
        public void hurt(LivingHurtEvent e) {
            if (e.entityLiving instanceof EntityPlayer && is((EntityPlayer) e.entityLiving, "armara"))
                e.ammount *= (float) (1 - 0.025 * level((EntityPlayer) e.entityLiving));
            if (e.source.getEntity() instanceof EntityPlayer && is((EntityPlayer) e.source.getEntity(), "discidia"))
                e.ammount *= (float) (1 + 0.03 * level((EntityPlayer) e.source.getEntity()));
        }

        @SubscribeEvent
        public void dig(PlayerEvent.BreakSpeed e) {
            if (is(e.entityPlayer, "evorsio")) e.newSpeed *= (float) (1 + 0.05 * level(e.entityPlayer));
        }
    }
}
