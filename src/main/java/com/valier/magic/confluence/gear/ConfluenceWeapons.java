package com.valier.magic.confluence.gear;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.EnumHelper;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.socket.ISocketHost;
import com.valier.magic.socket.SocketEvents;

/**
 * The Confluence weapons (1.3), one item each for every age; the age is the ember core's:
 * <ul>
 * <li><b>Blade:</b> 5 + 1.25 damage an age; use it to wake its attunement's ability (Sorcery's, with its own rest and
 * starlight), else it blocks as a sword does.</li>
 * <li><b>Glaive:</b> the blade's damage less one, and each blow sweeps half of it into the other foes within 2 blocks
 * of
 * the target (never the wielder's team; players only with PvP on).</li>
 * <li><b>Bow:</b> arrows hit 15% harder an age; sneak-use wakes the ability.</li>
 * </ul>
 * Durability 500 an age; Reinforced pieces wear less and Eternal ones never ({@link ConfluenceGear#wearFactor}).
 */
public final class ConfluenceWeapons {

    private ConfluenceWeapons() {}

    public static final net.minecraft.item.Item.ToolMaterial MATERIAL = EnumHelper
        .addToolMaterial("VALIERMAGIC_CONFLUENCE", 4, 500 * 13, 8f, 0f, 15);
    public static final String READY = "ValierAbilityReady";
    /** Self-tests: abilities woken, sweeps that hit. */
    public static long abilities, sweeps;

    public static int age(ItemStack s) {
        return Math.max(1, ConfluenceGear.coreAge(s));
    }

    public static double bladeDamage(int age) {
        return 5 + 1.25 * age;
    }

    public static int durability(int age) {
        return 500 * Math.max(1, age);
    }

    /** Wakes the attunement's ability if it rests no more; true if it did something. */
    public static boolean ability(EntityPlayer p, ItemStack s) {
        Aspect star = ConfluenceGear.attunement(s);
        ConfluenceGear.Ability a = ConfluenceGear.ability(star);
        if (a == null) return false;
        long now = p.worldObj.getTotalWorldTime();
        NBTTagCompound t = s.getTagCompound();
        if (t != null && now < t.getLong(READY)) {
            p.addChatMessage(
                new ChatComponentTranslation("valiermagic.gear.ability.rests", (t.getLong(READY) - now + 19) / 20));
            return true;
        }
        if (!a.use(p, s, Math.max(1, ConfluenceGear.attunementLevel(s)))) return false;
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        s.getTagCompound()
            .setLong(READY, now + a.cooldown());
        abilities++;
        return true;
    }

    /** Wears a weapon {@code n} uses by its Reinforced factor (Eternal: never); the part of a use owed carries over. */
    static void wear(ItemStack s, int n, EntityLivingBase user) {
        double f = ConfluenceGear.wearFactor(s);
        if (f <= 0 || user instanceof EntityPlayer p && p.capabilities.isCreativeMode) return;
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        double owed = n * f + s.getTagCompound()
            .getDouble("ValierWear");
        int whole = (int) Math.floor(owed + 1e-9);
        s.getTagCompound()
            .setDouble("ValierWear", owed - whole);
        if (whole > 0) s.damageItem(whole, user);
    }

    static void tooltip(ItemStack s, List<String> lines) {
        Aspect core = ConfluenceGear.coreAspect(s), att = ConfluenceGear.attunement(s);
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.gear.age",
                com.valier.magic.confluence.item.ItemHeartstone.AGES[age(s) - 1].toUpperCase()));
        lines.add(
            core == null ? StatCollector.translateToLocal("valiermagic.gear.core.none")
                : StatCollector.translateToLocalFormatted(
                    "valiermagic.gear.core",
                    StatCollector.translateToLocal("valiermagic.aspect." + core.id)));
        lines.add(
            att == null ? StatCollector.translateToLocal("valiermagic.gear.attune.none")
                : StatCollector.translateToLocalFormatted(
                    "valiermagic.gear.attune",
                    StatCollector.translateToLocal("valiermagic.aspect." + att.id),
                    ConfluenceGear.attunementLevel(s)));
        int r = ConfluenceGear.reinforcement(s);
        if (ConfluenceGear.isEternal(s)) lines.add(StatCollector.translateToLocal("valiermagic.gear.eternal"));
        else if (r > 0) lines.add(StatCollector.translateToLocalFormatted("valiermagic.gear.reinforced", r));
    }

    /** The blade (and the glaive, which sweeps). */
    public static class Blade extends ItemSword implements IConfluenceGear, ISocketHost {

        final boolean glaive;

        public Blade(String name, boolean glaive) {
            super(MATERIAL);
            this.glaive = glaive;
            setUnlocalizedName("valiermagic." + name);
            setTextureName("valiermagic:confluence/" + name);
        }

        public double damage(ItemStack s) {
            return bladeDamage(age(s)) - (glaive ? 1 : 0);
        }

        @Override
        public int getMaxDamage(ItemStack s) {
            return durability(age(s));
        }

        @Override
        @SuppressWarnings({ "rawtypes", "unchecked", "deprecation" })
        public Multimap getAttributeModifiers(ItemStack s) {
            Multimap m = HashMultimap.create();
            m.put(
                SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName(),
                new AttributeModifier(field_111210_e, "Weapon modifier", damage(s), 0));
            return m;
        }

        @Override
        public boolean hitEntity(ItemStack s, EntityLivingBase target, EntityLivingBase attacker) {
            wear(s, 1, attacker);
            if (glaive && attacker instanceof EntityPlayer p && !SocketEvents.busy()) sweep(p, s, target);
            return true;
        }

        /** Half the glaive's damage into the other foes within 2 blocks of the target (one box query). */
        void sweep(EntityPlayer p, ItemStack s, EntityLivingBase target) {
            AxisAlignedBB box = target.boundingBox.expand(2, 1, 2);
            float dmg = (float) (damage(s) / 2);
            SocketEvents.quietly(() -> {
                for (Object o : p.worldObj.getEntitiesWithinAABBExcludingEntity(target, box)) {
                    if (!(o instanceof EntityLivingBase e) || e == p || !ConfluenceForces.mayHarm(p, e)) continue;
                    if (e.attackEntityFrom(DamageSource.causePlayerDamage(p), dmg)) sweeps++;
                }
            });
        }

        @Override
        public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
            if (!w.isRemote && ConfluenceGear.attunement(s) != null && ability(p, s)) return s;
            return super.onItemRightClick(s, w, p);
        }

        @Override
        public int hostTier(ItemStack s) {
            return Math.min(com.valier.magic.socket.SocketPower.MAX_TIER, age(s) + 1);
        }

        @Override
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
            tooltip(s, lines);
        }
    }

    /** The bow: arrows 15% harder an age; sneak-use wakes the ability. */
    public static class Bow extends ItemBow implements IConfluenceGear, ISocketHost {

        public Bow(String name) {
            setUnlocalizedName("valiermagic." + name);
            setTextureName("valiermagic:confluence/" + name);
            setMaxDamage(durability(13));
        }

        @Override
        public int getMaxDamage(ItemStack s) {
            return durability(age(s));
        }

        @Override
        public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
            if (p.isSneaking() && ConfluenceGear.attunement(s) != null) {
                if (!w.isRemote) ability(p, s);
                return s;
            }
            return super.onItemRightClick(s, w, p);
        }

        @Override
        public void onPlayerStoppedUsing(ItemStack s, World w, EntityPlayer p, int left) {
            int used = getMaxItemUseDuration(s) - left;
            boolean free = p.capabilities.isCreativeMode;
            if (!free && !p.inventory.hasItem(Items.arrow)) return;
            float f = used / 20f;
            f = (f * f + f * 2) / 3;
            if (f < 0.1) return;
            if (f > 1) f = 1;
            EntityArrow arrow = new EntityArrow(w, p, f * 2);
            if (f == 1) arrow.setIsCritical(true);
            arrow.setDamage(arrow.getDamage() * (1 + 0.15 * age(s)));
            wear(s, 1, p);
            w.playSoundAtEntity(p, "random.bow", 1, 1 / (itemRand.nextFloat() * 0.4f + 1.2f) + f * 0.5f);
            if (free) arrow.canBePickedUp = 2;
            else p.inventory.consumeInventoryItem(Items.arrow);
            if (!w.isRemote) w.spawnEntityInWorld(arrow);
        }

        @Override
        public int hostTier(ItemStack s) {
            return Math.min(com.valier.magic.socket.SocketPower.MAX_TIER, age(s) + 1);
        }

        @Override
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
            tooltip(s, lines);
        }
    }
}
