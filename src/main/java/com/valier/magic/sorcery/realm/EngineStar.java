package com.valier.magic.sorcery.realm;

import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.IConfluencePool;
import com.valier.magic.confluence.Teams;
import com.valier.magic.confluence.engine.EngineRegistry;
import com.valier.magic.confluence.engine.TileConfluenceEngine;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.confluence.sky.SkyRites;
import com.valier.magic.sorcery.sky.Starlight;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Sorcery's side of the Confluence Engine (1.5, UMV; Embers' Engine). <b>Starlight:</b> Sorcery devices that know their
 * owner (the Attunement Altar's attuner, a Star Retort's placer) top up from their team's running Engine in that world
 * when the sky gives them too little. <b>Day length:</b> the Celestial Regulator, powered by redstone, gives its team's
 * world more night: at each daybreak it calls dusk (time only ever moves forward), under the server's rules for time
 * rites (the time switch, the dimension's 30-minute cooldown), and only while its team's Engine runs there.
 */
public final class EngineStar {

    private EngineStar() {}

    public static Block regulator;

    /** The team's running Engine in a world, as a pool (self-tests swap it). */
    public static BiFunction<World, String, IConfluencePool> poolFor = (w, team) -> EngineRegistry.poolFor(w, team);
    /** Whether the team's Engine runs in this world (self-tests swap it). */
    public static BiPredicate<World, String> engineRuns = (w, team) -> {
        TileConfluenceEngine e = EngineRegistry.engineOf(team);
        return e != null && e.running() && e.getWorldObj() == w;
    };

    /** Takes up to {@code want} starlight from the owner's team Engine pool in this world; returns what it took. */
    public static double draw(World w, UUID owner, double want) {
        if (w == null || w.isRemote || owner == null || want <= 0) return 0;
        IConfluencePool pool = poolFor.apply(w, Teams.of(owner));
        if (pool == null) return 0;
        double take = Math.min(want, pool.poolStarlight());
        return take > 0 && pool.takePool(0, take, 0, false) ? take : 0;
    }

    public static void preInit() {
        regulator = new BlockRegulator();
        GameRegistry.registerBlock(regulator, "celestial_regulator");
        GameRegistry.registerTileEntity(TileRegulator.class, "valiermagic.celestial_regulator");
    }

    /** The Celestial Regulator: owner on placement; a scheduler worker every 5 s. */
    public static final class BlockRegulator extends Block implements ITileEntityProvider {

        @Override
        public boolean isOpaqueCube() {
            return false; // its model doesn't fill the cell
        }

        @Override
        public int getRenderType() {
            return com.valier.magic.confluence.ArtHooks.renderType();
        }

        @SideOnly(Side.CLIENT)
        private IIcon top;

        BlockRegulator() {
            super(Material.iron);
            setBlockName("valiermagic.celestial_regulator");
            setLightOpacity(255); // light as the full cube it was
            useNeighborBrightness = true;
            setBlockTextureName("valiermagic:sorcery/celestial_regulator");
            setHardness(5.0F);
            setResistance(20F);
            setStepSound(soundTypeMetal);
            setCreativeTab(ConfluenceContent.TAB);
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) {
            return new TileRegulator();
        }

        @Override
        public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase by, ItemStack s) {
            if (!w.isRemote && by instanceof EntityPlayer p && w.getTileEntity(x, y, z) instanceof TileRegulator t) {
                t.owner = p.getUniqueID();
                t.ownerName = p.getCommandSenderName();
                t.markDirty();
            }
        }

        @Override
        public void onNeighborBlockChange(World w, int x, int y, int z, Block b) {
            if (!w.isRemote && w.getTileEntity(x, y, z) instanceof TileRegulator t) MagicScheduler.INSTANCE.wake(w, t);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister r) {
            blockIcon = r.registerIcon(getTextureName() + "_side");
            top = r.registerIcon(getTextureName() + "_top");
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            return side == 1 ? top : blockIcon;
        }
    }

    public static final class TileRegulator extends TileEntity implements MagicScheduler.Worker {

        public UUID owner;
        public String ownerName = "";
        /** Why it last did nothing ("" when it called dusk), for WAILA and self-tests. */
        public String why = "";
        /** Self-tests: dusks called. */
        public static long dusks;

        @Override
        public boolean canUpdate() {
            return false;
        }

        @Override
        public void validate() {
            super.validate();
            if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.schedule(worldObj, this, 20);
        }

        @Override
        public void invalidate() {
            super.invalidate();
            if (worldObj != null) MagicScheduler.INSTANCE.remove(worldObj, this);
        }

        @Override
        public void onChunkUnload() {
            super.onChunkUnload();
            if (worldObj != null) MagicScheduler.INSTANCE.remove(worldObj, this);
        }

        @Override
        public boolean isWorkerValid() {
            return !isInvalid() && worldObj != null
                && worldObj.getChunkProvider()
                    .chunkExists(xCoord >> 4, zCoord >> 4)
                && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this;
        }

        @Override
        public String costPart() {
            return "sorcery.regulator";
        }

        @Override
        public int work(long now) {
            why = check();
            com.valier.magic.sorcery.machine.StarModel.sync(this, renderState(), sentState);
            if (why.isEmpty()) {
                SkyRites.callTime(worldObj, false, "Celestial Regulator of " + (ownerName.isEmpty() ? "?" : ownerName));
                dusks++;
            }
            return 100;
        }

        /** Client: armed (powered, with an Engine running), for the art. */
        public int clientState;
        private final int[] sentState = { -1 };

        private int renderState() {
            return why.isEmpty() || "night".equals(why) || "cooldown".equals(why) ? com.valier.magic.sorcery.machine.StarModel.WORKING : 0;
        }

        @Override
        public net.minecraft.network.Packet getDescriptionPacket() {
            return com.valier.magic.sorcery.machine.StarModel.packet(this, renderState());
        }

        @Override
        public void onDataPacket(net.minecraft.network.NetworkManager net,
            net.minecraft.network.play.server.S35PacketUpdateTileEntity p) {
            clientState = com.valier.magic.sorcery.machine.StarModel.read(p);
        }

        /** "" when it may call dusk now, else why not. */
        String check() {
            if (!worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord)) return "unpowered";
            if (owner == null || !engineRuns.test(worldObj, Teams.of(owner))) return "engine";
            if (Starlight.night(worldObj.getCelestialAngle(1F)) > 0) return "night";
            String b = SkyRites.timeBlocked(worldObj);
            return b == null ? "" : "cooldown";
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            if (owner != null) tag.setString("Owner", owner.toString());
            tag.setString("OwnerName", ownerName);
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            String o = tag.getString("Owner");
            owner = o.isEmpty() ? null : UUID.fromString(o);
            ownerName = tag.getString("OwnerName");
        }
    }
}
