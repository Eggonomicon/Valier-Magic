package com.valier.magic.forgecraft;

import java.util.Iterator;
import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.socket.SocketEffect;

/**
 * A trait for every GT metal (1.7), given by the GT bridge from the metal's GT data ({@code forgecraft.gt.GtTraits}),
 * at a level of the metal's age + 1, so power follows the forged-trait formula ({@link ToolTraits#power}). Effects
 * saturate: they use {@code 1 + ln(power)}, so a top-age trait is a few times a Steam one, never hundreds.
 * <ul>
 * <li><b>Dense</b> (heavy metals): more knockback dealt, a slightly slower dig; armour takes less knockback.</li>
 * <li><b>Light</b> (light metals): a faster dig; armour lets you move a little faster.</li>
 * <li><b>Magnetic</b>: drops of the blocks you break go straight into your bag.</li>
 * <li><b>Heatproof</b> (melting point 3,000 K and up): the item never burns; armour cuts fire damage.</li>
 * <li><b>Hardened</b> (GT tool quality 5 and up): a share of wear is never taken.</li>
 * <li><b>Lustrous</b> (precious metals): more experience from blocks and kills.</li>
 * <li><b>Sanctified</b> (silver, platinum): more damage against the undead.</li>
 * <li><b>Irradiated</b> (radioactive elements): hits poison; carrying it needs radiological protection, as GT's own
 * radioactive items do.</li>
 * </ul>
 * The deep path's bridging traits (with {@code confluence.crossMod = deep}): Thaumium one more socket (a host tier),
 * Void Metal slow self-mending, Knightmetal more damage against armoured foes, Blood Infused Iron a small life-steal.
 */
public final class MetalTraits {

    private MetalTraits() {}

    public static final String DENSE = "forge.dense", LIGHT = "forge.light", MAGNETIC = "forge.magnetic",
        HEATPROOF = "forge.heatproof", HARDENED = "forge.hardened", LUSTROUS = "forge.lustrous",
        SANCTIFIED = "forge.sanctified", IRRADIATED = "forge.irradiated", THAUMIUM = "forge.thaumium",
        VOIDMETAL = "forge.voidmetal", KNIGHTMETAL = "forge.knightmetal", BLOODIRON = "forge.bloodiron";
    public static final String[] ALL = { DENSE, LIGHT, MAGNETIC, HEATPROOF, HARDENED, LUSTROUS, SANCTIFIED, IRRADIATED,
        THAUMIUM, VOIDMETAL, KNIGHTMETAL, BLOODIRON };

    /** 1 + ln(power): Steam about 1.1, UXV about 8. */
    public static double g(double power) {
        return 1 + Math.log(Math.max(1, power));
    }

    public static double denseKnockback(double power) {
        return Math.min(0.1, 0.015 * g(power));
    }

    public static double lightSpeed(double power) {
        return Math.min(0.03, 0.004 * g(power));
    }

    public static double heatproofCut(double power) {
        return Math.min(0.5, 0.06 * g(power));
    }

    public static double hardenedSaved(double power) {
        return Math.min(0.3, 0.04 * g(power));
    }

    public static double lustrousExtra(double power) {
        return Math.min(1.0, 0.15 * g(power));
    }

    public static double sanctifiedExtra(double power) {
        return Math.min(0.6, 0.08 * g(power));
    }

    static void register() {
        ToolTraits.register(DENSE, new Dense());
        ToolTraits.register(LIGHT, new Light());
        ToolTraits.register(MAGNETIC, new Magnetic());
        ToolTraits.register(HEATPROOF, new Heatproof());
        ToolTraits.register(HARDENED, new Hardened());
        ToolTraits.register(LUSTROUS, new Plain(LUSTROUS)); // its work is in ForgeEvents (break XP and kills)
        ToolTraits.register(SANCTIFIED, new Sanctified());
        ToolTraits.register(IRRADIATED, new Irradiated());
        ToolTraits.register(THAUMIUM, new Plain(THAUMIUM)); // a host tier, in the items' hostTier
        ToolTraits.register(VOIDMETAL, new VoidMetal());
        ToolTraits.register(KNIGHTMETAL, new Knightmetal());
        ToolTraits.register(BLOODIRON, new BloodIron());
    }

    static void line(List<String> lines, String id, Object... args) {
        lines.add(
            EnumChatFormatting.DARK_GRAY
                + StatCollector.translateToLocalFormatted("valiermagic.forge.trait." + id.substring(6) + ".tip", args));
    }

    static int pct(double share) {
        return (int) Math.round(share * 100);
    }

    /** A trait whose work is done elsewhere: only its tooltip here. */
    static final class Plain implements SocketEffect {

        final String id;

        Plain(String id) {
            this.id = id;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            if (id.equals(LUSTROUS)) line(lines, id, pct(lustrousExtra(power)));
            else line(lines, id);
        }
    }

    static final class Dense implements SocketEffect {

        @Override
        public float breakSpeed(EntityPlayer p, ItemStack host, net.minecraft.block.Block b, int meta, float speed,
            double power) {
            return speed * 0.95f;
        }

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            double k = Math.min(0.8, 0.15 * g(power));
            double dx = target.posX - p.posX, dz = target.posZ - p.posZ,
                d = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
            target.addVelocity(dx / d * k, 0.05, dz / d * k);
            target.velocityChanged = true;
            return damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            line(lines, DENSE, pct(denseKnockback(power)));
        }
    }

    static final class Light implements SocketEffect {

        @Override
        public float breakSpeed(EntityPlayer p, ItemStack host, net.minecraft.block.Block b, int meta, float speed,
            double power) {
            return (float) (speed * (1 + Math.min(0.2, 0.025 * g(power))));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            line(lines, LIGHT, pct(Math.min(0.2, 0.025 * g(power))));
        }
    }

    static final class Magnetic implements SocketEffect {

        /** Self-tests: drops pulled in. */
        static long pulled;

        @Override
        public void harvest(EntityPlayer p, ItemStack host, BlockEvent.HarvestDropsEvent e, double power) {
            if (p instanceof net.minecraftforge.common.util.FakePlayer) return;
            Iterator<ItemStack> it = e.drops.iterator();
            while (it.hasNext()) {
                ItemStack d = it.next();
                if (d == null) continue;
                if (p.inventory.addItemStackToInventory(d) && d.stackSize <= 0) {
                    it.remove();
                    pulled++;
                }
            }
            p.inventoryContainer.detectAndSendChanges();
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            line(lines, MAGNETIC);
        }
    }

    static final class Heatproof implements SocketEffect {

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource src, float damage, double power) {
            return src.isFireDamage() ? (float) (damage * (1 - heatproofCut(power) / 4)) : damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            line(lines, HEATPROOF, pct(heatproofCut(power)));
        }
    }

    static final class Hardened implements SocketEffect, ForgedTools.WearSaver {

        @Override
        public double wearSaved(ItemStack tool, double power) {
            return hardenedSaved(power);
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            line(lines, HARDENED, pct(hardenedSaved(power)));
        }
    }

    static final class Sanctified implements SocketEffect {

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            return target.isEntityUndead() ? (float) (damage * (1 + sanctifiedExtra(power))) : damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            line(lines, SANCTIFIED, pct(sanctifiedExtra(power)));
        }
    }

    static final class Irradiated implements SocketEffect {

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            target.addPotionEffect(new PotionEffect(Potion.poison.id, (int) (40 + 20 * g(power)), 0));
            return damage;
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (!ForgeBridge.get()
                .radiationProtected(p))
                ForgeBridge.get()
                    .irradiate(p, (int) Math.ceil(g(power)));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            line(lines, IRRADIATED);
        }
    }

    static final class VoidMetal implements SocketEffect {

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            // one use mended every 20 s (ticks run once a second)
            if (p.worldObj.getTotalWorldTime() / 20 % 20 != (p.getEntityId() & 15)) return;
            if (ForgedTools.isTool(host)) {
                net.minecraft.nbt.NBTTagCompound t = ForgedTools.tag(host);
                if (t != null && !t.getBoolean(ForgedTools.BROKEN) && t.getInteger(ForgedTools.DAMAGE) > 0)
                    t.setInteger(ForgedTools.DAMAGE, t.getInteger(ForgedTools.DAMAGE) - 1);
            } else {
                net.minecraft.nbt.NBTTagCompound t = ForgedGear.tag(host);
                if (t != null && !t.getBoolean(ForgedGear.BROKEN) && t.getInteger(ForgedGear.DAMAGE) > 0)
                    t.setInteger(ForgedGear.DAMAGE, t.getInteger(ForgedGear.DAMAGE) - 1);
            }
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            line(lines, VOIDMETAL);
        }
    }

    static final class Knightmetal implements SocketEffect {

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            int armour = target.getTotalArmorValue();
            if (armour <= 4) return damage;
            return (float) (damage * (1 + Math.min(0.3, 0.04 * g(power)) * Math.min(1, armour / 20.0)));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            line(lines, KNIGHTMETAL, pct(Math.min(0.3, 0.04 * g(power))));
        }
    }

    static final class BloodIron implements SocketEffect {

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            p.heal((float) Math.min(2.0, damage * Math.min(0.1, 0.02 * g(power))));
            return damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            line(lines, BLOODIRON, pct(Math.min(0.1, 0.02 * g(power))));
        }
    }
}
