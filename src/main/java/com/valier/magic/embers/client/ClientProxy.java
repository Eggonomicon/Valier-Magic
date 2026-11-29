package com.valier.magic.embers.client;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import com.valier.magic.client.model.JsonModels;
import com.valier.magic.embers.CommonProxy;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.block.BlockModelBase;
import com.valier.magic.embers.entity.EntityAncientGolem;
import com.valier.magic.embers.entity.EntityEmberBolt;
import com.valier.magic.embers.entity.EntityEmberPacket;
import com.valier.magic.embers.tile.TileBin;
import com.valier.magic.embers.tile.TileBore;
import com.valier.magic.embers.tile.TileMelterTop;
import com.valier.magic.embers.tile.TileStampBase;
import com.valier.magic.embers.tile.TileStamper;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameData;

/** Player's computer: model renderer, machine renderers, particles, the gauge HUD and the Codex. */
public class ClientProxy extends CommonProxy {

    private final Random rand = new Random();

    @Override
    public void machineSound(net.minecraft.tileentity.TileEntity te, String event, float volume,
        java.util.function.BooleanSupplier on) {
        MachineSound.start(te, event, volume, on);
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        BlockModelBase.renderId = RenderingRegistry.getNextAvailableRenderId();
        if (Boolean.getBoolean("valiermagic.devclient")) EmbersDevShots.add(); // dev client only; not in the release
                                                                               // jar
        for (Object o : GameData.getBlockRegistry()) {
            if (o instanceof BlockModelBase b)
                for (String m : b.models()) JsonModels.get(EmbersModule.DOMAIN, EmbersModule.MODELS + m);
        }
    }

    @Override
    public void init(FMLInitializationEvent event) {
        RenderingRegistry.registerBlockHandler(new RenderModelBlock(BlockModelBase.renderId));
        ClientRegistry.bindTileEntitySpecialRenderer(TileBore.class, new MachineRenderers.Bore());
        ClientRegistry.bindTileEntitySpecialRenderer(TileStamper.class, new MachineRenderers.Stamper());
        ClientRegistry.bindTileEntitySpecialRenderer(TileStampBase.class, new MachineRenderers.Contents());
        ClientRegistry.bindTileEntitySpecialRenderer(TileMelterTop.class, new MachineRenderers.Contents());
        ClientRegistry.bindTileEntitySpecialRenderer(TileBin.class, new MachineRenderers.Contents());
        RenderingRegistry.registerEntityRenderingHandler(EntityAncientGolem.class, new RenderGolem());
        RenderingRegistry.registerEntityRenderingHandler(EntityEmberPacket.class, new RenderNothing());
        RenderingRegistry.registerEntityRenderingHandler(EntityEmberBolt.class, new RenderNothing());
        MinecraftForge.EVENT_BUS.register(new EmbersHud());
        com.valier.magic.embers.client.codex.ForgedPage.register(); // the forged tools' Codex pages
    }

    @Override
    public void glow(World w, double x, double y, double z, double vx, double vy, double vz, float r, float g, float b,
        float scale, int life) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.renderViewEntity == null || mc.gameSettings.particleSetting == 2) return;
        if (mc.renderViewEntity.getDistanceSq(x, y, z) > 48 * 48) return;
        mc.effectRenderer.addEffect(new GlowFX(w, x, y, z, vx, vy, vz, r, g, b, scale, life));
    }

    @Override
    public void fx(int type, double x, double y, double z) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.func_152344_a(() -> { // the network thread: run on the client thread
            World w = mc.theWorld;
            if (w == null) return;
            switch (type) {
                case 0 -> { // activator plume
                    for (int i = 0; i < 80; i++) glow(
                        w,
                        x,
                        y,
                        z,
                        0.125 * (rand.nextFloat() - 0.5),
                        0.125 * rand.nextFloat(),
                        0.125 * (rand.nextFloat() - 0.5),
                        1f,
                        0.25f,
                        0.0625f,
                        4f + rand.nextFloat() * 2f,
                        24);
                }
                case 1 -> { // sparkle on arrival
                    for (int i = 0; i < 12; i++) glow(
                        w,
                        x,
                        y,
                        z,
                        0.0625 * (rand.nextFloat() - 0.5),
                        0.0625 * (rand.nextFloat() - 0.5),
                        0.0625 * (rand.nextFloat() - 0.5),
                        1f,
                        0.25f,
                        0.0625f,
                        2f,
                        20);
                }
                case 2 -> { // stamper hit
                    for (int i = 0; i < 20; i++) glow(
                        w,
                        x + 0.4 * (rand.nextFloat() - 0.5),
                        y,
                        z + 0.4 * (rand.nextFloat() - 0.5),
                        0.05 * (rand.nextFloat() - 0.5),
                        0.05 * rand.nextFloat(),
                        0.05 * (rand.nextFloat() - 0.5),
                        1f,
                        0.25f,
                        0.0625f,
                        1.5f,
                        16);
                }
                default -> {}
            }
        });
    }

    @Override
    public void openCodex(EntityPlayer player) {
        Minecraft.getMinecraft()
            .displayGuiScreen(new GuiCodex());
    }

    @Override
    public boolean isClient() {
        return true;
    }

    static Block dial() {
        return Content.emberDial;
    }
}
