package com.valier.magic.sorcery.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import com.valier.magic.sorcery.CommonProxy;
import com.valier.magic.sorcery.SorceryGui;
import com.valier.magic.sorcery.altar.ContainerLuminousTable;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.codex.Knowledge;
import com.valier.magic.sorcery.codex.KnowledgeMessage;
import com.valier.magic.sorcery.net.SkyMessage;
import com.valier.magic.sorcery.net.WandMessage;
import com.valier.magic.sorcery.sky.SkyNoise;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** The client: the sky of the current dimension, the night sky drawing, the menus and the wand's effects. */
public class ClientProxy extends CommonProxy {

    /** The sky of the dimension the player is in, from the server. */
    public static volatile int skyDim = Integer.MIN_VALUE;
    public static volatile long skySeed;
    public static volatile boolean starlit;
    public static volatile float skyFactor = 1F;

    /** Every Starlight model (models/block/sorcery), loaded in preInit so their textures are stitched. */
    static final String[] MODELS = { "luminous_table", "starlight_altar", "celestial_altar", "dawnstone_lens",
        "ember_lens", "starlight_collector", "starlight_relay", "celestial_array", "attunement_altar", "astral_nexus",
        "ritual_pedestal", "lightwell", "crystal_pool", "observatory", "starlight_generator_1", "starlight_generator_2",
        "starlight_generator_3", "starlight_generator_4", "astral_gateway", "world_gate", "celestial_engine",
        "firmament_ward", "throne_of_stars" };

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        ClientEvents events = new ClientEvents();
        MinecraftForge.EVENT_BUS.register(events); // worlds loading (sky), drawing the wand's finds
        FMLCommonHandler.instance()
            .bus()
            .register(events); // client ticks (expiring the wand's finds)
        StarEffectsClient.register(); // 1.2: the star elixirs' client effects (swim, reach, ore pings, outlines)
        // The machines' 3D models and their live parts (crystals, glow, beams, constellations).
        int model = cpw.mods.fml.client.registry.RenderingRegistry.getNextAvailableRenderId();
        com.valier.magic.sorcery.machine.StarModel.renderId = model;
        cpw.mods.fml.client.registry.RenderingRegistry.registerBlockHandler(new StarModelRenderer(model));
        for (String m : MODELS) com.valier.magic.client.model.JsonModels.get("valiermagic", "sorcery/" + m); // stitched
        StarlightTESR tesr = new StarlightTESR();
        cpw.mods.fml.client.registry.ClientRegistry
            .bindTileEntitySpecialRenderer(com.valier.magic.sorcery.altar.TileLuminousTable.class, tesr);
        cpw.mods.fml.client.registry.ClientRegistry
            .bindTileEntitySpecialRenderer(com.valier.magic.sorcery.machine.TileStarlightNode.class, tesr);
        for (Class<? extends net.minecraft.tileentity.TileEntity> c : java.util.Arrays.asList(
            com.valier.magic.sorcery.machine.TileAttunementAltar.class,
            com.valier.magic.sorcery.machine.TileRitualPedestal.class,
            com.valier.magic.sorcery.machine.TileLightwell.class,
            com.valier.magic.sorcery.machine.TileCrystalPool.class,
            com.valier.magic.sorcery.machine.TileObservatory.class,
            com.valier.magic.sorcery.machine.TileStarlightGenerator.class,
            com.valier.magic.sorcery.machine.TileAstralGateway.class,
            com.valier.magic.sorcery.machine.TileCelestialEngine.class,
            com.valier.magic.sorcery.machine.TileSkyField.class))
            cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(c, tesr);
        com.valier.magic.sorcery.confluence.client.ConfluenceClient.init(); // 1.1: the bosses and their bolts
        // the core harness takes Sorcery's shots (dev client only; the release jar has no dev classes)
        if (Boolean.getBoolean("valiermagic.devclient")) SorceryDevShots.add();
    }

    @Override
    public void onClearsky(int dim, int[] zones) {
        com.valier.magic.sorcery.confluence.client.ClientClearsky.set(dim, zones);
    }

    @Override
    public void onSky(SkyMessage m) {
        skySeed = m.skySeed;
        starlit = m.starlit;
        skyFactor = m.factor;
        skyDim = m.dim;
    }

    @Override
    public void onWand(WandMessage m) {
        final int[] xyz = m.xyz;
        Minecraft.getMinecraft()
            .func_152344_a(() -> ClientEvents.highlight(xyz));
    }

    @Override
    public void onKnowledge(KnowledgeMessage m) {
        Knowledge.clientTier = m.tier;
    }

    @Override
    public Object clientGui(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == SorceryGui.TABLE) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileLuminousTable)
                return new GuiLuminousTable(new ContainerLuminousTable(player.inventory, (TileLuminousTable) te));
        }
        return null;
    }

    @Override
    public void wandSpread(EntityPlayer player) {
        World w = player.worldObj;
        if (!starlit || skyDim != w.provider.dimensionId) return;
        int px = MathHelper.floor_double(player.posX), pz = MathHelper.floor_double(player.posZ);
        for (int dx = -12; dx <= 12; dx += 2) {
            for (int dz = -12; dz <= 12; dz += 2) {
                int x = px + dx, z = pz + dz;
                double s = SkyNoise.spread(skySeed, x, z);
                int y = w.getHeightValue(x, z);
                if (Math.abs(y - player.posY) > 12) continue;
                // Bright blue-white over good spots, dim purple over poor ones. reddust reads its colour from the
                // speed.
                float r = (float) (0.25 + 0.75 * s * s), g = (float) (0.15 + 0.85 * s * s), b = 1F;
                w.spawnParticle("reddust", x + 0.5, y + 0.2 + s * 0.8, z + 0.5, r, g, b);
            }
        }
    }
}
