package com.valier.magic.sorcery.compat;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.sorcery.altar.BlockLuminousTable;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.block.BlockAquamarineOre;
import com.valier.magic.sorcery.block.BlockRockCrystalOre;
import com.valier.magic.sorcery.machine.BlockLightwell;
import com.valier.magic.sorcery.machine.BlockStarlightGenerator;
import com.valier.magic.sorcery.machine.BlockStarlightLens;
import com.valier.magic.sorcery.machine.TileEmberLens;
import com.valier.magic.sorcery.machine.TileLightwell;
import com.valier.magic.sorcery.machine.TileStarlightGenerator;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;

/**
 * Hands {@link SorceryWaila} to WAILA: server data for the tiles, body lines for the blocks (sneak for more). WAILA
 * option "Valier Magic: Starlight" turns it off. Uses no client-only classes (WAILA registers it on both sides). Only
 * touched
 * through WAILA's IMC, when WAILA is loaded.
 */
public final class SorceryWailaProvider implements IWailaDataProvider {

    static final String OPTION = "valiermagic.sorcery";

    public static void callbackRegister(IWailaRegistrar registrar) {
        SorceryWailaProvider p = new SorceryWailaProvider();
        registrar.addConfig("Valier", OPTION, "option.valiermagic.sorcery", true);
        for (Class<?> c : new Class<?>[] { TileLuminousTable.class, TileStarlightGenerator.class, TileLightwell.class,
            TileEmberLens.class, com.valier.magic.sorcery.machine.TileAttunementAltar.class,
            com.valier.magic.sorcery.machine.TileRitualPedestal.class,
            com.valier.magic.sorcery.machine.TileStarlightNode.class,
            com.valier.magic.sorcery.machine.TileCrystalPool.class,
            com.valier.magic.sorcery.machine.TileObservatory.class,
            com.valier.magic.sorcery.machine.TileAstralGateway.class,
            com.valier.magic.sorcery.athanor.TileLensHatch.class,
            com.valier.magic.sorcery.athanor.TileStarRetort.class,
            com.valier.magic.sorcery.fallen.TileFallenStar.class }) registrar.registerNBTProvider(p, c);
        for (Class<?> c : new Class<?>[] { BlockLuminousTable.class, BlockStarlightGenerator.class,
            BlockLightwell.class, BlockStarlightLens.class, BlockRockCrystalOre.class, BlockAquamarineOre.class,
            com.valier.magic.sorcery.machine.BlockAttunementAltar.class,
            com.valier.magic.sorcery.machine.BlockRitualPedestal.class,
            com.valier.magic.sorcery.machine.BlockStarlightNode.class,
            com.valier.magic.sorcery.machine.BlockLuvMachine.class,
            com.valier.magic.sorcery.machine.BlockAstralGateway.class,
            com.valier.magic.sorcery.athanor.BlockLensHatch.class,
            com.valier.magic.sorcery.athanor.BlockStarRetort.class,
            com.valier.magic.sorcery.fallen.BlockFallenStar.class }) registrar.registerBodyProvider(p, c);
        registrar.registerStackProvider(p, com.valier.magic.sorcery.fallen.BlockFallenStar.class);
        registrar.registerHeadProvider(p, com.valier.magic.sorcery.fallen.BlockFallenStar.class);
    }

    /** A fallen star has no item of its own, so WAILA would call it "Unnamed": it shows the Cinder it holds, and its own name. */
    private static boolean star(IWailaDataAccessor accessor) {
        return accessor != null && accessor.getBlock() instanceof com.valier.magic.sorcery.fallen.BlockFallenStar;
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity te, NBTTagCompound tag, World world, int x,
        int y, int z) {
        if (tag == null) return tag;
        NBTTagCompound s = SorceryWaila.data(te);
        if (s != null) tag.setTag(SorceryWaila.TAG, s);
        return tag;
    }

    @Override
    public List<String> getWailaBody(ItemStack stack, List<String> tip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        if (tip == null || accessor == null || (config != null && !config.getConfig(OPTION, true))) return tip;
        NBTTagCompound n = accessor.getNBTData();
        NBTTagCompound s = n != null && n.hasKey(SorceryWaila.TAG) ? n.getCompoundTag(SorceryWaila.TAG) : null;
        boolean sneaking = accessor.getPlayer() != null && accessor.getPlayer()
            .isSneaking();
        SorceryWaila.lines(accessor.getBlock(), accessor.getMetadata(), s, tip, sneaking);
        return tip;
    }

    @Override
    public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return star(accessor) ? new ItemStack(com.valier.magic.sorcery.fallen.FallenStars.cinder) : null;
    }

    @Override
    public List<String> getWailaHead(ItemStack stack, List<String> tip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        if (tip != null && star(accessor)) {
            tip.clear();
            tip.add(SorceryWaila.WHITE + accessor.getBlock().getLocalizedName());
        }
        return tip;
    }

    @Override
    public List<String> getWailaTail(ItemStack stack, List<String> tip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        return tip;
    }
}
