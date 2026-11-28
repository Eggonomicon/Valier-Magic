package com.valier.magic.embers.forged;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.socket.SocketEffect;

/**
 * The material traits' effects (ember for kindling and radiant, starlight for starlit). They use only what the world
 * gives: kindling a smelting chance, starlit the open night sky, radiant the open day sky, so the trait itself costs
 * nothing extra; GT ore processing stays the better yield, as with the Superheater.
 */
public final class TraitEffects {

    private TraitEffects() {}

    public static final String KINDLING = "embers.kindling", STARLIT = "sorcery.starlit", RADIANT = "embers.radiant";
    /** Per point of power, under a full sky (the same steps as Sorcery's Starlit Crystal). */
    public static final double MINING = 0.06, DAMAGE = 0.04;

    static void registerDefaults() {
        ToolTraits.register(KINDLING, new Kindling());
        ToolTraits.register(RADIANT, new Radiant());
        ToolTraits.registerFallback(STARLIT, new Starlit()); // Sorcery replaces it with its own
    }

    /** 0..1: how much open night sky the player stands under (0 by day, under a roof, or without a sky). */
    public static double night(EntityPlayer p) {
        World w = p == null ? null : p.worldObj;
        if (w == null || w.provider.hasNoSky || !openSky(p)) return 0;
        float angle = w.getCelestialAngle(1f); // 0 noon, 0.5 midnight
        double d = Math.cos((angle - 0.5) * 2 * Math.PI); // 1 at midnight, -1 at noon
        return Math.max(0, Math.min(1, d * 2 - 0.2));
    }

    /** 0..1: how much open day sky the player stands under. */
    public static double day(EntityPlayer p) {
        World w = p == null ? null : p.worldObj;
        if (w == null || w.provider.hasNoSky || !openSky(p)) return 0;
        float angle = w.getCelestialAngle(1f);
        double d = Math.cos(angle * 2 * Math.PI); // 1 at noon
        return Math.max(0, Math.min(1, d * 2 - 0.2)) * (w.isRaining() ? 0.5 : 1);
    }

    private static boolean openSky(EntityPlayer p) {
        int x = MathHelper.floor_double(p.posX), y = MathHelper.floor_double(p.posY),
            z = MathHelper.floor_double(p.posZ);
        return p.worldObj.canBlockSeeTheSky(x, y + 1, z);
    }

    /** Kindling (Dawnstone): drops come out smelted by chance; hits singe. */
    public static final class Kindling implements SocketEffect {

        public static double chance(double power) {
            return Math.min(1.0, ForgedConfig.kindlingChance * power);
        }

        @Override
        public void harvest(EntityPlayer player, ItemStack host, BlockEvent.HarvestDropsEvent e, double power) {
            double chance = chance(power);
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
            if (!target.isImmuneToFire()) target.setFire((int) (1 + power));
            return damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.tool_trait.embers.kindling.tip",
                    Math.round(chance(power) * 100)));
        }
    }

    /** Starlit (Starmetal), Embers' fallback until Sorcery registers its own: faster and harder under the night sky. */
    public static final class Starlit implements SocketEffect {

        @Override
        public float breakSpeed(EntityPlayer player, ItemStack host, Block block, int meta, float speed, double power) {
            double s = night(player);
            return s <= 0 ? speed : (float) (speed * (1 + MINING * power * s));
        }

        @Override
        public float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
            double s = night(player);
            return s <= 0 ? damage : (float) (damage * (1 + DAMAGE * power * s));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.tool_trait.sorcery.starlit.tip",
                    Math.round(MINING * power * 100),
                    Math.round(DAMAGE * power * 100)));
        }
    }

    /** Radiant (Sunsteel): faster under the day sky; burns and hurts the undead. */
    public static final class Radiant implements SocketEffect {

        @Override
        public float breakSpeed(EntityPlayer player, ItemStack host, Block block, int meta, float speed, double power) {
            double s = day(player);
            return s <= 0 ? speed : (float) (speed * (1 + MINING * power * s));
        }

        @Override
        public float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
            if (target.getCreatureAttribute() != EnumCreatureAttribute.UNDEAD) return damage;
            target.setFire((int) (2 + power));
            return damage + (float) (0.5 * power);
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.tool_trait.embers.radiant.tip",
                    Math.round(MINING * power * 100),
                    String.format("%.1f", 0.5 * power)));
        }
    }
}
