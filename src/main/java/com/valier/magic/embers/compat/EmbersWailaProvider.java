package com.valier.magic.embers.compat;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.valier.magic.embers.block.BlockEmberDial;
import com.valier.magic.embers.tile.TileBase;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;

/**
 * Hands {@link EmbersWaila} to WAILA: server data and body lines for every Embers tile entity (they all extend
 * {@link TileBase}), sneak for more. WAILA option "Valier Magic: Embers" turns it off. Uses no client-only classes
 * (WAILA registers it on both sides). Only touched through WAILA's IMC, when WAILA is loaded.
 */
public final class EmbersWailaProvider implements IWailaDataProvider {

    static final String OPTION = "valiermagic.embers";

    /** Called by WAILA (IMC {@code register}). */
    public static void callbackRegister(IWailaRegistrar registrar) {
        EmbersWailaProvider p = new EmbersWailaProvider();
        registrar.addConfig("Valier", OPTION, "option.valiermagic.embers", true);
        registrar.registerNBTProvider(p, TileBase.class);
        registrar.registerBodyProvider(p, TileBase.class);
        registrar.registerBodyProvider(p, BlockEmberDial.class);
        registered = true;
    }

    /** Self-tests: WAILA called {@link #callbackRegister}. */
    public static boolean registered;

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity te, NBTTagCompound tag, World world, int x,
        int y, int z) {
        if (tag == null) return tag;
        NBTTagCompound s = EmbersWaila.data(te);
        if (s != null) tag.setTag(EmbersWaila.TAG, s);
        return tag;
    }

    @Override
    public List<String> getWailaBody(ItemStack stack, List<String> tip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        if (tip == null || accessor == null || (config != null && !config.getConfig(OPTION, true))) return tip;
        MovingObjectPosition at = accessor.getPosition();
        if (accessor.getBlock() instanceof BlockEmberDial && at != null) {
            EmbersWaila.dialLines(accessor.getWorld(), at.blockX, at.blockY, at.blockZ, tip);
            return tip;
        }
        NBTTagCompound n = accessor.getNBTData();
        NBTTagCompound s = n != null && n.hasKey(EmbersWaila.TAG) ? n.getCompoundTag(EmbersWaila.TAG) : null;
        boolean sneaking = accessor.getPlayer() != null && accessor.getPlayer()
            .isSneaking();
        EmbersWaila.lines(accessor.getTileEntity(), s, tip, sneaking);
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
