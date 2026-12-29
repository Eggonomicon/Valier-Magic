package com.valier.magic.fae.client;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.client.ClientCommandHandler;

import com.valier.magic.fae.FaeGui;
import com.valier.magic.fae.FaeProxy;
import com.valier.magic.fae.bower.BlockFaeBower;
import com.valier.magic.fae.bower.ContainerFaeBower;
import com.valier.magic.fae.bower.TileFaeBower;
import com.valier.magic.fae.wild.EntityWildFairy;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;

/**
 * The client's fae helper: the Bower's screen, the wild fairy's renderer, the fae drawn round a working Bower, the
 * {@code /fairymodel} switch, and (dev client only) the fae's pictures.
 */
public class FaeClientProxy extends FaeProxy {

    @Override
    public void preInit() {
        com.valier.magic.client.UiTheme.load(); // the menu theme (config/valier-ui.cfg), read once
        com.valier.magic.client.art.ArtModel.load(); // the Bowers' houses (before textures are stitched)
        RenderingRegistry.registerEntityRenderingHandler(EntityWildFairy.class, new RenderWildFairy());
        // /fairymodel only with the hidden dev switch: players see the slim model alone (the user's pick)
        if (Boolean.getBoolean("valiermagic.fairy.chibi") || Boolean.getBoolean("valiermagic.devclient"))
            ClientCommandHandler.instance.registerCommand(new CommandFairyModel());
    }

    @Override
    public void init() {
        BlockFaeBower.renderId = RenderingRegistry.getNextAvailableRenderId();
        BowerArt house = new BowerArt(BlockFaeBower.renderId);
        RenderingRegistry.registerBlockHandler(house);
        ClientRegistry.bindTileEntitySpecialRenderer(TileFaeBower.class, house);
        if (Boolean.getBoolean("valiermagic.devclient")) {
            try {
                Class.forName("com.valier.magic.fae.client.FairyDevShots")
                    .getMethod("add")
                    .invoke(null);
            } catch (ReflectiveOperationException ignored) {
                // not in a release jar
            }
        }
    }

    @Override
    public Object clientGui(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (id == FaeGui.BOWER && te instanceof TileFaeBower b)
            return new GuiFaeBower(new ContainerFaeBower(player.inventory, b));
        return null;
    }
}
