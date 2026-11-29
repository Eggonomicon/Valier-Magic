package com.valier.magic.embers.umv;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.item.ItemSimple;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A plain UMV item drawn as an existing Embers texture in its own colour (the Spacetime Catalyst on the core stone,
 * the Void Ember Cell on the Wildfire Core), with one tooltip line.
 */
public class ItemTinted extends ItemSimple {

    private final int colour;
    private final String tip;

    public ItemTinted(String name, String texture, int colour, int stack, String tip) {
        super(name, texture);
        this.colour = colour;
        this.tip = tip;
        setMaxStackSize(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        return colour;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        if (tip != null) lines.add(StatCollector.translateToLocalFormatted(tip, tipArgs()));
    }

    /** The tooltip's arguments (the cell's ember, the catalyst's digs). */
    protected Object[] tipArgs() {
        return new Object[0];
    }

    /** The Void Ember Cell: its ember in an Activator or Dawn Reactor. */
    public static final class VoidCell extends ItemTinted {

        public VoidCell() {
            super("void_ember_cell", "wildfire_core", 0x8A4DFF, 64, "valiermagic.embers.umv.cell.tip");
        }

        @Override
        protected Object[] tipArgs() {
            return new Object[] { Math.round(UmvConfig.voidCellEmber) };
        }
    }

    /** The Spacetime Catalyst: the digs it pays for in a Rift Bore. */
    public static final class Catalyst extends ItemTinted {

        public Catalyst() {
            super("spacetime_catalyst", "core_stone", 0x63D8FF, 16, "valiermagic.embers.umv.catalyst.tip");
        }

        @Override
        protected Object[] tipArgs() {
            return new Object[] { UmvConfig.catalystDigs };
        }
    }
}
