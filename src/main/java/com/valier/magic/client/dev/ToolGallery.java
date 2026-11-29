package com.valier.magic.client.dev;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;

/**
 * Forged tools for the wiki and the before/after pictures: a gallery of every tool kind in several metals, then the
 * same tool broken, Reinforced, socketed, Eternal and starlit, and the parts; and a tool held in hand.
 */
public final class ToolGallery {

    private ToolGallery() {}

    static final String[] METALS = { "Bronze", "Iron", "Steel", "Dawnstone", "StainlessSteel", "Titanium",
        "TungstenSteel", "Sunsteel" };
    static final int[] HEADS = { ToolParts.HEAD_PICKAXE, ToolParts.HEAD_AXE, ToolParts.HEAD_SHOVEL,
        ToolParts.HEAD_SWORD, ToolParts.HEAD_HAMMER, ToolParts.HEAD_EXCAVATOR };

    static void register() {
        DevClient.add(DevShots.gui("wiki-forged-gallery.png", Gallery::new, 4));
        DevClient.add(held("wiki-forged-held.png"));
    }

    static List<String> metals() {
        List<String> out = new ArrayList<>();
        for (String m : METALS) if (ForgedMaterials.known(m)) out.add(m);
        return out;
    }

    /** One row per tool kind: the metals, then broken, Reinforced III with three sockets, Eternal and starlit. */
    static List<List<ItemStack>> rows() {
        List<List<ItemStack>> rows = new ArrayList<>();
        List<String> metals = metals();
        for (int head : HEADS) {
            List<ItemStack> row = new ArrayList<>();
            String handle = ForgedMaterials.known("Wood") ? "Wood" : "Steel"; // a wooden handle shows the layers
            for (String m : metals) {
                ItemStack t = ForgedTools.make(head, m, m, handle);
                if (t != null) row.add(t);
            }
            if (row.isEmpty()) continue;
            String m = metals.contains("Dawnstone") ? "Dawnstone" : metals.get(0);
            ItemStack base = ForgedTools.make(head, m, m, "Steel");
            if (base != null) {
                ItemStack broken = base.copy();
                ForgedTools.use(broken, ForgedTools.maxUses(broken) * 8, null);
                row.add(broken);
                ItemStack r3 = ForgedTools
                    .withReinforcement(ForgedTools.withReinforcement(ForgedTools.withReinforcement(base, 1), 2), 3);
                if (r3 != null) {
                    row.add(socketed(r3.copy(), 3));
                    ItemStack eternal = ForgedTools.withEternal(r3);
                    if (eternal != null) row.add(eternal);
                }
                // starlight-infused and attuned heads (Sorcery's traits): the glint, cold blue and Discidia red
                for (String trait : new String[] { "sorcery.starlit", "sorcery.gem.discidia" }) {
                    ItemStack h = com.valier.magic.embers.forged.ToolTraits.with(ToolParts.make(head, m), trait, 4);
                    ItemStack t = h == null ? null
                        : ForgedTools.assemble(
                            h,
                            ToolParts.make(ToolParts.BINDING, m),
                            ToolParts.make(ToolParts.HANDLE, "Steel"));
                    if (t != null) row.add(t);
                }
            }
            rows.add(row);
        }
        List<ItemStack> parts = new ArrayList<>();
        for (int k : new int[] { ToolParts.HEAD_PICKAXE, ToolParts.HEAD_AXE, ToolParts.HEAD_SHOVEL,
            ToolParts.HEAD_SWORD, ToolParts.HEAD_HAMMER, ToolParts.HEAD_EXCAVATOR, ToolParts.BINDING,
            ToolParts.HANDLE }) {
            ItemStack p = ToolParts.make(k, "Dawnstone");
            if (p != null) parts.add(p);
        }
        rows.add(parts);
        return rows;
    }

    /** The tool tempered to {@code n} sockets, each holding a Superheater (so its socket pips show). */
    static ItemStack socketed(ItemStack t, int n) {
        com.valier.magic.socket.SocketHosts.enableHeat(t);
        for (int lv = 0; lv < n; lv++) {
            com.valier.magic.socket.SocketHosts.addHeat(t, com.valier.magic.socket.SocketHosts.heatToTemper(lv));
            com.valier.magic.socket.SocketHosts.temper(t);
        }
        for (int i = 0; i < n; i++)
            com.valier.magic.socket.SocketHosts.insert(t, new ItemStack(com.valier.magic.embers.Content.superheater));
        return t;
    }

    static final class Gallery extends GuiScreen {

        static final RenderItem ITEMS = new RenderItem();
        List<List<ItemStack>> rows;

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partial) {
            if (rows == null) rows = rows();
            drawRect(0, 0, width, height, 0xFF24222C);
            int cols = 1;
            for (List<ItemStack> row : rows) cols = Math.max(cols, row.size());
            // as big as fits: every column and row on the screen, the caption below
            float scale = Math.min((width - 16) / (cols * 19F), (height - 24) / (rows.size() * 19F));
            int cell = (int) (19 * scale);
            int y = 6;
            for (List<ItemStack> row : rows) {
                int x = 8;
                for (ItemStack s : row) {
                    GL11.glPushMatrix();
                    GL11.glTranslatef(x, y, 0);
                    GL11.glScalef(scale, scale, 1);
                    RenderHelper.enableGUIStandardItemLighting();
                    GL11.glEnable(GL12.GL_RESCALE_NORMAL);
                    ITEMS.renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), s, 0, 0);
                    RenderHelper.disableStandardItemLighting();
                    GL11.glPopMatrix();
                    x += cell;
                }
                y += cell;
            }
            GL11.glDisable(GL11.GL_LIGHTING);
            fontRendererObj.drawStringWithShadow(
                "Metals; broken; Reinforced III + 3 sockets; Eternal; starlit; attuned. Parts below.",
                8,
                height - 12,
                0xC8C0B0);
        }
    }

    /** A Dawnstone pickaxe (Reinforced III, Eternal) in the player's hand, first person, at noon. */
    static DevClient.Shot held(String file) {
        return new DevClient.Shot() {

            int framesAt;

            @Override
            public String file() {
                return file;
            }

            @Override
            public boolean hideGui() {
                return false; // the hand is part of the HUD layer
            }

            @Override
            public void build(WorldServer w, net.minecraft.entity.player.EntityPlayerMP player, int x, int y, int z) {
                w.setWorldTime(6000);
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                if (t == 0) {
                    ItemStack s = ForgedTools.make(ToolParts.HEAD_PICKAXE, "Dawnstone", "Dawnstone", "Steel");
                    ItemStack r = s;
                    for (int l = 1; l <= 3 && r != null; l++) r = ForgedTools.withReinforcement(r, l);
                    ItemStack e = r == null ? null : ForgedTools.withEternal(r);
                    mc.thePlayer.inventory.currentItem = 0;
                    mc.thePlayer.inventory.mainInventory[0] = r != null ? socketed(r.copy(), 3) : s;
                    mc.thePlayer.inventory.mainInventory[1] = e; // the Eternal one beside it, shimmering
                    framesAt = DevClient.frames;
                }
                DevClient.camera(mc, x + 0.5, y + 1.6, z - 3, 0F, 20F);
                return t >= 20 && DevClient.frames - framesAt >= 10;
            }

            @Override
            public void after(Minecraft mc) {
                mc.thePlayer.inventory.mainInventory[0] = null;
                mc.thePlayer.inventory.mainInventory[1] = null;
                DevClient.Shot.super.after(mc);
            }
        };
    }
}
