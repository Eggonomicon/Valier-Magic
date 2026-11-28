package com.valier.magic.socket;

import net.minecraft.item.ItemStack;

/**
 * An item that goes into an equipment socket: an Embers augment, a Sorcery crystal or perk gem, a Valier rune. The
 * stack's damage value is its GregTech tier (0 = Steam, 1 = LV, ... 14 = MAX), so a GT machine recipe can upgrade it a
 * tier exactly; its grade (I-V) and growth live in its NBT ({@link SocketHosts#GRADE}, {@link SocketHosts#XP}). Items
 * that are not {@code ISocketable} can still be socketables by registering them with {@link SocketTypes}.
 */
public interface ISocketable {

    /** Equipment keeps its sockets, heat and level under this item NBT key. */
    String NBT_KEY = "ValierMagic.Sockets";

    /** School-prefixed id of its {@link SocketType}, e.g. {@code embers.superheater}. */
    String socketId(ItemStack stack);

    /** GregTech tier this socketable is made at (0 = Steam, 1 = LV, ... 14 = MAX). */
    default int gtTier(ItemStack stack) {
        return stack.getItemDamage();
    }
}
