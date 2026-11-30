package com.valier.magic.confluence.alchemy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;

import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.IRite;
import com.valier.magic.confluence.RiteInfo;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.confluence.Teams;
import com.valier.magic.confluence.athanor.AthanorContent;

/**
 * The infusion Workings (1.2), all from HV on ring II:
 * <ul>
 * <li><b>Infusion</b>: a tool, weapon or armour on the stone and two aspect salts on the plinths write that infusion
 * onto it (or raise it a level);</li>
 * <li><b>Self-infusion</b>: Anima on the stone, two salts on the plinths, and one of the owner's team standing on the
 * stone, who takes that self-infusion for good;</li>
 * <li><b>the Unbinding</b>: four Lead salts on the plinths take the last infusion off the gear on the stone, or (with
 * Anima on the stone) the last self-infusion off the player standing on it.</li>
 * </ul>
 * Nothing is lost on a fizzle: the gear stays on the stone, the player is untouched.
 */
public final class InfusionRites {

    private InfusionRites() {}

    /** Self-tests: who stands on the stone (null: the players in the block space above it). */
    public static Function<ICircle, EntityPlayer> standingOverride;

    /** The one player of the owner's team standing on the stone, or null (none, or more than one). */
    public static EntityPlayer standing(ICircle c) {
        if (standingOverride != null) return standingOverride.apply(c);
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(c.x(), c.y() + 1, c.z(), c.x() + 1, c.y() + 3, c.z() + 1);
        EntityPlayer found = null;
        for (Object o : c.world()
            .getEntitiesWithinAABB(EntityPlayer.class, box)) {
            EntityPlayer p = (EntityPlayer) o;
            if (!Teams.same(c.owner(), p.getUniqueID())) continue;
            if (found != null) return null;
            found = p;
        }
        return found;
    }

    static double ember(int tier) {
        return ConfluenceConfig.workEmber * Math.pow(4, tier - 1);
    }

    static int quint(int tier) {
        return (int) Math.min(Integer.MAX_VALUE / 4, ConfluenceConfig.quintBase * (1L << (tier - 1)));
    }

    static boolean anima(ItemStack s) {
        return s != null && s.getItem() == AthanorContent.anima;
    }

    static void give(ICircle c, ItemStack out) {
        if (!c.output(out)) c.world()
            .spawnEntityInWorld(new EntityItem(c.world(), c.x() + 0.5, c.y() + 1.2, c.z() + 0.5, out));
    }

    abstract static class Base implements IRite {

        @Override
        public RiteKind kind() {
            return RiteKind.WORKING;
        }

        @Override
        public int tier() {
            return 3;
        }

        @Override
        public int minRing() {
            return 2;
        }

        @Override
        public int ticks() {
            return ConfluenceConfig.workTicks;
        }
    }

    /** The Infusion: gear on the stone, two salts on the plinths. */
    public static final class Gear extends Base {

        @Override
        public String id() {
            return "confluence.infusion";
        }

        @Override
        public boolean matches(ItemStack centre, List<ItemStack> foci) {
            return Infusions.canHold(centre) && Infusions.match(foci, false) != null;
        }

        Infusions.Infusion picked(ICircle c) {
            return Infusions.match(c.foci(), false);
        }

        double mult(ICircle c) {
            Infusions.Infusion i = picked(c);
            ItemStack s = c.centre();
            if (i == null || s == null) return 1;
            return (Infusions.level(s, i.id) + 1) * (Infusions.overCap(s, i) ? 2 : 1);
        }

        @Override
        public double ember(ICircle c) {
            Infusions.Infusion i = picked(c);
            return InfusionRites.ember(i == null ? 3 : i.tier) * mult(c);
        }

        @Override
        public double starlight(ICircle c) {
            return ember(c) / 16;
        }

        @Override
        public int quintessence(ICircle c) {
            Infusions.Infusion i = picked(c);
            ItemStack s = c.centre();
            int q = quint(i == null ? 3 : i.tier);
            return i != null && s != null && Infusions.overCap(s, i) ? 2 * q : q;
        }

        @Override
        public String blocked(ICircle c, EntityPlayer starter) {
            Infusions.Infusion i = picked(c);
            if (i == null) return "valiermagic.infusion.why.salts";
            if (c.heartTier() < i.tier) return "valiermagic.infusion.why.tier";
            return Infusions.whyNot(c.centre(), i, c.heartTier());
        }

        @Override
        public void begin(ICircle c) {
            NBTTagCompound d = c.riteData();
            d.setTag(
                "Gear",
                c.centre()
                    .writeToNBT(new NBTTagCompound()));
            d.setString("Infusion", picked(c).id);
        }

        @Override
        public void finish(ICircle c) {
            NBTTagCompound d = c.riteData();
            ItemStack s = ItemStack.loadItemStackFromNBT(d.getCompoundTag("Gear"));
            if (s == null) return;
            Infusions.add(s, d.getString("Infusion"));
            give(c, s);
            c.codex("confluence.infusion");
        }

        @Override
        public RiteInfo info() {
            List<Object> foci = new ArrayList<>();
            foci.add(new ItemStack(ConfluenceContent.aspectSalt, 1, Aspect.IRON.ordinal()));
            foci.add(new ItemStack(ConfluenceContent.aspectSalt, 1, Aspect.IRON.ordinal()));
            return new RiteInfo(
                new ItemStack(net.minecraft.init.Items.iron_sword),
                foci,
                Collections.emptyList(),
                null,
                "valiermagic.infusion.info");
        }
    }

    /** The Self-infusion: Anima on the stone, two salts on the plinths, a teammate standing on the stone. */
    public static final class Self extends Base {

        @Override
        public String id() {
            return "confluence.self_infusion";
        }

        @Override
        public boolean matches(ItemStack centre, List<ItemStack> foci) {
            return anima(centre) && Infusions.match(foci, true) != null;
        }

        Infusions.Infusion picked(ICircle c) {
            return Infusions.match(c.foci(), true);
        }

        @Override
        public double ember(ICircle c) {
            Infusions.Infusion i = picked(c);
            return 2 * InfusionRites.ember(i == null ? 3 : i.tier);
        }

        @Override
        public double starlight(ICircle c) {
            return ember(c) / 16;
        }

        @Override
        public int quintessence(ICircle c) {
            Infusions.Infusion i = picked(c);
            return 2 * quint(i == null ? 3 : i.tier);
        }

        @Override
        public String blocked(ICircle c, EntityPlayer starter) {
            Infusions.Infusion i = picked(c);
            if (i == null) return "valiermagic.infusion.why.salts";
            if (c.heartTier() < i.tier) return "valiermagic.infusion.why.tier";
            return Infusions.whyNotSelf(standing(c), i, c.heartTier());
        }

        @Override
        public void begin(ICircle c) {
            EntityPlayer p = standing(c);
            c.riteData()
                .setString(
                    "Player",
                    p.getUniqueID()
                        .toString());
            c.riteData()
                .setString("Infusion", picked(c).id);
        }

        @Override
        public void finish(ICircle c) {
            EntityPlayer p = standing(c);
            String want = c.riteData()
                .getString("Player"),
                id = c.riteData()
                    .getString("Infusion");
            if (p == null || !p.getUniqueID()
                .toString()
                .equals(want)) {
                // they stepped off: the Anima is spent, the infusion waits for another Working
                c.codex("confluence.self_infusion.missed");
                return;
            }
            if (!Infusions.selfOf(p)
                .contains(id)) Infusions.addSelf(p, id);
            c.codex("confluence.self_infusion");
        }

        @Override
        public RiteInfo info() {
            List<Object> foci = new ArrayList<>();
            foci.add(new ItemStack(ConfluenceContent.aspectSalt, 1, Aspect.DAWNSTONE.ordinal()));
            foci.add(new ItemStack(ConfluenceContent.aspectSalt, 1, Aspect.DAWNSTONE.ordinal()));
            return new RiteInfo(
                new ItemStack(AthanorContent.anima),
                foci,
                Collections.emptyList(),
                null,
                "valiermagic.infusion.self.info");
        }
    }

    /** The Unbinding: four Lead salts; gear on the stone, or Anima and a teammate standing on it. */
    public static final class Unbinding extends Base {

        @Override
        public String id() {
            return "confluence.unbinding";
        }

        static boolean fourLead(List<ItemStack> foci) {
            int n = 0;
            for (ItemStack s : foci) {
                if (s == null || s.getItem() == ConfluenceContent.wardFocus) continue;
                if (AlchemyTiles.saltAspect(s) != Aspect.LEAD || s.stackSize != 1) return false;
                n++;
            }
            return n == 4;
        }

        @Override
        public boolean matches(ItemStack centre, List<ItemStack> foci) {
            return (anima(centre) || Infusions.canHold(centre)) && fourLead(foci);
        }

        @Override
        public double ember(ICircle c) {
            return InfusionRites.ember(3);
        }

        @Override
        public double starlight(ICircle c) {
            return ember(c) / 16;
        }

        @Override
        public int quintessence(ICircle c) {
            return quint(3);
        }

        @Override
        public String blocked(ICircle c, EntityPlayer starter) {
            ItemStack s = c.centre();
            if (anima(s)) {
                EntityPlayer p = standing(c);
                if (p == null) return "valiermagic.infusion.why.nobody";
                return Infusions.selfOf(p)
                    .isEmpty() ? "valiermagic.infusion.why.none" : null;
            }
            return Infusions.on(s)
                .isEmpty() ? "valiermagic.infusion.why.none" : null;
        }

        @Override
        public void begin(ICircle c) {
            ItemStack s = c.centre();
            NBTTagCompound d = c.riteData();
            if (anima(s)) d.setString(
                "Player",
                standing(c).getUniqueID()
                    .toString());
            else d.setTag("Gear", s.writeToNBT(new NBTTagCompound()));
        }

        @Override
        public void finish(ICircle c) {
            NBTTagCompound d = c.riteData();
            if (d.hasKey("Gear")) {
                ItemStack s = ItemStack.loadItemStackFromNBT(d.getCompoundTag("Gear"));
                if (s == null) return;
                Infusions.removeLast(s);
                give(c, s);
            } else {
                EntityPlayer p = standing(c);
                if (p != null && p.getUniqueID()
                    .toString()
                    .equals(d.getString("Player"))) Infusions.removeLastSelf(p);
            }
            c.codex("confluence.unbinding");
        }

        @Override
        public RiteInfo info() {
            List<Object> foci = new ArrayList<>();
            for (int i = 0; i < 4; i++) foci.add(new ItemStack(ConfluenceContent.aspectSalt, 1, Aspect.LEAD.ordinal()));
            return new RiteInfo(
                new ItemStack(net.minecraft.init.Items.iron_sword),
                foci,
                Collections.emptyList(),
                null,
                "valiermagic.infusion.unbinding.info");
        }
    }
}
