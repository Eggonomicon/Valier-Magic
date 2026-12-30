package com.valier.magic.forgecraft;

import static com.valier.magic.forgecraft.RegaliaRules.*;
import static com.valier.magic.forgecraft.RegaliaPowers.*;

import java.util.UUID;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.nbt.NBTTagCompound;
import com.valier.magic.energy.ember.EmberItems;

/** Only our own lease can change a capability. A purchased second includes hovering or idling. */
final class RegaliaMotion {
    static final String ARM = "VMRegaliaReady", WING = "VMRegaliaWing", STRIDE = "VMRegaliaStride", SAFE = "VMRegaliaLanding";
    private static final String RETURN = "VMRegaliaEndReturn";
    private static final UUID SPEED = UUID.fromString("1af2122d-88e0-437e-9591-808d5229ce7d");
    private RegaliaMotion() {}

    static int chest(EntityPlayer p) { return RegaliaEligibility.armour(p.inventory.armorInventory[2], 2); }
    static int flying(EntityPlayer p) {
        if (!p.getEntityData().hasKey(WING, 10)) return -1;
        return p.getEntityData().getCompoundTag(WING).getInteger("tier") - 1;
    }
    static boolean canLaunch(EntityPlayer p) {
        return p.ridingEntity == null && !p.isPlayerSleeping();
    }
    static boolean ascended(EntityPlayer p) {
        return p.getEntityData().hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10)
            && p.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG).getBoolean("ValierAscended");
    }
    static boolean external(EntityPlayer p) {
        return p.capabilities.isCreativeMode || ascended(p) || p.getEntityData().getBoolean("ValierSkyward");
    }

    // In 1.7.10 setFlySpeed is client-only. Round-trip the capability's own NBT on transitions,
    // changing just flySpeed, then send the normal server packet. No client symbol on this path.
    static void speed(PlayerCapabilities caps, float value) {
        NBTTagCompound tmp = new NBTTagCompound();
        caps.writeCapabilitiesToNBT(tmp);
        tmp.getCompoundTag("abilities").setFloat("flySpeed", value);
        caps.readCapabilitiesFromNBT(tmp);
    }
    static boolean pay(EntityPlayer p, int age) {
        School s = SET[age];
        if (s.burn() > 0) return EmberItems.take(p, s.burn(), false);
        String key = "aer" + age;
        int stored = data(p, false).getInteger(key);
        int left = credit(age, stored, false);
        if (left < 0) {
            if (!RegaliaAer.take(p)) return false;
            left = credit(age, 0, true);
        }
        data(p, true).setInteger(key, left);
        return true;
    }
    static void toggleFlight(EntityPlayer p, long now) {
        if (p.getEntityData().hasKey(ARM) || p.getEntityData().hasKey(WING)) {
            stopFlight(p, now);
            tell(p, "land");
            return;
        }
        int age = chest(p);
        PlayerCapabilities c = p.capabilities;
        if (RegaliaFlightPolicy.blocked(p)) {
            tell(p, "grounded");
            return;
        }
        if (!flightAllowed(age, canLaunch(p), age >= 0, c.allowFlying || c.isFlying || external(p))) {
            tell(p, age < 0 ? "chest" : !canLaunch(p) ? "position" : "other");
            return;
        }
        if (p.onGround) {
            // A grounded 1.7 client drops isFlying. Reserve nothing until the actual jump.
            NBTTagCompound arm = new NBTTagCompound();
            arm.setInteger("tier", age + 1);
            arm.setInteger("dimension", p.dimension);
            arm.setLong("until", now + 100);
            p.getEntityData().setTag(ARM, arm);
            tell(p, "ready");
            return;
        }
        if (!pay(p, age)) { tell(p, SET[age].aer() > 0 ? "phial" : "jar", SET[age].burn()); return; }
        NBTTagCompound grant = new NBTTagCompound();
        grant.setInteger("tier", age + 1);
        grant.setInteger("dimension", p.dimension);
        grant.setFloat("previous", c.getFlySpeed());
        grant.setLong("bill", now + 20);
        p.getEntityData().setTag(WING, grant);
        p.getEntityData().removeTag(SAFE);
        c.allowFlying = c.isFlying = true;
        speed(c, flySpeed(age));
        p.fallDistance = 0;
        p.sendPlayerAbilities();
        RegaliaSignals.cast(p, age, 0);
        tell(p, "air", SET[age].fly(), fuel(p, age));
    }
    static String fuel(EntityPlayer p, int age) {
        if (age < 0) return "-";
        School s = SET[age];
        return s.aer() > 0 ? data(p, false).getInteger("aer" + age) + "s Aer / " + s.aer() + "s per phial"
            : s.burn() + " Ember/s";
    }

    static void restore(PlayerCapabilities caps, int age, float old, boolean keep) {
        if (age >= 0 && age < COUNT && caps.getFlySpeed() == flySpeed(age))
            speed(caps, Float.isFinite(old) && old > 0 && old <= 1 ? old : .05f);
        if (!keep) caps.allowFlying = caps.isFlying = false;
    }
    static void stopFlight(EntityPlayer p, long now) {
        NBTTagCompound root = p.getEntityData();
        root.removeTag(ARM);
        if (!root.hasKey(WING, 10)) { root.removeTag(WING); return; }
        NBTTagCompound grant = root.getCompoundTag(WING);
        int age = flying(p);
        root.removeTag(WING);
        boolean keep = external(p);
        PlayerCapabilities c = p.capabilities;
        restore(c, age, grant.getFloat("previous"), keep);
        if (!keep) protectLanding(p, now);
        if (!p.isDead) p.sendPlayerAbilities();
    }

    // The End exit creates a new player. Carry only the active, paid flight of a non-death clone.
    // Do not use PlayerPersisted for this transfer. The one-shot record is consumed on respawn.
    static void prepareReturn(EntityPlayer original, EntityPlayer next, boolean death) {
        NBTTagCompound dst = next.getEntityData();
        dst.removeTag(RETURN);
        if (death || !server(original) || external(original) || !original.capabilities.allowFlying) return;
        int age = flying(original);
        if (age < 0 || age >= COUNT || age != chest(original)) return;
        NBTTagCompound old = original.getEntityData().getCompoundTag(WING);
        if ((!original.capabilities.isFlying && !old.getBoolean("parked")) || !old.hasKey("bill", 4)) return;
        dst.setTag(RETURN, old.copy());
    }

    static void finishReturn(EntityPlayer p, long time) {
        NBTTagCompound root = p.getEntityData();
        if (!root.hasKey(RETURN, 10)) return;
        NBTTagCompound grant = root.getCompoundTag(RETURN);
        root.removeTag(RETURN);
        int age = grant.getInteger("tier") - 1;
        PlayerCapabilities c = p.capabilities;
        if (!active(p) || external(p) || c.allowFlying || c.isFlying || !canLaunch(p)
            || age < 0 || age >= COUNT || age != chest(p) || !grant.hasKey("bill", 4)
            || grant.getLong("bill") > time + 20) return;
        if (RegaliaFlightPolicy.blocked(p)) {
            protectLanding(p, time);
            tell(p, "grounded");
            return;
        }
        grant.setFloat("previous", c.getFlySpeed());
        root.setTag(WING, grant);
        arrive(p, grant, age, time);
    }

    static void travel(EntityPlayer p, int from, int to, long time) {
        NBTTagCompound root = p.getEntityData();
        root.removeTag(ARM); // Waiting to jump is not paid flight.
        if (!root.hasKey(WING, 10)) return;
        NBTTagCompound grant = root.getCompoundTag(WING);
        int age = flying(p);
        if (p.dimension != to) return; // stale event
        if (grant.getInteger("dimension") == to && from != to) return; // already handled
        if (grant.getInteger("dimension") != from || !active(p) || external(p) || !canLaunch(p)
            || age < 0 || age >= COUNT || age != chest(p) || !p.capabilities.allowFlying
            || !grant.hasKey("bill", 4) || grant.getLong("bill") > time + 20) {
            stopFlight(p, time);
            return;
        }
        if (RegaliaFlightPolicy.blocked(p)) {
            stopFlight(p, time);
            tell(p, "grounded");
            return;
        }
        arrive(p, grant, age, time);
    }

    private static void arrive(EntityPlayer p, NBTTagCompound grant, int age, long time) {
        grant.setInteger("dimension", p.dimension);
        // A transfer never restarts the paid second. If it expired, pay just the next one.
        if (!renew(p, grant, age, time)) return;
        grant.setLong("arrival", time + 20);
        grant.setBoolean("parked", p.onGround);
        p.capabilities.allowFlying = true;
        p.capabilities.isFlying = !p.onGround;
        speed(p.capabilities, flySpeed(age));
        p.getEntityData().removeTag(SAFE);
        p.fallDistance = 0;
        p.sendPlayerAbilities();
    }

    private static void protectLanding(EntityPlayer p, long now) {
        if (!p.onGround && !p.isDead) {
            p.getEntityData().setLong(SAFE, now + 200);
            p.fallDistance = 0;
        }
    }

    private static boolean renew(EntityPlayer p, NBTTagCompound grant, int age, long now) {
        if (now < grant.getLong("bill")) return true;
        if (!pay(p, age)) {
            stopFlight(p, now);
            tell(p, SET[age].aer() > 0 ? "emptyAer" : "emptyJar");
            return false;
        }
        grant.setLong("bill", now + 20);
        if (SET[age].aer() > 0 && data(p, false).getInteger("aer" + age) == 4) tell(p, "last");
        return true;
    }

    static void toggleStep(EntityPlayer p, long counts) {
        if (p.getEntityData().hasKey(STRIDE)) { stopStep(p); tell(p, "walk"); return; }
        int age = best(counts);
        if (!full(counts, age)) { tell(p, "suit"); return; }
        stopStep(p);
        IAttributeInstance move = p.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        // Flat fraction of standard walking speed, never a multiplier on other equipment.
        move.applyModifier(new AttributeModifier(SPEED, "Regalia stride", SET[age].step() * .001d, 0).setSaved(false));
        p.getEntityData().setInteger(STRIDE, age + 1);
        tell(p, "pace", SET[age].step());
        RegaliaSignals.cast(p, age, 2);
    }
    static void stopStep(EntityPlayer p) {
        IAttributeInstance move = p.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        if (move != null && move.getModifier(SPEED) != null) move.removeModifier(move.getModifier(SPEED));
        p.getEntityData().removeTag(STRIDE);
    }
    static void tick(EntityPlayer p, long now) {
        NBTTagCompound root = p.getEntityData();
        if (root.hasKey(SAFE) && (p.onGround || left(now, root.getLong(SAFE), 10) == 0)) root.removeTag(SAFE);
        if (root.hasKey(STRIDE) && (!active(p) || !full(counts(p), root.getInteger(STRIDE) - 1))) stopStep(p);
        if (root.hasKey(ARM) && !root.hasKey(ARM, 10)) root.removeTag(ARM);
        // Respect a new veto while waiting to jump or flying, before any further charge.
        if ((root.hasKey(ARM, 10) || root.hasKey(WING, 10)) && RegaliaFlightPolicy.blocked(p)) {
            stopFlight(p, now);
            if (active(p)) tell(p, "grounded");
            return;
        }
        if (root.hasKey(ARM, 10)) {
            NBTTagCompound arm = root.getCompoundTag(ARM);
            if (!active(p) || !canLaunch(p) || arm.getInteger("dimension") != p.dimension
                || left(now, arm.getLong("until"), 5) == 0
                || arm.getInteger("tier") != chest(p) + 1 || p.capabilities.allowFlying) {
                root.removeTag(ARM);
                if (active(p)) tell(p, "cancel");
            } else if (!p.onGround) {
                root.removeTag(ARM);
                toggleFlight(p, now);
            }
            return;
        }
        if (!root.hasKey(WING, 10)) { root.removeTag(WING); return; }
        int age = flying(p);
        PlayerCapabilities c = p.capabilities;
        NBTTagCompound grant = root.getCompoundTag(WING);
        long due = grant.getLong("bill");
        // On solid portal exits the client lands automatically. Remain ready for the first jump,
        // without fighting manual shutdown or a provider withdrawing permission.
        if (p.onGround && left(now, grant.getLong("arrival"), 1) > 0) grant.setBoolean("parked", true);
        boolean parked = grant.getBoolean("parked");
        if (!active(p) || !canLaunch(p) || grant.getInteger("dimension") != p.dimension || external(p)
            || age < 0 || age >= COUNT || age != chest(p) || !c.allowFlying || (!c.isFlying && !parked)
            || c.getFlySpeed() != flySpeed(age) || due > now + 20) {
            stopFlight(p, now);
            if (active(p)) tell(p, "land");
            return;
        }
        if (!renew(p, grant, age, now)) return;
        if (parked && !p.onGround) {
            grant.removeTag("parked");
            grant.removeTag("arrival");
            c.isFlying = true;
            p.fallDistance = 0;
            p.sendPlayerAbilities();
        }
    }
}
