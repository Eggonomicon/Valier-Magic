package com.valier.magic.embers.zpm.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.confluence.BlockAstralForge;
import com.valier.magic.embers.confluence.ConfluenceTier;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.ev.ItemAspectAsh;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.zpm.BlockInfusionMatrix;
import com.valier.magic.embers.zpm.ItemStarlitPart;
import com.valier.magic.embers.zpm.TileInfusionMatrix;
import com.valier.magic.embers.zpm.ZpmContent;

/** The ZPM age's dev-client screenshot: the Ember Infusion Matrix at work beside the Astral Forge. */
public final class ZpmDevShots {

    private ZpmDevShots() {}

    public static void add() {
        DevClient.add(new Matrix());
    }

    /**
     * The Ember Infusion Matrix (with a receptor on top, a batch of steel heads, a Rune of Storm and ash in it), the
     * Astral Forge beside it, the Celestial Socketing Altar and a Rune Scribe; the player holds a cored forged pickaxe
     * and the starlit parts.
     */
    static final class Matrix implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-zpm-1-matrix.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(18000); // night: the starlit tint shows
            for (int dx = -6; dx <= 6; dx++) for (int dz = -3; dz <= 5; dz++)
                w.setBlock(x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.archaicBricks : Content.ashenTile, 0, 3);
            // the Matrix, centre at (x, z + 2), a receptor on top
            w.setBlock(x, y, z + 2, ZpmContent.infusionMatrix, 0, 3);
            BlockInfusionMatrix.placeEdges(w, x, y, z + 2);
            w.setBlock(x, y + 1, z + 2, Content.receiver, 1, 3);
            if (w.getTileEntity(x, y, z + 2) instanceof TileInfusionMatrix m) {
                ItemStack heads = ToolParts.make(ToolParts.HEAD_PICKAXE, "Steel");
                if (heads != null) {
                    heads.stackSize = 4;
                    m.setInventorySlotContents(TileInfusionMatrix.HOST, heads);
                }
                m.setInventorySlotContents(TileInfusionMatrix.CATALYST, new ItemStack(ZpmContent.runeStorm, 1, 7));
                m.setInventorySlotContents(
                    TileInfusionMatrix.ASH0,
                    new ItemStack(EvContent.aspectAsh, 16, ItemAspectAsh.LEAD));
                m.setInventorySlotContents(
                    TileInfusionMatrix.ASH1,
                    new ItemStack(EvContent.aspectAsh, 16, ItemAspectAsh.SILVER));
                m.addEmber(60000, false);
            }
            // the Astral Forge (starlit parts) to the east, the altar and a Rune Scribe to the west
            if (ConfluenceTier.astralForge != null) {
                w.setBlock(x + 4, y, z + 2, ConfluenceTier.astralForge, 0, 3);
                BlockAstralForge.placeEdges(w, x + 4, y, z + 2);
            }
            if (ConfluenceTier.celestialAltar != null) w.setBlock(x - 4, y, z + 1, ConfluenceTier.celestialAltar, 0, 3);
            w.setBlock(x - 4, y, z + 3, Content.runeScribe, 0, 3);
            if (w.getTileEntity(x - 4, y, z + 3) instanceof IInventory scribe)
                scribe.setInventorySlotContents(1, new ItemStack(Content.runeStencil, 1, ZpmContent.stencilStillwater));
            String core = ZpmContent.coreMaterial();
            ItemStack pick = ForgedTools
                .make(ToolParts.HEAD_PICKAXE, "TungstenSteel", "TungstenSteel", "TungstenSteel");
            if (pick != null && core != null) ForgedTools.swap(pick, ToolParts.make(ToolParts.CORE, core));
            if (pick != null) p.inventory.setInventorySlotContents(0, pick);
            for (int i = 0; i < 3; i++) p.inventory.setInventorySlotContents(
                1 + i,
                new ItemStack(ZpmContent.starlitPart, 8, i % ItemStarlitPart.KINDS.length));
            p.inventory.setInventorySlotContents(4, new ItemStack(Content.socketFrame, 1, 7));
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 3.4, z - 4.5, 0F, 30F);
            return t >= 120 && mc.theWorld.getBlock(x, y, z + 2) == ZpmContent.infusionMatrix;
        }
    }
}
