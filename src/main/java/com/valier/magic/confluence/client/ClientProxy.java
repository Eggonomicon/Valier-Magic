package com.valier.magic.confluence.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

import org.lwjgl.opengl.GL11;

import com.valier.magic.confluence.CommonProxy;
import com.valier.magic.confluence.tile.TileConfluenceStone;
import com.valier.magic.confluence.tile.TilePlinth;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.Loader;

/** The client side of Confluence Circles: items floating over plinths and the stone, NEI, dev shots. */
public class ClientProxy extends CommonProxy {

    @Override
    public void preInit() {
        com.valier.magic.confluence.client.art.StationArtClient.init();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new com.valier.magic.confluence.alchemy.AlchemyContent.Icons());
    }

    @Override
    public void init() {
        com.valier.magic.client.RegaliaKeys.init();
        ClientRegistry.bindTileEntitySpecialRenderer(TilePlinth.class, new PlinthRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(TileConfluenceStone.class, new StoneRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(
            com.valier.magic.confluence.automata.TileSpiritLantern.class,
            new LanternWisp());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.valier.magic.confluence.automata.Companions.EntityCompanion.class,
            new RenderCompanion());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.valier.magic.confluence.automata.EntityAutomaton.class,
            new RenderAutomaton());
        // 1.5: the realm's bosses
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.valier.magic.confluence.realm.RealmWardens.CinderWarden.class,
            new RenderRealmBoss(new com.valier.magic.embers.client.RenderGolem.Model(), "realm_cinder_warden", 2.2f));
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.valier.magic.confluence.realm.RealmWardens.ForgeWarden.class,
            new RenderRealmBoss(new net.minecraft.client.model.ModelBiped(0f), "realm_forge_warden", 1.8f));
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.valier.magic.confluence.realm.RealmWardens.Gyre.class,
            new RenderRealmBoss(new com.valier.magic.sorcery.confluence.client.ModelOrb(true), "the_gyre", 2.6f));
        if (Loader.isModLoaded("NotEnoughItems")) {
            ConfluenceNei.register();
            AthanorNei.register();
        }
        // 1.7: Forgecraft's arrows and bolts fly as arrows
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.valier.magic.forgecraft.EntityForgedArrow.class,
            new net.minecraft.client.renderer.entity.RenderArrow());
        // 1.6: the Delving Wand's wheel, outline and label
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(com.valier.magic.confluence.delving.client.DelvingClient.INSTANCE);
        if (Boolean.getBoolean("valiermagic.devclient")) {
            for (String c : new String[] { "com.valier.magic.confluence.client.ConfluenceDevShots",
                "com.valier.magic.confluence.delving.client.DelvingDevShots",
                "com.valier.magic.forgecraft.client.ForgeDevShots" }) {
                try {
                    Class.forName(c)
                        .getMethod("add")
                        .invoke(null);
                } catch (ReflectiveOperationException ignored) {
                    // not in a release jar
                }
            }
        }
    }

    abstract static class FloatingItem extends TileEntitySpecialRenderer {

        private EntityItem ghost;

        void draw(TileEntity te, ItemStack item, double x, double y, double z, float scale, float speed) {
            if (item == null) return;
            if (ghost == null || ghost.worldObj != te.getWorldObj()) ghost = new EntityItem(te.getWorldObj());
            ghost.setEntityItemStack(item.copy());
            ghost.getEntityItem().stackSize = 1;
            ghost.hoverStart = 0;
            long time = Minecraft.getMinecraft().theWorld.getTotalWorldTime();
            GL11.glPushMatrix();
            GL11.glTranslated(x, y + 0.08 * Math.sin(time / 12.0), z);
            GL11.glRotatef((time % 360) * speed, 0, 1, 0);
            GL11.glScalef(scale, scale, scale);
            RenderItem.renderInFrame = true;
            RenderHelper.enableStandardItemLighting();
            RenderManager.instance.renderEntityWithPosYaw(ghost, 0, 0, 0, 0, 0);
            RenderItem.renderInFrame = false;
            GL11.glPopMatrix();
        }
    }

    static final class PlinthRenderer extends FloatingItem {

        @Override
        public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
            if (te instanceof TilePlinth p) draw(te, p.item(), x + 0.5, y + 1.0, z + 0.5, 0.9f, 2f);
        }
    }

    static final class StoneRenderer extends FloatingItem {

        @Override
        public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
            com.valier.magic.confluence.client.art.StationArtTESR.live(te, x, y, z, partial);
            if (!(te instanceof TileConfluenceStone s)) return;
            draw(te, s.getCentre(), x + 0.5, y + 1.25, z + 0.5, 1.1f, s.active() != null ? 6f : 1.5f);
            if (s.getHeart() != null) draw(te, s.getHeart(), x + 0.5, y + 0.75, z + 0.5, 0.5f, -3f);
        }
    }
}
