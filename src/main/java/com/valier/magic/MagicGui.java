package com.valier.magic;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import cpw.mods.fml.common.network.IGuiHandler;

/**
 * The mod's one GUI handler: each school registers its own id range ({@code player.openGui(ValierMagic.instance, id,
 * ...)}). Ranges: Embers 0-49, Sorcery 50-99, the core and hybrid content 100 and up.
 */
public final class MagicGui implements IGuiHandler {

    public static final MagicGui INSTANCE = new MagicGui();

    private static final class Range {

        final int first, last;
        final IGuiHandler handler;

        Range(int first, int last, IGuiHandler handler) {
            this.first = first;
            this.last = last;
            this.handler = handler;
        }
    }

    private final List<Range> ranges = new ArrayList<>();

    private MagicGui() {}

    /** Ids {@code first..last} (inclusive) go to {@code handler}. Overlapping ranges are refused. */
    public static void register(int first, int last, IGuiHandler handler) {
        for (Range r : INSTANCE.ranges) if (first <= r.last && last >= r.first)
            throw new IllegalArgumentException("GUI ids " + first + "-" + last + " overlap " + r.first + "-" + r.last);
        INSTANCE.ranges.add(new Range(first, last, handler));
    }

    private IGuiHandler find(int id) {
        for (Range r : ranges) if (id >= r.first && id <= r.last) return r.handler;
        return null;
    }

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        IGuiHandler h = find(id);
        return h == null ? null : h.getServerGuiElement(id, player, world, x, y, z);
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        IGuiHandler h = find(id);
        return h == null ? null : h.getClientGuiElement(id, player, world, x, y, z);
    }
}
