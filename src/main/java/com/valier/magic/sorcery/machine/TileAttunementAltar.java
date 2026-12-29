package com.valier.magic.sorcery.machine;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.codex.Codex;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightStorage;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.item.ItemRockCrystal;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.sorcery.sky.Discovery;
import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;

/**
 * The Attunement Altar (HV): attunes a Resonant (tier 3 or higher) Starlit Crystal to a constellation while that
 * constellation is in the night sky above it, making that constellation's gem. The attuner (whoever put the crystal in,
 * or chose the target) must have discovered the constellation. It works only with ember in it: ember heats the altar so
 * an attunement holds; without ember the attunement slips back. Starlight comes from the open sky above (lenses help)
 * and from neighbours through the starlight API.
 * <p>
 * Pipes put crystals in from the top and sides and take gems from the bottom; emitters feed it ember. It runs on
 * {@link MagicScheduler} every second while it has a crystal, and sleeps without one or with a full output.
 */
public class TileAttunementAltar extends TileEntity
    implements MagicScheduler.Worker, ISidedInventory, IStarlightHandler, IEmberStorage, IEmberPacketTarget {

    // ---- what the client renderer shows (StarModel): sent only when it changes
    /** Client: the render state and the item the renderer shows, from the server. */
    public int clientState;
    public net.minecraft.item.ItemStack clientItem;
    private final int[] sentState = { -1, -1 };

    @Override
    public net.minecraft.network.Packet getDescriptionPacket() {
        return com.valier.magic.sorcery.machine.StarModel.packet(this, renderState(), renderItem());
    }

    @Override
    public void onDataPacket(net.minecraft.network.NetworkManager net,
        net.minecraft.network.play.server.S35PacketUpdateTileEntity p) {
        clientState = com.valier.magic.sorcery.machine.StarModel.read(p);
        clientItem = com.valier.magic.sorcery.machine.StarModel.readItem(p);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.AxisAlignedBB getRenderBoundingBox() {
        return net.minecraft.util.AxisAlignedBB
            .getBoundingBox(xCoord - 1, yCoord, zCoord - 1, xCoord + 2, yCoord + 3, zCoord + 2);
    }

    protected void syncState() {
        com.valier.magic.sorcery.machine.StarModel.sync(this, renderState(), renderItem(), sentState);
    }

    @Override
    public void markDirty() {
        super.markDirty();
        syncState();
    }

    /** Looks only: a Kindling or an Astrolabe sped its last step. */
    private boolean fast;

    protected int renderState() {
        int s = (starlight.getStarlight() >= 1 || ember.getEmber() >= 1 ? com.valier.magic.sorcery.machine.StarModel.LIT
            : 0) | (progress > 0 && waiting.isEmpty() ? com.valier.magic.sorcery.machine.StarModel.WORKING : 0)
            | (fast ? com.valier.magic.sorcery.machine.StarModel.BOOSTED : 0);
        return com.valier.magic.sorcery.machine.StarModel.withConstellation(s, working >= 0 ? working : target);
    }

    protected net.minecraft.item.ItemStack renderItem() {
        return slots[INPUT] != null ? slots[INPUT] : slots[OUTPUT];
    }

    public static final int INPUT = 0, OUTPUT = 1, LATTICE = 2, TICKS = 1200, STEP = 20;
    /** Over a whole attunement: ember and starlight. */
    public static final double EMBER_COST = 4000, STARLIGHT_COST = 2000;
    private static final int[] IN = { INPUT, LATTICE }, OUT = { OUTPUT };

    private final ItemStack[] slots = new ItemStack[3];
    public final EmberStorage ember = new EmberStorage(8000);
    public final StarlightStorage starlight = new StarlightStorage(4000, Double.MAX_VALUE, 0) {

        @Override
        public double addStarlight(double add, boolean simulate) {
            double ok = super.addStarlight(add, simulate);
            if (!simulate && ok > 0) wake();
            return ok;
        }
    };
    /** Constellation index being attuned to; -1 for the first one in tonight's sky that the attuner knows. */
    public int target = -1;
    /** The constellation it last worked toward (the target, or the one it chose); -1 if none. For WAILA. */
    public int working = -1;
    public int progress;
    public UUID attuner;
    public String attunerName = "";
    /** Why it waits (for WAILA and the status line): "", "no_crystal", "day", "not_tonight", "unknown", "ember". */
    public String waiting = "no_crystal";

    // ---- scheduler

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public void validate() {
        super.validate();
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.schedule(worldObj, this, 1);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (worldObj != null) MagicScheduler.INSTANCE.remove(worldObj, this);
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (worldObj != null) MagicScheduler.INSTANCE.remove(worldObj, this);
    }

    @Override
    public boolean isWorkerValid() {
        // the chunk first, so a stale copy never loads it
        return !isInvalid() && worldObj != null
            && worldObj.getChunkProvider()
                .chunkExists(xCoord >> 4, zCoord >> 4)
            && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this;
    }

    @Override
    public String costPart() {
        return "sorcery.attunement";
    }

    void wake() {
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.wake(worldObj, this);
    }

    /** What it can attune: a Starlit Crystal of tier 3 (HV) or higher, or a forged-tool part. */
    public static boolean attunable(ItemStack s) {
        return s != null && (s.getItem() == SorceryItems.starlitCrystal && s.getItemDamage() >= 3
            || com.valier.magic.sorcery.socket.SorceryTraits.isPart(s)
            || isGear(s)
            || com.valier.magic.sorcery.automata.ItemAutomatonAnima.isBlank(s));
    }

    /** 1.4: a blank automaton anima takes the kind of a constellation that has one (Vicio, Armara and so on). */
    public static boolean isAnima(ItemStack s) {
        return com.valier.magic.sorcery.automata.ItemAutomatonAnima.isBlank(s);
    }

    static boolean animaKind(Constellation c) {
        return c != null && com.valier.magic.sorcery.automata.ItemAutomatonAnima.KINDS.contains(c.name);
    }

    /**
     * 1.3: a piece of Confluence gear (plate armour, the gauntlet, a forged tool): with an Attunement Lattice in the
     * lattice slot it takes the lattice's star aspect as its attunement, at the lattice's age.
     */
    public static boolean isGear(ItemStack s) {
        return com.valier.magic.confluence.gear.ConfluenceGear.isGear(s);
    }

    public static boolean isLattice(ItemStack s) {
        return s != null && com.valier.magic.sorcery.athanor.SorceryAthanor.lattice != null
            && s.getItem() == com.valier.magic.sorcery.athanor.SorceryAthanor.lattice
            && s.hasTagCompound();
    }

    /** The constellation a lattice carries. */
    static Constellation latticeConstellation(ItemStack l) {
        return isLattice(l) ? Constellations.byName(
            l.getTagCompound()
                .getString("Aspect"))
            : null;
    }

    /** The level of the attuned trait it gives a tool part. */
    protected int partLevel() {
        return com.valier.magic.sorcery.socket.SorceryTraits.ALTAR_LEVEL;
    }

    /** The constellation it would attune to now: the target, or the first one in tonight's sky the attuner knows. */
    public Constellation constellation() {
        if (isGear(slots[INPUT])) return latticeConstellation(slots[LATTICE]); // a lattice picks for gear
        boolean anima = isAnima(slots[INPUT]);
        if (target >= 0 && target < Constellations.ALL.size()) return Constellations.ALL.get(target);
        EntityPlayer p = attunerPlayer();
        List<Constellation> tonight = Discovery.tonight(worldObj);
        // an anima looks for a constellation that gives an automaton kind
        for (Constellation c : tonight) if (p != null && Discovery.knows(p, c) && (!anima || animaKind(c))) return c;
        return null;
    }

    @Override
    public int work(long now) {
        int next = workStep(now);
        syncState();
        return next;
    }

    int workStep(long now) {
        ItemStack in = slots[INPUT];
        if (!attunable(in) || slots[OUTPUT] != null) {
            waiting = in == null ? "no_crystal" : "output";
            return MagicScheduler.SLEEP; // woken by a crystal put in or the output taken
        }
        Constellation c = constellation();
        working = c == null ? -1 : c.index;
        String why = "";
        if (needsSky() && Gathering.rate(worldObj, SkyEvents.seed(worldObj), xCoord, yCoord, zCoord, 1) <= 0)
            why = "day";
        else if (isGear(in) && !isLattice(slots[LATTICE])) why = "lattice";
        else if (c == null) why = "unknown";
        else if (isAnima(in) && !animaKind(c)) why = "no_kind";
        else if (needsSky() && !Discovery.tonight(worldObj)
            .contains(c)) why = "not_tonight";
        else if (!knownByAttuner(c)) why = "unknown";
        else if (com.valier.magic.sorcery.socket.SorceryTraits.isPart(in)
            && com.valier.magic.sorcery.socket.SorceryTraits.attune(in, c, partLevel()) == null) why = "part_full";
        // Confluence Kindling and an Astrolabe Circlet near: faster, the same cost per crystal
        double rate = speed() * com.valier.magic.confluence.Kindling.factor(this)
            * (com.valier.magic.sorcery.gear.StarBaubles.astrolabeNear(worldObj, xCoord, yCoord, zCoord) ? 2 : 1);
        fast = rate > speed();
        double stepEmber = EMBER_COST * STEP / TICKS * emberFactor() * rate,
            stepStar = STARLIGHT_COST * STEP / TICKS * rate;
        if (why.isEmpty() && ember.getEmber() < stepEmber) why = "ember";
        if (!why.isEmpty()) {
            waiting = why;
            if ("ember".equals(why) && progress > 0) progress = Math.max(0, progress - STEP); // it cools: the
                                                                                              // attunement
                                                                                              // slips back
            return STEP * 2;
        }
        // The sky's starlight on top of what neighbours gave.
        double sky = Gathering.rate(worldObj, SkyEvents.seed(worldObj), xCoord, yCoord, zCoord, STEP) * STEP;
        starlight.addStarlight(sky, false);
        if (starlight.getStarlight() < stepStar && attuner != null) // 1.5: the attuner's team Engine makes up the rest
            starlight.addStarlight(
                com.valier.magic.sorcery.realm.EngineStar.draw(worldObj, attuner, stepStar - starlight.getStarlight()),
                false);
        if (starlight.getStarlight() < stepStar) {
            waiting = "starlight";
            return STEP * 2;
        }
        waiting = "";
        ember.removeEmber(stepEmber, false);
        starlight.setStarlight(starlight.getStarlight() - stepStar);
        progress += (int) Math.round(STEP * rate);
        if (progress >= TICKS) finish(c, in);
        markDirty();
        return STEP;
    }

    /** Whether it attunes only at night to a constellation in tonight's sky (the Astral Nexus doesn't). */
    protected boolean needsSky() {
        return true;
    }

    /** How many times as fast it attunes. */
    protected int speed() {
        return 1;
    }

    /** Ember used, times the altar's. */
    protected double emberFactor() {
        return 1;
    }

    private boolean knownByAttuner(Constellation c) {
        EntityPlayer p = attunerPlayer();
        return p == null ? knownOffline : Discovery.knows(p, c) && (knownOffline = true);
    }

    /** Whether the attuner knew the target when last seen online (so it keeps working while they're away). */
    private boolean knownOffline;

    private void finish(Constellation c, ItemStack crystal) {
        if (isGear(crystal)) {
            finishGear(c, crystal);
            return;
        }
        if (com.valier.magic.sorcery.socket.SorceryTraits.isPart(crystal)) {
            finishPart(c, crystal);
            return;
        }
        if (isAnima(crystal)) {
            finishAnima(c, crystal);
            return;
        }
        ItemStack gem = SorceryItems.gems[c.index].make(crystal.getItemDamage(), ItemRockCrystal.get(crystal));
        if (--crystal.stackSize <= 0) slots[INPUT] = null;
        slots[OUTPUT] = gem;
        progress = 0;
        EntityPlayer p = attunerPlayer();
        if (p != null) { // research: attunement, and what was made
            Codex.event(p, "sorcery.attuned." + c.name);
            Codex.event(p, "sorcery.attuned");
            Codex.made(p, gem);
        }
    }

    /** 1.3: the piece takes the lattice's aspect as its attunement, at the lattice's age; the lattice is used. */
    private void finishGear(Constellation c, ItemStack piece) {
        ItemStack l = slots[LATTICE];
        progress = 0;
        if (!isLattice(l)) return;
        com.valier.magic.confluence.alchemy.Aspect a = com.valier.magic.confluence.alchemy.Aspect.byId(c.name);
        ItemStack out = piece.copy();
        out.stackSize = 1;
        com.valier.magic.confluence.gear.ConfluenceGear.setAttunement(out, a, l.getItemDamage() + 1);
        if (--piece.stackSize <= 0) slots[INPUT] = null;
        if (--l.stackSize <= 0) slots[LATTICE] = null;
        slots[OUTPUT] = out;
        EntityPlayer p = attunerPlayer();
        if (p != null) {
            Codex.event(p, "sorcery.gear.attuned." + c.name);
            Codex.event(p, "sorcery.gear.attuned");
        }
    }

    /** 1.4: the anima takes the constellation as its kind; Embers' Ember Kindler wakes it next. */
    private void finishAnima(Constellation c, ItemStack anima) {
        ItemStack out = com.valier.magic.sorcery.automata.ItemAutomatonAnima.withKind(anima, c.name);
        progress = 0;
        if (--anima.stackSize <= 0) slots[INPUT] = null;
        slots[OUTPUT] = out;
        EntityPlayer p = attunerPlayer();
        if (p != null) {
            Codex.event(p, "sorcery.anima.attuned." + c.name);
            Codex.event(p, "sorcery.anima.attuned");
            Codex.made(p, out);
        }
    }

    /** A tool part takes the constellation as a trait (the input was checked to have room). */
    private void finishPart(Constellation c, ItemStack part) {
        ItemStack out = com.valier.magic.sorcery.socket.SorceryTraits.attune(part, c, partLevel());
        progress = 0;
        if (out == null) return;
        if (--part.stackSize <= 0) slots[INPUT] = null;
        slots[OUTPUT] = out;
        EntityPlayer p = attunerPlayer();
        if (p != null) {
            Codex.event(p, "sorcery.part.attuned." + c.name);
            Codex.event(p, "sorcery.part.attuned");
            Codex.made(p, out);
        }
    }

    EntityPlayer attunerPlayer() {
        if (attuner == null || worldObj == null) return null;
        for (Object o : worldObj.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            if (p.getGameProfile() != null && attuner.equals(
                p.getGameProfile()
                    .getId()))
                return p;
        }
        return null;
    }

    /** Sets who attunes (the one who put the crystal in or chose the target). */
    public void setAttuner(EntityPlayer p) {
        if (p == null || p.getGameProfile() == null) return;
        attuner = p.getGameProfile()
            .getId();
        attunerName = p.getCommandSenderName();
        knownOffline = false;
        wake();
    }

    /**
     * The next constellation in tonight's sky that {@code p} knows after the current target (sneak right-click with an
     * empty hand); returns it, or null if they know none in tonight's sky.
     */
    public Constellation cycleTarget(EntityPlayer p) {
        setAttuner(p);
        List<Constellation> tonight = Discovery.tonight(worldObj);
        int start = target;
        for (int k = 1; k <= Constellations.ALL.size(); k++) {
            int i = Math.floorMod(start + k, Constellations.ALL.size());
            Constellation c = Constellations.ALL.get(i);
            if ((tonight.contains(c) || !needsSky()) && Discovery.knows(p, c)) {
                if (i != target) progress = 0;
                target = i;
                markDirty();
                return c;
            }
        }
        return null;
    }

    // ---- starlight and ember in

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return starlight;
    }

    @Override
    public double getEmber() {
        return ember.getEmber();
    }

    @Override
    public double getEmberCapacity() {
        return ember.getEmberCapacity();
    }

    @Override
    public double addEmber(double amount, boolean simulate) {
        double ok = ember.addEmber(amount, simulate);
        if (!simulate && ok > 0) {
            markDirty();
            wake();
        }
        return ok;
    }

    @Override
    public double removeEmber(double amount, boolean simulate) {
        return 0;
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return true;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    @Override
    public double receivePacket(double amount) {
        return addEmber(amount, false);
    }

    @Override
    public boolean wantsPacket() {
        return !ember.isFull();
    }

    // ---- inventory: a crystal in (top and sides), the gem out (bottom)

    @Override
    public int getSizeInventory() {
        return 2;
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
        if (i == INPUT) progress = 0;
        markDirty();
        wake();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        ItemStack s = slots[i];
        slots[i] = null;
        return s;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        slots[i] = s;
        if (s != null && s.stackSize > getInventoryStackLimit()) s.stackSize = getInventoryStackLimit();
        markDirty();
        wake();
    }

    @Override
    public String getInventoryName() {
        return "valiersorcery.attunement_altar";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 16;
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
        return i == INPUT && attunable(s) || i == LATTICE && isLattice(s);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return side == 0 ? OUT : IN;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return side != 0
            && (slot == INPUT && attunable(s) || slot == LATTICE && isLattice(s) && slots[LATTICE] == null);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return side == 0 && slot == OUTPUT;
    }

    // ---- saving

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        for (int i = 0; i < slots.length; i++) if (slots[i] != null) {
            NBTTagCompound s = new NBTTagCompound();
            slots[i].writeToNBT(s);
            tag.setTag("Slot" + i, s);
        }
        ember.writeToNBT(tag, "Ember");
        starlight.writeToNBT(tag, "Starlight");
        tag.setInteger("Target", target);
        tag.setInteger("Progress", progress);
        tag.setBoolean("KnownOffline", knownOffline);
        if (attuner != null) {
            tag.setString("Attuner", attuner.toString());
            tag.setString("AttunerName", attunerName);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        for (int i = 0; i < slots.length; i++)
            slots[i] = tag.hasKey("Slot" + i) ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Slot" + i)) : null;
        ember.readFromNBT(tag, "Ember");
        starlight.readFromNBT(tag, "Starlight");
        target = tag.hasKey("Target") ? tag.getInteger("Target") : -1;
        progress = tag.getInteger("Progress");
        knownOffline = tag.getBoolean("KnownOffline");
        try {
            attuner = tag.hasKey("Attuner") ? UUID.fromString(tag.getString("Attuner")) : null;
        } catch (IllegalArgumentException e) {
            attuner = null;
        }
        attunerName = tag.getString("AttunerName");
    }
}
