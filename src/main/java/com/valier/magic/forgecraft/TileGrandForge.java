package com.valier.magic.forgecraft;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.confluence.athanor.AthanorHatches;
import com.valier.magic.confluence.athanor.AthanorShape;
import com.valier.magic.confluence.athanor.IAthanorHatch;
import com.valier.magic.embers.forged.ForgedConfig;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ItemReinforcingMesh;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketPower;

/**
 * The Grand Forge's controller (HV, 1.7): every Dawnstone Anvil step without a player. A 3x3x3 of Forge Casings round
 * a Forge Anvil Core in the middle layer's centre, the controller at the bottom layer's front centre; any casing may be
 * one of the Athanor's hatches: item buses in and out, the Ember Receptor Hatch or Kindling Hatch (EU) for ember, and
 * the
 * Starlight Lens Hatch for folds.
 * <ul>
 * <li><b>Mode:</b> a Forge Pattern in an input bus: assemble (any forged tool, armour piece, shield, bow, or a bow into
 * a crossbow), swap a part, repair, reinforce, or fold a head, plating, shield plate or limbs.</li>
 * <li><b>Parallels:</b> the core's tier: 1 at HV, 2 IV, 4 LuV, 8 ZPM, 16 UEV.</li>
 * <li><b>Cost:</b> {@link ForgeConfig#forgeEmberPerStep} ember a step; a fold {@link ForgeConfig#forgeFoldEmber} ember
 * and {@link ForgeConfig#forgeFoldStarlight} starlight, x1.6 for each grade it already has. Eternal stays the Celestial
 * Altar's step, and mastery is only earned by use.</li>
 * </ul>
 * A scheduler worker: it checks its structure only when a part next to it changes, and sleeps until a bus or hatch is
 * fed.
 */
public class TileGrandForge extends TileBase {

    /** Parallels by core tier (meta 0 HV ... 4 UEV). */
    public static final int[] PARALLELS = { 1, 2, 4, 8, 16 };

    private boolean dirty = true, formed;
    private int core = -1, progress, ticks;
    private final EnumMap<IAthanorHatch.Kind, List<TileEntity>> byKind = new EnumMap<>(IAthanorHatch.Kind.class);
    private final List<ItemStack> pending = new ArrayList<>();
    private long lastRun;
    public String waiting;
    /** Self-tests: runs finished, steps done, structure checks. */
    public int finished, steps, checks;

    @Override
    public String costPart() {
        return "Forgecraft";
    }

    @Override
    public void validate() {
        super.validate();
        GrandForgeIndex.add(this);
        dirty = true;
    }

    @Override
    public void invalidate() {
        GrandForgeIndex.remove(this);
        super.invalidate();
        com.valier.magic.confluence.ArtHooks.formed.accept(this);
    }

    @Override
    public void onChunkUnload() {
        GrandForgeIndex.remove(this);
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

    public boolean formed() {
        return formed;
    }

    public int parallels() {
        return formed && core >= 0 ? PARALLELS[Math.min(PARALLELS.length - 1, core)] : 0;
    }

    public boolean running() {
        return !pending.isEmpty();
    }

    // ---- structure: the Athanor's 3x3x3 cells, the middle centre the core and every other cell a casing or hatch

    public void checkStructure() {
        dirty = false;
        checks++;
        boolean was = formed;
        formed = check();
        if (!formed) {
            core = -1;
            byKind.clear();
        }
        if (was != formed) {
            syncSoon();
            if (formed) {
                net.minecraft.entity.player.EntityPlayer p = ownerOnline();
                if (p != null) com.valier.magic.codex.Codex.event(p, "forge.grand_forge");
            }
        }
    }

    private boolean check() {
        int f = facing(), coreMeta = -1;
        List<TileEntity> found = new ArrayList<>();
        for (AthanorShape.Cell c : AthanorShape.cells(false)) {
            int[] o = AthanorShape.offset(c, f);
            int x = xCoord + o[0], y = yCoord + o[1], z = zCoord + o[2];
            if (!worldObj.blockExists(x, y, z)) return false;
            Block b = worldObj.getBlock(x, y, z);
            if (c.part == AthanorShape.Part.AIR) { // the middle layer's centre
                if (b != ForgeContent.forgeCore) return false;
                coreMeta = worldObj.getBlockMetadata(x, y, z);
                continue;
            }
            if (b == ForgeContent.forgeCasing) continue;
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (!(te instanceof IAthanorHatch)) return false;
            found.add(te);
        }
        core = coreMeta;
        byKind.clear();
        for (TileEntity te : found) byKind.computeIfAbsent(((IAthanorHatch) te).hatchKind(), k -> new ArrayList<>())
            .add(te);
        return coreMeta >= 0;
    }

    private List<TileEntity> hatches(IAthanorHatch.Kind k) {
        List<TileEntity> l = byKind.get(k);
        if (l == null) return java.util.Collections.emptyList();
        for (TileEntity te : l) if (te.isInvalid()) {
            dirty = true;
            List<TileEntity> ok = new ArrayList<>();
            for (TileEntity t : l) if (!t.isInvalid()) ok.add(t);
            return ok;
        }
        return l;
    }

    // ---- the worker

    private boolean wasShown;

    /** At work, not waiting (both sides; the art's glow). */
    public boolean shownWorking() {
        return formed && running() && waiting == null;
    }

    @Override
    protected int serverWork(long now) {
        int next = forge(now);
        if (shownWorking() != wasShown) {
            wasShown = !wasShown;
            syncSoon();
        }
        return next;
    }

    private int forge(long now) {
        if (dirty) checkStructure();
        if (!formed) {
            waiting = "valiermagic.forge.grand.why.structure";
            return MagicScheduler.SLEEP;
        }
        int elapsed = (int) Math.max(1, Math.min(100, lastRun == 0 ? 1 : now - lastRun));
        lastRun = now;
        if (!pending.isEmpty()) {
            progress += elapsed;
            if (progress < ticks) return Math.min(20, ticks - progress);
            if (!output(true)) {
                waiting = "valiermagic.forge.grand.why.full";
                return 40;
            }
            output(false);
            pending.clear();
            progress = 0;
            finished++;
            syncSoon();
            return 1;
        }
        return tryStart();
    }

    /** The Forge Pattern in an input bus: the mode, or -1. */
    public int mode() {
        for (TileEntity te : hatches(IAthanorHatch.Kind.ITEM_IN)) {
            AthanorHatches.Bus b = (AthanorHatches.Bus) te;
            for (int i = 0; i < b.getSizeInventory(); i++) {
                int m = ItemForgePattern.mode(b.getStackInSlot(i));
                if (m >= 0) return m;
            }
        }
        return -1;
    }

    /** One stack in an input bus, with how much of it this run has spoken for. */
    static final class Ref {

        final AthanorHatches.Bus bus;
        final int slot;
        final ItemStack stack;
        int left;

        Ref(AthanorHatches.Bus bus, int slot, ItemStack stack) {
            this.bus = bus;
            this.slot = slot;
            this.stack = stack;
            this.left = stack.stackSize;
        }
    }

    interface Match {

        boolean test(ItemStack s);
    }

    static Ref find(List<Ref> refs, Ref not, Match m) {
        for (Ref r : refs) if (r != not && r.left > 0 && m.test(r.stack)) return r;
        return null;
    }

    static ItemStack one(Ref r) {
        ItemStack s = r.stack.copy();
        s.stackSize = 1;
        return s;
    }

    private int tryStart() {
        int mode = mode();
        if (mode < 0) {
            waiting = "valiermagic.forge.grand.why.pattern";
            return MagicScheduler.SLEEP;
        }
        List<Ref> refs = new ArrayList<>();
        for (TileEntity te : hatches(IAthanorHatch.Kind.ITEM_IN)) {
            AthanorHatches.Bus b = (AthanorHatches.Bus) te;
            for (int i = 0; i < b.getSizeInventory(); i++) {
                ItemStack s = b.getStackInSlot(i);
                if (s != null && ItemForgePattern.mode(s) < 0) refs.add(new Ref(b, i, s));
            }
        }
        List<ItemStack> out = new ArrayList<>();
        double ember = 0, starlight = 0;
        int n = 0;
        for (; n < parallels(); n++) {
            double[] cost = step(mode, refs, out);
            if (cost == null) break;
            ember += cost[0];
            starlight += cost[1];
        }
        if (n == 0) {
            waiting = "valiermagic.forge.grand.why.inputs";
            return MagicScheduler.SLEEP;
        }
        if (!drawEmber(ember, true) || !drawStarlight(starlight, true)) {
            waiting = starlight > 0 && hatches(IAthanorHatch.Kind.STARLIGHT).isEmpty()
                ? "valiermagic.forge.grand.why.lens"
                : "valiermagic.forge.grand.why.power";
            return 40;
        }
        drawEmber(ember, false);
        drawStarlight(starlight, false);
        for (Ref r : refs) {
            int used = r.stack.stackSize - r.left;
            if (used > 0) r.bus.decrStackSize(r.slot, used);
        }
        pending.addAll(out);
        steps += n;
        progress = 0;
        ticks = ForgeConfig.forgeTicks;
        waiting = null;
        syncSoon();
        return ticks;
    }

    /**
     * One step of the mode from what the buses hold (speaking for what it uses); its results go into {@code out}.
     * Returns {ember, starlight}, or null if nothing fits.
     */
    static double[] step(int mode, List<Ref> refs, List<ItemStack> out) {
        double e = ForgeConfig.forgeEmberPerStep;
        switch (mode) {
            case ItemForgePattern.ASSEMBLE:
                return assemble(refs, out) ? new double[] { e, 0 } : null;
            case ItemForgePattern.SWAP: {
                for (Ref host : refs) {
                    if (host.left <= 0 || !ForgedTools.isTool(host.stack) && !ForgedGear.isPiece(host.stack)) continue;
                    Ref part = find(
                        refs,
                        host,
                        s -> ForgedTools.isTool(host.stack)
                            ? ToolParts.kind(s) >= 0 && ForgedTools.canSwap(host.stack, s)
                            : ForgedGear.canSwap(host.stack, s));
                    if (part == null) continue;
                    ItemStack h = one(host);
                    ItemStack old = ForgedTools.isTool(h) ? ForgedTools.swap(h, one(part))
                        : ForgedGear.swap(h, one(part));
                    host.left--;
                    part.left--;
                    out.add(h);
                    if (old != null) out.add(old);
                    return new double[] { e, 0 };
                }
                return null;
            }
            case ItemForgePattern.REPAIR: {
                for (Ref host : refs) {
                    if (host.left <= 0) continue;
                    boolean tool = ForgedTools.isTool(host.stack);
                    if (!(tool ? ForgedTools.needsRepair(host.stack)
                        : ForgedGear.isPiece(host.stack) && ForgedGear.needsRepair(host.stack))) continue;
                    ItemStack h = one(host);
                    int used = 0;
                    Ref mat;
                    while ((tool ? ForgedTools.needsRepair(h) : ForgedGear.needsRepair(h)) && used < 8
                        && (mat = find(
                            refs,
                            host,
                            s -> tool ? ForgedTools.isRepairMaterial(h, s) : ForgedGear.isRepairMaterial(h, s)))
                            != null) {
                        if (tool) ForgedTools.repairOnce(h);
                        else ForgedGear.repairOnce(h);
                        mat.left--;
                        used++;
                    }
                    if (used == 0) continue;
                    host.left--;
                    out.add(h);
                    return new double[] { e * used, 0 };
                }
                return null;
            }
            case ItemForgePattern.REINFORCE: {
                for (Ref host : refs) {
                    if (host.left <= 0) continue;
                    boolean tool = ForgedTools.isTool(host.stack);
                    if (!tool && !ForgedGear.isPiece(host.stack)) continue;
                    int next = (tool ? ForgedTools.reinforcement(host.stack) : ForgedGear.reinforcement(host.stack))
                        + 1;
                    Ref mesh = find(refs, host, s -> ItemReinforcingMesh.level(s) == next);
                    if (mesh == null) continue;
                    ItemStack up = tool ? ForgedTools.withReinforcement(host.stack, next)
                        : ForgedGear.withReinforcement(host.stack, next);
                    if (up == null) continue;
                    host.left--;
                    mesh.left--;
                    out.add(up);
                    return new double[] { e, 0 };
                }
                return null;
            }
            case ItemForgePattern.FOLD: {
                Ref face = find(
                    refs,
                    null,
                    s -> ToolParts.isPartItem(s) && ToolParts.isFace(ToolParts.kind(s))
                        && ToolParts.grade(s) < ForgedConfig.maxGrade);
                if (face == null) return null;
                int g = ToolParts.grade(face.stack);
                ItemStack f = com.valier.magic.embers.forged.ForgedJobs.folded(one(face)); // a waiting layer too
                                                                                           // (1.7.1)
                if (f == null) return null;
                face.left--;
                out.add(f);
                double k = SocketPower.tierBase(g);
                return new double[] { ForgeConfig.forgeFoldEmber * k, ForgeConfig.forgeFoldStarlight * k };
            }
            default:
                return null;
        }
    }

    /** Assembles one thing from the buses: a tool, an armour piece, a shield, a bow, or a bow into a crossbow. */
    static boolean assemble(List<Ref> refs, List<ItemStack> out) {
        for (Ref face : refs) {
            if (face.left <= 0) continue;
            int k = ToolParts.kind(face.stack);
            ItemStack result = null, back = null;
            Ref a = null, b = null;
            if (ToolParts.isPartItem(face.stack) && ToolParts.isHead(k)) {
                a = find(refs, face, s -> ToolParts.kind(s) == ToolParts.BINDING);
                b = find(refs, face, s -> ToolParts.kind(s) == ToolParts.HANDLE);
                if (a != null && b != null) result = ForgedTools.assemble(one(face), one(a), one(b));
            } else if (ToolParts.isPartItem(face.stack) && ToolParts.isPlating(k)) {
                a = find(refs, face, s -> ItemLining.type(s) >= 0);
                b = find(refs, face, s -> ToolParts.kind(s) == ToolParts.FITTINGS);
                if (a != null && b != null) result = ForgedGear.armour(one(face), one(a), one(b));
            } else if (ToolParts.isPartItem(face.stack) && k == ToolParts.SHIELD_PLATE) {
                a = find(refs, face, s -> ToolParts.kind(s) == ToolParts.BINDING);
                b = find(refs, face, s -> ToolParts.kind(s) == ToolParts.HANDLE);
                if (a != null && b != null) result = ForgedGear.shield(one(face), one(a), one(b));
            } else if (ToolParts.isPartItem(face.stack) && k == ToolParts.LIMBS) {
                a = find(refs, face, s -> ToolParts.kind(s) == ToolParts.HANDLE);
                b = find(refs, face, s -> ForgedGear.stringOf(s) != null);
                if (a != null && b != null) result = ForgedGear.bow(one(face), one(a), one(b));
            } else if (ForgedGear.piece(face.stack) == ForgedGear.BOW) {
                a = find(refs, face, s -> ToolParts.kind(s) == ToolParts.HANDLE);
                b = find(refs, face, s -> ToolParts.kind(s) == ToolParts.SPRING);
                if (a != null && b != null) {
                    ItemStack[] c = ForgedGear.crossbow(one(face), one(a), one(b));
                    if (c != null) {
                        result = c[0];
                        back = c[1];
                    }
                }
            }
            if (result == null) continue;
            face.left--;
            a.left--;
            b.left--;
            out.add(result);
            if (back != null) out.add(back);
            return true;
        }
        return false;
    }

    // ---- power and outputs

    private boolean drawEmber(double e, boolean simulate) {
        if (e <= 0) return true;
        List<TileEntity> l = new ArrayList<>(hatches(IAthanorHatch.Kind.EMBER));
        l.addAll(hatches(IAthanorHatch.Kind.EU));
        double have = 0;
        for (TileEntity te : l) have += ((IEmberStorage) te).getEmber();
        if (have < e - 1e-9) return false;
        if (simulate) return true;
        double left = e;
        for (TileEntity te : l) if (left > 0) left -= ((IEmberStorage) te).removeEmber(left, false);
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

    private boolean output(boolean simulate) {
        List<TileEntity> buses = hatches(IAthanorHatch.Kind.ITEM_OUT);
        if (simulate) { // each result into a copy of the buses' free room, so two results don't count one slot twice
            int free = 0;
            for (TileEntity te : buses) {
                AthanorHatches.Bus b = (AthanorHatches.Bus) te;
                for (int i = 0; i < b.getSizeInventory(); i++) if (b.getStackInSlot(i) == null) free++;
            }
            return free >= pending.size() || fitsByStacking(buses);
        }
        for (ItemStack s : pending) {
            ItemStack left = s.copy();
            for (TileEntity te : buses) {
                left = ((AthanorHatches.Bus) te).insert(left, false);
                if (left == null) break;
            }
        }
        return true;
    }

    private boolean fitsByStacking(List<TileEntity> buses) {
        for (ItemStack s : pending) {
            ItemStack left = s.copy();
            for (TileEntity te : buses) {
                left = ((AthanorHatches.Bus) te).insert(left, true);
                if (left == null) break;
            }
            if (left != null) return false;
        }
        return true;
    }

    // ---- NBT, WAILA

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setBoolean("Formed", formed);
        tag.setInteger("Core", core);
        tag.setInteger("Progress", progress);
        tag.setInteger("Ticks", ticks);
        NBTTagList it = new NBTTagList();
        for (ItemStack s : pending) it.appendTag(s.writeToNBT(new NBTTagCompound()));
        tag.setTag("Items", it);
        if (waiting != null) tag.setString("Waiting", waiting);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        formed = tag.getBoolean("Formed");
        core = tag.hasKey("Core") ? tag.getInteger("Core") : -1;
        progress = tag.getInteger("Progress");
        ticks = tag.getInteger("Ticks");
        pending.clear();
        NBTTagList it = tag.getTagList("Items", 10);
        for (int i = 0; i < it.tagCount(); i++) {
            ItemStack s = ItemStack.loadItemStackFromNBT(it.getCompoundTagAt(i));
            if (s != null) pending.add(s);
        }
        waiting = tag.hasKey("Waiting") ? tag.getString("Waiting") : null;
        dirty = true;
    }

    @Override
    public void wailaData(NBTTagCompound t) {
        t.setBoolean("Formed", formed);
        t.setInteger("Par", parallels());
        int m = formed ? mode() : -1;
        if (m >= 0) t.setInteger("Mode", m);
        if (!pending.isEmpty()) t.setDouble("Progress", ticks <= 0 ? 0 : progress / (double) ticks);
        if (waiting != null) t.setString("Waiting", waiting);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        if (!t.getBoolean("Formed")) {
            tip.add(StatCollector.translateToLocal("valiermagic.forge.grand.waila.unformed"));
            return;
        }
        tip.add(StatCollector.translateToLocalFormatted("valiermagic.forge.grand.waila.formed", t.getInteger("Par")));
        if (t.hasKey("Mode")) tip.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.forge.grand.waila.mode",
                StatCollector.translateToLocal(
                    "item.valiermagic.forge_pattern." + ItemForgePattern.NAMES[t.getInteger("Mode")] + ".name")));
        if (t.hasKey("Progress")) tip.add(
            StatCollector
                .translateToLocalFormatted("valiermagic.forge.grand.waila.running", pct(t.getDouble("Progress"))));
        if (t.hasKey("Waiting")) tip.add(StatCollector.translateToLocal(t.getString("Waiting")));
    }

    /** Self-tests: ends the run at once, its results dropped. */
    void finishNow() {
        pending.clear();
        progress = 0;
    }

    /** The core's place in the world, for tests and the projector. */
    public ChunkCoordinates coreAt() {
        for (AthanorShape.Cell c : AthanorShape.cells(false)) if (c.part == AthanorShape.Part.AIR) {
            int[] o = AthanorShape.offset(c, facing());
            return new ChunkCoordinates(xCoord + o[0], yCoord + o[1], zCoord + o[2]);
        }
        return null;
    }

    @Override
    protected void clientState() {
        com.valier.magic.confluence.ArtHooks.formed.accept(this);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.AxisAlignedBB getRenderBoundingBox() {
        return net.minecraft.util.AxisAlignedBB
            .getBoundingBox(xCoord - 3, yCoord - 0, zCoord - 3, xCoord + 4, yCoord + 4, zCoord + 4);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 128 * 128; // a finished model is all there is of it
    }

}
