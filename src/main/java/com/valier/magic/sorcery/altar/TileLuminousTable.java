package com.valier.magic.sorcery.altar;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.sky.SkyEvents;
import com.valier.magic.sorcery.sky.Starlight;

/**
 * The Luminous Crafting Table's state: a 3 x 3 grid (slots 0..8), an output slot (9), its starlight and the craft in
 * progress.
 * <ul>
 * <li>Every 4 ticks it gathers 4 x {@link SorceryConfig#tableRate} x {@link Starlight#at} starlight, up to
 * {@link SorceryConfig#tableBuffer}.</li>
 * <li>While the grid matches a recipe, the output slot has room and the table holds at least the recipe's starlight,
 * the craft advances one tick per tick (1.25 inside a Confluence Kindling Vigil's reach, read once a second). When it
 * is
 * done, one of each input and the starlight are used up and the result
 * goes into the output slot. Changing the grid starts the craft over.</li>
 * <li>The first craft opens the Basic Craft chapter for the player who last used the table.</li>
 * </ul>
 * Pipes and hoppers take the result from below, and may top up grid cells that already hold the same item from the
 * top and sides (the pattern itself is laid out by hand).
 */
public class TileLuminousTable extends TileEntity
    implements ISidedInventory, com.valier.magic.energy.starlight.IStarlightHandler {

    public static final int OUTPUT = 9;
    private static final int[] GRID = { 0, 1, 2, 3, 4, 5, 6, 7, 8 }, OUT = { OUTPUT };

    private final ItemStack[] slots = new ItemStack[10];
    /**
     * The pattern: what each grid cell was laid out with (one item), kept when crafting empties the cell, so pipes can
     * fill it again. A player emptying a cell by hand, or clicking an emptied cell, forgets it.
     */
    private final ItemStack[] ghost = new ItemStack[9];
    /** Something changed the grid: spread its items evenly over the cells of each kind before the next craft. */
    private boolean spread = true;
    public double starlight;
    public int progress;
    /** Confluence Kindling: how many times as fast it crafts (read once a second), and the part of a tick carried. */
    private double kindling = 1, carry;
    /** What the sky gave at the last gather, per tick, x1000 (for the menu). */
    public int lastGather;
    private AltarRecipe recipe;
    private boolean dirty = true;
    private UUID crafter;
    private String crafterName = "";

    public void setCrafter(EntityPlayer player) {
        if (player == null || player.getGameProfile() == null) return;
        crafter = player.getGameProfile()
            .getId();
        crafterName = player.getCommandSenderName();
    }

    /** Which recipes it may craft: 1 for the table, 2 for the Starlight Crafting Altar. */
    public int tier() {
        return 1;
    }

    /** Starlight it can hold. */
    public double maxStarlight() {
        return SorceryConfig.tableBuffer;
    }

    /** Its gathering, times what the sky gives. */
    public double rateFactor() {
        return SorceryConfig.tableRate;
    }

    public AltarRecipe recipe() {
        if (dirty) {
            ItemStack[] grid = new ItemStack[9];
            System.arraycopy(slots, 0, grid, 0, 9);
            AltarRecipe found = AltarRecipes.find(grid, tier());
            if (found != recipe) progress = 0;
            recipe = found;
            dirty = false;
        }
        return recipe;
    }

    /** The recipe as last worked out (no new lookup, so other threads such as WAILA's may read it). */
    public AltarRecipe currentRecipe() {
        return recipe;
    }

    /** What empty grid cell {@code i} remembers holding (null if nothing, or if the cell isn't empty). */
    public ItemStack ghost(int i) {
        return i >= 0 && i < 9 && slots[i] == null ? ghost[i] : null;
    }

    /** Forgets what empty grid cell {@code i} held (a player clicked it with an empty hand). */
    public void clearGhost(int i) {
        if (i >= 0 && i < 9 && slots[i] == null && ghost[i] != null) {
            ghost[i] = null;
            super.markDirty();
        }
    }

    @Override
    public void markDirty() {
        super.markDirty();
        spread = true;
    }

    /**
     * Spreads each kind of item in the grid evenly over the cells that hold it or remember it, so a pipe filling one
     * cell feeds them all and they run out together (pipes fill the first cell that takes an item). Cells with a
     * different item, or the same item with other NBT, are a different kind.
     */
    void spreadCells() {
        boolean[] done = new boolean[9];
        int[] group = new int[9];
        for (int i = 0; i < 9; i++) {
            ItemStack kind = slots[i] != null ? slots[i] : ghost[i];
            if (done[i] || kind == null) continue;
            int n = 0, total = 0;
            for (int j = i; j < 9; j++) {
                ItemStack k = slots[j] != null ? slots[j] : ghost[j];
                if (done[j] || !same(kind, k)) continue;
                done[j] = true;
                group[n++] = j;
                if (slots[j] != null) total += slots[j].stackSize;
            }
            if (n < 2 || total == 0) continue;
            ItemStack model = kind.copy();
            for (int g = 0; g < n; g++) {
                int c = group[g], want = total / n + (g < total % n ? 1 : 0);
                int have = slots[c] == null ? 0 : slots[c].stackSize;
                if (want == have) continue;
                if (want == 0) {
                    ghost[c] = one(model);
                    slots[c] = null;
                } else {
                    if (slots[c] == null) slots[c] = one(model);
                    slots[c].stackSize = want;
                }
                dirty = true;
            }
        }
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return a != null && b != null
            && a.getItem() == b.getItem()
            && a.getItemDamage() == b.getItemDamage()
            && ItemStack.areItemStackTagsEqual(a, b);
    }

    private static ItemStack one(ItemStack s) {
        ItemStack o = s.copy();
        o.stackSize = 1;
        return o;
    }

    /** The render state: lit while it holds starlight, working while it crafts. */
    protected int renderState() {
        return (starlight >= 1 ? com.valier.magic.sorcery.machine.StarModel.LIT : 0)
            | (progress > 0 ? com.valier.magic.sorcery.machine.StarModel.WORKING : 0)
            | (kindling > 1 ? com.valier.magic.sorcery.machine.StarModel.BOOSTED : 0);
    }

    // ---- what the client renderer shows (StarModel): sent only when it changes
    /** Client: the render state from the server ({@link com.valier.magic.sorcery.machine.StarModel} bits). */
    public int clientState;
    private final int[] sentState = { -1 };

    @Override
    public net.minecraft.network.Packet getDescriptionPacket() {
        return com.valier.magic.sorcery.machine.StarModel.packet(this, renderState());
    }

    @Override
    public void onDataPacket(net.minecraft.network.NetworkManager net,
        net.minecraft.network.play.server.S35PacketUpdateTileEntity p) {
        clientState = com.valier.magic.sorcery.machine.StarModel.read(p);
        com.valier.magic.confluence.ArtHooks.formed.accept(this);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.AxisAlignedBB getRenderBoundingBox() {
        return net.minecraft.util.AxisAlignedBB
            .getBoundingBox(xCoord - 1, yCoord, zCoord - 1, xCoord + 2, yCoord + 3, zCoord + 2);
    }

    protected void syncState() {
        com.valier.magic.sorcery.machine.StarModel.sync(this, renderState(), sentState);
    }

    @Override
    public void updateEntity() {
        if (worldObj == null || worldObj.isRemote) return;
        syncState();
        if (spread) {
            spread = false;
            spreadCells();
        }
        if (worldObj.getTotalWorldTime() % 4 == 0) gather(4);
        if (worldObj.getTotalWorldTime() % 20 == 0) refreshKindling();
        if (craftSpecial()) return;
        AltarRecipe r = recipe();
        if (r == null || starlight < r.starlight || !roomFor(r.output)) {
            if (r == null) progress = 0;
            return;
        }
        progress += advance();
        if (progress >= r.ticks) finish(r);
    }

    /** Craft ticks to add this tick: 1 normally, on average the Kindling factor inside a Kindling area. */
    protected final int advance() {
        carry += kindling;
        int n = (int) carry;
        carry -= n;
        return n;
    }

    /** Reads Confluence Kindling again (once a second from {@link #updateEntity()}). */
    public void refreshKindling() {
        kindling = com.valier.magic.confluence.Kindling.factor(this);
    }

    /** How many times as fast it crafts now (Confluence Kindling); WAILA and self-tests. */
    public double kindling() {
        return kindling;
    }

    /**
     * A craft outside the recipe list (the Celestial altar's Eternal step); true while it has the grid, so no recipe
     * runs. Called each tick after gathering.
     */
    protected boolean craftSpecial() {
        return false;
    }

    /** Gathers {@code ticks} ticks' worth of starlight at once. */
    public void gather(int ticks) {
        double s = com.valier.magic.sorcery.sky.Gathering
            .rate(worldObj, SkyEvents.seed(worldObj), xCoord, yCoord, zCoord, ticks);
        lastGather = (int) Math.round(s * rateFactor() * 1000);
        starlight = Math.min(maxStarlight(), starlight + s * rateFactor() * ticks);
    }

    private boolean roomFor(ItemStack out) {
        ItemStack o = slots[OUTPUT];
        if (o == null) return true;
        return o.isItemEqual(out) && ItemStack.areItemStackTagsEqual(o, out)
            && o.stackSize + out.stackSize <= o.getMaxStackSize();
    }

    private void finish(AltarRecipe r) {
        ItemStack out = r.output();
        if (r.keepsCrystal) {
            for (int i = 0; i < 9; i++) {
                com.valier.magic.sorcery.item.ItemRockCrystal.Props p = com.valier.magic.sorcery.item.ItemRockCrystal
                    .get(slots[i]);
                if (p != null) {
                    com.valier.magic.sorcery.item.ItemRockCrystal.withProps(out, p);
                    break;
                }
            }
        }
        for (int i = 0; i < 9; i++) {
            if (slots[i] == null) continue;
            ItemStack container = slots[i].getItem()
                .hasContainerItem(slots[i])
                    ? slots[i].getItem()
                        .getContainerItem(slots[i])
                    : null;
            ItemStack was = slots[i];
            if (--slots[i].stackSize <= 0) {
                slots[i] = container;
                if (container == null) ghost[i] = one(was); // pipes may fill it again
            }
        }
        if (slots[OUTPUT] == null) slots[OUTPUT] = out;
        else slots[OUTPUT].stackSize += out.stackSize;
        starlight -= r.starlight;
        progress = 0;
        dirty = true;
        markDirty();
        EntityPlayer p = crafterPlayer();
        if (p != null) { // research: the first craft by starlight, and what was made
            com.valier.magic.codex.Codex.event(p, "sorcery.table.crafted");
            com.valier.magic.codex.Codex.made(p, out);
        }
    }

    protected EntityPlayer crafterPlayer() {
        if (crafter == null || worldObj == null) return null;
        for (Object o : worldObj.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            if (p.getGameProfile() != null && crafter.equals(
                p.getGameProfile()
                    .getId()))
                return p;
        }
        return null;
    }

    /**
     * Starlight from outside (lenses, the ember bridge) can top the table up on every side, to its buffer; nothing can
     * be taken out: the table only uses it for crafting.
     */
    private final com.valier.magic.energy.starlight.IStarlightStorage store = new com.valier.magic.energy.starlight.IStarlightStorage() {

        @Override
        public double getStarlight() {
            return starlight;
        }

        @Override
        public double getMaxStarlight() {
            return maxStarlight();
        }

        @Override
        public double addStarlight(double amount, boolean simulate) {
            double ok = Math.max(0, Math.min(amount, maxStarlight() - starlight));
            if (!simulate && ok > 0) {
                starlight += ok;
                markDirty();
            }
            return ok;
        }

        @Override
        public double removeStarlight(double amount, boolean simulate) {
            return 0;
        }
    };

    @Override
    public com.valier.magic.energy.starlight.IStarlightStorage getStarlightStorage(
        net.minecraftforge.common.util.ForgeDirection side) {
        return store;
    }

    public int comparator() {
        return (int) Math.floor(starlight * 15 / maxStarlight());
    }

    // ---- saving

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagList items = new NBTTagList();
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) continue;
            NBTTagCompound s = new NBTTagCompound();
            s.setByte("Slot", (byte) i);
            slots[i].writeToNBT(s);
            items.appendTag(s);
        }
        tag.setTag("Items", items);
        NBTTagList ghosts = new NBTTagList();
        for (int i = 0; i < 9; i++) {
            if (ghost[i] == null) continue;
            NBTTagCompound s = new NBTTagCompound();
            s.setByte("Slot", (byte) i);
            ghost[i].writeToNBT(s);
            ghosts.appendTag(s);
        }
        tag.setTag("Pattern", ghosts);
        tag.setDouble("Starlight", starlight);
        tag.setInteger("Progress", progress);
        if (crafter != null) {
            tag.setString("Crafter", crafter.toString());
            tag.setString("CrafterName", crafterName);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        java.util.Arrays.fill(slots, null);
        NBTTagList items = tag.getTagList("Items", 10);
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound s = items.getCompoundTagAt(i);
            int slot = s.getByte("Slot") & 0xFF;
            if (slot < slots.length) slots[slot] = ItemStack.loadItemStackFromNBT(s);
        }
        java.util.Arrays.fill(ghost, null);
        NBTTagList ghosts = tag.getTagList("Pattern", 10);
        for (int i = 0; i < ghosts.tagCount(); i++) {
            NBTTagCompound s = ghosts.getCompoundTagAt(i);
            int slot = s.getByte("Slot") & 0xFF;
            if (slot < 9) ghost[slot] = ItemStack.loadItemStackFromNBT(s);
        }
        starlight = tag.getDouble("Starlight");
        progress = tag.getInteger("Progress");
        try {
            crafter = tag.hasKey("Crafter") ? UUID.fromString(tag.getString("Crafter")) : null;
        } catch (IllegalArgumentException e) {
            crafter = null;
        }
        crafterName = tag.getString("CrafterName");
        dirty = true;
    }

    // ---- inventory

    @Override
    public int getSizeInventory() {
        return slots.length;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return slots[i];
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        if (slots[i] == null) return null;
        ItemStack out;
        if (slots[i].stackSize <= n) {
            out = slots[i];
            slots[i] = null;
            if (i < 9) ghost[i] = null; // only players take from the grid (pipes take only the output)
        } else {
            out = slots[i].splitStack(n);
        }
        if (i < 9) dirty = true;
        markDirty();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        ItemStack s = slots[i];
        slots[i] = null;
        if (i < 9) {
            dirty = true;
            ghost[i] = null;
        }
        return s;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        slots[i] = s;
        if (s != null && s.stackSize > getInventoryStackLimit()) s.stackSize = getInventoryStackLimit();
        if (i < 9) {
            dirty = true;
            ghost[i] = s == null ? null : one(s);
        }
        markDirty();
    }

    @Override
    public String getInventoryName() {
        return "valiersorcery.luminous_table";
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
        return i < 9;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return side == 0 ? OUT : GRID;
    }

    /**
     * Pipes and hoppers (top and sides) may only fill grid cells with the item the cell holds or remembers: the player
     * lays the pattern out once, automation keeps it filled (the table then spreads each item over its cells). Cells
     * the pattern leaves empty stay empty, so it can't be broken.
     */
    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        if (side == 0 || slot >= 9 || s == null) return false;
        ItemStack have = slots[slot] != null ? slots[slot] : ghost[slot];
        return have != null && have.getItem() == s.getItem()
            && have.getItemDamage() == s.getItemDamage()
            && ItemStack.areItemStackTagsEqual(have, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return slot == OUTPUT && side == 0;
    }
}
