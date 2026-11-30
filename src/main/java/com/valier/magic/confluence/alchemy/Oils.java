package com.valier.magic.confluence.alchemy;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Weapon oils. An Essence Oil (an essence and Emberglass, joined in the Athanor) is used from the hotbar: it oils the
 * weapon in the slot to its right, which then carries the star aspect for {@link #HITS} hits. Each hit calls Sorcery's
 * on-hit effect ({@link IStarEffects#onOiledHit}). The oil lives in the weapon's NBT {@code ValierOil {Aspect, Level,
 * Hits}}; a new oil replaces the old.
 */
public final class Oils {

    private Oils() {}

    public static final int HITS = 64;
    public static final Events EVENTS = new Events();
    /** Self-tests: oiled hits. */
    public static long hits;

    /** The Essence Oil: NBT {@code Aspect, Level}; right-click to oil the weapon in the next hotbar slot. */
    public static final class ItemOil extends Item {

        public ItemOil() {
            setUnlocalizedName("valiermagic.essence_oil");
            setTextureName("valiermagic:confluence/essence_oil");
            setMaxStackSize(16);
        }

        public static ItemStack of(Aspect star, int level) {
            ItemStack s = new ItemStack(AlchemyContent.oil);
            NBTTagCompound t = new NBTTagCompound();
            t.setString("Aspect", star.id);
            t.setInteger("Level", level);
            s.setTagCompound(t);
            return s;
        }

        @Override
        public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
            if (w.isRemote || !s.hasTagCompound()) return s;
            int slot = (p.inventory.currentItem + 1) % 9;
            ItemStack weapon = p.inventory.getStackInSlot(slot);
            if (weapon == null || weapon.getMaxStackSize() != 1 || weapon == s) {
                p.addChatMessage(new net.minecraft.util.ChatComponentTranslation("valiermagic.oil.noweapon"));
                return s;
            }
            if (apply(
                weapon,
                Aspect.byId(
                    s.getTagCompound()
                        .getString("Aspect")),
                s.getTagCompound()
                    .getInteger("Level"))) {
                s.stackSize--;
                p.addChatMessage(
                    new net.minecraft.util.ChatComponentTranslation(
                        "valiermagic.oil.applied",
                        weapon.getDisplayName()));
            }
            return s;
        }

        @Override
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
            if (!s.hasTagCompound()) return;
            lines.add(
                StatCollector.translateToLocalFormatted(
                    "valiermagic.oil.tip",
                    StatCollector.translateToLocal(
                        "valiermagic.aspect." + s.getTagCompound()
                            .getString("Aspect")),
                    HITS));
        }
    }

    /** Puts the oil on a weapon (replacing any other); false if the aspect is unknown. */
    public static boolean apply(ItemStack weapon, Aspect star, int level) {
        if (star == null || star.art != Aspect.Art.STAR) return false;
        if (!weapon.hasTagCompound()) weapon.setTagCompound(new NBTTagCompound());
        NBTTagCompound o = new NBTTagCompound();
        o.setString("Aspect", star.id);
        o.setInteger("Level", Math.max(1, level));
        o.setInteger("Hits", HITS);
        weapon.getTagCompound()
            .setTag("ValierOil", o);
        return true;
    }

    public static int hitsLeft(ItemStack weapon) {
        return weapon != null && weapon.hasTagCompound()
            && weapon.getTagCompound()
                .hasKey("ValierOil") ? weapon.getTagCompound()
                    .getCompoundTag("ValierOil")
                    .getInteger("Hits") : 0;
    }

    public static final class Events {

        /** Last, so a claim or PvP rule that cancels the hit stops the oil too. */
        @SubscribeEvent(priority = cpw.mods.fml.common.eventhandler.EventPriority.LOWEST)
        public void hurt(LivingHurtEvent e) {
            if (!(e.source.getEntity() instanceof EntityPlayer p) || p.worldObj.isRemote) return;
            ItemStack w = p.getHeldItem();
            if (hitsLeft(w) <= 0) return;
            NBTTagCompound o = w.getTagCompound()
                .getCompoundTag("ValierOil");
            Aspect star = Aspect.byId(o.getString("Aspect"));
            int left = o.getInteger("Hits") - 1;
            if (left <= 0) w.getTagCompound()
                .removeTag("ValierOil");
            else o.setInteger("Hits", left);
            hits++;
            EntityLivingBase target = e.entityLiving;
            IStarEffects s = Essences.starEffects();
            if (s != null && star != null) s.onOiledHit(p, target, star, o.getInteger("Level"));
        }
    }
}
