package com.valier.magic.confluence.tile;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.mojang.authlib.GameProfile;
import com.valier.magic.codex.Codex;
import com.valier.magic.confluence.CircleIndex;
import com.valier.magic.confluence.ClaimCheck;
import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.ConfluenceRites;
import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.IInlay;
import com.valier.magic.confluence.IRite;
import com.valier.magic.confluence.RingShape;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.confluence.Teams;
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
 * The Confluence Stone: the centre of a circle. It checks its ring when a ring block changes (never by scanning), holds
 * the circle's ember (from emitters), starlight (from its star inlays under the sky, lenses and the Starlight Network)
 * and Quintessence (pipes), a heartstone that sets its tier, and the item on it. It runs one rite at a time as a
 * scheduler worker: Workings, Vigils, Bindings and Callings from {@link ConfluenceRites}.
 * <p>
 * Slots for pipes: 0-8 results (out only), 9-17 Confluence Link's input (in only, while Link runs). Fluids:
 * Quintessence
 * in and out; while Link runs, other fluids in to send. Only the owner's team works the stone by hand.
 */
public class TileConfluenceStone extends TileBase implements com.valier.magic.confluence.IConfluencePool, ICircle,
    IEmberStorage, IEmberPacketTarget, IStarlightHandler, IFluidHandler, ISidedInventory {

    public static final int OUT = 9, LINK = 9;

    private ItemStack centre, heart;
    private final ItemStack[] slots = new ItemStack[OUT + LINK];
    public String ownerName = "";
    private final StarlightStorage starlight = new StarlightStorage(ConfluenceConfig.stoneStarlight) {

        @Override
        public double addStarlight(double add, boolean simulate) {
            double a = super.addStarlight(add, simulate);
            if (a > 0 && !simulate) syncSoon();
            return a;
        }
    };
    private final FluidTank quint = new FluidTank(ConfluenceConfig.stoneQuintessence);
    /** Confluence Link: fluid put in to send, and fluid received. */
    public final FluidTank linkIn = new FluidTank(64_000), linkOut = new FluidTank(64_000);

    private int ring, stars, openStars;
    private boolean ringDirty = true, powered;
    private String active;
    private long started, nextStep, lastPaid;
    private boolean startedByRedstone;
    private NBTTagCompound riteData = new NBTTagCompound();
    /** The foci a timed Working started with (a focus taken away fizzles it). */
    private final List<ItemStack> workingFoci = new ArrayList<>();
    /** Why the last start failed (lang key), for WAILA. */
    public String lastBlocked;
    private long lastIntake;
    /** Self-tests: how often the ring was checked. */
    public int ringChecks;

    public TileConfluenceStone() {
        ember = new EmberStorage(ConfluenceConfig.stoneEmber);
    }

    // ------------------------------------------------------------------------------------------------ lifecycle

    @Override
    public void validate() {
        super.validate();
        if (worldObj != null && !worldObj.isRemote) rebase();
        CircleIndex.add(this);
        ringDirty = true;
    }

    @Override
    public void invalidate() {
        endRite(false);
        CircleIndex.remove(this);
        super.invalidate();
        com.valier.magic.confluence.ArtHooks.formed.accept(this);
    }

    @Override
    public void onChunkUnload() {
        // the rite resumes when the chunk loads again; its event area (spawns, damage...) leaves with the stone
        com.valier.magic.confluence.rite.AreaEffects.removeAt(worldObj, xCoord, yCoord, zCoord);
        CircleIndex.remove(this);
        com.valier.magic.confluence.ArtHooks.gone.accept(this);
        super.onChunkUnload();
    }

    @Override
    public String costPart() {
        return "Confluence Circles";
    }

    /** A ring block near the stone changed: check the ring on the next run. */
    public void ringChanged() {
        ringDirty = true;
        wake();
    }

    @Override
    public void neighborChanged() {
        boolean p = worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord);
        if (p != powered) {
            powered = p;
            if (p && active == null) startedByRedstone = tryStart(null) == null;
            else if (!p && active != null && startedByRedstone) stopRite();
        }
        wake();
    }

    // ------------------------------------------------------------------------------------------------ the ring

    /** Checks the ring now: the largest complete ring of bands 1..n, the star inlay counts, and resizes the stores. */
    public void checkRing() {
        ringDirty = false;
        ringChecks++;
        int old = ring;
        int n = 0, s = 0, open = 0;
        for (int b = 1; b <= RingShape.MAX_RING; b++) {
            int bs = 0, bo = 0;
            boolean ok = true;
            for (RingShape.Cell c : RingShape.band(b)) {
                int x = xCoord + c.dx, z = zCoord + c.dz;
                if (!worldObj.blockExists(x, yCoord, z)) {
                    ok = false;
                    break;
                }
                Block blk = worldObj.getBlock(x, yCoord, z);
                int meta = worldObj.getBlockMetadata(x, yCoord, z);
                switch (c.kind) {
                    case EMBER:
                    case STAR: {
                        if (!(blk instanceof IInlay inl)) ok = false;
                        else {
                            int art = inl.art(worldObj, x, yCoord, z);
                            if (art != (c.kind == RingShape.Kind.EMBER ? IInlay.EMBER : IInlay.STAR)
                                || inl.grade(worldObj, x, yCoord, z) < c.grade()) ok = false;
                            else if (art == IInlay.STAR) {
                                bs++;
                                if (worldObj.canBlockSeeTheSky(x, yCoord + 1, z)) bo++;
                            }
                        }
                        break;
                    }
                    case PLINTH:
                        if (blk != ConfluenceContent.plinth) ok = false;
                        break;
                    default:
                        if (blk != ConfluenceContent.joint || meta != c.jointMeta()) ok = false;
                }
                if (!ok) break;
            }
            if (!ok) break;
            n = b;
            s += bs;
            open += bo;
        }
        ring = n;
        stars = s;
        openStars = open;
        resize();
        if (ring < old && active != null) {
            IRite r = ConfluenceRites.get(active);
            if (r == null || ring < r.minRing()) {
                if (r != null && r.kind() == RiteKind.WORKING) fizzle();
                else endRite(false);
            }
        }
        if (old == 0 && ring > 0) ownerAndCoven("confluence.circle.formed");
        if (old != ring) syncSoon();
    }

    /** Stores grow with the circle's tier: ember and starlight x4 a GT age, Quintessence x2. */
    private void resize() {
        int t = Math.max(1, heartTier());
        double f4 = Math.pow(4, t - 1);
        ember.setEmberCapacity(ConfluenceConfig.stoneEmber * f4);
        starlight.setMaxStarlight(ConfluenceConfig.stoneStarlight * f4);
        quint.setCapacity((int) Math.min(Integer.MAX_VALUE / 2, (long) ConfluenceConfig.stoneQuintessence << (t - 1)));
    }

    // ------------------------------------------------------------------------------------------------ the worker

    /** Self-tests: worker runs, rite steps, the last run's tick. */
    public int runs, steps;
    public long lastRun;

    @Override
    protected int serverWork(long now) {
        runs++;
        lastRun = now;
        if (ringDirty) checkRing();
        int next = MagicScheduler.SLEEP;
        // starlight from the sky, through the star inlays' owner's rule
        if (ring > 0 && openStars > 0 && starlight.getStarlight() < starlight.getMaxStarlight()) {
            if (now - lastIntake >= 100 || lastIntake == 0) {
                double per = ConfluenceRites.starIntake()
                    .perSecond(this);
                long secs = lastIntake == 0 ? 5 : Math.min(60, (now - lastIntake) / 20);
                lastIntake = now;
                if (per > 0) starlight.addStarlight(per * secs, false);
            }
            next = 100;
        }
        if (active != null) {
            int r = runRite(now);
            if (r != MagicScheduler.SLEEP) next = next == MagicScheduler.SLEEP ? r : Math.min(next, r);
        }
        return next;
    }

    private int runRite(long now) {
        IRite r = ConfluenceRites.get(active);
        if (r == null || !ConfluenceConfig.enabled) {
            endRite(false);
            return MagicScheduler.SLEEP;
        }
        if (ring < r.minRing() || heartTier() < r.tier()) {
            if (r.kind() == RiteKind.WORKING) fizzle();
            else endRite(false);
            return MagicScheduler.SLEEP;
        }
        if (r.kind() == RiteKind.WORKING) {
            if (!stillHasFoci()) {
                fizzle();
                return MagicScheduler.SLEEP;
            }
            long due = started + r.ticks();
            if (now >= due) {
                finishWorking(r);
                return active == null ? MagicScheduler.SLEEP : 20;
            }
            return (int) Math.min(20, due - now);
        }
        // a Vigil: pay each second, step when due
        if (!r.matches(centre, foci())) {
            endRite(false);
            return MagicScheduler.SLEEP;
        }
        long secs = (now - lastPaid) / 20;
        if (secs > 0) {
            double d = discount();
            if (!drain(
                r.ember(this) * d * secs,
                r.starlight(this) * d * secs,
                (int) Math.ceil(r.quintessence(this) * d * secs),
                false)) {
                endRite(false); // ran dry: just stops
                return MagicScheduler.SLEEP;
            }
            lastPaid += secs * 20;
        }
        if (now >= nextStep) {
            steps++;
            int n = r.step(this, now);
            if (n == IRite.STOP) {
                endRite(false);
                return MagicScheduler.SLEEP;
            }
            nextStep = now + Math.max(20, n);
        }
        return (int) Math.max(1, Math.min(nextStep - now, 20 - (now - lastPaid)));
    }

    /** Self-tests: whether a running Working still has its foci, and how many it started with. */
    public boolean fociIntact() {
        return stillHasFoci();
    }

    public int workingFociCount() {
        return workingFoci.size();
    }

    private boolean stillHasFoci() {
        List<ItemStack> now = foci();
        List<ItemStack> left = new ArrayList<>();
        for (ItemStack s : now) if (s != null) left.add(s);
        for (ItemStack want : workingFoci) {
            boolean found = false;
            for (int i = 0; i < left.size(); i++) if (ItemStack.areItemStacksEqual(left.get(i), want)) {
                left.remove(i);
                found = true;
                break;
            }
            if (!found) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------------------------------------ starting

    /** Tries to start the rite the stone's centre and the plinths select; null if started, else why not (lang key). */
    public String tryStart(EntityPlayer starter) {
        String why = startCheck(starter);
        lastBlocked = why;
        if (why != null) {
            syncSoon();
            return why;
        }
        return null;
    }

    private String startCheck(EntityPlayer starter) {
        if (worldObj == null || worldObj.isRemote) return "valiermagic.confluence.why.client";
        if (!ConfluenceConfig.enabled) return "valiermagic.confluence.why.disabled";
        if (active != null) return "valiermagic.confluence.why.busy";
        if (ringDirty) checkRing();
        if (ring == 0) return "valiermagic.confluence.why.noring";
        int others = 0;
        for (TileConfluenceStone s : CircleIndex.inChunk(worldObj, xCoord >> 4, zCoord >> 4))
            if (s != this && s.active != null) others++;
        if (others >= ConfluenceConfig.circlesPerChunk) return "valiermagic.confluence.why.chunk";
        List<ItemStack> foci = foci();
        IRite r = ConfluenceRites.match(centre, foci);
        if (r == null) return "valiermagic.confluence.why.norite";
        if (ring < r.minRing()) return "valiermagic.confluence.why.ring";
        if (heartTier() < r.tier()) return "valiermagic.confluence.why.heart";
        String b = r.blocked(this, starter);
        if (b != null) return b;
        double d = discount();
        TilePlinth cat = r.kind() == RiteKind.WORKING ? catalystPlinth() : null;
        if (cat != null) d *= com.valier.magic.confluence.Catalysts.of(cat.item()).factor;
        double e = r.ember(this) * d, s = r.starlight(this) * d;
        int q = (int) Math.ceil(r.quintessence(this) * d);
        if (r.kind() == RiteKind.VIGIL) {
            if (!drain(e, s, q, true)) return "valiermagic.confluence.why.short";
            drain(e, s, q, false);
        } else {
            if (!drain(e, s, q, true)) return "valiermagic.confluence.why.short";
            drain(e, s, q, false);
        }
        if (cat != null) {
            ItemStack left = cat.item()
                .copy();
            left.stackSize--;
            cat.setItem(left.stackSize > 0 ? left : null);
            catalystsUsed++;
        }
        active = r.id();
        riteData = new NBTTagCompound();
        long now = MagicScheduler.INSTANCE.now();
        started = now;
        lastPaid = now;
        nextStep = now;
        workingFoci.clear();
        boolean timed = r.kind() == RiteKind.WORKING && r.ticks() > 0;
        if (r.kind() != RiteKind.VIGIL && !timed) {
            // instant: take the centre and foci, then do it
            if (!r.keepsCentre()) centre = null;
            if (r.takesFoci()) takeFoci(1.0);
            r.begin(this);
            if (r.kind() == RiteKind.WORKING) r.finish(this);
            ownerAndCoven("confluence.rite." + r.id());
            if (r.kind() == RiteKind.WORKING) ownerAndCoven("confluence.working.done");
            String id = active;
            endRite(true);
            if (r.repeats() && id.equals(r.id())) wake();
        } else {
            if (timed) for (ItemStack f : foci) if (f != null) workingFoci.add(f.copy());
            r.begin(this);
            ownerAndCoven("confluence.rite." + r.id());
        }
        syncSoon();
        wake();
        return null;
    }

    private void finishWorking(IRite r) {
        if (!r.keepsCentre()) centre = null;
        if (r.takesFoci()) takeFoci(1.0);
        r.finish(this);
        ownerAndCoven("confluence.working.done");
        endRite(true);
        if (r.repeats() && ring >= r.minRing()) tryStart(null);
    }

    /** Stops the active rite by hand or redstone (a Working stopped this way keeps its foci; its costs are spent). */
    public void stopRite() {
        endRite(false);
    }

    private void endRite(boolean done) {
        if (active == null) return;
        IRite r = ConfluenceRites.get(active);
        active = null;
        workingFoci.clear();
        if (r != null && worldObj != null && !worldObj.isRemote) try {
            r.end(this);
        } catch (RuntimeException e) {
            com.valier.magic.ValierMagic.LOG.warn("Confluence rite {} failed to end", r.id(), e);
        }
        riteData = new NBTTagCompound();
        syncSoon();
        if (worldObj != null && !worldObj.isRemote) {
            TileConfluenceHatch h = TileConfluenceHatch.near(this);
            if (h != null) h.wake(); // the next Working's ingredients
        }
    }

    /** Mild failure: half the foci are lost (never the centre), the owner's team in the ring takes a little damage. */
    public void fizzle() {
        if (worldObj == null || worldObj.isRemote) return;
        IRite fr = active == null ? null : ConfluenceRites.get(active);
        if (fr == null || fr.takesFoci()) takeFoci(0.5);
        boolean warded = false;
        for (ChunkCoordinates p : plinths()) {
            TileEntity te = worldObj.getTileEntity(p.posX, p.posY, p.posZ);
            if (te instanceof TilePlinth pl && pl.item() != null
                && pl.item()
                    .getItem() == ConfluenceContent.wardFocus) {
                ItemStack w = pl.item()
                    .copy();
                w.setItemDamage(w.getItemDamage() + 1);
                pl.setItem(w.getItemDamage() >= w.getMaxDamage() ? null : w);
                warded = true;
                break;
            }
        }
        if (!warded && ConfluenceConfig.fizzleDamage > 0) for (EntityPlayer p : playersInRing()) {
            if (Teams.same(p.getUniqueID(), owner) || net.minecraft.server.MinecraftServer.getServer() != null
                && net.minecraft.server.MinecraftServer.getServer()
                    .isPVPEnabled())
                p.attackEntityFrom(DamageSource.magic, ConfluenceConfig.fizzleDamage);
        }
        worldObj.playSoundEffect(xCoord + 0.5, yCoord + 1, zCoord + 0.5, "random.fizz", 1, 0.6f);
        if (worldObj instanceof WorldServer ws)
            ws.func_147487_a("largesmoke", xCoord + 0.5, yCoord + 1.2, zCoord + 0.5, 20, 0.6, 0.3, 0.6, 0.02);
        ownerAndCoven("confluence.failed");
        endRite(false);
    }

    /** Takes this share of the items on the plinths (1 = all; 0.5 = a random half). */
    private void takeFoci(double share) {
        List<TilePlinth> full = new ArrayList<>();
        for (ChunkCoordinates p : plinths()) {
            TileEntity te = worldObj.getTileEntity(p.posX, p.posY, p.posZ);
            if (te instanceof TilePlinth pl && pl.item() != null
                && pl.item()
                    .getItem() != ConfluenceContent.wardFocus
                && !com.valier.magic.confluence.Catalysts.is(pl.item())) full.add(pl);
        }
        int n = share >= 1 ? full.size() : (int) Math.floor(full.size() * share);
        java.util.Collections.shuffle(full, worldObj.rand);
        for (int i = 0; i < n; i++) full.get(i)
            .setItem(null);
    }

    private double discount() {
        double d = Math.max(0.6, 1 - 0.1 * coven());
        // an Ascendant's circles run at half cost in their team's own claims
        if (owner != null && com.valier.magic.confluence.realm.Ascension.halfCost(this)) d *= 0.5;
        return d;
    }

    // ------------------------------------------------------------------------------------------------ hands

    public boolean mayUse(EntityPlayer p) {
        return owner == null || Teams.same(owner, p.getUniqueID());
    }

    /** A player right-clicked the stone (server side). */
    public void activate(EntityPlayer p) {
        if (owner == null) {
            owner = p.getUniqueID();
            ownerName = p.getCommandSenderName();
        }
        if (!mayUse(p)) {
            p.addChatMessage(new ChatComponentTranslation("valiermagic.confluence.notyours", ownerName));
            return;
        }
        ItemStack held = p.getHeldItem();
        if (held != null && held.getItem() == ConfluenceContent.heartstone) {
            ItemStack old = heart;
            heart = held.splitStack(1);
            if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
            if (old != null && !p.inventory.addItemStackToInventory(old)) p.dropPlayerItemWithRandomChoice(old, false);
            resize();
            syncSoon();
            return;
        }
        int mb = Quintessence.inItem(held);
        if (mb > 0 && quint.getCapacity() - quint.getFluidAmount() >= mb) {
            quint.fill(Quintessence.stack(mb), true);
            held.stackSize--;
            if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
            syncSoon();
            if (active != null) wake();
            return;
        }
        if (p.isSneaking() && held == null) {
            if (active != null) {
                stopRite();
                p.addChatMessage(new ChatComponentTranslation("valiermagic.confluence.stopped"));
            } else {
                String why = tryStart(p);
                p.addChatMessage(new ChatComponentTranslation(why == null ? "valiermagic.confluence.started" : why));
            }
            return;
        }
        if (held == null) {
            if (centre != null && active == null) {
                if (!p.inventory.addItemStackToInventory(centre)) p.dropPlayerItemWithRandomChoice(centre, false);
                centre = null;
                syncSoon();
            } else if (heart != null && active == null && p.isSneaking()) {
                p.inventory.addItemStackToInventory(heart);
                heart = null;
                resize();
                syncSoon();
            }
            return;
        }
        if (centre == null && active == null) {
            centre = held.splitStack(1);
            if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
            syncSoon();
        }
    }

    public ItemStack getCentre() {
        return centre;
    }

    public void setCentre(ItemStack s) {
        centre = s;
        syncSoon();
    }

    public ItemStack getHeart() {
        return heart;
    }

    public void setHeart(ItemStack s) {
        heart = s;
        resize();
        syncSoon();
    }

    public String active() {
        return active;
    }

    public long started() {
        return started;
    }

    public FluidTank quintTank() {
        return quint;
    }

    public StarlightStorage starlightStore() {
        return starlight;
    }

    // ------------------------------------------------------------------------------------------------ ICircle

    @Override
    public net.minecraft.world.World world() {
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
    public int ring() {
        return ring;
    }

    @Override
    public int heartTier() {
        if (heart == null || heart.getItem() != ConfluenceContent.heartstone) return 0;
        return Math.min(heart.getItemDamage() + 1, RingShape.MAX_TIER[Math.max(1, ring)]);
    }

    @Override
    public double power(int riteTier) {
        return Math.max(1, Math.pow(1.6, heartTier() - riteTier));
    }

    @Override
    public int reach(int base, int riteTier) {
        return (int) Math.min(64, Math.round(base * power(riteTier)));
    }

    @Override
    public int reach(int riteTier) {
        return reach(16 + 8 * (Math.max(1, ring) - 1), riteTier);
    }

    @Override
    public String ownerTeam() {
        return owner == null ? "player:none" : Teams.of(owner);
    }

    @Override
    public UUID owner() {
        return owner;
    }

    @Override
    public String ownerName() {
        return ownerName;
    }

    private List<EntityPlayer> playersInRing() {
        List<EntityPlayer> out = new ArrayList<>();
        if (worldObj == null || ring == 0) return out;
        int r = RingShape.RADIUS[ring] + 1;
        for (Object o : worldObj.getEntitiesWithinAABB(
            EntityPlayer.class,
            AxisAlignedBB
                .getBoundingBox(xCoord - r, yCoord - 1, zCoord - r, xCoord + r + 1, yCoord + 5, zCoord + r + 1))) {
            if (o instanceof EntityPlayer p && inRing(p)) out.add(p);
        }
        return out;
    }

    @Override
    public int coven() {
        int n = 0;
        for (EntityPlayer p : playersInRing()) {
            if (p instanceof net.minecraftforge.common.util.FakePlayer) continue;
            if (!p.getUniqueID()
                .equals(owner) && Teams.same(p.getUniqueID(), owner)) n++;
        }
        return Math.min(4, n);
    }

    @Override
    public boolean inRing(EntityPlayer p) {
        if (ring == 0) return false;
        double dx = p.posX - (xCoord + 0.5), dz = p.posZ - (zCoord + 0.5);
        return dx * dx + dz * dz <= (RingShape.RADIUS[ring] + 0.5) * (RingShape.RADIUS[ring] + 0.5)
            && p.posY >= yCoord - 1
            && p.posY <= yCoord + 5;
    }

    @Override
    public ItemStack centre() {
        return centre == null ? null : centre.copy();
    }

    @Override
    public List<ItemStack> foci() {
        List<ItemStack> out = new ArrayList<>();
        for (ChunkCoordinates p : plinths()) {
            TileEntity te = worldObj.blockExists(p.posX, p.posY, p.posZ)
                ? worldObj.getTileEntity(p.posX, p.posY, p.posZ)
                : null;
            ItemStack it = te instanceof TilePlinth pl ? pl.item() : null;
            // rites never see catalysts among their foci
            out.add(it != null && !com.valier.magic.confluence.Catalysts.is(it) ? it.copy() : null);
        }
        return out;
    }

    /** The plinth holding the best catalyst for this circle's age, or null. */
    private TilePlinth catalystPlinth() {
        TilePlinth best = null;
        double f = 1;
        int age = heartTier();
        for (ChunkCoordinates p : plinths()) {
            TileEntity te = worldObj.blockExists(p.posX, p.posY, p.posZ)
                ? worldObj.getTileEntity(p.posX, p.posY, p.posZ)
                : null;
            if (!(te instanceof TilePlinth pl)) continue;
            com.valier.magic.confluence.Catalysts.Catalyst c = com.valier.magic.confluence.Catalysts.of(pl.item());
            if (c != null && age >= c.minAge && c.factor < f) {
                f = c.factor;
                best = pl;
            }
        }
        return best;
    }

    /** Self-tests: catalysts used up by Workings. */
    public static long catalystsUsed;

    @Override
    public List<ChunkCoordinates> plinths() {
        List<ChunkCoordinates> out = new ArrayList<>();
        for (RingShape.Cell c : RingShape.plinths(ring))
            out.add(new ChunkCoordinates(xCoord + c.dx, yCoord, zCoord + c.dz));
        return out;
    }

    @Override
    public boolean skyAbove() {
        return worldObj.canBlockSeeTheSky(xCoord, yCoord + 1, zCoord);
    }

    @Override
    public int starInlays() {
        return stars;
    }

    @Override
    public int openStarInlays() {
        return openStars;
    }

    @Override
    public NBTTagCompound riteData() {
        return riteData;
    }

    @Override
    public boolean drain(double e, double s, int q, boolean simulate) {
        boolean selfOk = ember.getEmber() >= e - 1e-9 && starlight.getStarlight() >= s - 1e-9
            && quint.getFluidAmount() >= q;
        if (!selfOk) {
            com.valier.magic.confluence.IConfluencePool src = poolSource();
            if (src == null) return false;
            double te = Math.max(0, e - ember.getEmber()), ts = Math.max(0, s - starlight.getStarlight());
            int tq = Math.max(0, q - quint.getFluidAmount());
            if (!src.takePool(te, ts, tq, true)) return false;
            if (simulate) return true;
            src.takePool(te, ts, tq, false);
            takeOwn(e - te, s - ts, q - tq);
            return true;
        }
        if (!simulate) takeOwn(e, s, q);
        return true;
    }

    private void takeOwn(double e, double s, int q) {
        if (e > 0) removeEmber(e, false);
        if (s > 0) starlight.removeStarlight(s, false);
        if (q > 0) quint.drain(q, true);
        syncSoon();
    }

    /** A stone of the owner's team within 64 blocks running Confluence Field, which shares its stores; or null. */
    /** Where a rite that runs short draws the rest: a Field or Worldbridge partner, else the team's Engine here. */
    private com.valier.magic.confluence.IConfluencePool poolSource() {
        TileConfluenceStone f = fieldSource();
        if (f != null) return f;
        return worldObj == null ? null
            : com.valier.magic.confluence.engine.EngineRegistry.poolFor(worldObj, ownerTeam());
    }

    @Override
    public double poolEmber() {
        return ember.getEmber();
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
        if (ember.getEmber() < e - 1e-9 || starlight.getStarlight() < s - 1e-9 || quint.getFluidAmount() < q)
            return false;
        if (!simulate) takeOwn(e, s, q);
        return true;
    }

    private TileConfluenceStone fieldSource() {
        if (worldObj == null) return null;
        TileConfluenceStone bridged = com.valier.magic.confluence.rite.Worldbridge.partner(this);
        if (bridged != null) return bridged;
        for (TileConfluenceStone s : CircleIndex.near(worldObj, xCoord, yCoord, zCoord, 64)) {
            if (s == this || !"confluence.confluence_field".equals(s.active)) continue;
            if (Teams.same(s.owner, owner)) return s;
        }
        return null;
    }

    @Override
    public boolean canChange(int x, int y, int z) {
        if (worldObj == null || y < 0 || y > 255) return false;
        if (!worldObj.getChunkProvider()
            .chunkExists(x >> 4, z >> 4)) return false;
        if (!ClaimCheck.allowed(worldObj, x >> 4, z >> 4, ownerTeam())) return false;
        if (worldObj.isAirBlock(x, y, z)) return true; // nothing there to break: the claim decides
        EntityPlayer p = asOwner();
        BlockEvent.BreakEvent ev = new BlockEvent.BreakEvent(
            x,
            y,
            z,
            worldObj,
            worldObj.getBlock(x, y, z),
            worldObj.getBlockMetadata(x, y, z),
            p);
        MinecraftForge.EVENT_BUS.post(ev);
        return !ev.isCanceled();
    }

    @Override
    public EntityPlayer asOwner() {
        UUID id = owner == null ? UUID.nameUUIDFromBytes("valiermagic.confluence".getBytes()) : owner;
        return FakePlayerFactory.get(
            (WorldServer) worldObj,
            new GameProfile(id, "[Confluence " + (ownerName.isEmpty() ? "?" : ownerName) + "]"));
    }

    @Override
    public boolean output(ItemStack result) {
        if (result == null) return true;
        TileConfluenceHatch h = TileConfluenceHatch.near(this);
        if (h != null && h.offerOutput(result)) return true;
        ItemStack left = result.copy();
        for (int i = 0; i < OUT && left != null; i++) {
            ItemStack s = slots[i];
            if (s == null) {
                slots[i] = left;
                left = null;
            } else if (s.isItemEqual(left) && ItemStack.areItemStackTagsEqual(s, left)) {
                int move = Math.min(left.stackSize, s.getMaxStackSize() - s.stackSize);
                s.stackSize += move;
                left.stackSize -= move;
                if (left.stackSize <= 0) left = null;
            }
        }
        markDirty();
        if (left == null) return true;
        result.stackSize = left.stackSize;
        return false;
    }

    @Override
    public Random random() {
        return worldObj.rand;
    }

    @Override
    public void codex(String event) {
        ownerAndCoven(event);
    }

    private void ownerAndCoven(String event) {
        if (worldObj == null || worldObj.isRemote) return;
        EntityPlayer o = ownerOnline();
        if (o != null) Codex.event(o, event);
        for (EntityPlayer p : playersInRing()) if (p != o && !(p instanceof net.minecraftforge.common.util.FakePlayer)
            && Teams.same(p.getUniqueID(), owner)) Codex.event(p, event);
    }

    // ------------------------------------------------------------------------------------------------ ember

    @Override
    public double receivePacket(double amount) {
        return addEmber(amount, false);
    }

    @Override
    public boolean wantsPacket() {
        return ember.getEmber() < ember.getEmberCapacity();
    }

    @Override
    protected void onEmberChanged() {
        if (active == null) return;
        wake();
    }

    // ------------------------------------------------------------------------------------------------ starlight

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return starlight;
    }

    // ------------------------------------------------------------------------------------------------ fluids

    private boolean linking() {
        return "confluence.confluence_link".equals(active);
    }

    @Override
    public int fill(ForgeDirection from, FluidStack res, boolean doFill) {
        if (res == null) return 0;
        if (res.getFluid() == Quintessence.fluid) {
            int n = quint.fill(res, doFill);
            if (n > 0 && doFill) {
                syncSoon();
                if (active != null) wake();
            }
            return n;
        }
        if (linking()) return linkIn.fill(res, doFill);
        return 0;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack res, boolean doDrain) {
        if (res == null) return null;
        if (res.getFluid() == Quintessence.fluid) return drain(from, res.amount, doDrain);
        if (linkOut.getFluid() != null && linkOut.getFluid()
            .isFluidEqual(res)) return linkOut.drain(res.amount, doDrain);
        return null;
    }

    @Override
    public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
        if (linkOut.getFluidAmount() > 0) return linkOut.drain(max, doDrain);
        FluidStack d = quint.drain(max, doDrain);
        if (d != null && doDrain) syncSoon();
        return d;
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return fluid == Quintessence.fluid || linking();
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return fluid == Quintessence.fluid || linkOut.getFluid() != null && linkOut.getFluid()
            .getFluid() == fluid;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new FluidTankInfo[] { quint.getInfo(), linkOut.getInfo() };
    }

    // ------------------------------------------------------------------------------------------------ slots

    private static final int[] ALL = new int[OUT + LINK];

    static {
        for (int i = 0; i < ALL.length; i++) ALL[i] = i;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return ALL;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return slot >= OUT && linking();
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return slot < OUT;
    }

    @Override
    public int getSizeInventory() {
        return OUT + LINK;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return slots[i];
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        if (slots[i] == null) return null;
        ItemStack out = slots[i].splitStack(Math.min(n, slots[i].stackSize));
        if (slots[i].stackSize <= 0) slots[i] = null;
        markDirty();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        slots[i] = s;
        markDirty();
        if (i >= OUT && linking()) wake();
    }

    @Override
    public String getInventoryName() {
        return "valiermagic.confluence_stone";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer p) {
        return mayUse(p);
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int i, ItemStack s) {
        return i >= OUT && linking();
    }

    // ------------------------------------------------------------------------------------------------ NBT

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setString("OwnerName", ownerName);
        if (centre != null) tag.setTag("Centre", centre.writeToNBT(new NBTTagCompound()));
        if (heart != null) tag.setTag("Heart", heart.writeToNBT(new NBTTagCompound()));
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < slots.length; i++) if (slots[i] != null) {
            NBTTagCompound t = slots[i].writeToNBT(new NBTTagCompound());
            t.setByte("Slot", (byte) i);
            l.appendTag(t);
        }
        tag.setTag("Slots", l);
        starlight.writeToNBT(tag, "Starlight");
        tag.setTag("Quint", quint.writeToNBT(new NBTTagCompound()));
        tag.setTag("LinkIn", linkIn.writeToNBT(new NBTTagCompound()));
        tag.setTag("LinkOut", linkOut.writeToNBT(new NBTTagCompound()));
        tag.setInteger("Ring", ring);
        tag.setInteger("Stars", stars);
        tag.setInteger("OpenStars", openStars);
        tag.setBoolean("Powered", powered);
        if (active != null) {
            tag.setString("Active", active);
            // relative to the scheduler's clock, which restarts with the server
            long now = MagicScheduler.INSTANCE.now();
            tag.setLong("Elapsed", Math.max(0, now - started));
            tag.setLong("NextIn", Math.max(0, nextStep - now));
            tag.setLong("PaidAgo", Math.max(0, now - lastPaid));
            tag.setBoolean("ByRedstone", startedByRedstone);
            tag.setTag("RiteData", riteData);
            NBTTagList wf = new NBTTagList();
            for (ItemStack s : workingFoci) wf.appendTag(s.writeToNBT(new NBTTagCompound()));
            tag.setTag("WorkingFoci", wf);
        }
        if (lastBlocked != null) tag.setString("Blocked", lastBlocked);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        ownerName = tag.getString("OwnerName");
        centre = tag.hasKey("Centre") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Centre")) : null;
        heart = tag.hasKey("Heart") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Heart")) : null;
        java.util.Arrays.fill(slots, null);
        NBTTagList l = tag.getTagList("Slots", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound t = l.getCompoundTagAt(i);
            int s = t.getByte("Slot") & 255;
            if (s < slots.length) slots[s] = ItemStack.loadItemStackFromNBT(t);
        }
        ring = tag.getInteger("Ring");
        stars = tag.getInteger("Stars");
        openStars = tag.getInteger("OpenStars");
        resize();
        // TileBase loaded Ember against the fresh LV buffer. Restore the saved amount at the actual tier.
        ember.readFromNBT(tag, "Ember");
        starlight.readFromNBT(tag, "Starlight");
        quint.readFromNBT(tag.getCompoundTag("Quint"));
        if (!tag.hasKey("Quint")) quint.setFluid(null);
        linkIn.readFromNBT(tag.getCompoundTag("LinkIn"));
        linkOut.readFromNBT(tag.getCompoundTag("LinkOut"));
        powered = tag.getBoolean("Powered");
        active = tag.hasKey("Active") ? tag.getString("Active") : null;
        loadElapsed = active == null ? -1 : tag.getLong("Elapsed");
        loadNextIn = tag.getLong("NextIn");
        loadPaidAgo = tag.getLong("PaidAgo");
        elapsed = loadElapsed;
        startedByRedstone = tag.getBoolean("ByRedstone");
        riteData = tag.hasKey("RiteData") ? tag.getCompoundTag("RiteData") : new NBTTagCompound();
        workingFoci.clear();
        NBTTagList wf = tag.getTagList("WorkingFoci", 10);
        for (int i = 0; i < wf.tagCount(); i++) workingFoci.add(ItemStack.loadItemStackFromNBT(wf.getCompoundTagAt(i)));
        lastBlocked = tag.hasKey("Blocked") ? tag.getString("Blocked") : null;
        if (worldObj != null && !worldObj.isRemote) rebase();
    }

    private long loadElapsed = -1, loadNextIn, loadPaidAgo;
    /** Client: ticks the active rite had run at the last sync. */
    public long elapsed;

    /** Sets the rite's times from the saved relative ones, on the scheduler's clock. */
    private void rebase() {
        if (loadElapsed < 0) return;
        long now = MagicScheduler.INSTANCE.now();
        started = now - loadElapsed;
        nextStep = now + loadNextIn;
        lastPaid = now - loadPaidAgo;
        loadElapsed = -1;
    }

    // ------------------------------------------------------------------------------------------------ WAILA

    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setInteger("Ring", ring);
        t.setInteger("Tier", heartTier());
        t.setDouble("S", starlight.getStarlight());
        t.setDouble("SC", starlight.getMaxStarlight());
        t.setInteger("Stars", openStars);
        t.setInteger("Coven", coven());
        t.setString("Owner", ownerName);
        if (active != null) {
            t.setString("Rite", active);
            IRite r = ConfluenceRites.get(active);
            if (r != null && r.kind() == RiteKind.WORKING && r.ticks() > 0)
                t.setDouble("Progress", (MagicScheduler.INSTANCE.now() - started) / (double) r.ticks());
            if (r != null) {
                List<String> lines = new ArrayList<>();
                r.describe(this, lines);
                NBTTagList l = new NBTTagList();
                for (String line : lines) l.appendTag(new net.minecraft.nbt.NBTTagString(line));
                t.setTag("Lines", l);
            }
        } else if (lastBlocked != null) t.setString("Blocked", lastBlocked);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        int r = t.getInteger("Ring"), tier = t.getInteger("Tier");
        tip.add(
            tr(
                "ring",
                r == 0 ? tr("ring.none")
                    : net.minecraft.util.StatCollector.translateToLocal("valiermagic.confluence.ring." + r)));
        tip.add(
            tr(
                "heart",
                tier == 0 ? tr("heart.none")
                    : com.valier.magic.confluence.item.ItemHeartstone.AGES[tier - 1].toUpperCase()));
        if (t.hasKey("Rite")) {
            String id = t.getString("Rite");
            String key = riteNameKey(id);
            tip.add(tr("rite", net.minecraft.util.StatCollector.translateToLocal(key)));
            if (t.hasKey("Progress")) tip.add(tr("progress", pct(t.getDouble("Progress"))));
            NBTTagList l = t.getTagList("Lines", 8);
            for (int i = 0; i < l.tagCount(); i++) {
                String[] parts = l.getStringTagAt(i)
                    .split("\\|");
                Object[] args = new Object[parts.length - 1];
                System.arraycopy(parts, 1, args, 0, args.length);
                tip.add(net.minecraft.util.StatCollector.translateToLocalFormatted(parts[0], args));
            }
        } else if (t.hasKey("Blocked"))
            tip.add(tr("blocked", net.minecraft.util.StatCollector.translateToLocal(t.getString("Blocked"))));
        tip.add(tr("starlight", fmt(t.getDouble("S")), fmt(t.getDouble("SC"))));
        if (sneaking) {
            tip.add(tr("stars", t.getInteger("Stars")));
            if (t.getInteger("Coven") > 0) tip.add(tr("coven", t.getInteger("Coven")));
            tip.add(tr("owner", t.getString("Owner")));
        }
        super.wailaLines(t, tip, sneaking);
    }

    /**
     * The lang key of a rite's name: Embers' {@code confluence.<x>}, else the school's {@code valiermagic.rite.<id>}.
     */
    public static String riteNameKey(String id) {
        return id.startsWith("confluence.") ? "valiermagic.confluence.rite." + id.substring(11) + ".name"
            : "valiermagic.rite." + id;
    }

    static String tr(String key, Object... args) {
        return net.minecraft.util.StatCollector.translateToLocalFormatted("valiermagic.confluence.waila." + key, args);
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord - 10, yCoord, zCoord - 10, xCoord + 11, yCoord + 3, zCoord + 11);
    }

    /** For the player who placed it. */
    public void placedBy(EntityPlayer p) {
        owner = p.getUniqueID();
        ownerName = p.getCommandSenderName();
        if (p instanceof EntityPlayerMP) syncSoon();
    }

    @Override
    protected void clientState() {
        com.valier.magic.confluence.ArtHooks.formed.accept(this);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 128 * 128; // a finished model is all there is of it
    }

}
