package com.valier.magic.confluence.automata;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;

/** What an automaton kind sees of its automaton. */
public interface IAutomatonView {

    net.minecraft.entity.EntityLiving entity();

    UUID owner();

    EntityPlayer asOwner();

    /** The workplace box {x0, y0, z0, x1, y1, z1}, or null for an escort. */
    int[] workplace();

    /** The body's age (EV = 4 ...): speed, sockets, workplace size. */
    int age();

    boolean take(double ember, double starlight, boolean simulate);

    NBTTagCompound data();

    /** The automaton's Dock inventory (seeds in, harvests out), or null without a Dock. */
    default net.minecraft.inventory.IInventory dock() {
        return null;
    }
}
