package com.valier.magic.embers.item;

import net.minecraft.item.Item;

/** A plain item with an Embers texture ({@code textures/items/<texture>.png}). */
public class ItemSimple extends Item {

    public ItemSimple(String name) {
        this(name, name);
    }

    public ItemSimple(String name, String texture) {
        setUnlocalizedName("valiermagic." + name);
        setTextureName("valiermagic:embers/" + texture);
    }
}
