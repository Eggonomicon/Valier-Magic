package com.valier.magic.confluence.engine;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.storage.WorldInfo;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.magic.confluence.ClaimCheck;
import com.valier.magic.confluence.IConfluencePool;
import com.valier.magic.confluence.Teams;
import com.valier.magic.confluence.quintessence.Quintessence;
import com.valier.magic.confluence.realm.RealmBlocks;
import com.valier.magic.confluence.rite.WorldRites;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightStorage;

/**
 * The Confluence Engine's controller (1.5, UMV): on top of a 3x3x3 of Engine Casing (the middle block may be anything),
 * one per team, running once the Gyre Heart is set in it.
 * <ul>
 * <li><b>The pool:</b> a deep store of ember, starlight and Quintessence. The team's circles in this world draw on it
 * when they run short, and Sorcery's starlight devices of the team draw starlight from it.</li>
 * <li><b>Quintessence at scale:</b> {@link Engine#quintPerSecond} mB a second from 16 ember and 1 starlight each.</li>
 * <li><b>Weather on a schedule:</b> clear, rain or storm, held every 30 s, at most one change in
 * {@link Engine#weatherCooldown} ticks, never when the server's switch ({@link Engine#weatherAllowed}) is off. Only the
 * Overworld keeps its own weather; other worlds follow it.</li>
 * <li><b>Biome painting:</b> with a bound Biome focus set in it, it paints the biome of the team's own claimed chunks
 * within 16 chunks, four chunks a second.</li>
 * </ul>
 */
public class TileConfluenceEngine extends TileBase
    implements IEmberStorage, IEmberPacketTarget, IStarlightHandler, IFluidHandler, IConfluencePool {

    public final StarlightStorage starlight = new StarlightStorage(1_000_000_000);
    public final FluidTank quint = new FluidTank(100_000_000);
    boolean formed, heart;
    ItemStack biomeFocus;
    /** 0 off, 1 clear, 2 rain, 3 storm. */
    int weather;
    long lastWeather = -1_000_000, nextWeatherCheck, nextCheck;
    int paintCursor;
    String why;
    /** Self-tests: mB made, chunks painted, weather changes. */
    public static long made, painted, weatherChanges;

    public TileConfluenceEngine() {
        ember = new EmberStorage(10_000_000_000.0);
    }

    @Override
    public String costPart() {
        return "Confluence Engine";
    }

    public String team() {
        return owner == null ? null : Teams.of(owner);
    }

    public boolean running() {
        return formed && heart && why == null;
    }

    /** The 3x3x3 under and round the controller (top centre) is Engine Casing; the middle may be anything. */
    public boolean checkStructure() {
        for (int dx = -1; dx <= 1; dx++) for (int dy = -2; dy <= 0; dy++) for (int dz = -1; dz <= 1; dz++) {
            if (dx == 0 && dz == 0 && dy >= -1) continue; // the controller and the heart space
            int x = xCoord + dx, y = yCoord + dy, z = zCoord + dz;
            if (!worldObj.blockExists(x, y, z) || worldObj.getBlock(x, y, z) != RealmBlocks.stone
                || worldObj.getBlockMetadata(x, y, z) != RealmBlocks.CASING) return false;
        }
        return true;
    }

    @Override
    protected int serverWork(long now) {
        if (now >= nextCheck) {
            formed = checkStructure();
            nextCheck = now + 100;
        }
        String t = team();
        String w = !formed ? "valiermagic.engine.why.structure"
            : !heart ? "valiermagic.engine.why.heart"
                : t == null ? "valiermagic.engine.why.owner" : EngineRegistry.claim(this, t);
        if (!java.util.Objects.equals(w, why)) {
            why = w;
            syncSoon();
        }
        if (why != null) return 40;
        produce();
        weather(now);
        paint(t);
        return 20;
    }

    void produce() {
        int room = quint.getCapacity() - quint.getFluidAmount();
        double n = Math.min(Math.min(Engine.quintPerSecond, room), Math.min(getEmber() / 16, starlight.getStarlight()));
        int mb = (int) Math.floor(n);
        if (mb <= 0) return;
        removeEmber(mb * 16.0, false);
        starlight.removeStarlight(mb, false);
        quint.fill(Quintessence.stack(mb), true);
        made += mb;
    }

    void weather(long now) {
        if (weather == 0 || !Engine.weatherAllowed || now < nextWeatherCheck) return;
        nextWeatherCheck = now + 600;
        WorldInfo i = worldObj.getWorldInfo();
        boolean rain = weather >= 2, storm = weather == 3;
        if (i.isRaining() == rain && i.isThundering() == storm) return;
        if (now - lastWeather < Engine.weatherCooldown || getEmber() < Engine.weatherEmber) return;
        removeEmber(Engine.weatherEmber, false);
        i.setRaining(rain);
        i.setRainTime(rain ? 24_000 : 48_000);
        i.setThundering(storm);
        i.setThunderTime(storm ? 24_000 : 48_000);
        lastWeather = now;
        weatherChanges++;
    }

    void paint(String team) {
        if (biomeFocus == null || !biomeFocus.hasTagCompound()
            || !biomeFocus.getTagCompound()
                .hasKey("Biome"))
            return;
        int id = biomeFocus.getTagCompound()
            .getInteger("Biome");
        int r = 16, side = 2 * r + 1, total = side * side, cx0 = (xCoord >> 4) - r, cz0 = (zCoord >> 4) - r;
        Set<Chunk> touched = new HashSet<>();
        for (int n = 0, done = 0; n < 64 && done < 4; n++) {
            int i = (paintCursor++ + total / 2) % total; // from its own chunk outward in rows
            if (paintCursor >= total) paintCursor = 0;
            int cx = cx0 + i % side, cz = cz0 + i / side;
            if (!worldObj.getChunkProvider()
                .chunkExists(cx, cz) || !team.equals(ClaimCheck.teamAt(worldObj, cx, cz))) continue;
            Chunk ch = worldObj.getChunkFromChunkCoords(cx, cz);
            boolean any = false;
            for (int col = 0; col < 256; col++) any |= WorldRites.BiomeShaping.setBiome(ch, col, id);
            if (any) {
                ch.setChunkModified();
                touched.add(ch);
                painted++;
            }
            done++;
        }
        if (worldObj instanceof WorldServer ws) for (Chunk ch : touched) WorldRites.BiomeShaping.resend(ws, ch);
    }

    // ---- the pool

    @Override
    public double poolEmber() {
        return getEmber();
    }

    @Override
    public double poolStarlight() {
        return starlight.getStarlight();
    }

    @Override
    public int poolQuint() {
        return quint.getFluidAmount();
    }

    @Override
    public boolean takePool(double e, double s, int q, boolean simulate) {
        if (getEmber() < e - 1e-9 || starlight.getStarlight() < s - 1e-9 || quint.getFluidAmount() < q) return false;
        if (!simulate) {
            if (e > 0) removeEmber(e, false);
            if (s > 0) starlight.removeStarlight(s, false);
            if (q > 0) quint.drain(q, true);
        }
        return true;
    }

    // ---- in

    @Override
    protected void onEmberChanged() {}

    @Override
    public double receivePacket(double amount) {
        return addEmber(amount, false);
    }

    @Override
    public boolean wantsPacket() {
        return getEmber() < getEmberCapacity();
    }

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return starlight;
    }

    @Override
    public int fill(ForgeDirection from, FluidStack res, boolean doFill) {
        return res != null && res.getFluid() == Quintessence.fluid ? quint.fill(res, doFill) : 0;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack res, boolean doDrain) {
        return res != null && res.getFluid() == Quintessence.fluid ? quint.drain(res.amount, doDrain) : null;
    }

    @Override
    public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
        return quint.drain(max, doDrain);
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid f) {
        return f == Quintessence.fluid;
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid f) {
        return f == Quintessence.fluid;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new FluidTankInfo[] { quint.getInfo() };
    }

    // ---- lifetime

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        com.valier.magic.confluence.ArtHooks.gone.accept(this);
        String t = team();
        if (t != null) EngineRegistry.unloaded(this, t);
    }

    /** The block was broken: the team may build another Engine. */
    void broken() {
        String t = team();
        if (t != null && worldObj != null && !worldObj.isRemote) EngineRegistry.released(this, t);
    }

    // ---- WAILA and NBT

    @Override
    public void wailaData(NBTTagCompound t) {
        if (why != null) t.setString("Why", why);
        t.setInteger("Weather", weather);
        t.setDouble("Star", starlight.getStarlight());
        t.setInteger("Quint", quint.getFluidAmount());
        super.wailaData(t);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        tip.add(
            t.hasKey("Why") ? StatCollector.translateToLocal(t.getString("Why"))
                : StatCollector.translateToLocal("valiermagic.engine.running"));
        tip.add(StatCollector.translateToLocal("valiermagic.engine.weather." + t.getInteger("Weather")));
        tip.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.engine.pool",
                (long) t.getDouble("Star"),
                t.getInteger("Quint")));
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setBoolean("Formed", formed);
        tag.setBoolean("Heart", heart);
        tag.setInteger("Weather", weather);
        tag.setLong("LastWeather", lastWeather);
        tag.setInteger("Paint", paintCursor);
        tag.setDouble("Star", starlight.getStarlight());
        tag.setTag("Quint", quint.writeToNBT(new NBTTagCompound()));
        if (biomeFocus != null) tag.setTag("Focus", biomeFocus.writeToNBT(new NBTTagCompound()));
        if (why != null) tag.setString("Why", why);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        formed = tag.getBoolean("Formed");
        heart = tag.getBoolean("Heart");
        weather = tag.getInteger("Weather");
        lastWeather = tag.hasKey("LastWeather") ? tag.getLong("LastWeather") : -1_000_000;
        paintCursor = tag.getInteger("Paint");
        starlight.setStarlight(tag.getDouble("Star"));
        quint.readFromNBT(tag.getCompoundTag("Quint"));
        biomeFocus = tag.hasKey("Focus") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Focus")) : null;
        why = tag.hasKey("Why") ? tag.getString("Why") : null;
    }

    /** Both sides: the structure stands. */
    public boolean formed() {
        return formed;
    }

    /** Both sides: it runs (the art's glow). */
    public boolean shownWorking() {
        return formed && heart && why == null;
    }

    @Override
    protected void clientState() {
        com.valier.magic.confluence.ArtHooks.formed.accept(this);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.AxisAlignedBB getRenderBoundingBox() {
        return net.minecraft.util.AxisAlignedBB
            .getBoundingBox(xCoord - 2, yCoord - 2, zCoord - 2, xCoord + 3, yCoord + 2, zCoord + 3);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 128 * 128; // a finished model is all there is of it
    }

    @Override
    public void invalidate() {
        super.invalidate();
        com.valier.magic.confluence.ArtHooks.formed.accept(this);
    }

}
