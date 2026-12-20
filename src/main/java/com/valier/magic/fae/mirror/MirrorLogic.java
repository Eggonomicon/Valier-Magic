package com.valier.magic.fae.mirror;

import java.util.Iterator;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import forestry.api.apiculture.BeeManager;
import forestry.api.apiculture.FlowerManager;
import forestry.api.apiculture.IApiaristTracker;
import forestry.api.apiculture.IBee;
import forestry.api.core.ForestryAPI;
import forestry.api.core.IErrorState;

/**
 * A mirrored fairy's work, one Forestry work cycle at a time, called by the Bower's clock (the Bower never ticks). It
 * follows Forestry's own Apiary logic step by step: an Heir and a Sprite pair into a Sovereign; a Sovereign that can
 * work (the bee's own climate, light, sky, rain and flower checks, through {@link BowerHousing}) rolls its products,
 * may plant a flower, and ages; when it dies it leaves an Heir and Sprites, rolled by the bee's own breeding code, so
 * every mutation (and its condition: a block below, a biome, a moon, a research) is the bee mods' own.
 * <p>
 * Left out for speed: bee effects (they run every tick in an Apiary) and tree pollination. The flower found last is
 * re-checked with one block test; a full search runs only when it is gone or every
 * {@link MirrorConfig#flowerRecheckCycles}.
 */
public final class MirrorLogic {

    private MirrorLogic() {}

    private static IErrorState noFlower, noSpace;

    private static IErrorState state(String key) {
        for (IErrorState s : ForestryAPI.errorStateRegistry.getErrorStates()) {
            String n = s.getUniqueName();
            if (n != null && n.toLowerCase()
                .replace("_", "")
                .endsWith(key)) return s;
        }
        return null;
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
        if (noFlower == null) {
            noFlower = state("noflower");
            noSpace = state("nospace");
        }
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
        Set<IErrorState> errs = queen.getCanWork(housing);
        if (!errs.isEmpty()) return setError(
            st,
            errs.iterator()
                .next());
        if (!hasFlower(st, housing, queen, w)) return setError(st, noFlower);
        if (!h.mirrorHasSpace()) return setError(st, noSpace);
        setError(st, null);

        ItemStack[] made = queen.produceStacks(housing);
        if (made != null) for (ItemStack s : made) {
            if (s == null) continue;
            st.productsMade += s.stackSize;
            if (!housing.addProduct(s, false) && s.stackSize > 0 && st.pending.size() < 128) st.pending.add(s);
        }
        queen.plantFlowerRandom(housing);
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

    /** The Sovereign's life is over: an Heir (two, at Forestry's chance) and Sprites, by the bee's own breeding. */
    private static boolean die(MirrorHost h, MirrorState st, BowerHousing housing, IBee queen) {
        h.setMirrorQueen(null);
        if (queen.canSpawn()) {
            IApiaristTracker t = BeeManager.beeRoot.getBreedingTracker(h.mirrorWorld(), h.mirrorOwner());
            IBee p = queen.spawnPrincess(housing);
            if (p != null) {
                if (t != null) t.registerPrincess(p);
                give(
                    st,
                    housing,
                    BeeManager.beeRoot.getMemberStack(
                        p,
                        MirrorFairies.typeOf(MirrorFairies.HEIR)
                            .ordinal()));
            }
            IBee[] drones = queen.spawnDrones(housing);
            if (drones != null) for (IBee d : drones) {
                if (d == null) continue;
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

    private static boolean hasFlower(MirrorState st, BowerHousing housing, IBee queen, World w) {
        String type = queen.getGenome()
            .getFlowerProvider()
            .getFlowerType();
        if (st.hasFlower && st.sinceFlowerLook < MirrorConfig.flowerRecheckCycles
            && FlowerManager.flowerRegistry.isAcceptedFlower(type, w, st.flowerX, st.flowerY, st.flowerZ)) {
            st.sinceFlowerLook++;
            return true;
        }
        st.sinceFlowerLook = 0;
        ChunkCoordinates c = FlowerManager.flowerRegistry.getAcceptedFlowerCoordinates(housing, queen, type);
        st.hasFlower = c != null;
        if (c != null) {
            st.flowerX = c.posX;
            st.flowerY = c.posY;
            st.flowerZ = c.posZ;
        }
        return st.hasFlower;
    }

    private static boolean setError(MirrorState st, IErrorState e) {
        String n = e == null ? "" : e.getUniqueName();
        if (n.equals(st.error)) return false;
        st.error = n;
        return true;
    }

    /** The current error's player-facing text, or null when working. */
    public static String errorText(MirrorState st) {
        if (st.error == null || st.error.isEmpty()) return null;
        IErrorState e = ForestryAPI.errorStateRegistry.getErrorState(st.error);
        return e == null ? st.error : net.minecraft.util.StatCollector.translateToLocal(e.getDescription());
    }
}
