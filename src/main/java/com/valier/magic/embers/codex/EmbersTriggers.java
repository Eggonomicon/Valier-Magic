package com.valier.magic.embers.codex;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.embers.tile.TileBase;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Remembers who placed each Embers machine, so the machine's research events (the first ember dug, the first
 * Activator burning, ember made) reach that player. One UUID per machine, set once.
 */
public final class EmbersTriggers {

    public static final EmbersTriggers INSTANCE = new EmbersTriggers();

    private EmbersTriggers() {}

    @SubscribeEvent
    public void placed(BlockEvent.PlaceEvent e) {
        if (e.world.isRemote || e.player == null) return;
        TileEntity te = e.world.getTileEntity(e.x, e.y, e.z);
        if (te instanceof TileBase b && b.owner == null) {
            b.owner = e.player.getUniqueID();
            b.markDirty();
        }
    }
}
