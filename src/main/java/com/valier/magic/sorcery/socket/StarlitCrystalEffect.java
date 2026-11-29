package com.valier.magic.sorcery.socket;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;

import com.valier.magic.socket.SocketEffect;
import com.valier.magic.sorcery.sky.Starlight;

/**
 * What a socketed Starlit Crystal does: while its holder stands under the open night sky in a starlit dimension, it
 * speeds mining and strengthens blows, by {@link #MINING} and {@link #DAMAGE} per point of socket power, times how much
 * starlight falls there now (full at midnight, nothing by day or under a roof).
 */
public final class StarlitCrystalEffect implements SocketEffect {

    /** Per point of socket power, at full starlight. */
    public static final double MINING = 0.06, DAMAGE = 0.04;

    /**
     * 0..2: how strongly the night sky reaches the player now (sky part only, no spot or height): up to 1 under the
     * open
     * night sky, a full 1 under a Firmament Ward (by day and underground too), doubled near a Throne of Stars.
     */
    public static double strength(EntityPlayer p) {
        if (p == null || p.worldObj == null) return 0;
        int x = MathHelper.floor_double(p.posX), y = MathHelper.floor_double(p.posY),
            z = MathHelper.floor_double(p.posZ);
        double open = p.worldObj.canBlockSeeTheSky(x, y + 1, z) ? Math.min(1.0, Starlight.sky(p.worldObj)) : 0;
        return Math.min(2.0, com.valier.magic.sorcery.sky.SkyFields.apply(p.worldObj, x, y, z, open));
    }

    @Override
    public float breakSpeed(EntityPlayer player, ItemStack host, Block block, int meta, float speed, double power) {
        double s = strength(player);
        return s <= 0 ? speed : (float) (speed * (1 + MINING * power * s));
    }

    @Override
    public float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
        double s = strength(player);
        return s <= 0 ? damage : (float) (damage * (1 + DAMAGE * power * s));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void tooltip(ItemStack host, double power, List lines) {
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiersorcery.socket.starlit",
                Math.round(MINING * power * 100),
                Math.round(DAMAGE * power * 100)));
    }
}
