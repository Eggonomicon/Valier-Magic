package com.valier.magic.confluence.gear;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.IRite;
import com.valier.magic.confluence.RiteInfo;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.confluence.alchemy.InfusionRites;
import com.valier.magic.embers.Content;

/**
 * Homeward (1.3): a Binding at an EV circle with a Waymark Stone on the stone binds the circle as a Waymark for the one
 * of the owner's team standing on it. The Recall Force sends its caster to their Waymark: the newest in the same
 * dimension. A player keeps up to {@link #slots} Waymarks by the age of the circle that bound them (one from EV, four
 * from UV). Recall never lands in another team's claim (the Force checks).
 * <p>
 * Player data (kept through death): {@code ValierWaymarks [{Dim, X, Y, Z}]}, newest last.
 */
public final class Homeward {

    private Homeward() {}

    public static final String TAG = "ValierWaymarks";
    public static Item waymarkStone;

    public static void register() {
        waymarkStone = GearContent.tab(
            Content.item(
                new Item().setUnlocalizedName("valiermagic.waymark_stone")
                    .setTextureName("valiermagic:confluence/waymark_stone")));
        ConfluenceForces.waymark = Homeward::nearest;
    }

    /** Waymarks a circle of this age lets a player keep: one from EV, four from UV. */
    public static int slots(int heartTier) {
        return heartTier >= 8 ? 4 : heartTier >= 4 ? 1 : 0;
    }

    static NBTTagCompound persisted(EntityPlayer p) {
        NBTTagCompound d = p.getEntityData();
        if (!d.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) d.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        return d.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    /** The player's Waymarks as {dim, x, y, z}, oldest first. */
    public static List<int[]> of(EntityPlayer p) {
        NBTTagCompound d = p.getEntityData();
        if (!d.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) return Collections.emptyList();
        NBTTagList l = d.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG)
            .getTagList(TAG, 10);
        List<int[]> r = new ArrayList<>(l.tagCount());
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound c = l.getCompoundTagAt(i);
            r.add(new int[] { c.getInteger("Dim"), c.getInteger("X"), c.getInteger("Y"), c.getInteger("Z") });
        }
        return r;
    }

    /** Binds a Waymark (the same place again moves it to newest); the oldest goes when over {@code max}. */
    public static void bind(EntityPlayer p, int dim, int x, int y, int z, int max) {
        NBTTagCompound d = persisted(p);
        NBTTagList old = d.getTagList(TAG, 10), l = new NBTTagList();
        for (int i = 0; i < old.tagCount(); i++) {
            NBTTagCompound c = old.getCompoundTagAt(i);
            if (c.getInteger("Dim") == dim && c.getInteger("X") == x
                && c.getInteger("Y") == y
                && c.getInteger("Z") == z) continue;
            l.appendTag(c.copy());
        }
        NBTTagCompound c = new NBTTagCompound();
        c.setInteger("Dim", dim);
        c.setInteger("X", x);
        c.setInteger("Y", y);
        c.setInteger("Z", z);
        l.appendTag(c);
        while (l.tagCount() > Math.max(1, max)) l.removeTag(0);
        d.setTag(TAG, l);
    }

    /** Recall's target: the newest Waymark in the caster's dimension, or null. */
    public static int[] nearest(EntityPlayer p) {
        List<int[]> l = of(p);
        for (int i = l.size() - 1; i >= 0; i--) if (l.get(i)[0] == p.dimension) return l.get(i);
        return null;
    }

    /** The Homeward Binding. */
    public static final class Binding implements IRite {

        @Override
        public String id() {
            return "confluence.homeward";
        }

        @Override
        public RiteKind kind() {
            return RiteKind.BINDING;
        }

        @Override
        public int tier() {
            return 4;
        }

        @Override
        public int minRing() {
            return 2;
        }

        @Override
        public boolean matches(ItemStack centre, List<ItemStack> foci) {
            if (centre == null || centre.getItem() != waymarkStone) return false;
            for (ItemStack s : foci)
                if (s != null && s.getItem() != com.valier.magic.confluence.ConfluenceContent.wardFocus) return false; // nothing
                                                                                                                       // on
                                                                                                                       // the
                                                                                                                       // plinths
            return true;
        }

        @Override
        public double ember(ICircle c) {
            return ConfluenceConfig.workEmber * 16;
        }

        @Override
        public double starlight(ICircle c) {
            return ember(c) / 16;
        }

        @Override
        public int quintessence(ICircle c) {
            return ConfluenceConfig.quintBase * 4;
        }

        @Override
        public String blocked(ICircle c, EntityPlayer starter) {
            return InfusionRites.standing(c) == null ? "valiermagic.infusion.why.nobody" : null;
        }

        @Override
        public boolean takesFoci() {
            return false;
        }

        @Override
        public void begin(ICircle c) {
            EntityPlayer p = InfusionRites.standing(c);
            if (p == null) return;
            bind(p, c.world().provider.dimensionId, c.x(), c.y(), c.z(), slots(c.heartTier()));
            c.codex("confluence.homeward");
        }

        @Override
        public RiteInfo info() {
            return new RiteInfo(
                new ItemStack(waymarkStone),
                Collections.emptyList(),
                Collections.emptyList(),
                null,
                "valiermagic.homeward.info");
        }
    }
}
