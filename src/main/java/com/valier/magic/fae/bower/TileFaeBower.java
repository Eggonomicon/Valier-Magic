package com.valier.magic.fae.bower;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.fae.FaeConfig;
import com.valier.magic.fae.FaeContent;
import com.valier.magic.fae.api.FaeApi;
import com.valier.magic.fae.genetics.FaeBreeding;
import com.valier.magic.fae.genetics.FaeGenome;
import com.valier.magic.fae.genetics.FaeMutations;
import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.genetics.Fancy;
import com.valier.magic.fae.genetics.Haunt;
import com.valier.magic.fae.genetics.Hours;
import com.valier.magic.fae.genetics.Trait;
import com.valier.magic.fae.item.ItemFae;

/**
 * The Fairy Bower (Hearth age, one block, a menu): an Heir and a Sprite put in are crowned a Sovereign, which lives its
 * lifespan in cycles, gives its species' Fairy Dust each cycle it works
 * and spreads its boon; at its end it leaves an Heir and its brood of Sprites, mixing both parents' genes, with a
 * chance
 * of a mutation under the conditions at the Bower then.
 * <p>
 * <b>Never ticks</b> ({@code canUpdate} false): the world's {@link FaeClock} calls {@link #onClock} once a cycle. Its
 * biome's haunts are worked out once; the fancies met round it are looked for when it is placed, when a block near it
 * changes ({@link BowerIndex}), and every {@code fae.fancyRecheckCycles} as a safety net (growth fires no event). When
 * its chunk loads it catches up on the cycles it missed, limited by the Sovereign's life and its output space. A
 * Sovereign waits (and doesn't age) outside its haunt, without its fancy, outside its hours, in rain it doesn't like
 * and
 * with no room for its dust. Nothing on the server stands for the fae: the client draws sparkles near a working Bower
 * from one small update sent when that changes.
 */
public class TileFaeBower extends TileEntity
    implements ISidedInventory, FaeClock.Clocked, com.valier.magic.fae.mirror.MirrorHost {

    /** Slots: the Heir or Sovereign, the Sprite, nine outputs, and the Arcane Bower's shard (unused in the others). */
    public static final int QUEEN = 0, MATE = 1, OUT = 2, OUTS = 9, OUT_END = OUT + OUTS, FUEL = OUT_END,
        SIZE = FUEL + 1;
    /** What stops a Bower, a bit each; {@link #RESTLESS} is a warning only. */
    public static final int EMPTY = 1, HAUNT = 2, FANCY = 4, HOURS = 8, WEATHER = 16, SPACE = 32, RESTLESS = 64,
        NOFUEL = 128;
    public static final int STOPS = EMPTY | HAUNT | FANCY | HOURS | WEATHER | SPACE | NOFUEL;
    public static final String[] STATUS_KEYS = { "empty", "haunt", "fancy", "hours", "weather", "space", "restless",
        "fuel" };
    /** The kinds: the plain Bower, the Arcane (shards or essentia) and the Electric (EU). */
    public static final int PLAIN = 0, ARCANE = 1, ELECTRIC = 2;
    public static final String[] KINDS = { "fairy_bower", "fairy_bower_arcane", "fairy_bower_electric" };
    /** The target the player picked on the menu: a species key, {@code keep}, or empty for the first choice. */
    public String target = "";

    final ItemStack[] inv = new ItemStack[SIZE];
    /** World time of the last cycle (whether it worked or waited); 0 before the first crowning. */
    public long lastCycle;
    long clockDue;
    /** The biome's haunts (worked out once), and the fancies met round it (-1: look on the next cycle). */
    public int hauntMask = -1, fancyMask = -1;
    int sinceLook;
    public int status = EMPTY;
    /** For the self-tests, WAILA and the Lens: cycles worked, dust made, broods left. */
    public int cyclesWorked, dustMade, broods;
    /** The last brood's mutation (a species index), -1 for none. */
    public int lastMutation = -1;
    /** The Sovereign in slot 0, read from its stack (null: none). */
    FaeGenome sovereign, mate;
    int life;
    boolean parsed;
    /** Client: the working Sovereign's species, or -1 (sparkles). */
    public int clientSpecies = -1;
    private final Random rand = new Random();

    Random rand() {
        return rand;
    }

    /** {@link #PLAIN}, {@link #ARCANE} or {@link #ELECTRIC}. */
    public int kind() {
        return PLAIN;
    }

    /** Powered Bowers ignore the fae's needs and use a block under them for mutations ({@code Catalyst}). */
    public boolean powered() {
        return kind() != PLAIN;
    }

    /** Powered Bowers: whether there is fuel for one cycle; with {@code take}, uses it. The plain Bower needs none. */
    public boolean fuel(boolean take) {
        return true;
    }

    // ---- the target (1.9 deterministic breeding)
    /** The species pair the next brood comes from: the Heir's or Sovereign's and its mate's (null: none yet). */
    public FaeSpecies[] pair() {
        ItemStack q = inv[QUEEN];
        if (ItemFae.is(q, ItemFae.SOVEREIGN)) {
            FaeGenome g = ItemFae.genome(q), m = ItemFae.mate(q);
            if (g == null) return null;
            return new FaeSpecies[] { g.species(), (m == null ? g : m).species() };
        }
        if (ItemFae.is(q, ItemFae.HEIR)) {
            FaeGenome g = ItemFae.genome(q);
            FaeGenome m = ItemFae.is(inv[MATE], ItemFae.SPRITE) ? ItemFae.genome(inv[MATE]) : null;
            if (g == null) return null;
            return new FaeSpecies[] { g.species(), m == null ? null : m.species() };
        }
        return null;
    }

    /** The target button's choices for the fae in the Bower now (empty: no fae, or a mirrored one). */
    public java.util.List<FaeBreeding.Target> targets() {
        FaeSpecies[] p = pair();
        return p == null ? java.util.Collections.emptyList() : FaeBreeding.targets(p[0], p[1]);
    }

    /** Steps the target on (+1) or back (-1) through the choices; works for native and mirrored fae. */
    public void stepTarget(int dir) {
        if (com.valier.magic.fae.mirror.Mirror.available()
            && com.valier.magic.fae.mirror.MirrorFairies.isMirror(inv[QUEEN])) {
            target = MirrorRun.stepTarget(this, dir);
        } else {
            java.util.List<FaeBreeding.Target> ts = targets();
            if (ts.isEmpty()) return;
            int i = Math.floorMod(FaeBreeding.index(ts, target) + dir, ts.size());
            target = ts.get(i)
                .key();
        }
        saveDirty();
    }

    /** The menu's target index (both kinds of fae). */
    public int targetIndex() {
        if (com.valier.magic.fae.mirror.Mirror.available()
            && com.valier.magic.fae.mirror.MirrorFairies.isMirror(inv[QUEEN])) return MirrorRun.targetIndex(this);
        return FaeBreeding.index(targets(), target);
    }

    /** The menu's target choices as icons (a dust or a fairy of each species; the last is "keep"). */
    public List<ItemStack> targetIcons() {
        if (com.valier.magic.fae.mirror.Mirror.available()
            && com.valier.magic.fae.mirror.MirrorFairies.isMirror(inv[QUEEN])) return MirrorRun.targetIcons(this);
        List<ItemStack> out = new ArrayList<>();
        for (FaeBreeding.Target t : targets()) out.add(new ItemStack(FaeContent.dust, 1, t.species.index));
        return out;
    }

    /** The menu's tooltip for choice {@code i}: what it breeds and what it needs. */
    public List<String> targetLines(int i) {
        if (com.valier.magic.fae.mirror.Mirror.available()
            && com.valier.magic.fae.mirror.MirrorFairies.isMirror(inv[QUEEN])) return MirrorRun.targetLines(this, i);
        List<String> out = new ArrayList<>();
        List<FaeBreeding.Target> ts = targets();
        if (ts.isEmpty()) return out;
        FaeBreeding.Target t = ts.get(Math.floorMod(i, ts.size()));
        out.add(
            net.minecraft.util.StatCollector.translateToLocalFormatted(
                t.mutation == null ? "valiermagic.fairy.target.keep" : "valiermagic.fairy.target.breed",
                t.species.localName()));
        if (t.mutation != null) {
            com.valier.magic.fae.genetics.Catalyst c = powered()
                ? com.valier.magic.fae.genetics.Catalyst.forCondition(t.mutation.condition)
                : null;
            out.add(
                c != null
                    ? net.minecraft.util.StatCollector
                        .translateToLocalFormatted("valiermagic.fairy.target.under", c.displayName())
                    : net.minecraft.util.StatCollector
                        .translateToLocalFormatted("valiermagic.fairy.target.needs", t.mutation.condition.describe()));
        }
        return out;
    }

    /** Whether the target mutation would happen if the young were left now (the menu asks every two seconds). */
    public boolean targetMet() {
        if (worldObj == null) return false;
        if (com.valier.magic.fae.mirror.Mirror.available()
            && com.valier.magic.fae.mirror.MirrorFairies.isMirror(inv[QUEEN])) return MirrorRun.targetMet(this);
        if (hauntMask < 0) hauntMask = Haunt.mask(worldObj.getBiomeGenForCoords(xCoord, zCoord));
        return FaeBreeding.met(
            FaeBreeding.pick(targets(), target),
            FaeBreeding.place(worldObj, xCoord, yCoord, zCoord, hauntMask),
            powered());
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    // ---- life on the clock
    @Override
    public long clockDue() {
        return clockDue;
    }

    @Override
    public void setClockDue(long due) {
        clockDue = due;
    }

    @Override
    public void validate() {
        super.validate();
        if (worldObj != null && !worldObj.isRemote) BowerIndex.add(this);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        BowerIndex.remove(this);
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        BowerIndex.remove(this);
    }

    /** Placed: the first look (haunt, fancy) and crowning happen at once. */
    public void placed() {
        hauntMask = -1;
        fancyMask = -1;
        wake();
    }

    /** A block near it changed: look for the fancy again on the next cycle. */
    public void lookAgain() {
        fancyMask = -1;
    }

    /** Something changed in its inventory (a player, a pipe): crown or re-plan soon, keeping the cycle's pace. */
    public void wake() {
        if (worldObj == null || worldObj.isRemote) return;
        parsed = false;
        long now = worldObj.getTotalWorldTime();
        if (clockDue == 0 || clockDue > now + 1) FaeClock.book(this, now + 1);
    }

    @Override
    public long onChunkLoad(long now) {
        BowerIndex.add(this);
        fancyMask = -1; // neighbours may have changed while it was away (looked for when it works next)
        return now + 1;
    }

    void parse() {
        if (parsed) return;
        parsed = true;
        ItemStack q = inv[QUEEN];
        if (ItemFae.is(q, ItemFae.SOVEREIGN)) {
            sovereign = ItemFae.genome(q);
            mate = ItemFae.mate(q);
            if (mate == null) mate = sovereign;
            life = ItemFae.life(q);
        } else {
            sovereign = mate = null;
            life = 0;
        }
    }

    /** An Heir and a Sprite in their slots become a Sovereign (the Sprite is used). */
    boolean crown(long now) {
        ItemStack h = inv[QUEEN], s = inv[MATE];
        if (!ItemFae.is(h, ItemFae.HEIR) || !ItemFae.is(s, ItemFae.SPRITE)) return false;
        FaeGenome g = ItemFae.genome(h), m = ItemFae.genome(s);
        inv[QUEEN] = ItemFae.sovereign(g, m, ItemFae.isRead(h));
        if (--s.stackSize <= 0) inv[MATE] = null;
        parsed = false;
        parse();
        lastCycle = now;
        saveDirty();
        return true;
    }

    /** Returned by {@link #mirrorOnClock} when no mirror takes the moment (the ordinary fairy logic runs). */
    protected static final long NOT_MIRRORED = Long.MIN_VALUE;

    /**
     * MIRROR HOOK (the {@code fae.mirror} package overrides this): called first by {@link #onClock}. Return
     * {@link #NOT_MIRRORED} to let the ordinary logic run, or the next world time to be called (0 to sleep) to take the
     * whole moment over.
     */
    protected long mirrorOnClock(long now) {
        if (!com.valier.magic.fae.mirror.Mirror.available()) return NOT_MIRRORED;
        ItemStack q = inv[QUEEN];
        if (!com.valier.magic.fae.mirror.MirrorFairies.isMirror(q)) return NOT_MIRRORED;
        return MirrorRun.onClock(this, now);
    }

    /**
     * MIRROR HOOK: called first by {@link #cycle}. Return true when a mirror has run this cycle itself (the ordinary
     * cycle is then skipped).
     */
    protected boolean mirrorCycle(long now) {
        return false;
    }

    /**
     * MIRROR HOOK: whether {@code s} may go in {@code slot} (QUEEN, MATE; the output slots take nothing). Return null
     * to leave the ordinary check ({@link #isItemValidForSlot}, {@link #canInsertItem}) to the fairies.
     */
    protected Boolean mirrorIsItemValid(int slot, ItemStack s) {
        if (s == null || !com.valier.magic.fae.mirror.Mirror.available()
            || !com.valier.magic.fae.mirror.MirrorFairies.isMirror(s)) return null;
        int caste = s.getItemDamage();
        if (slot == QUEEN) return caste != com.valier.magic.fae.mirror.MirrorFairies.SPRITE;
        if (slot == MATE) return caste == com.valier.magic.fae.mirror.MirrorFairies.SPRITE;
        return false;
    }

    // ---- the mirror's view of the Bower (fae.mirror.MirrorHost)
    /** The placer (breeding records and research-gated bee mutations); null for Bowers placed by machines. */
    public com.mojang.authlib.GameProfile owner;
    private com.valier.magic.fae.mirror.MirrorState mirror;
    /** Whether a mirrored Sovereign worked on its last cycle (the client's flying fairies). */
    boolean mirrorWorking;

    public void setOwner(com.mojang.authlib.GameProfile p) {
        owner = p;
    }

    @Override
    public World mirrorWorld() {
        return worldObj;
    }

    @Override
    public int mirrorX() {
        return xCoord;
    }

    @Override
    public int mirrorY() {
        return yCoord;
    }

    @Override
    public int mirrorZ() {
        return zCoord;
    }

    @Override
    public ItemStack mirrorQueen() {
        return inv[QUEEN];
    }

    @Override
    public void setMirrorQueen(ItemStack s) {
        inv[QUEEN] = s;
        parsed = false;
    }

    @Override
    public ItemStack mirrorMate() {
        return inv[MATE];
    }

    @Override
    public void setMirrorMate(ItemStack s) {
        inv[MATE] = s;
    }

    @Override
    public boolean mirrorAddOutput(ItemStack s, boolean all) {
        if (s == null || s.stackSize <= 0) return true;
        if (all) {
            int room = 0, lim = Math.min(s.getMaxStackSize(), getInventoryStackLimit());
            for (int i = OUT; i < OUT_END; i++) {
                ItemStack o = inv[i];
                if (o == null) room += lim;
                else if (o.isItemEqual(s) && ItemStack.areItemStackTagsEqual(o, s)) room += lim - o.stackSize;
            }
            if (room < s.stackSize) return false;
        }
        int lim = Math.min(s.getMaxStackSize(), getInventoryStackLimit());
        for (int i = OUT; i < OUT_END && s.stackSize > 0; i++) {
            ItemStack o = inv[i];
            if (o != null && o.isItemEqual(s) && ItemStack.areItemStackTagsEqual(o, s) && o.stackSize < lim) {
                int n = Math.min(lim - o.stackSize, s.stackSize);
                o.stackSize += n;
                s.stackSize -= n;
            }
        }
        for (int i = OUT; i < OUT_END && s.stackSize > 0; i++) {
            if (inv[i] != null) continue;
            ItemStack put = s.copy();
            put.stackSize = Math.min(lim, s.stackSize);
            inv[i] = put;
            s.stackSize -= put.stackSize;
        }
        return s.stackSize <= 0;
    }

    @Override
    public boolean mirrorHasSpace() {
        for (int i = OUT; i < OUT_END; i++) if (inv[i] == null) return true;
        return false;
    }

    @Override
    public boolean mirrorPowered() {
        return powered();
    }

    @Override
    public boolean mirrorFuel(boolean take) {
        return fuel(take);
    }

    @Override
    public String mirrorTarget() {
        return target;
    }

    @Override
    public com.mojang.authlib.GameProfile mirrorOwner() {
        return owner;
    }

    @Override
    public com.valier.magic.fae.mirror.MirrorState mirrorState() {
        if (mirror == null) mirror = new com.valier.magic.fae.mirror.MirrorState();
        return mirror;
    }

    @Override
    public void mirrorChanged() {
        if (worldObj == null || worldObj.isRemote) return;
        worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
    }

    @Override
    public long onClock(long now) {
        if (worldObj == null) return 0;
        long mirrored = mirrorOnClock(now);
        if (mirrored != NOT_MIRRORED) return mirrored;
        parse();
        if (sovereign == null) {
            if (!crown(now)) {
                setStatus(EMPTY);
                return 0; // sleeps until its inventory changes
            }
        }
        if (hauntMask < 0) hauntMask = Haunt.mask(worldObj.getBiomeGenForCoords(xCoord, zCoord));
        int cycle = Math.max(1, FaeConfig.cycleTicks);
        if (lastCycle <= 0 || lastCycle > now) lastCycle = now;
        long due = lastCycle + cycle;
        if (now < due) {
            if (fancyMask < 0) look();
            setStatus(check(now, false));
            return due;
        }
        long missed = (now - lastCycle) / cycle;
        lastCycle += missed * cycle;
        if (missed >= 2) catchUp((int) Math.min(Integer.MAX_VALUE, missed - 1));
        cycle(now);
        return sovereign == null ? 0 : lastCycle + cycle;
    }

    /** What stops the Sovereign now (bits); 0 when it can work. */
    int check(long now, boolean lookIfDue) {
        if (sovereign == null) return EMPTY;
        int st = 0;
        if (powered()) {
            if (life > 0 && freeOutputs() == 0 && !canMergeDust()) st |= SPACE;
            if (!fuel(false)) st |= NOFUEL;
            if (restless()) st |= RESTLESS;
            return st;
        }
        if (!Haunt.thrives(sovereign.haunt(), hauntMask)) st |= HAUNT;
        if (lookIfDue
            && (fancyMask < 0 || ++sinceLook >= (Fancy.met(sovereign.fancy(), fancyMask) ? FaeConfig.fancyRecheckCycles
                : FaeConfig.fancyRecheckWaiting)))
            look();
        if (fancyMask >= 0 && !Fancy.met(sovereign.fancy(), fancyMask)) st |= FANCY;
        if (!Hours.within(sovereign.hours(), worldObj.getWorldTime())) st |= HOURS;
        if (sovereign.weather() == Trait.FAIR && raining()) st |= WEATHER;
        if (life > 0 && freeOutputs() == 0 && !canMergeDust()) st |= SPACE;
        if (restless()) st |= RESTLESS;
        return st;
    }

    boolean raining() {
        return worldObj.canLightningStrikeAt(xCoord, yCoord + 1, zCoord);
    }

    boolean restless() {
        int stage = FaeConfig.restlessStage;
        return stage > 0 && FaeApi.backlashStage(worldObj, xCoord >> 4, zCoord >> 4) >= stage;
    }

    /** One cycle: the Sovereign works if nothing stops it; at its end it leaves its young. */
    void cycle(long now) {
        if (mirrorCycle(now)) return;
        if (life <= 0) {
            leaveYoung();
            return;
        }
        int st = check(now, true);
        setStatus(st);
        if ((st & STOPS) != 0) return;
        if (!fuel(true)) {
            setStatus(st | NOFUEL);
            return;
        }
        life -= (st & RESTLESS) != 0 ? 2 : 1;
        makeDust(raining());
        cyclesWorked++;
        Boons.apply(this, sovereign.boon(), sovereign.reach());
        ItemFae.setLife(inv[QUEEN], Math.max(0, life));
        if (life <= 0) leaveYoung();
        saveDirty();
    }

    /**
     * The cycles missed while its chunk was away: as many as its hours cover, at most its life, the config's cap and
     * what its output holds; no boons (nothing near was loaded to take them).
     */
    void catchUp(int missed) {
        if (sovereign == null || life <= 0) return;
        boolean powered = powered();
        if (!powered && !Haunt.thrives(sovereign.haunt(), hauntMask)) return;
        if (!powered && fancyMask >= 0 && !Fancy.met(sovereign.fancy(), fancyMask)) return;
        double share = powered ? 1.0 : Trait.HOURS_SHARE[sovereign.hours()];
        double expect = missed * share;
        int n = (int) expect + (rand.nextDouble() < expect - (int) expect ? 1 : 0);
        n = Math.min(n, FaeConfig.catchUpMaxCycles);
        int step = restless() ? 2 : 1;
        int done = 0;
        while (done < n && life > 0) {
            if (freeOutputs() == 0 && !canMergeDust()) break;
            if (!fuel(true)) break;
            makeDust(false);
            life -= step;
            done++;
        }
        cyclesWorked += done;
        caughtUp += done;
        ItemFae.setLife(inv[QUEEN], Math.max(0, life));
        if (life <= 0) leaveYoung();
        saveDirty();
    }

    /** For the self-tests: cycles caught up on chunk loads. */
    public int caughtUp;

    void makeDust(boolean rain) {
        FaeSpecies s = sovereign.species();
        double c = s.dustChance * sovereign.glamour() * FaeConfig.dustFactor;
        if (rain && sovereign.weather() == Trait.STORMBORN) c *= 1.5;
        int n = (int) c + (rand.nextDouble() < c - (int) c ? 1 : 0);
        if (n <= 0) return;
        ItemStack d = new ItemStack(FaeContent.dust, n, s.index);
        int before = n;
        put(d);
        dustMade += before - (d.stackSize);
    }

    /** At its end: an Heir and its brood of Sprites, if the output has room for them all; else it waits. */
    boolean leaveYoung() {
        if (sovereign == null) return false;
        int brood = sovereign.brood();
        if (freeOutputs() < brood + 1) {
            setStatus(SPACE);
            return false;
        }
        // 1.9: no dice. The target's mutation happens if its condition (or, powered, its block under) holds now;
        // every young fae has the same genome (FaeBreeding).
        FaeMutations.Place place = FaeBreeding.place(worldObj, xCoord, yCoord, zCoord, hauntMask);
        lastMutation = -1;
        FaeBreeding.Target t = FaeBreeding
            .pick(FaeBreeding.targets(sovereign.species(), mate == null ? null : mate.species()), target);
        FaeSpecies sp = sovereign.species();
        if (t != null && t.mutation != null && FaeBreeding.met(t, place, powered())) {
            sp = t.species;
            lastMutation = sp.index;
        }
        FaeGenome child = FaeBreeding.young(sovereign, mate, sp);
        List<ItemStack> young = new ArrayList<>();
        for (int i = 0; i <= brood; i++) young.add(ItemFae.make(i == 0 ? ItemFae.HEIR : ItemFae.SPRITE, child, false));
        for (ItemStack y : young) put(y);
        inv[QUEEN] = null;
        parsed = false;
        parse();
        broods++;
        setStatus(EMPTY);
        saveDirty();
        return true;
    }

    /** Looks for the fancies met round the Bower (loaded blocks only: it never loads a chunk). */
    void look() {
        int r = FaeConfig.fancyRadius, m = 0;
        World w = worldObj;
        for (int x = xCoord - r; x <= xCoord + r; x++) for (int z = zCoord - r; z <= zCoord + r; z++) {
            if (!w.blockExists(x, yCoord, z)) continue;
            for (int y = Math.max(0, yCoord - 2); y <= Math.min(255, yCoord + 3); y++) {
                Block b = w.getBlock(x, y, z);
                if (b.getMaterial() == net.minecraft.block.material.Material.air) continue;
                m |= Fancy.meets(b, w.getBlockMetadata(x, y, z));
            }
        }
        fancyMask = m;
        sinceLook = 0;
        looks++;
    }

    /** For the self-tests: looks for the fancy. */
    public int looks;

    void setStatus(int st) {
        int old = status;
        status = st;
        boolean wasWorking = (old & STOPS) == 0, working = (st & STOPS) == 0;
        if (wasWorking != working && worldObj != null && !worldObj.isRemote)
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord); // the sparkles on nearby clients
    }

    public boolean working() {
        return (status & STOPS) == 0;
    }

    public FaeGenome sovereign() {
        parse();
        return sovereign;
    }

    public FaeGenome mate() {
        parse();
        return mate;
    }

    public int life() {
        parse();
        return life;
    }

    /** Ticks until the next cycle (the menu's progress). */
    public int ticksToCycle() {
        if (worldObj == null || sovereign() == null) return 0;
        return (int) Math.max(0, lastCycle + FaeConfig.cycleTicks - worldObj.getTotalWorldTime());
    }

    // ---- output
    int freeOutputs() {
        int n = 0;
        for (int i = OUT; i < OUT_END; i++) if (inv[i] == null) n++;
        return n;
    }

    boolean canMergeDust() {
        if (sovereign == null) return false;
        int idx = sovereign.species().index;
        for (int i = OUT; i < OUT_END; i++) {
            ItemStack s = inv[i];
            if (s != null && s.getItem() == FaeContent.dust
                && s.getItemDamage() == idx
                && s.stackSize < s.getMaxStackSize()) return true;
        }
        return false;
    }

    /** Puts a stack into the output (merging first); what doesn't fit stays in {@code st}. */
    void put(ItemStack st) {
        for (int i = OUT; i < OUT_END && st.stackSize > 0; i++) {
            ItemStack s = inv[i];
            if (s == null || !s.isItemEqual(st) || !ItemStack.areItemStackTagsEqual(s, st)) continue;
            int room = Math.min(s.getMaxStackSize(), getInventoryStackLimit()) - s.stackSize;
            int n = Math.min(room, st.stackSize);
            if (n <= 0) continue;
            s.stackSize += n;
            st.stackSize -= n;
        }
        for (int i = OUT; i < OUT_END && st.stackSize > 0; i++) {
            if (inv[i] != null) continue;
            inv[i] = st.copy();
            st.stackSize = 0;
        }
    }

    /** Marks the chunk to save without waking the clock (our own changes). */
    void saveDirty() {
        if (worldObj != null) worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
    }

    // ---- inventory
    @Override
    public int getSizeInventory() {
        return SIZE;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return i >= 0 && i < SIZE ? inv[i] : null;
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        ItemStack s = inv[i];
        if (s == null) return null;
        ItemStack out;
        if (s.stackSize <= n) {
            out = s;
            inv[i] = null;
        } else out = s.splitStack(n);
        markDirty();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        inv[i] = s;
        if (s != null && s.stackSize > getInventoryStackLimit()) s.stackSize = getInventoryStackLimit();
        markDirty();
    }

    @Override
    public void markDirty() {
        super.markDirty();
        wake();
    }

    @Override
    public String getInventoryName() {
        return "tile.valiermagic.fairy_bower.name";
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
        return worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && p.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) <= 64;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int i, ItemStack s) {
        Boolean mirrored = mirrorIsItemValid(i, s);
        if (mirrored != null) return mirrored;
        if (i == QUEEN) return ItemFae.is(s, ItemFae.HEIR) || ItemFae.is(s, ItemFae.SOVEREIGN);
        if (i == MATE) return ItemFae.is(s, ItemFae.SPRITE);
        if (i == FUEL) return fuelItem(s);
        return false;
    }

    /** Whether {@code s} goes in the fuel slot (the Arcane Bower's shards). */
    public boolean fuelItem(ItemStack s) {
        return false;
    }

    static final int[] ALL_SLOTS = { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11 };

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return ALL_SLOTS;
    }

    @Override
    public boolean canInsertItem(int i, ItemStack s, int side) {
        if (i == FUEL) return fuelItem(s);
        Boolean mirrored = mirrorIsItemValid(i, s);
        if (mirrored != null) return mirrored && (i == QUEEN ? inv[QUEEN] == null : i == MATE);
        if (i == QUEEN) return inv[QUEEN] == null && ItemFae.is(s, ItemFae.HEIR);
        return i == MATE && isItemValidForSlot(i, s);
    }

    @Override
    public boolean canExtractItem(int i, ItemStack s, int side) {
        return i >= OUT && i < OUT_END;
    }

    // ---- saving and the client's sparkles
    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        NBTTagList items = new NBTTagList();
        for (int i = 0; i < SIZE; i++) {
            if (inv[i] == null) continue;
            NBTTagCompound it = new NBTTagCompound();
            it.setByte("Slot", (byte) i);
            inv[i].writeToNBT(it);
            items.appendTag(it);
        }
        t.setTag("Items", items);
        t.setLong("LastCycle", lastCycle);
        t.setInteger("Haunts", hauntMask);
        t.setInteger("Fancies", fancyMask);
        t.setInteger("Status", status);
        t.setInteger("Worked", cyclesWorked);
        t.setInteger("Dust", dustMade);
        t.setInteger("Broods", broods);
        if (target != null && !target.isEmpty()) t.setString("Target", target);
        if (owner != null && owner.getId() != null) {
            t.setString(
                "OwnerId",
                owner.getId()
                    .toString());
            t.setString("OwnerName", owner.getName() == null ? "" : owner.getName());
        }
        if (mirror != null) mirror.write(t);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        java.util.Arrays.fill(inv, null);
        NBTTagList items = t.getTagList("Items", 10);
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound it = items.getCompoundTagAt(i);
            int slot = it.getByte("Slot") & 255;
            if (slot < SIZE) inv[slot] = ItemStack.loadItemStackFromNBT(it);
        }
        lastCycle = t.getLong("LastCycle");
        hauntMask = t.hasKey("Haunts") ? t.getInteger("Haunts") : -1;
        fancyMask = t.hasKey("Fancies") ? t.getInteger("Fancies") : -1;
        status = t.hasKey("Status") ? t.getInteger("Status") : EMPTY;
        cyclesWorked = t.getInteger("Worked");
        dustMade = t.getInteger("Dust");
        broods = t.getInteger("Broods");
        target = t.getString("Target");
        owner = null;
        if (t.hasKey("OwnerId")) {
            try {
                owner = new com.mojang.authlib.GameProfile(
                    java.util.UUID.fromString(t.getString("OwnerId")),
                    t.getString("OwnerName"));
            } catch (IllegalArgumentException e) {
                owner = null;
            }
        }
        mirror = null;
        if (t.hasKey("Mirror")) mirrorState().read(t);
        parsed = false;
    }

    @Override
    public Packet getDescriptionPacket() {
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, descriptionTag());
    }

    /** The one small update clients get: the working Sovereign's species, or -1 (the self-test reads it here). */
    public NBTTagCompound descriptionTag() {
        NBTTagCompound t = new NBTTagCompound();
        parse();
        int sp = sovereign != null && working() ? sovereign.species().index : -1;
        // A working mirrored Sovereign: fairies fly round it too, in the fairy look nearest its bee's colour.
        if (sp < 0 && mirrorWorking
            && com.valier.magic.fae.mirror.Mirror.available()
            && com.valier.magic.fae.mirror.MirrorFairies.isMirror(inv[QUEEN])) {
            forestry.api.apiculture.IBee bee = com.valier.magic.fae.mirror.MirrorFairies.bee(inv[QUEEN]);
            sp = com.valier.magic.fae.mirror.MirrorFairies.lookIndex(
                bee == null ? null
                    : bee.getGenome()
                        .getPrimary());
        }
        t.setInteger("Sp", sp);
        return t;
    }

    /** Client: the fae flying round it ({@code fae.client.RenderFairyBower}) reach a little under two blocks out. */
    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.AxisAlignedBB getRenderBoundingBox() {
        return net.minecraft.util.AxisAlignedBB
            .getBoundingBox(xCoord - 2, yCoord, zCoord - 2, xCoord + 3, yCoord + 3, zCoord + 3);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        double d = FaeConfig.bowerFaeBlocks;
        return d * d;
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        int sp = pkt.func_148857_g()
            .getInteger("Sp");
        if (sp != clientSpecies && worldObj != null) {
            clientSpecies = sp;
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord); // the door's lit face
        }
        clientSpecies = sp;
    }
}
