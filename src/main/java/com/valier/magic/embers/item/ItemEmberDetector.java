package com.valier.magic.embers.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;

import com.valier.magic.embers.world.EmberDensity;

/**
 * Atmospheric Gauge: while held, a dial on screen shows the ember density where you stand (client HUD); right-click
 * says it in chat. The Ember Bore digs best where it is high.
 */
public class ItemEmberDetector extends ItemSimple {

    public ItemEmberDetector() {
        super("ember_detector", "ember_meter");
        setMaxStackSize(1);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World w, EntityPlayer p) {
        if (!w.isRemote) com.valier.magic.codex.Codex.event(p, "embers.gauge.used");
        if (!w.isRemote) p.addChatComponentMessage(
            new ChatComponentTranslation(
                "valiermagic.embers.gauge.density",
                Math.round(100 * EmberDensity.get(w, (int) Math.floor(p.posX), (int) Math.floor(p.posZ)))));
        return stack;
    }
}
