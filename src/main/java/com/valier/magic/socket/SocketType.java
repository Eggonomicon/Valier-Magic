package com.valier.magic.socket;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * One kind of socketable: its id ({@code <school>.<name>}), what it is, the item that carries it (damage value = tier)
 * and its effect. Registered with {@link SocketTypes} in preInit.
 */
public final class SocketType {

    public final String id;
    public final SocketKind kind;
    public final Item item;
    public final SocketEffect effect;
    /** Lang key of its name ({@code <item's unlocalized name>.name}). */
    public final String nameKey;

    public SocketType(String id, SocketKind kind, Item item, SocketEffect effect) {
        if (id.indexOf('.') < 0) throw new IllegalArgumentException("socket type id needs a school prefix: " + id);
        this.id = id;
        this.kind = kind;
        this.item = item;
        this.effect = effect;
        this.nameKey = item.getUnlocalizedName() + ".name";
    }

    public String school() {
        return id.substring(0, id.indexOf('.'));
    }

    /** A socketable item of this type at a tier and grade, with growth {@code xp}. */
    public ItemStack stack(int tier, int grade, int xp) {
        ItemStack s = new ItemStack(item, 1, tier);
        if (grade > 1 || xp > 0) {
            s.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
            s.getTagCompound()
                .setInteger(SocketHosts.GRADE, grade);
            s.getTagCompound()
                .setInteger(SocketHosts.XP, xp);
        }
        return s;
    }
}
