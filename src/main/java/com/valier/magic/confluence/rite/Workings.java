package com.valier.magic.confluence.rite;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.IRite;
import com.valier.magic.confluence.RiteInfo;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.confluence.item.ItemHeartstone;
import com.valier.magic.confluence.quintessence.Quintessence;
import com.valier.magic.confluence.tile.TileConfluenceHatch;
import com.valier.magic.confluence.tile.TileConfluenceStone;

/** Embers' Workings: the Fusion Working (Quintessence) and the heartstone Workings. */
public final class Workings {

    private Workings() {}

    /**
     * The Fusion Working (LV): with the Sigil of Fusion on the stone, fuses 16 ember and 1 starlight into each mB of
     * Quintessence, a batch at a time (144 mB at LV, doubling each GT age of the heartstone), into the stone's tank,
     * and
     * starts the next batch by itself while the circle can pay. A batch cut short (ring broken, heartstone taken) is
     * lost as harmless sparks.
     */
    public static final class Fusion extends ConfluenceRite {

        public Fusion() {
            super("fusion", 0, RiteKind.WORKING, 1, 1, 1);
        }

        public static int batch(ICircle c) {
            return (int) Math.min(1 << 24, (long) ConfluenceConfig.fusionBatch << Math.max(0, c.heartTier() - 1));
        }

        @Override
        public double ember(ICircle c) {
            return batch(c) * ConfluenceConfig.fusionEmberPerMb;
        }

        @Override
        public double starlight(ICircle c) {
            return batch(c) * ConfluenceConfig.fusionStarlightPerMb;
        }

        @Override
        public int quintessence(ICircle c) {
            return 0;
        }

        @Override
        public int ticks() {
            return ConfluenceConfig.fusionTicks;
        }

        @Override
        public boolean repeats() {
            return true;
        }

        @Override
        public String blocked(ICircle c, EntityPlayer starter) {
            if (c instanceof TileConfluenceStone s && s.quintTank()
                .getCapacity()
                - s.quintTank()
                    .getFluidAmount()
                < batch(c)) return "valiermagic.confluence.why.tankfull";
            return null;
        }

        @Override
        public void finish(ICircle c) {
            if (c instanceof TileConfluenceStone s) s.quintTank()
                .fill(Quintessence.stack(batch(c)), true);
        }

        @Override
        public RiteInfo info() {
            return new RiteInfo(
                sigilStack(),
                Collections.emptyList(),
                Collections.emptyList(),
                Quintessence.stack(ConfluenceConfig.fusionBatch),
                null);
        }
    }

    /** The circuit ore name of each GT age (index = tier, LV = 1). */
    public static final String[] CIRCUIT = { null, "circuitBasic", "circuitGood", "circuitAdvanced", "circuitData",
        "circuitElite", "circuitMaster", "circuitUltimate", "circuitSuperconductor", "circuitInfinite", "circuitBio",
        "circuitOptical", "circuitExotic", "circuitCosmic" };
    /** Each age's GT plate material. */
    public static final String[] GT_MAT = { null, "Steel", "Aluminium", "StainlessSteel", "Titanium", "TungstenSteel",
        "HSSG", "NaquadahAlloy", "Neutronium", "CosmicNeutronium", "Infinity", "TranscendentMetal", "SpaceTime",
        "MagMatter" };
    /** Each age's Valier alloy. */
    public static final String[] ALLOY = { null, "Dawnstone", "Duskmetal", "Starmetal", "Sunsteel", "Astralite",
        "DawnforgedSteel", "NovaAlloy", "Eventide", "CosmicSunsteel", "StarforgedInfinity", "TranscendentSunsteel",
        "SpaceTimeAstralite", "ConfluentMagmatter" };
    /** The boss trophy (Sorcery's, by ore name) each heartstone needs, from EV. */
    public static final String[] TROPHY = { null, null, null, null, "trophyCinderWarden", "trophyStarfallenKnight",
        "trophyTwinLights", "trophyHollowColossus", "trophyDissonant", "trophyStarless", "trophyAuroraSerpent",
        "trophyForgeFather", null, null };
    /** The deep path's tie on a heartstone (light path: twice the Quintessence instead). */
    public static final String[] DEEP = { null, null, null, null, "plateVoid", null, null, "plateIchorium", null,
        "DraconicEvolution:awakenedCore", null, null, null, null };

    /** The highest heartstone made by a Working in 1.1; UMV and UXV need the realm's drops (1.5). */
    public static final int LAST_IN_1_1 = 11;

    /** Realm releases finish the two Grand Ring upgrades. Leave the historical boundary and token list intact. */
    public static final int LAST_HEARTSTONE = 13;

    /** GregTech's Java field is MagMatter but the ore suffix is Magmatter. */
    public static String workingPlate(int target) {
        return target == 13 ? "plateMagmatter" : "plate" + GT_MAT[target];
    }

    /**
     * The heartstone Working for GT age t (MV to UXV): in a circle of the age below, the age's circuit on the stone and
     * on the plinths two of the age's GT plates, two of its Valier alloy plates, the trophy or realm focus and the deep
     * tie (light path: twice the Quintessence).
     */
    public static final class Heartstone implements IRite {

        final int target;

        public Heartstone(int target) {
            this.target = target;
        }

        @Override
        public String id() {
            return "confluence.heartstone_" + ItemHeartstone.AGES[target - 1];
        }

        @Override
        public RiteKind kind() {
            return RiteKind.WORKING;
        }

        @Override
        public int tier() {
            return target - 1;
        }

        @Override
        public int minRing() {
            return ItemHeartstone.ringFor(target - 1);
        }

        public List<Object> foci() {
            List<Object> l = new ArrayList<>();
            l.add(workingPlate(target));
            l.add(workingPlate(target));
            l.add("plate" + ALLOY[target]);
            l.add("plate" + ALLOY[target]);
            if (TROPHY[target] != null) l.add(TROPHY[target]);
            // These are recipe foci, not new entries in Ascension.tokens().
            if (target == 12) l.add(new ItemStack(com.valier.magic.sorcery.realm.RealmSky.shard));
            if (target == 13) l.add("trophyGyre");
            Object deep = deepTie();
            if (deep != null) l.add(deep);
            return l;
        }

        Object deepTie() {
            return DEEP[target] == null ? null : com.valier.magic.confluence.CrossMod.tie(DEEP[target]);
        }

        @Override
        public boolean matches(ItemStack centre, List<ItemStack> on) {
            if (!TileConfluenceHatch.matches(CIRCUIT[target], centre)) return false;
            List<ItemStack> left = new ArrayList<>();
            for (ItemStack s : on) if (s != null && s.getItem() != ConfluenceContent.wardFocus) left.add(s);
            for (Object want : foci()) {
                boolean found = false;
                for (int i = 0; i < left.size(); i++) if (TileConfluenceHatch.matches(want, left.get(i))) {
                    left.remove(i);
                    found = true;
                    break;
                }
                if (!found) return false;
            }
            return left.isEmpty(); // a Working takes every item on its plinths: nothing extra
        }

        @Override
        public double ember(ICircle c) {
            return ConfluenceConfig.workEmber * Math.pow(4, target - 1);
        }

        @Override
        public double starlight(ICircle c) {
            return ember(c) / 16;
        }

        @Override
        public int quintessence(ICircle c) {
            int q = (int) Math.min(Integer.MAX_VALUE / 4, ConfluenceConfig.quintBase * (1L << (target - 1)));
            return DEEP[target] != null && deepTie() == null ? 2 * q : q;
        }

        @Override
        public int ticks() {
            return ConfluenceConfig.workTicks;
        }

        @Override
        public String blocked(ICircle c, EntityPlayer starter) {
            return null;
        }

        @Override
        public void begin(ICircle c) {}

        @Override
        public void finish(ICircle c) {
            ItemStack out = ((ItemHeartstone) ConfluenceContent.heartstone).ofTier(target);
            if (!c.output(out)) c.world()
                .spawnEntityInWorld(
                    new net.minecraft.entity.item.EntityItem(c.world(), c.x() + 0.5, c.y() + 1.2, c.z() + 0.5, out));
        }

        @Override
        public RiteInfo info() {
            return new RiteInfo(
                CIRCUIT[target],
                foci(),
                Collections.singletonList(((ItemHeartstone) ConfluenceContent.heartstone).ofTier(target)),
                null,
                null);
        }
    }
}
