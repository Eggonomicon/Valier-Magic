package com.valier.magic.embers.ev;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.embers.item.ItemSimple;
import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.socket.SocketEvents;

/**
 * Cinder Staff (EV): hold right-click to gather a cinder, let go to throw it where you look (up to
 * {@code cinderStaffRange} blocks). It bursts in a sphere of up to {@code cinderStaffRadius} blocks for up to
 * {@code cinderStaffDamage} fire damage to every creature in it but players, both scaled by the charge, for up to
 * {@code cinderStaffEmber} ember from Mantle Jars. Never breaks blocks. A socket host (host tier 4).
 */
public class ItemCinderStaff extends ItemSimple implements com.valier.magic.socket.ISocketHost {

    private final Map<EntityPlayer, Long> last = new WeakHashMap<>();
    /** Self-tests: blasts thrown, creatures hit. */
    public int blasts, hits;

    public ItemCinderStaff() {
        super("cinder_staff");
        setMaxStackSize(1);
        setFull3D();
        setHarvestLevel(ItemBlazingRay.CLASS, 4);
    }

    @Override
    public int getMaxItemUseDuration(ItemStack s) {
        return 72000;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack s) {
        return EnumAction.bow;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World w, EntityPlayer p) {
        if (EmberItems.take(p, EvConfig.staffEmber * 0.25, true)) p.setItemInUse(stack, getMaxItemUseDuration(stack));
        return stack;
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World w, EntityPlayer p, int left) {
        if (w.isRemote) return;
        int held = getMaxItemUseDuration(stack) - left;
        blast(p, stack, Math.min(1.0, held / (double) EvConfig.staffCharge));
    }

    /** Throws a cinder at {@code charge} (0..1; under a quarter does nothing). False if nothing was thrown. */
    public boolean blast(EntityPlayer p, ItemStack stack, double charge) {
        if (charge < 0.25) return false;
        if (!EvEffects.ready(last, p, com.valier.magic.socket.SocketCooldowns.scaled(stack, EvConfig.staffCooldown)))
            return false;
        if (!EmberItems.take(p, EvConfig.staffEmber * charge, false)) return false;
        EvBeam.Hit hit = EvBeam.trace(p, EvConfig.staffRange);
        double r = Math.max(1, EvConfig.staffRadius * charge);
        final float dmg = (float) (EvConfig.staffDamage * charge);
        World w = p.worldObj;
        double x = hit.end.xCoord, y = hit.end.yCoord, z = hit.end.zCoord;
        @SuppressWarnings("unchecked")
        List<EntityLivingBase> near = w.getEntitiesWithinAABB(
            EntityLivingBase.class,
            AxisAlignedBB.getBoundingBox(x - r, y - r, z - r, x + r, y + r, z + r));
        int n = 0;
        for (EntityLivingBase e : near) {
            if (!EvBeam.target(p, e) || e.getDistanceSq(x, y, z) > r * r + 1) continue;
            SocketEvents.quietly(() -> {
                if (e.attackEntityFrom(
                    new EntityDamageSourceIndirect("indirectMagic", p, p).setFireDamage()
                        .setProjectile(),
                    dmg)) e.setFire(3);
            });
            n++;
        }
        blasts++;
        hits += n;
        EvBeam.show(w, hit.start, hit.end, 6);
        EmbersNet.fx(w, 0, x, y, z);
        w.playSoundEffect(x, y, z, "mob.ghast.fireball", 1f, 0.8f);
        return true;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.embers.ev.staff.tip",
                Math.round(EvConfig.staffDamage),
                String.format("%.1f", EvConfig.staffRadius),
                Math.round(EvConfig.staffEmber)));
    }

    /** A socket host of EV's tier (4). */
    @Override
    public int hostTier(ItemStack stack) {
        return 4;
    }
}
