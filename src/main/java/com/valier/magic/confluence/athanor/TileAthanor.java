package com.valier.magic.confluence.athanor;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.quintessence.Quintessence;
import com.valier.magic.confluence.tile.TileConfluenceHatch;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * The Athanor's controller: checks its structure when a part changes (never by scanning), finds its hatches, and runs
 * one recipe at a time on as many parallels as its coil allows (four times that in a Grand Athanor). The mode is the
 * programmed circuit in an input bus (1 Fusion, 2 Calcination, 3 Distillation, 4 Conjunction). Item and fluid inputs
 * are taken when a run starts; ember and starlight are drawn as it runs. If they run short, the run pauses (a Fusion
 * batch is lost instead). Results go to the output buses and hatches, and the run waits while they are full. A
 * scheduler worker: it never ticks.
 */
public class TileAthanor extends TileBase implements IAthanorView {

    /** Parallels per coil tier (LV = 1 ... UXV = 13). */
    public static final int[] PARALLELS = { 0, 1, 1, 2, 2, 4, 4, 8, 8, 16, 16, 32, 32, 64 };

    private boolean dirty = true, formed, grand;
    private int coil;
    private final List<ChunkCoordinates> hatches = new ArrayList<>();
    /**
     * The hatches' tiles by kind, found when the structure is checked (a part that changes or unloads re-checks it).
     */
    private final java.util.EnumMap<IAthanorHatch.Kind, List<TileEntity>> byKind = new java.util.EnumMap<>(
        IAthanorHatch.Kind.class);
    private ChunkCoordinates lens;

    private String running;
    private int parallels, progress;
    private double emberLeft, starlightLeft, emberPerTick, starlightPerTick;
    private final List<ItemStack> pendingItems = new ArrayList<>();
    private final List<FluidStack> pendingFluids = new ArrayList<>();
    private long lastRun;
    /** Why it isn't running (lang key), for WAILA. */
    public String waiting;
    /** Self-tests: runs finished, structure checks. */
    public int finished, checks;

    @Override
    public String costPart() {
        return "Athanors";
    }

    @Override
    public void validate() {
        super.validate();
        AthanorIndex.add(this);
        dirty = true;
    }

    @Override
    public void invalidate() {
        AthanorIndex.remove(this);
        super.invalidate();
        com.valier.magic.confluence.ArtHooks.formed.accept(this);
    }

    @Override
    public void onChunkUnload() {
        AthanorIndex.remove(this);
        com.valier.magic.confluence.ArtHooks.gone.accept(this);
        super.onChunkUnload();
    }

    public void structureChanged() {
        dirty = true;
        wake();
    }

    public int facing() {
        int m = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        return m >= 2 && m <= 5 ? m : 2;
    }

    // ------------------------------------------------------------------------------------------------ structure

    /** Checks the structure now: Grand first (with LuV coils or better), then the normal one. */
    public void checkStructure() {
        dirty = false;
        checks++;
        boolean was = formed;
        formed = check(true) && coil >= 6;
        grand = formed;
        if (!formed) formed = check(false);
        if (!formed) {
            coil = 0;
            hatches.clear();
            byKind.clear();
            lens = null;
        }
        if (was != formed) {
            syncSoon();
            if (formed) codexForOwner(grand ? "confluence.athanor.grand" : "confluence.athanor.formed");
        }
    }

    /** A Codex event for the owner, if they are online. */
    void codexForOwner(String event) {
        if (owner == null || worldObj == null || worldObj.isRemote) return;
        net.minecraft.server.MinecraftServer srv = net.minecraft.server.MinecraftServer.getServer();
        if (srv == null) return;
        for (Object o : srv.getConfigurationManager().playerEntityList)
            if (o instanceof net.minecraft.entity.player.EntityPlayerMP p && owner.equals(p.getUniqueID())) {
                com.valier.magic.codex.Codex.event(p, event);
                return;
            }
    }

    private boolean check(boolean big) {
        List<ChunkCoordinates> found = new ArrayList<>();
        ChunkCoordinates lensAt = null;
        int tier = -1, f = facing();
        for (AthanorShape.Cell c : AthanorShape.cells(big)) {
            int[] o = AthanorShape.offset(c, f);
            int x = xCoord + o[0], y = yCoord + o[1], z = zCoord + o[2];
            if (!worldObj.blockExists(x, y, z)) return false;
            Block b = worldObj.getBlock(x, y, z);
            switch (c.part) {
                case AIR:
                    if (!b.isAir(worldObj, x, y, z)) return false;
                    break;
                case COIL: {
                    if (b != AthanorContent.coil) return false;
                    int t = worldObj.getBlockMetadata(x, y, z) + 1;
                    if (tier < 0) tier = t;
                    else if (t != tier) return false;
                    break;
                }
                default: {
                    if (b == AthanorContent.casing) break;
                    TileEntity te = worldObj.getTileEntity(x, y, z);
                    if (!(te instanceof IAthanorHatch h)) return false;
                    found.add(new ChunkCoordinates(x, y, z));
                    if (h.hatchKind() == IAthanorHatch.Kind.STARLIGHT && lensAt == null)
                        lensAt = new ChunkCoordinates(x, y, z);
                }
            }
        }
        coil = Math.max(0, tier);
        hatches.clear();
        hatches.addAll(found);
        byKind.clear();
        for (ChunkCoordinates p : found) if (worldObj.getTileEntity(p.posX, p.posY, p.posZ) instanceof IAthanorHatch h)
            byKind.computeIfAbsent(h.hatchKind(), k -> new ArrayList<>())
                .add((TileEntity) h);
        lens = lensAt;
        return true;
    }

    private List<TileEntity> hatches(IAthanorHatch.Kind k) {
        List<TileEntity> l = byKind.get(k);
        if (l == null) return java.util.Collections.emptyList();
        for (TileEntity te : l) if (te.isInvalid()) {
            // a hatch was broken or replaced: use the rest now, check the structure on the next work
            dirty = true;
            List<TileEntity> ok = new ArrayList<>();
            for (TileEntity t : l) if (!t.isInvalid()) ok.add(t);
            return ok;
        }
        return l;
    }

    // ------------------------------------------------------------------------------------------------ the worker

    @Override
    protected int serverWork(long now) {
        if (dirty) checkStructure();
        if (!formed) {
            waiting = "valiermagic.athanor.why.structure";
            return MagicScheduler.SLEEP;
        }
        int elapsed = (int) Math.max(1, Math.min(100, lastRun == 0 ? 1 : now - lastRun));
        lastRun = now;
        int next = running != null ? runOn(elapsed) : tryStart();
        if (shownWorking() != wasShown) {
            wasShown = !wasShown;
            syncSoon();
        }
        return next;
    }

    private boolean wasShown;

    /** At work, not waiting (both sides; the art's glow). */
    public boolean shownWorking() {
        return formed && running != null && waiting == null;
    }

    /**
     * Only the late Conjunction recipes can cost more than the shell can buffer for one second.
     * Keep the price and duration. A partial payment reduces the same persisted energy debt as a
     * normal run. Progress waits for BOTH inputs, so no time or energy can be credited twice.
     */
    static final class Payment {
        static final double EMBER = 1_000_000, STAR = 64_000;

        static boolean applies(String id, double ePerTick, double sPerTick) {
            return (id.startsWith("confluence.coil.") || id.startsWith("confluence.kindled_core."))
                && (20 * ePerTick > EMBER || 20 * sPerTick > STAR);
        }

        static double due(double left, double rate, int ticksAfterStep) {
            return Math.max(0, left - rate * ticksAfterStep);
        }

        static double slice(double due, double singleHatch, boolean fullAvailable) {
            return fullAvailable ? due : Math.min(due, singleHatch);
        }
    }

    private int runOn(int elapsed) {
        AthanorRecipe r = AthanorRecipes.get(running);
        if (r == null) {
            running = null;
            return 1;
        }
        if (progress < r.ticks) {
            int ticks = Math.min(elapsed, r.ticks - progress);
            double e = Math.min(emberLeft, emberPerTick * ticks), s = Math.min(starlightLeft, starlightPerTick * ticks);
            boolean partial = false;
            if (Payment.applies(r.id, emberPerTick, starlightPerTick)) {
                int after = r.ticks - progress - ticks;
                double oweE = Payment.due(emberLeft, emberPerTick, after);
                double oweS = Payment.due(starlightLeft, starlightPerTick, after);
                e = Payment.slice(oweE, Payment.EMBER, drawEmber(oweE, true));
                s = Payment.slice(oweS, Payment.STAR, drawStarlight(oweS, true));
                partial = e < oweE || s < oweS;
            }
            if (!drawEmber(e, true) || !drawStarlight(s, true)) {
                if (r.mode == AthanorMode.FUSION) { // a Fusion batch cut short is lost as harmless sparks
                    worldObj.playSoundEffect(xCoord + 0.5, yCoord + 1, zCoord + 0.5, "random.fizz", 0.6f, 1.4f);
                    clearRun();
                    waiting = "valiermagic.athanor.why.vented";
                    return 20;
                }
                waiting = "valiermagic.athanor.why.power";
                return 20; // pauses; the hatches wake it when ember or starlight arrives
            }
            drawEmber(e, false);
            drawStarlight(s, false);
            emberLeft -= e;
            starlightLeft -= s;
            if (partial) {
                waiting = "valiermagic.athanor.why.power";
                markDirty();
                return 20;
            }
            progress += ticks;
            waiting = null;
            if (progress < r.ticks) return Math.min(20, r.ticks - progress);
        }
        // finished: put the results out (waits while the outputs are full)
        if (!output()) {
            waiting = "valiermagic.athanor.why.full";
            return 40;
        }
        finished++;
        clearRun();
        syncSoon();
        return 1;
    }

    private void clearRun() {
        running = null;
        progress = 0;
        pendingItems.clear();
        pendingFluids.clear();
        emberLeft = starlightLeft = emberPerTick = starlightPerTick = 0;
    }

    /** The programmed circuit in an input bus: the mode; null if none. */
    public AthanorMode mode() {
        for (TileEntity te : hatches(IAthanorHatch.Kind.ITEM_IN)) {
            AthanorHatches.Bus b = (AthanorHatches.Bus) te;
            for (int i = 0; i < b.getSizeInventory(); i++) {
                ItemStack s = b.getStackInSlot(i);
                if (s != null && isCircuit(s)) return AthanorMode.byCircuit(s.getItemDamage());
            }
        }
        return null;
    }

    static boolean isCircuit(ItemStack s) {
        try {
            return gregtech.api.util.GTUtility.isAnyIntegratedCircuit(s);
        } catch (Throwable t) {
            return false;
        }
    }

    private int tryStart() {
        AthanorMode m = mode();
        if (m == null) {
            waiting = "valiermagic.athanor.why.circuit";
            return MagicScheduler.SLEEP;
        }
        String lastWhy = "valiermagic.athanor.why.inputs";
        for (AthanorRecipe r : AthanorRecipes.of(m)) {
            if (r.minCoil > coil) {
                lastWhy = "valiermagic.athanor.why.coil";
                continue;
            }
            if (r.condition != null) {
                String why = r.condition.blocked(this);
                if (why != null) {
                    lastWhy = why;
                    continue;
                }
            }
            int p = Math.min(parallels(), fits(r));
            if (p <= 0) continue;
            // the ember and starlight for one run must be there before it starts (it pauses later, it never starts dry)
            double discount = r.mode == AthanorMode.FUSION ? fusionDiscount() : 1;
            int[] cat = catalyst();
            if (cat != null) discount *= com.valier.magic.confluence.Catalysts.of(
                ((AthanorHatches.Bus) hatches(IAthanorHatch.Kind.ITEM_IN).get(cat[0])).getStackInSlot(cat[1])).factor;
            double e = r.ember * discount * p, s = r.starlight * discount * p;
            double startE = Math.min(e, emberPerTickNeeded(e, r));
            double startS = Math.min(s, emberPerTickNeeded(s, r));
            if (Payment.applies(r.id, e / r.ticks, s / r.ticks)) {
                startE = Math.min(startE, Payment.EMBER);
                startS = Math.min(startS, Payment.STAR);
            }
            if (!drawEmber(startE, true) || !drawStarlight(startS, true)) {
                lastWhy = "valiermagic.athanor.why.power";
                continue;
            }
            take(r, p);
            if (cat != null) {
                ((AthanorHatches.Bus) hatches(IAthanorHatch.Kind.ITEM_IN).get(cat[0])).decrStackSize(cat[1], 1);
                catalystsUsed++;
            }
            running = r.id;
            parallels = p;
            progress = 0;
            emberLeft = e;
            starlightLeft = s;
            emberPerTick = e / r.ticks;
            starlightPerTick = s / r.ticks;
            pendingItems.clear();
            for (ItemStack o : r.outputs) Output.queue(pendingItems, o, p);
            pendingFluids.clear();
            for (FluidStack o : r.fluidOutputs) pendingFluids.add(new FluidStack(o, o.amount * p));
            waiting = null;
            syncSoon();
            return 1;
        }
        waiting = lastWhy;
        return MagicScheduler.SLEEP; // the buses and hatches wake it when something arrives
    }

    /** Self-tests: catalysts used up. */
    public static long catalystsUsed;

    /** {bus index, slot} of the best catalyst in the input buses for these coils, or null. */
    private int[] catalyst() {
        int[] best = null;
        double f = 1;
        List<TileEntity> buses = hatches(IAthanorHatch.Kind.ITEM_IN);
        for (int b = 0; b < buses.size(); b++) {
            AthanorHatches.Bus bus = (AthanorHatches.Bus) buses.get(b);
            for (int i = 0; i < bus.getSizeInventory(); i++) {
                com.valier.magic.confluence.Catalysts.Catalyst c = com.valier.magic.confluence.Catalysts
                    .of(bus.getStackInSlot(i));
                if (c != null && coil >= c.minAge && c.factor < f) {
                    f = c.factor;
                    best = new int[] { b, i };
                }
            }
        }
        return best;
    }

    private static double emberPerTickNeeded(double total, AthanorRecipe r) {
        return total / Math.max(1, r.ticks) * 20; // one second's worth
    }

    /** Fusion: 5% less ember and starlight per mB for each coil tier above LV, down to half. */
    public double fusionDiscount() {
        return Math.max(0.5, 1 - 0.05 * Math.max(0, coil - 1));
    }

    // ------------------------------------------------------------------------------------------------ inputs

    /** How many parallels the inputs hold for. */
    private int fits(AthanorRecipe r) {
        int p = Integer.MAX_VALUE;
        for (AthanorRecipe.Ingredient in : r.inputs) {
            int have = countItem(in.item);
            if (in.count <= 0) { // a catalyst (Sorcery's Constellation Paper): needed once, never used, no parallel
                                 // limit
                if (have <= 0) return 0;
                continue;
            }
            p = Math.min(p, have / in.count);
        }
        for (FluidStack f : allFluidInputs(r)) {
            int have = countFluid(f);
            p = Math.min(p, have / Math.max(1, f.amount));
        }
        return p == Integer.MAX_VALUE ? parallels() : p;
    }

    private List<FluidStack> allFluidInputs(AthanorRecipe r) {
        List<FluidStack> l = new ArrayList<>(r.fluidInputs);
        if (r.quintessence > 0) l.add(Quintessence.stack(r.quintessence));
        return l;
    }

    private int countItem(Object want) {
        int n = 0;
        for (TileEntity te : hatches(IAthanorHatch.Kind.ITEM_IN)) {
            AthanorHatches.Bus b = (AthanorHatches.Bus) te;
            for (int i = 0; i < b.getSizeInventory(); i++) {
                ItemStack s = b.getStackInSlot(i);
                if (s != null && !isCircuit(s) && TileConfluenceHatch.matches(want, s)) n += s.stackSize;
            }
        }
        return n;
    }

    private int countFluid(FluidStack want) {
        int n = 0;
        for (TileEntity te : hatches(IAthanorHatch.Kind.FLUID_IN)) {
            FluidStack f = ((AthanorHatches.Tank) te).tank.getFluid();
            if (f != null && f.isFluidEqual(want)) n += f.amount;
        }
        return n;
    }

    private void take(AthanorRecipe r, int p) {
        for (AthanorRecipe.Ingredient in : r.inputs) {
            int need = in.count * p;
            for (TileEntity te : hatches(IAthanorHatch.Kind.ITEM_IN)) {
                AthanorHatches.Bus b = (AthanorHatches.Bus) te;
                for (int i = 0; i < b.getSizeInventory() && need > 0; i++) {
                    ItemStack s = b.getStackInSlot(i);
                    if (s == null || isCircuit(s) || !TileConfluenceHatch.matches(in.item, s)) continue;
                    int t = Math.min(need, s.stackSize);
                    b.decrStackSize(i, t);
                    need -= t;
                }
            }
        }
        for (FluidStack f : allFluidInputs(r)) {
            int need = f.amount * p;
            for (TileEntity te : hatches(IAthanorHatch.Kind.FLUID_IN)) {
                AthanorHatches.Tank t = (AthanorHatches.Tank) te;
                FluidStack have = t.tank.getFluid();
                if (have == null || !have.isFluidEqual(f) || need <= 0) continue;
                FluidStack d = t.tank.drain(need, true);
                if (d != null) need -= d.amount;
                t.markDirty();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ power

    private boolean drawEmber(double e, boolean simulate) {
        if (e <= 0) return true;
        List<TileEntity> a = hatches(IAthanorHatch.Kind.EMBER), b = hatches(IAthanorHatch.Kind.EU);
        double have = 0;
        for (TileEntity te : a) have += ((IEmberStorage) te).getEmber();
        for (TileEntity te : b) have += ((IEmberStorage) te).getEmber();
        if (have < e - 1e-9) return false;
        if (simulate) return true;
        double left = e;
        for (TileEntity te : a) if (left > 0) left -= ((IEmberStorage) te).removeEmber(left, false);
        for (TileEntity te : b) if (left > 0) left -= ((IEmberStorage) te).removeEmber(left, false);
        return true;
    }

    private boolean drawStarlight(double s, boolean simulate) {
        if (s <= 0) return true;
        List<TileEntity> l = hatches(IAthanorHatch.Kind.STARLIGHT);
        double have = 0;
        for (TileEntity te : l) {
            IStarlightStorage st = te instanceof IStarlightHandler h ? h.getStarlightStorage(ForgeDirection.UNKNOWN)
                : null;
            if (st != null) have += st.getStarlight();
        }
        if (have < s - 1e-9) return false;
        if (simulate) return true;
        double left = s;
        for (TileEntity te : l) {
            IStarlightStorage st = te instanceof IStarlightHandler h ? h.getStarlightStorage(ForgeDirection.UNKNOWN)
                : null;
            if (st != null && left > 0) left -= st.removeStarlight(left, false);
        }
        return true;
    }

    // ------------------------------------------------------------------------------------------------ outputs

    /** A bus accepts legal stacks. Vanilla serializes Count as a signed byte, even for pending results. */
    static final class Output {
        static void queue(List<ItemStack> pending, ItemStack item, int parallels) {
            int max = Math.max(1, Math.min(64, item.getMaxStackSize()));
            for (int left = item.stackSize * parallels; left > 0; left -= max) {
                ItemStack chunk = item.copy();
                chunk.stackSize = Math.min(left, max);
                pending.add(chunk);
            }
        }

        /** Retain precisely the unaccepted remainder when several outputs compete for a slot or tank. */
        static boolean send(List<ItemStack> items, List<FluidStack> fluids, List<TileEntity> buses,
            List<TileEntity> tanks) {
            boolean moved = false;
            for (java.util.Iterator<ItemStack> it = items.iterator(); it.hasNext();) {
                ItemStack pending = it.next();
                ItemStack left = pending;
                for (TileEntity te : buses) {
                    left = ((AthanorHatches.Bus) te).insert(left, false);
                    if (left == null) break;
                }
                if (left == null) {
                    it.remove();
                    moved = true;
                } else {
                    if (left.stackSize < pending.stackSize) {
                        pending.stackSize = left.stackSize;
                        moved = true;
                    }
                    return moved;
                }
            }
            for (java.util.Iterator<FluidStack> it = fluids.iterator(); it.hasNext();) {
                FluidStack pending = it.next();
                for (TileEntity te : tanks) {
                    AthanorHatches.Tank hatch = (AthanorHatches.Tank) te;
                    int accepted = hatch.tank.fill(new FluidStack(pending, pending.amount), true);
                    if (accepted > 0) {
                        moved = true;
                        pending.amount -= accepted;
                        hatch.markDirty();
                    }
                    if (pending.amount <= 0) break;
                }
                if (pending.amount > 0) return moved;
                it.remove();
            }
            return moved;
        }
    }

    private boolean output() {
        if (Output.send(pendingItems, pendingFluids, hatches(IAthanorHatch.Kind.ITEM_OUT),
            hatches(IAthanorHatch.Kind.FLUID_OUT))) markDirty();
        return pendingItems.isEmpty() && pendingFluids.isEmpty();
    }

    // ------------------------------------------------------------------------------------------------ IAthanorView

    @Override
    public World world() {
        return worldObj;
    }

    @Override
    public int x() {
        return xCoord;
    }

    @Override
    public int y() {
        return yCoord;
    }

    @Override
    public int z() {
        return zCoord;
    }

    @Override
    public int coilTier() {
        return formed ? coil : 0;
    }

    @Override
    public int parallels() {
        if (!formed) return 0;
        int p = PARALLELS[Math.max(1, Math.min(13, coil))];
        return grand ? p * 4 : p;
    }

    @Override
    public boolean grand() {
        return formed && grand;
    }

    @Override
    public ChunkCoordinates lensHatch() {
        return lens;
    }

    @Override
    public boolean skyAboveLens() {
        return lens != null && worldObj.canBlockSeeTheSky(lens.posX, lens.posY + 1, lens.posZ);
    }

    public boolean formed() {
        return formed;
    }

    public String running() {
        return running;
    }

    public int progress() {
        return progress;
    }

    // ------------------------------------------------------------------------------------------------ NBT, WAILA

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setBoolean("Formed", formed);
        tag.setBoolean("Grand", grand);
        tag.setInteger("Coil", coil);
        if (running != null) {
            tag.setString("Running", running);
            tag.setInteger("Parallels", parallels);
            tag.setInteger("Progress", progress);
            tag.setDouble("EmberLeft", emberLeft);
            tag.setDouble("StarLeft", starlightLeft);
            tag.setDouble("EmberTick", emberPerTick);
            tag.setDouble("StarTick", starlightPerTick);
            NBTTagList it = new NBTTagList();
            for (ItemStack s : pendingItems) it.appendTag(s.writeToNBT(new NBTTagCompound()));
            tag.setTag("Items", it);
            NBTTagList fl = new NBTTagList();
            for (FluidStack f : pendingFluids) fl.appendTag(f.writeToNBT(new NBTTagCompound()));
            tag.setTag("Fluids", fl);
        }
        if (waiting != null) tag.setString("Waiting", waiting);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        formed = tag.getBoolean("Formed");
        grand = tag.getBoolean("Grand");
        coil = tag.getInteger("Coil");
        running = tag.hasKey("Running") ? tag.getString("Running") : null;
        parallels = tag.getInteger("Parallels");
        progress = tag.getInteger("Progress");
        emberLeft = tag.getDouble("EmberLeft");
        starlightLeft = tag.getDouble("StarLeft");
        emberPerTick = tag.getDouble("EmberTick");
        starlightPerTick = tag.getDouble("StarTick");
        pendingItems.clear();
        NBTTagList it = tag.getTagList("Items", 10);
        for (int i = 0; i < it.tagCount(); i++)
            pendingItems.add(ItemStack.loadItemStackFromNBT(it.getCompoundTagAt(i)));
        pendingFluids.clear();
        NBTTagList fl = tag.getTagList("Fluids", 10);
        for (int i = 0; i < fl.tagCount(); i++)
            pendingFluids.add(FluidStack.loadFluidStackFromNBT(fl.getCompoundTagAt(i)));
        waiting = tag.hasKey("Waiting") ? tag.getString("Waiting") : null;
        dirty = true;
    }

    @Override
    public void wailaData(NBTTagCompound t) {
        t.setBoolean("Formed", formed);
        t.setBoolean("Grand", grand);
        t.setInteger("Coil", coil);
        t.setInteger("Par", parallels());
        AthanorMode m = formed ? mode() : null;
        if (m != null) t.setString("Mode", m.name());
        if (running != null) {
            AthanorRecipe r = AthanorRecipes.get(running);
            t.setString("Running", running);
            t.setDouble("Progress", r == null ? 0 : progress / (double) r.ticks);
            t.setInteger("RunPar", parallels);
        }
        if (waiting != null) t.setString("Waiting", waiting);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        if (!t.getBoolean("Formed")) {
            tip.add(StatCollector.translateToLocal("valiermagic.athanor.waila.unformed"));
            return;
        }
        int c = t.getInteger("Coil");
        tip.add(
            StatCollector.translateToLocalFormatted(
                t.getBoolean("Grand") ? "valiermagic.athanor.waila.grand" : "valiermagic.athanor.waila.formed",
                com.valier.magic.confluence.item.ItemHeartstone.AGES[Math.max(0, Math.min(12, c - 1))].toUpperCase(),
                t.getInteger("Par")));
        if (t.hasKey("Mode")) tip.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.athanor.waila.mode",
                StatCollector.translateToLocal(
                    "valiermagic.athanor.mode." + t.getString("Mode")
                        .toLowerCase())));
        if (t.hasKey("Running")) tip.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.athanor.waila.running",
                t.getString("Running"),
                t.getInteger("RunPar"),
                pct(t.getDouble("Progress"))));
        if (t.hasKey("Waiting")) tip.add(StatCollector.translateToLocal(t.getString("Waiting")));
    }

    /** Self-tests: the ember an Athanor would draw for a Fusion run of {@code mb} per parallel at this coil. */
    public double fusionEmberPerMb() {
        return ConfluenceConfig.fusionEmberPerMb * fusionDiscount();
    }

    @Override
    protected void clientState() {
        com.valier.magic.confluence.ArtHooks.formed.accept(this);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.AxisAlignedBB getRenderBoundingBox() {
        return net.minecraft.util.AxisAlignedBB
            .getBoundingBox(xCoord - 5, yCoord - 0, zCoord - 5, xCoord + 6, yCoord + 7, zCoord + 6);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 128 * 128; // a finished model is all there is of it
    }

}
