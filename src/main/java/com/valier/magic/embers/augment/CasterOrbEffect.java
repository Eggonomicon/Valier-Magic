package com.valier.magic.embers.augment;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.util.Vec3;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.entity.EntityEmberBolt;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.socket.SocketEffect;

/**
 * Caster Orb (Embers): right-clicking the air with the host fires a bolt of activated ember that does 2 + 2 x power
 * damage (to creatures only, never blocks), for {@code bridge.casterEmber} ember from Mantle Jars in the inventory, at
 * most twice a second. (Embers fires on a swing; a swing at the air never reaches the server in 1.7.10.)
 */
public final class CasterOrbEffect implements SocketEffect {

    private final Map<EntityPlayer, Long> last = new WeakHashMap<>();
    /** Self-tests: bolts fired. */
    public int fired;

    public static float damage(double power) {
        return (float) (2 + 2 * power);
    }

    @Override
    public void use(EntityPlayer p, ItemStack host, double power) {
        long now = p.worldObj.getTotalWorldTime();
        Long l = last.get(p);
        if (l != null && now - l < 10) return;
        if (!EmberItems.take(p, EmbersConfig.casterEmber, false)) return;
        last.put(p, now);
        Vec3 look = p.getLookVec();
        double speed = 1.6;
        EntityEmberBolt bolt = new EntityEmberBolt(
            p.worldObj,
            p,
            p.posX + look.xCoord * 0.8,
            p.posY + p.getEyeHeight() - 0.1 + look.yCoord * 0.8,
            p.posZ + look.zCoord * 0.8,
            look.xCoord * speed,
            look.yCoord * speed,
            look.zCoord * speed);
        bolt.damage = damage(power);
        p.worldObj.spawnEntityInWorld(bolt);
        p.worldObj.playSoundAtEntity(p, "mob.ghast.fireball", 0.4f, 1.6f);
        fired++;
    }

    @Override
    public void tooltip(ItemStack host, double power, List<String> lines) {
        lines.add(
            "  " + StatCollector.translateToLocalFormatted(
                "valiermagic.embers.augment.caster_orb.tip",
                String.format("%.1f", damage(power)),
                Math.round(EmbersConfig.casterEmber)));
    }
}
