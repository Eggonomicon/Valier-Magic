package com.valier.magic.confluence;

import java.util.List;
import java.util.Random;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

/**
 * What a rite sees of its circle; the Confluence Stone implements it. Server side only, from the stone's scheduler
 * worker or a player's click on the stone. Nothing here loads a chunk.
 */
public interface ICircle {

    /** The stone. */
    World world();

    int x();

    int y();

    int z();

    /** The complete ring: 1 to 4, or 5 for the Grand Ring; 0 if the ring is broken (no rite runs then). */
    int ring();

    /**
     * The circle's tier: the heartstone's GT age (LV = 1 ... UXV = 13), capped at the highest age the ring allows (ring
     * I
     * MV, II EV, III LuV, IV UV, Grand UXV); 0 without a heartstone.
     */
    int heartTier();

    /** 1.6 to the power (heartTier - riteTier), at least 1: how much stronger a rite runs on a higher heartstone. */
    double power(int riteTier);

    /** Area rites' reach in blocks from the stone: {@code base} times {@link #power} of the rite, at most 64. */
    int reach(int base, int riteTier);

    /** The default reach: 16 blocks at ring I, 8 more per ring, raised by {@link #power}, at most 64. */
    int reach(int riteTier);

    /** "team:&lt;uid&gt;" (the owner's ServerUtilities team) or "player:&lt;uuid&gt;". */
    String ownerTeam();

    UUID owner();

    String ownerName();

    /**
     * The owner's teammates standing in the ring, 0 to 4 (each cuts a rite's cost by 10%; the framework applies it).
     */
    int coven();

    /** True if the player stands inside the ring (on or within the band, up to 4 blocks above the stone). */
    boolean inRing(EntityPlayer p);

    /** A copy of the item on the stone, or null. */
    ItemStack centre();

    /** Copies of the plinths' items, in ring order; null for an empty plinth. */
    List<ItemStack> foci();

    /** The plinths' positions, in the same order as {@link #foci} (for beams and particles). */
    List<ChunkCoordinates> plinths();

    /** True if the stone sees the sky. */
    boolean skyAbove();

    /** How many star inlays the ring has, and how many of them see the sky (counted when the ring is checked). */
    int starInlays();

    int openStarInlays();

    /** The active rite's own data, saved with the stone and cleared when the rite ends. */
    NBTTagCompound riteData();

    /**
     * Takes ember, starlight and Quintessence (mB) from the stone's stores, all or nothing; false (nothing taken) if
     * any
     * is short.
     */
    boolean drain(double ember, double starlight, int quintMb, boolean simulate);

    /**
     * True if the circle may change block (x, y, z): its chunk is loaded and unclaimed or claimed by the owner's team,
     * and a block-break event as the owner is not cancelled. Never loads a chunk.
     */
    boolean canChange(int x, int y, int z);

    /** A fake player acting as the owner, for block changes and anything that checks who acts. */
    EntityPlayer asOwner();

    /** Puts a result in the Confluence Hatch's output, or the stone's when there is no hatch; false if no room. */
    boolean output(ItemStack result);

    Random random();

    /** {@code Codex.event} for the owner and the coven. */
    void codex(String event);
}
