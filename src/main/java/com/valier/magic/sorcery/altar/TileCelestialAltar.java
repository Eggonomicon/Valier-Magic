package com.valier.magic.sorcery.altar;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.sorcery.SorceryBlocks;

/**
 * The Celestial Crafting Altar: the third altar tier (EV). Crafts every lower recipe and its own tier-3 ones, holds
 * {@value #BUFFER} starlight and gathers {@value #RATE} times what the sky gives, but only with its four pillars: at
 * each corner two blocks out (x and z +-2), two Marble Pillars capped with a block of Starmetal. Without them it
 * gathers nothing and crafts nothing. The pillars are looked at every five seconds.
 */
public class TileCelestialAltar extends TileLuminousTable
    implements com.valier.magic.energy.ember.IEmberStorage, com.valier.magic.energy.ember.IEmberPacketTarget {

    public static final double BUFFER = 16000, RATE = 4.0;
    /** Ember for the Eternal step (emitters feed it; nothing takes it out). */
    public final com.valier.magic.energy.ember.EmberStorage ember = new com.valier.magic.energy.ember.EmberStorage(
        EternalCraft.EMBER);
    /** The Eternal step: whether it has the grid, and what it waits for ("" while it works). */
    public boolean eternal;
    public String eternalWaiting = "";
    private boolean pillars;
    private long checkedAt = Long.MIN_VALUE / 2; // (not MIN_VALUE: now - MIN_VALUE overflows)

    @Override
    public int tier() {
        return 3;
    }

    @Override
    public double maxStarlight() {
        return BUFFER;
    }

    @Override
    public double rateFactor() {
        return hasPillars() ? RATE : 0;
    }

    @Override
    public String getInventoryName() {
        return "valiersorcery.celestial_altar";
    }

    // ---- Eternal: a Reinforced III forged tool becomes unbreakable (EternalCraft)

    @Override
    protected boolean craftSpecial() {
        ItemStack[] grid = new ItemStack[9];
        for (int i = 0; i < 9; i++) grid[i] = getStackInSlot(i);
        if (!EternalCraft.matches(grid)) {
            if (eternal) {
                eternal = false;
                eternalWaiting = "";
                progress = 0;
            }
            return false;
        }
        if (!eternal) progress = 0;
        eternal = true;
        if (getStackInSlot(OUTPUT) != null) {
            eternalWaiting = "output";
            return true;
        }
        int n = Math.min(advance(), EternalCraft.TICKS - progress); // Confluence Kindling: 2 steps some ticks
        if (n <= 0) return true;
        double sl = n * EternalCraft.STARLIGHT / (double) EternalCraft.TICKS,
            em = n * EternalCraft.EMBER / (double) EternalCraft.TICKS;
        // (a hair of slack: 1,200 steps of a third leave float dust, and the last step must still fit)
        if (starlight + 1e-6 < sl) {
            eternalWaiting = "starlight";
            return true;
        }
        if (ember.getEmber() + 1e-6 < em) {
            eternalWaiting = "ember";
            return true;
        }
        eternalWaiting = "";
        starlight = Math.max(0, starlight - sl);
        ember.setEmber(Math.max(0, ember.getEmber() - em));
        progress += n;
        if (progress >= EternalCraft.TICKS) finishEternal(grid);
        else if (progress / 20 != (progress - n) / 20) markDirty();
        return true;
    }

    private void finishEternal(ItemStack[] grid) {
        ItemStack out = com.valier.magic.confluence.gear.ConfluenceGear.withEternal(grid[EternalCraft.TOOL]);
        if (out == null) return;
        for (int i = 0; i < 9; i++) {
            if (i == EternalCraft.TOOL) setInventorySlotContents(i, null);
            else decrStackSize(i, 1);
        }
        setInventorySlotContents(OUTPUT, out);
        progress = 0;
        eternal = false;
        markDirty();
        net.minecraft.entity.player.EntityPlayer p = crafterPlayer();
        if (p != null) {
            com.valier.magic.codex.Codex.event(p, "sorcery.part.eternal");
            com.valier.magic.codex.Codex.made(p, out);
        }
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
        if (!simulate && ok > 0) markDirty();
        return ok;
    }

    @Override
    public double removeEmber(double amount, boolean simulate) {
        return 0;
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

    @Override
    public void writeToNBT(net.minecraft.nbt.NBTTagCompound tag) {
        super.writeToNBT(tag);
        ember.writeToNBT(tag, "Ember");
    }

    @Override
    public void readFromNBT(net.minecraft.nbt.NBTTagCompound tag) {
        super.readFromNBT(tag);
        ember.readFromNBT(tag, "Ember");
    }

    @Override
    protected int renderState() {
        int s = super.renderState() | (eternal && eternalWaiting.isEmpty()
            ? com.valier.magic.sorcery.machine.StarModel.WORKING | com.valier.magic.sorcery.machine.StarModel.SPECIAL
            : 0);
        return hasPillars() ? s | com.valier.magic.sorcery.machine.StarModel.FORMED : s & ~com.valier.magic.sorcery.machine.StarModel.WORKING;
    }

    @Override
    public void updateEntity() {
        if (worldObj == null || worldObj.isRemote) return;
        if (!hasPillars()) {
            syncState();
            return; // nothing without its pillars
        }
        super.updateEntity();
    }

    /** Whether all four pillars stand (looked at again every 100 ticks). */
    public boolean hasPillars() {
        if (worldObj == null) return false;
        long now = worldObj.getTotalWorldTime();
        if (now - checkedAt >= 100 || now < checkedAt) checkPillars();
        return pillars;
    }

    /** The pillars as last looked at (no new look: other threads such as WAILA's may read it). */
    public boolean pillarsSeen() {
        return pillars;
    }

    /** Looks at the pillars now (and remembers the answer for the next five seconds). */
    public boolean checkPillars() {
        checkedAt = worldObj.getTotalWorldTime();
        pillars = lookAtPillars();
        return pillars;
    }

    private boolean lookAtPillars() {
        int pillar = SorceryBlocks.marble.meta("pillar");
        for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4) {
            int x = xCoord + dx, z = zCoord + dz;
            for (int dy = 0; dy < 2; dy++) if (worldObj.getBlock(x, yCoord + dy, z) != SorceryBlocks.marble
                || worldObj.getBlockMetadata(x, yCoord + dy, z) != pillar) return false;
            if (!isStarmetalBlock(worldObj.getBlock(x, yCoord + 2, z), worldObj.getBlockMetadata(x, yCoord + 2, z)))
                return false;
        }
        return true;
    }

    static boolean isStarmetalBlock(Block b, int meta) {
        Item item = Item.getItemFromBlock(b);
        if (item == null) return false;
        ItemStack s = new ItemStack(item, 1, b.damageDropped(meta));
        int want = OreDictionary.getOreID("blockStarmetal");
        for (int id : OreDictionary.getOreIDs(s)) if (id == want) return true;
        return false;
    }

    /** Client: the server saw its pillars stand, so the finished altar is drawn. */
    public boolean shownFormed() {
        return (clientState & com.valier.magic.sorcery.machine.StarModel.FORMED) != 0;
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.AxisAlignedBB getRenderBoundingBox() {
        return net.minecraft.util.AxisAlignedBB
            .getBoundingBox(xCoord - 2, yCoord - 0, zCoord - 2, xCoord + 3, yCoord + 4, zCoord + 3);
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

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        com.valier.magic.confluence.ArtHooks.gone.accept(this);
    }

}
