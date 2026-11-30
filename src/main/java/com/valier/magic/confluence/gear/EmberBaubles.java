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

    public static Item signet, vial, orrery, charm, runeCharm;
    public static final int VIAL_MB = 4000, CAST_QUINT = 5;
    /** The baubles {@link GradeRecipe} grades: Embers' five here, Sorcery adds its star baubles. */
    public static final java.util.Set<Item> GRADED = new java.util.HashSet<>();
    /** Self-tests: starlight made, drinks taken. */
    public static double signetStarlight;
    public static long drinks;

    public static void register() {
        signet = GearContent.tab(Content.item(new Signet("confluence_signet")));
        vial = GearContent.tab(Content.item(new Vial("quintessence_vial")));
        orrery = GearContent.tab(Content.item(new Orrery("orrery_belt")));
        charm = GearContent.tab(Content.item(new Charm("kindled_charm")));
        runeCharm = GearContent.tab(Content.item(new RuneCharm("rune_charm")));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new Events());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new RuneInsert());
        GRADED.addAll(java.util.Arrays.asList(signet, vial, orrery, charm, runeCharm));
        cpw.mods.fml.common.registry.GameRegistry.addRecipe(new GradeRecipe());
    }

    public static boolean worn(EntityPlayer p, Item i) {
        return Trinkets.worn(p, i) != null;
    }

    /** The Gauntlet's ember cost with a Kindled Charm on. */
    public static double castCost(EntityPlayer p, double cost) {
        ItemStack c = Trinkets.worn(p, charm);
        return c == null ? cost : cost * (1 - 0.1 * (1 + grade(c))); // grade 1: a fifth, 2: 30%, 3: 40%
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
                ItemStack sig = Trinkets.worn(p, signet);
                double want = Math.min(50 * grade(sig), ItemStarVessel.CAPACITY / 4 - have),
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

        /** 4,000 mB a grade. */
        @Override
        public int getCapacity(ItemStack c) {
            return VIAL_MB * grade(c);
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
                .getLong(key) < 600 / grade(belt) && belt.getTagCompound()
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

    /** The grade of a bauble (1 to 3): two of one grade, crafted together, make the next ({@link GradeRecipe}). */
    public static int grade(ItemStack s) {
        return s != null && s.hasTagCompound() ? Math.max(
            1,
            Math.min(
                3,
                s.getTagCompound()
                    .getInteger("ValierGrade")))
            : 1;
    }

    public static void setGrade(ItemStack s, int g) {
        if (!s.hasTagCompound()) s.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
        s.getTagCompound()
            .setInteger("ValierGrade", Math.max(1, Math.min(3, g)));
    }

    /**
     * Two baubles of one kind and grade (below 3) in the grid: one of the next grade (contents kept from the first).
     */
    public static final class GradeRecipe implements net.minecraft.item.crafting.IRecipe {

        @Override
        public boolean matches(net.minecraft.inventory.InventoryCrafting grid, net.minecraft.world.World w) {
            return getCraftingResult(grid) != null;
        }

        @Override
        public ItemStack getCraftingResult(net.minecraft.inventory.InventoryCrafting grid) {
            ItemStack a = null, b = null;
            for (int i = 0; i < grid.getSizeInventory(); i++) {
                ItemStack s = grid.getStackInSlot(i);
                if (s == null) continue;
                if (a == null) a = s;
                else if (b == null) b = s;
                else return null;
            }
            if (a == null || b == null || a.getItem() != b.getItem() || grade(a) != grade(b) || grade(a) >= 3)
                return null;
            Item i = a.getItem();
            if (!GRADED.contains(i)) return null;
            ItemStack out = a.copy();
            out.stackSize = 1;
            setGrade(out, grade(a) + 1);
            return out;
        }

        @Override
        public int getRecipeSize() {
            return 2;
        }

        @Override
        public ItemStack getRecipeOutput() {
            return null;
        }
    }

    /**
     * The Rune Charm (charm, IV): holds Rune Scribe runes (one a grade, at most 3) and works them as if socketed in
     * worn
     * gear: their once-a-second effects and their damage-taken effects. Use a rune from your hotbar to set it into the
     * charm in the slot to its right. NBT {@code Runes [stacks]}.
     */
    public static final class RuneCharm extends Bauble {

        RuneCharm(String name) {
            super(name, "charm");
        }

        public static java.util.List<ItemStack> runes(ItemStack charm) {
            java.util.List<ItemStack> l = new java.util.ArrayList<>();
            if (charm == null || !charm.hasTagCompound()) return l;
            net.minecraft.nbt.NBTTagList t = charm.getTagCompound()
                .getTagList("Runes", 10);
            for (int i = 0; i < t.tagCount(); i++) {
                ItemStack r = ItemStack.loadItemStackFromNBT(t.getCompoundTagAt(i));
                if (r != null) l.add(r);
            }
            return l;
        }

        /** Sets a rune in; false if it isn't a rune or the charm is full. */
        public static boolean insert(ItemStack charm, ItemStack rune) {
            com.valier.magic.socket.SocketType t = com.valier.magic.socket.SocketTypes.of(rune);
            if (t == null || t.kind != com.valier.magic.socket.SocketKind.RUNE) return false;
            if (runes(charm).size() >= grade(charm)) return false;
            if (!charm.hasTagCompound()) charm.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
            net.minecraft.nbt.NBTTagList l = charm.getTagCompound()
                .getTagList("Runes", 10);
            ItemStack one = rune.copy();
            one.stackSize = 1;
            l.appendTag(one.writeToNBT(new net.minecraft.nbt.NBTTagCompound()));
            charm.getTagCompound()
                .setTag("Runes", l);
            return true;
        }

        static double power(ItemStack rune) {
            return com.valier.magic.socket.SocketPower.power(com.valier.magic.socket.SocketHosts.tierOf(rune), 0, 5);
        }

        @Override
        void wornSecond(ItemStack s, EntityPlayer p) {
            for (ItemStack r : runes(s)) {
                com.valier.magic.socket.SocketType t = com.valier.magic.socket.SocketTypes.of(r);
                if (t != null) t.effect.tick(p, s, true, power(r));
            }
        }

        @Override
        public ItemStack onItemRightClick(ItemStack s, net.minecraft.world.World w, EntityPlayer p) {
            return s;
        }
    }

    /** Damage taken by a player wearing a Rune Charm: its runes' defend effects. */
    public static final class Events {

        @cpw.mods.fml.common.eventhandler.SubscribeEvent(priority = cpw.mods.fml.common.eventhandler.EventPriority.LOW)
        public void hurt(net.minecraftforge.event.entity.living.LivingHurtEvent e) {
            if (!(e.entityLiving instanceof EntityPlayer p) || p.worldObj.isRemote || runeCharm == null) return;
            ItemStack c = Trinkets.worn(p, runeCharm);
            if (c == null) return;
            float d = e.ammount;
            for (ItemStack r : RuneCharm.runes(c)) {
                com.valier.magic.socket.SocketType t = com.valier.magic.socket.SocketTypes.of(r);
                if (t != null) d = t.effect.defend(p, c, e.source, d, RuneCharm.power(r));
            }
            e.ammount = d;
        }
    }

    /** A rune used from the hotbar goes into the Rune Charm to its right. */
    public static final class RuneInsert {

        @cpw.mods.fml.common.eventhandler.SubscribeEvent
        public void use(net.minecraftforge.event.entity.player.PlayerInteractEvent e) {
            if (e.action != net.minecraftforge.event.entity.player.PlayerInteractEvent.Action.RIGHT_CLICK_AIR
                || e.entityPlayer.worldObj.isRemote) return;
            EntityPlayer p = e.entityPlayer;
            ItemStack held = p.getCurrentEquippedItem(),
                next = p.inventory.getStackInSlot((p.inventory.currentItem + 1) % 9);
            if (held == null || next == null || next.getItem() != runeCharm) return;
            if (RuneCharm.insert(next, held)) {
                held.stackSize--;
                if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
                p.addChatMessage(new net.minecraft.util.ChatComponentTranslation("valiermagic.rune_charm.inserted"));
            }
        }
    }

}
