package com.valier.magic.embers.augment;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.socket.SocketEffect;

/**
 * Superheater (Embers): broken blocks drop already cooked, as a furnace would cook them, and hits burn.
 * <ul>
 * <li>Cooking chance per drop: 50% x power, so a Steam augment on a wooden tool cooks half, an LV one on an iron pick
 * nearly all. A furnace gives one ingot per ore, so GregTech ore processing stays the better yield.</li>
 * <li>Hits set the target alight for 2 + 2 x power seconds and deal 0.5 x power more damage (not to fire-proof
 * mobs).</li>
 * </ul>
 */
public final class SuperheaterEffect implements SocketEffect {

    public static double cookChance(double power) {
        return Math.min(1.0, 0.5 * power);
    }

    @Override
    public void harvest(EntityPlayer player, ItemStack host, BlockEvent.HarvestDropsEvent e, double power) {
        double chance = cookChance(power);
        List<ItemStack> drops = e.drops;
        for (int i = 0; i < drops.size(); i++) {
            ItemStack d = drops.get(i);
            if (d == null) continue;
            ItemStack cooked = FurnaceRecipes.smelting()
                .getSmeltingResult(d);
            if (cooked == null || (chance < 1 && e.world.rand.nextDouble() >= chance)) continue;
            ItemStack out = cooked.copy();
            out.stackSize = Math.min(out.getMaxStackSize(), cooked.stackSize * d.stackSize);
            drops.set(i, out);
        }
    }

    @Override
    public float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
        if (target.isImmuneToFire()) return damage;
        target.setFire((int) (2 + 2 * power));
        return damage + (float) (0.5 * power);
    }

    @Override
    public void tooltip(ItemStack host, double power, List<String> lines) {
        lines.add(
            "  " + StatCollector.translateToLocalFormatted(
                "valiermagic.embers.augment.superheater.tip",
                Math.round(cookChance(power) * 100),
                String.format("%.1f", 0.5 * power),
                (int) (2 + 2 * power)));
    }
}
