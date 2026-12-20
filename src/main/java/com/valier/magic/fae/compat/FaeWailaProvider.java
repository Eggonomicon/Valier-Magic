package com.valier.magic.fae.compat;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.fae.bower.BlockFaeBower;
import com.valier.magic.fae.bower.TileFaeBower;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;

/** Hands {@link FaeWaila} to WAILA (option "Valier Magic: Fairies"), through WAILA's IMC only when WAILA is loaded. */
public final class FaeWailaProvider implements IWailaDataProvider {

    static final String OPTION = "valiermagic.fairy";

    public static void callbackRegister(IWailaRegistrar registrar) {
        FaeWailaProvider p = new FaeWailaProvider();
        registrar.addConfig("Valier", OPTION, "option.valiermagic.fae", true);
        registrar.registerNBTProvider(p, TileFaeBower.class);
        registrar.registerBodyProvider(p, BlockFaeBower.class);
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity te, NBTTagCompound tag, World world, int x,
        int y, int z) {
        if (tag == null) return tag;
        NBTTagCompound s = FaeWaila.data(te);
        if (s != null) tag.setTag(FaeWaila.TAG, s);
        return tag;
    }

    @Override
    public List<String> getWailaBody(ItemStack stack, List<String> tip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        if (tip == null || accessor == null || (config != null && !config.getConfig(OPTION, true))) return tip;
        NBTTagCompound n = accessor.getNBTData();
        NBTTagCompound s = n != null && n.hasKey(FaeWaila.TAG) ? n.getCompoundTag(FaeWaila.TAG) : null;
        FaeWaila.lines(
            s,
            tip,
            accessor.getPlayer() != null && accessor.getPlayer()
                .isSneaking());
        return tip;
    }

    @Override
    public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return null;
    }

    @Override
    public List<String> getWailaHead(ItemStack stack, List<String> tip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        return tip;
    }

    @Override
    public List<String> getWailaTail(ItemStack stack, List<String> tip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        return tip;
    }
}
