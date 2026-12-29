package com.valier.magic.fae.mirror;

import java.util.Iterator;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import forestry.api.apiculture.BeeManager;
import forestry.api.apiculture.IAlleleBeeSpecies;
import forestry.api.apiculture.IApiaristTracker;
import forestry.api.apiculture.IBee;
import forestry.api.apiculture.IBeeGenome;
import forestry.api.core.ForestryAPI;
import forestry.api.core.IErrorState;

/** A fuelled mirrored home. Only the parent species, mate and target decide the brood. */
public final class MirrorLogic {

    private MirrorLogic() {}

    private static IErrorState noSpace;

    private static IErrorState state(String key) {
        for (IErrorState s : ForestryAPI.errorStateRegistry.getErrorStates()) {
            String n = s.getUniqueName();
            if (n != null && n.toLowerCase()
                .replace("_", "")
                .endsWith(key)) return s;
        }
        return null;
    }

    /** The Bower's housing (the target button's condition check). */
    public static BowerHousing housingOf(MirrorHost h) {
        return housing(h);
    }

    static BowerHousing housing(MirrorHost h) {
        MirrorState st = h.mirrorState();
        if (st.housing == null) st.housing = new BowerHousing(h);
        return st.housing;
    }

    /** Whether the Bower holds a mirrored fairy in its Sovereign slot (then the mirror runs it). */
    public static boolean runs(MirrorHost h) {
        return MirrorFairies.isMirror(h.mirrorQueen());
    }

    /**
     * One cycle. Returns true if anything changed (the Bower then saves and updates its clients).
     */
    public static boolean cycle(MirrorHost h) {
        if (noSpace == null) noSpace = state("nospace");
        MirrorState st = h.mirrorState();
        BowerHousing housing = housing(h);
        World w = h.mirrorWorld();
        ItemStack q = h.mirrorQueen();
        if (!MirrorFairies.isMirror(q)) return false;

        // Offspring and products that did not fit last time go first (Forestry keeps them the same way).
        if (!st.pending.isEmpty()) {
            Iterator<ItemStack> it = st.pending.iterator();
            while (it.hasNext()) {
                if (housing.addProduct(it.next(), true)) it.remove();
                else break;
            }
            if (!st.pending.isEmpty()) return setError(st, noSpace);
        }

        int caste = q.getItemDamage();
        if (caste == MirrorFairies.HEIR) return pair(h, st, housing, q);
        if (caste != MirrorFairies.SOVEREIGN) return setError(st, null);

        IBee queen = MirrorFairies.bee(q);
        if (queen == null) return false;
        if (!queen.isAlive()) return die(h, st, housing, queen);

        housing.getErrorLogic()
            .clearErrors();
        if (!h.mirrorHasSpace()) return setError(st, noSpace);
        if (!h.mirrorFuel(true)) return setErrorName(st, NO_FUEL);
        setError(st, null);

        ItemStack[] made;
        housing.resident = queen.getGenome().getPrimary();
        try {
            made = queen.produceStacks(housing);
        } finally {
            housing.resident = null;
        }
        if (made != null) for (ItemStack s : made) {
            if (s == null) continue;
            st.productsMade += s.stackSize;
            if (!housing.addProduct(s, false) && s.stackSize > 0 && st.pending.size() < 128) st.pending.add(s);
        }
        float life = housing.aggregate.getLifespanModifier(queen.getGenome(), queen.getMate(), 1f);
        queen.age(w, life);
        st.cyclesWorked++;
        writeBack(h, q, queen);
        if (!queen.isAlive()) die(h, st, housing, queen);
        return true;
    }

    /** An Heir and a Sprite: the Heir is mated and crowned (one Sprite used). */
    private static boolean pair(MirrorHost h, MirrorState st, BowerHousing housing, ItemStack heir) {
        ItemStack m = h.mirrorMate();
        if (!MirrorFairies.isMirror(m) || m.getItemDamage() != MirrorFairies.SPRITE) return setError(st, null);
        IBee princess = MirrorFairies.bee(heir), drone = MirrorFairies.bee(m);
        if (princess == null || drone == null) return false;
        princess.mate(drone);
        NBTTagCompound n = new NBTTagCompound();
        princess.writeToNBT(n);
        ItemStack sov = new ItemStack(MirrorFairies.item, 1, MirrorFairies.SOVEREIGN);
        sov.setTagCompound(n);
        h.setMirrorQueen(sov);
        m.stackSize--;
        h.setMirrorMate(m.stackSize <= 0 ? null : m);
        IApiaristTracker t = BeeManager.beeRoot.getBreedingTracker(h.mirrorWorld(), h.mirrorOwner());
        if (t != null) t.registerQueen(princess);
        return true;
    }

    /** The Error a powered Bower shows when it has no fuel (not a Forestry state). */
    public static final String NO_FUEL = "valiermagic.nofuel";

    /**
     * The Sovereign's life is over: one Heir and Sprites (as many as its fertility), all with one genome, bred with
     * no dice ({@link MirrorBreed}): the target shown by the Bower, with no biome or catalyst test.
     */
    private static boolean die(MirrorHost h, MirrorState st, BowerHousing housing, IBee queen) {
        h.setMirrorQueen(null);
        // A valid pair must deliver the displayed brood, even if the underlying bee would be spent.
        // Preserve the bee rule for unmated legacy queens.
        if (queen.getMate() != null || queen.canSpawn()) {
            World w = h.mirrorWorld();
            IApiaristTracker t = BeeManager.beeRoot.getBreedingTracker(w, h.mirrorOwner());
            IBeeGenome g = queen.getGenome(), m = queen.getMate();
            if (m == null) m = g;
            MirrorBreed.Target target = MirrorBreed
                .pick(MirrorBreed.targets(g.getPrimary(), m.getPrimary()), h.mirrorTarget());
            IAlleleBeeSpecies sp = g.getPrimary();
            st.lastMutation = "";
            if (target != null && target.mutation != null) {
                sp = target.species;
                st.lastMutation = sp.getUID();
                if (t != null) t.registerMutation(target.mutation);
            }
            IBeeGenome young = MirrorBreed.young(g, m, sp);
            IBee p = BeeManager.beeRoot.getBee(w, young);
            if (t != null) t.registerPrincess(p);
            give(
                st,
                housing,
                BeeManager.beeRoot.getMemberStack(
                    p,
                    MirrorFairies.typeOf(MirrorFairies.HEIR)
                        .ordinal()));
            int drones = Math.max(1, g.getFertility());
            for (int i = 0; i < drones; i++) {
                IBee d = BeeManager.beeRoot.getBee(w, young);
                if (t != null) t.registerDrone(d);
                give(
                    st,
                    housing,
                    BeeManager.beeRoot.getMemberStack(
                        d,
                        MirrorFairies.typeOf(MirrorFairies.SPRITE)
                            .ordinal()));
            }
        }
        housing.listener.onQueenDeath();
        return true;
    }

    private static void give(MirrorState st, BowerHousing housing, ItemStack bee) {
        if (bee == null) return;
        ItemStack f = MirrorFairies.fromBee(bee);
        if (f == null) return;
        if (!housing.addProduct(f, true) && st.pending.size() < 128) st.pending.add(f);
    }

    private static void writeBack(MirrorHost h, ItemStack q, IBee queen) {
        NBTTagCompound n = new NBTTagCompound();
        queen.writeToNBT(n);
        ItemStack s = q.copy();
        s.setTagCompound(n);
        h.setMirrorQueen(s);
    }

    private static boolean setError(MirrorState st, IErrorState e) {
        return setErrorName(st, e == null ? "" : e.getUniqueName());
    }

    private static boolean setErrorName(MirrorState st, String n) {
        if (n == null) n = "";
        if (n.equals(st.error)) return false;
        st.error = n;
        return true;
    }

    /** The current error's player-facing text, or null when working. */
    public static String errorText(MirrorState st) {
        if (st.error == null || st.error.isEmpty()) return null;
        if (NO_FUEL.equals(st.error))
            return net.minecraft.util.StatCollector.translateToLocal("valiermagic.fairy.lamp.fuel.stopped");
        IErrorState e = ForestryAPI.errorStateRegistry.getErrorState(st.error);
        return e == null ? st.error : net.minecraft.util.StatCollector.translateToLocal(e.getDescription());
    }
}
