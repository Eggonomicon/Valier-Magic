package com.valier.magic.sorcery.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.oredict.OreDictionary;

import org.lwjgl.opengl.GL11;

import com.valier.magic.boon.Boons;
import com.valier.magic.sorcery.alchemy.StarEffects;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The client half of the star elixirs: octans' faster swimming, ulteria's reach (Botania's, kept in step with the
 * server), mineralis' ore pings (every 2 s, ores within 8 blocks, drawn like the Resonating Wand's finds), lucerna's
 * glowing foes (within 16 blocks, in sight) and vorux's creatures seen through walls (within 12 blocks). Cheap: one
 * small scan every 2 s, and at most 48 outlines a frame.
 */
public final class StarEffectsClient {

    /** Swimming speed per tick at levels 1 to 3: about 20%, 40% and 60% faster at full speed in water. */
    private static final double[] SWIM = { 1, 1.042, 1.071, 1.094 };
    private static final Map<Long, Boolean> ORE = new HashMap<>();

    private StarEffectsClient() {}

    public static void register() {
        StarEffectsClient c = new StarEffectsClient();
        MinecraftForge.EVENT_BUS.register(c);
        FMLCommonHandler.instance()
            .bus()
            .register(c);
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityClientPlayerMP p = mc.thePlayer;
        if (p == null || mc.theWorld == null || mc.isGamePaused()) return;
        int swim = Math.min(3, Boons.level(p, StarEffects.SWIFT_SWIM));
        if (swim > 0 && p.isInWater() && !p.capabilities.isFlying) {
            p.motionX *= SWIM[swim];
            p.motionZ *= SWIM[swim];
        }
        if (p.ticksExisted % 20 == 0) StarEffects.updateReach(p);
        if (p.ticksExisted % 40 == 0 && Boons.level(p, StarEffects.ORE_SENSE) > 0) orePings(mc, p);
    }

    static void orePings(Minecraft mc, EntityClientPlayerMP p) {
        int px = (int) Math.floor(p.posX), py = (int) Math.floor(p.posY), pz = (int) Math.floor(p.posZ);
        List<Integer> found = new ArrayList<>();
        for (int x = px - 8; x <= px + 8 && found.size() < 96; x++)
            for (int y = Math.max(1, py - 8); y <= Math.min(255, py + 8); y++) for (int z = pz - 8; z <= pz + 8; z++) {
                Block b = mc.theWorld.getBlock(x, y, z);
                if (b == Blocks.air || b == Blocks.stone || b == Blocks.dirt) continue;
                if (isOre(b, mc.theWorld.getBlockMetadata(x, y, z))) {
                    found.add(x);
                    found.add(y);
                    found.add(z);
                }
            }
        int[] xyz = new int[found.size()];
        for (int i = 0; i < xyz.length; i++) xyz[i] = found.get(i);
        if (xyz.length > 0) ClientEvents.highlight(xyz);
    }

    /** An ore by the ore dictionary ("ore..."), or one of GregTech's ore blocks. Cached per block and meta. */
    static boolean isOre(Block b, int meta) {
        long key = ((long) Block.getIdFromBlock(b) << 16) | (meta & 0xFFFF);
        Boolean c = ORE.get(key);
        if (c != null) return c;
        boolean ore = b.getClass()
            .getName()
            .startsWith("gregtech.common.blocks.BlockOres");
        if (!ore) {
            ItemStack s = new ItemStack(b, 1, meta);
            if (s.getItem() != null) for (int id : OreDictionary.getOreIDs(s)) if (OreDictionary.getOreName(id)
                .startsWith("ore")) {
                    ore = true;
                    break;
                }
        }
        ORE.put(key, ore);
        return ore;
    }

    /** The Astrolabe Circlet: tonight's constellations, top left, while worn. */
    @SubscribeEvent
    public void overlay(net.minecraftforge.client.event.RenderGameOverlayEvent.Post e) {
        if (e.type != net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null || mc.gameSettings.showDebugInfo || mc.gameSettings.hideGUI)
            return;
        if (com.valier.magic.sorcery.gear.StarBaubles.circlet == null
            || com.valier.magic.bauble.Trinkets.worn(mc.thePlayer, com.valier.magic.sorcery.gear.StarBaubles.circlet)
                == null)
            return;
        int y = 4;
        mc.fontRenderer.drawStringWithShadow(
            net.minecraft.util.StatCollector.translateToLocal("valiersorcery.astrolabe.tonight"),
            4,
            y,
            0xC8D2FF);
        for (com.valier.magic.sorcery.sky.Constellation c : com.valier.magic.sorcery.sky.Discovery
            .tonight(mc.theWorld)) {
            y += 10;
            mc.fontRenderer.drawStringWithShadow(
                net.minecraft.util.StatCollector.translateToLocal("valiersorcery.constellation." + c.name),
                8,
                y,
                c.colour);
        }
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityClientPlayerMP p = mc.thePlayer;
        if (p == null || mc.theWorld == null) return;
        boolean glow = Boons.level(p, StarEffects.FOE_GLOW) > 0, sight = Boons.level(p, StarEffects.CREATURE_SIGHT) > 0;
        if (!glow && !sight) return;
        double vx = p.lastTickPosX + (p.posX - p.lastTickPosX) * e.partialTicks,
            vy = p.lastTickPosY + (p.posY - p.lastTickPosY) * e.partialTicks,
            vz = p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * e.partialTicks;
        List<Entity> foes = new ArrayList<>(), seen = new ArrayList<>();
        for (Object o : mc.theWorld.loadedEntityList) {
            if (!(o instanceof EntityLivingBase l) || l == p || l.isDead) continue;
            double d = l.getDistanceSqToEntity(p);
            if (sight && d < 144 && seen.size() < 48) seen.add(l);
            else if (glow && l instanceof IMob && d < 256 && foes.size() < 48) foes.add(l);
        }
        if (foes.isEmpty() && seen.isEmpty()) return;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        GL11.glLineWidth(2F);
        GL11.glEnable(GL11.GL_DEPTH_TEST); // foes glow where you can see them
        boxes(foes, e.partialTicks, vx, vy, vz, 0.95F, 0.88F, 0.42F);
        GL11.glDisable(GL11.GL_DEPTH_TEST); // vorux: through walls
        boxes(seen, e.partialTicks, vx, vy, vz, 0.75F, 0.19F, 0.23F);
        GL11.glPopAttrib();
    }

    static void boxes(List<Entity> list, float pt, double vx, double vy, double vz, float r, float g, float b) {
        if (list.isEmpty()) return;
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_LINES);
        t.setColorRGBA_F(r, g, b, 0.8F);
        for (Entity en : list) {
            double ex = en.lastTickPosX + (en.posX - en.lastTickPosX) * pt - en.posX,
                ey = en.lastTickPosY + (en.posY - en.lastTickPosY) * pt - en.posY,
                ez = en.lastTickPosZ + (en.posZ - en.lastTickPosZ) * pt - en.posZ;
            AxisAlignedBB bb = en.boundingBox.getOffsetBoundingBox(ex - vx, ey - vy, ez - vz);
            double[][] c = { { bb.minX, bb.minY, bb.minZ }, { bb.maxX, bb.minY, bb.minZ },
                { bb.maxX, bb.minY, bb.maxZ }, { bb.minX, bb.minY, bb.maxZ }, { bb.minX, bb.maxY, bb.minZ },
                { bb.maxX, bb.maxY, bb.minZ }, { bb.maxX, bb.maxY, bb.maxZ }, { bb.minX, bb.maxY, bb.maxZ } };
            int[][] edges = { { 0, 1 }, { 1, 2 }, { 2, 3 }, { 3, 0 }, { 4, 5 }, { 5, 6 }, { 6, 7 }, { 7, 4 }, { 0, 4 },
                { 1, 5 }, { 2, 6 }, { 3, 7 } };
            for (int[] ed : edges) {
                t.addVertex(c[ed[0]][0], c[ed[0]][1], c[ed[0]][2]);
                t.addVertex(c[ed[1]][0], c[ed[1]][1], c[ed[1]][2]);
            }
        }
        t.draw();
    }
}
