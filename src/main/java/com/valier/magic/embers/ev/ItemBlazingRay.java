package com.valier.magic.embers.ev;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.embers.item.ItemSimple;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.socket.SocketHosts;

/**
 * Blazing Ray (EV): an ember beam weapon. Right-click fires a beam of {@code blazingRayRange} blocks (a socketed Focal
 * Lens lengthens it) for {@code blazingRayDamage} fire damage, {@code blazingRayEmber} ember from Mantle Jars a shot,
 * at most twice a second. It is a socket host (host tier 4): the beam counts as its hit, so its sockets' attack
 * effects work on it.
 */
public class ItemBlazingRay extends ItemSimple implements com.valier.magic.socket.ISocketHost {

    /** Tool class that makes it a socket host. */
    public static final String CLASS = "valiermagic_ember_weapon";
    private final Map<EntityPlayer, Long> last = new WeakHashMap<>();
    /** Self-tests: shots fired, creatures hit. */
    public int shots, hits;

    public ItemBlazingRay() {
        super("blazing_ray");
        setMaxStackSize(1);
        setFull3D();
        setHarvestLevel(CLASS, 4);
    }

    /** Beam length for this ray, with its Focal Lens. */
    public static double range(ItemStack ray) {
        Double lens = EvContent.focalLensType == null ? null
            : SocketHosts.powerByType(ray)
                .get(EvContent.focalLensType);
        return EvConfig.rayRange + (lens == null ? 0 : EvEffects.FocalLens.rayBonus(lens));
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World w, EntityPlayer p) {
        if (!w.isRemote) fire(p, stack);
        p.swingItem();
        return stack;
    }

    /** One shot (server); false if it is cooling down or the jars are empty. */
    public boolean fire(EntityPlayer p, ItemStack stack) {
        if (!EvEffects.ready(last, p, com.valier.magic.socket.SocketCooldowns.scaled(stack, EvConfig.rayCooldown)))
            return false;
        if (!EmberItems.take(p, EvConfig.rayEmber, false)) return false;
        EvBeam.Hit hit = EvBeam.trace(p, range(stack));
        shots++;
        if (hit.entity != null && EvBeam.target(p, hit.entity)) {
            // the player's own hit: the ray's socket effects (and heat) apply as for a melee weapon
            if (hit.entity.attackEntityFrom(
                DamageSource.causePlayerDamage(p)
                    .setFireDamage(),
                (float) EvConfig.rayDamage)) hit.entity.setFire(2);
            hits++;
        }
        EvBeam.show(p.worldObj, hit.start, hit.end, 10);
        p.worldObj.playSoundAtEntity(p, "mob.blaze.hit", 0.5f, 1.6f);
        return true;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.embers.ev.ray.tip",
                Math.round(EvConfig.rayDamage),
                Math.round(range(s)),
                Math.round(EvConfig.rayEmber)));
    }

    /** A socket host of EV's tier (4). */
    @Override
    public int hostTier(ItemStack stack) {
        return 4;
    }
}
