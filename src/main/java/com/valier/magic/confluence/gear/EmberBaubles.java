package com.valier.magic.confluence.gear;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.ItemFluidContainer;

import com.valier.magic.bauble.Trinkets;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.alchemy.Essences;
import com.valier.magic.confluence.alchemy.ItemAmpoule;
import com.valier.magic.confluence.quintessence.Quintessence;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.sorcery.gear.ItemStarVessel;

import cpw.mods.fml.common.Optional;

/**
 * Embers' baubles (1.3), worn in Baubles Expanded slots (or from the inventory without Baubles, {@link Trinkets}):
 * <ul>
 * <li><b>Confluence Signet</b> (ring, MV): keeps the two stores balanced: once a second, while a Star Vessel is under a
 * quarter full, it turns ember from your Mantle Jars into starlight in it at the Ember Prism's rate (32 ember a
 * starlight), up to 50 starlight a second.</li>
 * <li><b>Quintessence Vial</b> (belt, HV): holds 4,000 mB of Quintessence (a GT canner fills it). Gauntlet casts from
 * ZPM
 * draw 5 mB from it.</li>
 * <li><b>Orrery Belt</b> (belt, HV): drinks the right elixir at need from the Ampoules you carry: Aevitas below half
 * health, Fornax while burning, Octans when out of air; each kind once in 30 seconds.</li>
 * <li><b>Kindled Charm</b> (charm, EV): Gauntlet casts cost a fifth less ember.</li>
 * </ul>
 */
public final class EmberBaubles {

    private EmberBaubles() {}

    public static Item signet, vial, orrery, charm;
    public static final int VIAL_MB = 4000, CAST_QUINT = 5;
    /** Self-tests: starlight made, drinks taken. */
    public static double signetStarlight;
    public static long drinks;

    public static void register() {
        signet = GearContent.tab(Content.item(new Signet("confluence_signet")));
        vial = GearContent.tab(Content.item(new Vial("quintessence_vial")));
        orrery = GearContent.tab(Content.item(new Orrery("orrery_belt")));
        charm = GearContent.tab(Content.item(new Charm("kindled_charm")));
    }

    public static boolean worn(EntityPlayer p, Item i) {
        return Trinkets.worn(p, i) != null;
    }

    /** The Gauntlet's ember cost with a Kindled Charm on. */
    public static double castCost(EntityPlayer p, double cost) {
        return worn(p, charm) ? cost * 0.8 : cost;
    }

    /** Takes {@code mb} Quintessence from a worn Vial; false (nothing taken) if it holds less. */
    public static boolean drawQuint(EntityPlayer p, int mb, boolean simulate) {
        ItemStack v = Trinkets.worn(p, vial);
        if (v == null) return false;
        FluidStack f = ((Vial) vial).getFluid(v);
        if (f == null || f.amount < mb) return false;
        if (!simulate) ((Vial) vial).drain(v, mb, true);
        return true;
    }

    /** A bauble of one Baubles Expanded slot type; worn ticks once a second on the server. */
    @Optional.Interface(iface = "baubles.api.expanded.IBaubleExpanded", modid = "Baubles")
    public abstract static class Bauble extends Item implements baubles.api.expanded.IBaubleExpanded {

        final String slot;

        Bauble(String name, String slot) {
            this.slot = slot;
            setUnlocalizedName("valiermagic." + name);
            setTextureName("valiermagic:confluence/" + name);
            setMaxStackSize(1);
        }

        /** Once a second while worn, server side. */
        void wornSecond(ItemStack s, EntityPlayer p) {}

        void tick(ItemStack s, EntityPlayer p) {
            if (p.worldObj.isRemote || (p.ticksExisted + p.getEntityId()) % 20 != 3) return;
            wornSecond(s, p);
        }

        @Override
        public void onUpdate(ItemStack s, net.minecraft.world.World w, net.minecraft.entity.Entity holder, int slot,
            boolean held) {
            if (!Trinkets.baubles() && holder instanceof EntityPlayer p) tick(s, p);
        }

        @Override
        @Optional.Method(modid = "Baubles")
        public String[] getBaubleTypes(ItemStack s) {
            return new String[] { slot };
        }

        @Override
        @Optional.Method(modid = "Baubles")
        public baubles.api.BaubleType getBaubleType(ItemStack s) {
            return "ring".equals(slot) ? baubles.api.BaubleType.RING
                : "belt".equals(slot) ? baubles.api.BaubleType.BELT : baubles.api.BaubleType.UNIVERSAL;
        }

        @Override
        @Optional.Method(modid = "Baubles")
        public void onWornTick(ItemStack s, EntityLivingBase e) {
            if (e instanceof EntityPlayer p) tick(s, p);
        }

        @Override
        @Optional.Method(modid = "Baubles")
        public void onEquipped(ItemStack s, EntityLivingBase e) {}

        @Override
        @Optional.Method(modid = "Baubles")
        public void onUnequipped(ItemStack s, EntityLivingBase e) {}

        @Override
        @Optional.Method(modid = "Baubles")
        public boolean canEquip(ItemStack s, EntityLivingBase e) {
            return true;
        }

        @Override
        @Optional.Method(modid = "Baubles")
        public boolean canUnequip(ItemStack s, EntityLivingBase e) {
            return true;
        }

        @Override
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
            lines.add(StatCollector.translateToLocal(getUnlocalizedName() + ".tip"));
        }
    }

    public static final class Signet extends Bauble {

        Signet(String name) {
            super(name, "ring");
        }

        @Override
        void wornSecond(ItemStack s, EntityPlayer p) {
            balance(p);
        }

        /** One second of balancing; returns starlight made. */
        public static double balance(EntityPlayer p) {
            for (ItemStack v : p.inventory.mainInventory) {
                if (v == null || !(v.getItem() instanceof ItemStarVessel)) continue;
                double have = ItemStarVessel.get(v);
                if (have >= ItemStarVessel.CAPACITY / 4) continue;
                double want = Math.min(50, ItemStarVessel.CAPACITY / 4 - have),
                    rate = EmbersConfig.emberPerStarlightOut;
                double sl = want;
                while (sl > 0.5 && !EmberItems.take(p, sl * rate, true)) sl /= 2;
                if (sl <= 0.5) return 0;
                EmberItems.take(p, sl * rate, false);
                ItemStarVessel.set(v, have + sl);
                signetStarlight += sl;
                return sl;
            }
            return 0;
        }
    }

    /** The Quintessence Vial: a Forge fluid container for Quintessence only, worn on the belt. */
    @Optional.Interface(iface = "baubles.api.expanded.IBaubleExpanded", modid = "Baubles")
    public static final class Vial extends ItemFluidContainer implements baubles.api.expanded.IBaubleExpanded {

        Vial(String name) {
            super(0, VIAL_MB);
            setUnlocalizedName("valiermagic." + name);
            setTextureName("valiermagic:confluence/" + name);
            setMaxStackSize(1);
        }

        @Override
        public int fill(ItemStack c, FluidStack r, boolean doFill) {
            return r == null || r.getFluid() != Quintessence.fluid ? 0 : super.fill(c, r, doFill);
        }

        @Override
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
            FluidStack f = getFluid(s);
            lines.add(
                StatCollector.translateToLocalFormatted(
                    "valiermagic.quintessence_vial.holds",
                    f == null ? 0 : f.amount,
                    VIAL_MB));
        }

        @Override
        @Optional.Method(modid = "Baubles")
        public String[] getBaubleTypes(ItemStack s) {
            return new String[] { "belt" };
        }

        @Override
        @Optional.Method(modid = "Baubles")
        public baubles.api.BaubleType getBaubleType(ItemStack s) {
            return baubles.api.BaubleType.BELT;
        }

        @Override
        @Optional.Method(modid = "Baubles")
        public void onWornTick(ItemStack s, EntityLivingBase e) {}

        @Override
        @Optional.Method(modid = "Baubles")
        public void onEquipped(ItemStack s, EntityLivingBase e) {}

        @Override
        @Optional.Method(modid = "Baubles")
        public void onUnequipped(ItemStack s, EntityLivingBase e) {}

        @Override
        @Optional.Method(modid = "Baubles")
        public boolean canEquip(ItemStack s, EntityLivingBase e) {
            return true;
        }

        @Override
        @Optional.Method(modid = "Baubles")
        public boolean canUnequip(ItemStack s, EntityLivingBase e) {
            return true;
        }
    }

    public static final class Orrery extends Bauble {

        static final String LAST = "ValierOrrery";

        Orrery(String name) {
            super(name, "belt");
        }

        @Override
        void wornSecond(ItemStack s, EntityPlayer p) {
            atNeed(p, s);
        }

        /** Drinks what the player needs now from a carried Ampoule; returns the star aspect drunk, or null. */
        public static Aspect atNeed(EntityPlayer p, ItemStack belt) {
            Aspect need = p.getHealth() < p.getMaxHealth() / 2 ? Aspect.AEVITAS
                : p.isBurning() ? Aspect.FORNAX : p.getAir() < 60 ? Aspect.OCTANS : null;
            if (need == null) return null;
            long now = p.worldObj.getTotalWorldTime();
            if (!belt.hasTagCompound()) belt.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
            String key = LAST + need.id;
            if (now - belt.getTagCompound()
                .getLong(key) < 600 && belt.getTagCompound()
                    .hasKey(key))
                return null;
            for (ItemStack a : p.inventory.mainInventory) {
                if (a == null || !(a.getItem() instanceof ItemAmpoule amp)) continue;
                FluidStack f = amp.getFluid(a);
                Essences.Essence e = Essences.of(f);
                if (e == null || e.star != need || f.amount < Essences.DOSE) continue;
                Essences.dose(p, e, Essences.BASE_TICKS, false);
                amp.drain(a, Essences.DOSE, true);
                belt.getTagCompound()
                    .setLong(key, now);
                drinks++;
                return need;
            }
            return null;
        }
    }

    public static final class Charm extends Bauble {

        Charm(String name) {
            super(name, "charm");
        }
    }
}
