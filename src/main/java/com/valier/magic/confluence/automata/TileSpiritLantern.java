package com.valier.magic.confluence.automata;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.mojang.authlib.GameProfile;
import com.valier.magic.confluence.alchemy.AlchemyTiles;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.quintessence.Quintessence;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * The Spirit Lantern (1.4): holds one spirit and works the blocks within its reach, with no mob (the wisp is drawn on
 * the client only). Its age is its block meta + 2 (MV ... ), which sets its reach ({@link Automata#radius}).
 * <ul>
 * <li><b>Binding:</b> a star salt and an ember salt in its two slots, then right-click it with Anima: the pair picks
 * the
 * job ({@link Automata#job(Aspect, Aspect)}). A pair with no job (or a job of a later age) loses the Anima.</li>
 * <li><b>Power:</b> ember from emitters (bursts), starlight from Sorcery's network and lenses (an
 * {@link IStarlightHandler}), and from EV Quintessence by pipe (1,000 mB tank).</li>
 * <li><b>Work:</b> a scheduler worker: the job's {@link ISpiritJob#work} says when it runs next, and sleeps
 * when there's nothing to do (anything arriving wakes it).</li>
 * </ul>
 */
public class TileSpiritLantern extends TileBase
    implements IEmberStorage, IEmberPacketTarget, IStarlightHandler, IFluidHandler, ILanternView {

    public static final String JOB = "Job";
    final ItemStack[] salts = new ItemStack[2];
    public final StarlightStorage starlight = new StarlightStorage(20_000);
    public final FluidTank quint = new FluidTank(1000);
    String job;
    /** The bound spirit's star and ember aspects (for its wisp's colour). */
    String spiritStar = "", spiritEmber = "";
    NBTTagCompound data = new NBTTagCompound();
    int cursor;
    /** Self-tests: bindings that took, that failed. */
    public static long bound, failed;

    public TileSpiritLantern() {
        ember = new EmberStorage(20_000);
    }

    @Override
    public String costPart() {
        return "Spirit Lanterns";
    }

    /** Client and server: whether a spirit lives here (synced). */
    public boolean hasSpirit() {
        return job != null;
    }

    /** The wisp's colour: its star and ember aspects' colours, mixed. */
    public int wispColour() {
        Aspect a = Aspect.byId(spiritStar), b = Aspect.byId(spiritEmber);
        int ca = a == null ? 0xC8D8FF : a.colour, cb = b == null ? 0xFFB060 : b.colour;
        int r = ((ca >> 16 & 255) + (cb >> 16 & 255)) / 2, g = ((ca >> 8 & 255) + (cb >> 8 & 255)) / 2,
            bl = ((ca & 255) + (cb & 255)) / 2;
        return r << 16 | g << 8 | bl;
    }

    public ISpiritJob job() {
        return job == null ? null : Automata.job(job);
    }

    // ---- binding

    /** Puts a salt into its slot (0 star, 1 ember); returns what's left. */
    public ItemStack insertSalt(ItemStack s) {
        Aspect a = AlchemyTiles.saltAspect(s);
        if (a == null) return s;
        int i = a.art == Aspect.Art.STAR ? 0 : 1;
        if (salts[i] != null) return s;
        salts[i] = s.copy();
        salts[i].stackSize = 1;
        s.stackSize--;
        syncSoon();
        return s.stackSize <= 0 ? null : s;
    }

    /**
     * Binds a spirit with one Anima: null if bound, else the lang key why not. The Anima is spent either way once both
     * salts are in (a pair with no job, or a job of a later age, is the mild failure).
     */
    public String bind() {
        if (job != null) return "valiermagic.lantern.why.bound";
        if (salts[0] == null || salts[1] == null) return "valiermagic.lantern.why.salts";
        Aspect st = AlchemyTiles.saltAspect(salts[0]), em = AlchemyTiles.saltAspect(salts[1]);
        ISpiritJob j = Automata.job(st, em);
        salts[0] = salts[1] = null;
        if (j == null || j.opens() > age()) {
            failed++;
            syncSoon();
            return j == null ? "valiermagic.lantern.why.nopair" : "valiermagic.lantern.why.age";
        }
        job = j.id();
        spiritStar = st.id;
        spiritEmber = em.id;
        data = new NBTTagCompound();
        cursor = 0;
        bound++;
        syncSoon();
        wake();
        return null;
    }

    // ---- work

    @Override
    protected int serverWork(long now) {
        ISpiritJob j = job();
        if (j == null) return MagicScheduler.SLEEP;
        if (!Automata.warm(worldObj, owner, "[ValierLantern]")) return 1;
        int r = j.work(this, now);
        // a tick or three of jitter, so lanterns set down together drift apart instead of all waking on one tick
        return r > 0 ? r + (int) ((xCoord * 31L + zCoord * 17L + yCoord + now) & 3) : r;
    }

    @Override
    protected void onEmberChanged() {}

    @Override
    public double receivePacket(double amount) {
        double a = addEmber(amount, false);
        if (a > 0) wake();
        return a;
    }

    @Override
    public boolean wantsPacket() {
        return getEmber() < getEmberCapacity();
    }

    // ---- LanternView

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
    public int age() {
        return worldObj == null ? 2 : worldObj.getBlockMetadata(xCoord, yCoord, zCoord) + 2;
    }

    @Override
    public int radius() {
        return Automata.radius(age());
    }

    @Override
    public UUID owner() {
        return owner;
    }

    @Override
    public EntityPlayer asOwner() {
        UUID id = owner != null ? owner : new UUID(0, 0);
        return FakePlayerFactory
            .get((net.minecraft.world.WorldServer) worldObj, new GameProfile(id, "[ValierLantern]"));
    }

    @Override
    public int[] nextCursor() {
        int r = radius(), side = 2 * r + 1, n = side * side * side;
        int i = cursor++ % n;
        if (cursor >= n) cursor = 0;
        int dx = i % side - r, dz = i / side % side - r, dy = i / (side * side) - r;
        return new int[] { dx, dy, dz };
    }

    @Override
    public boolean take(double e, double s, int q, boolean simulate) {
        if (getEmber() + 1e-9 < e || starlight.getStarlight() + 1e-9 < s || quint.getFluidAmount() < q) return false;
        if (simulate) return true;
        if (e > 0) removeEmber(e, false);
        if (s > 0) starlight.removeStarlight(s, false);
        if (q > 0) quint.drain(q, true);
        return true;
    }

    @Override
    public NBTTagCompound data() {
        return data;
    }

    // ---- starlight and Quintessence in

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return starlight;
    }

    @Override
    public int fill(ForgeDirection from, FluidStack res, boolean doFill) {
        if (res == null || res.getFluid() != Quintessence.fluid || age() < 4) return 0; // Quintessence from EV
        int n = quint.fill(res, doFill);
        if (doFill && n > 0) wake();
        return n;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack res, boolean doDrain) {
        return null;
    }

    @Override
    public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
        return null;
    }

    @Override
    public boolean canFill(ForgeDirection from, net.minecraftforge.fluids.Fluid f) {
        return f == Quintessence.fluid;
    }

    @Override
    public boolean canDrain(ForgeDirection from, net.minecraftforge.fluids.Fluid f) {
        return false;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new FluidTankInfo[] { quint.getInfo() };
    }

    // ---- WAILA and NBT

    @Override
    public void wailaData(NBTTagCompound t) {
        if (job != null) t.setString("Job", job);
        t.setInteger("Reach", radius());
        t.setDouble("Star", starlight.getStarlight());
        super.wailaData(t);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        tip.add(
            t.hasKey("Job") ? StatCollector.translateToLocalFormatted(
                "valiermagic.lantern.job",
                StatCollector.translateToLocal("valiermagic.spirit." + t.getString("Job")),
                t.getInteger("Reach")) : StatCollector.translateToLocal("valiermagic.lantern.empty"));
        tip.add(StatCollector.translateToLocalFormatted("valiermagic.lantern.starlight", (int) t.getDouble("Star")));
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (job != null) tag.setString(JOB, job);
        tag.setString("SpiritStar", spiritStar);
        tag.setString("SpiritEmber", spiritEmber);
        tag.setTag("Data", data);
        tag.setInteger("Cursor", cursor);
        tag.setDouble("Star", starlight.getStarlight());
        tag.setTag("Quint", quint.writeToNBT(new NBTTagCompound()));
        for (int i = 0; i < 2; i++)
            if (salts[i] != null) tag.setTag("Salt" + i, salts[i].writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        job = tag.hasKey(JOB) ? tag.getString(JOB) : null;
        spiritStar = tag.getString("SpiritStar");
        spiritEmber = tag.getString("SpiritEmber");
        data = tag.getCompoundTag("Data");
        cursor = tag.getInteger("Cursor");
        starlight.setStarlight(tag.getDouble("Star"));
        quint.readFromNBT(tag.getCompoundTag("Quint"));
        for (int i = 0; i < 2; i++)
            salts[i] = tag.hasKey("Salt" + i) ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Salt" + i)) : null;
    }
}
