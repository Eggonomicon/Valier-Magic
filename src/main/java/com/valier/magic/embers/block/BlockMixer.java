package com.valier.magic.embers.block;

import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidTankInfo;

import com.valier.magic.embers.tile.TileMixerBottom;
import com.valier.magic.embers.tile.TileMixerTop;

/**
 * Mixer Centrifuge: four input tanks in the bottom (one per side: north, south, west, east), the ember and the output
 * tank in the top. Right-click shows the tanks.
 */
public class BlockMixer extends BlockTwoPart {

    public BlockMixer() {
        super(Material.iron, "mixer", "mixer_bottom", "mixer_top", "plates");
    }

    @Override
    protected TileEntity tile(int meta) {
        return meta == 1 ? new TileMixerTop() : new TileMixerBottom();
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        if (w.isRemote) return true;
        int by = w.getBlockMetadata(x, y, z) == 1 ? y - 1 : y;
        TileEntity b = w.getTileEntity(x, by, z), t = w.getTileEntity(x, by + 1, z);
        StringBuilder sb = new StringBuilder();
        if (b instanceof TileMixerBottom mb)
            for (FluidTankInfo i : mb.getTankInfo(ForgeDirection.UNKNOWN)) sb.append(describe(i))
                .append("  ");
        if (t instanceof TileMixerTop mt) sb.append("| out: ")
            .append(describe(mt.getTankInfo(ForgeDirection.UNKNOWN)[0]))
            .append(String.format(" | ember %.0f", mt.getEmber()));
        p.addChatComponentMessage(new ChatComponentText(sb.toString()));
        return true;
    }

    private static String describe(FluidTankInfo i) {
        return i.fluid == null ? "empty" : i.fluid.amount + " mB " + i.fluid.getLocalizedName();
    }
}
