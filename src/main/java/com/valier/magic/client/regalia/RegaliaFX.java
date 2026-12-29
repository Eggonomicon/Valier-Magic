package com.valier.magic.client.regalia;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import com.valier.magic.forgecraft.Regalia;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client-side transients only. Stitch once and borrow the regular item-atlas particle batch. */
@SideOnly(Side.CLIENT)
public final class RegaliaFX {
    private static final String[] IDS = {
        "kilnward", "sunrook", "gloamveil", "stormtalon", 
        "solbrand", "tideglass", "briarflame", "novathorn", 
        "veilwalker", "orbital", "zenith", "hourkeeper", 
        "riftwarden", "concord"
    };
    private static final IIcon[] SPRITES = new IIcon[IDS.length];
    private static final String[] KINDS = { "active", "pair", "full", "sword", "pickaxe", "axe" };
    private static final IIcon[] CUES = new IIcon[KINDS.length];
    private static final int[] COLORS = { 0xff843d, 0xffe082, 0xd991ff, 0x76eaff, 0xffad36, 0x5cffe2, 0xff794e, 0xff72bb, 0x9c88ff, 0xff6941, 0xbdedff, 0x6dffbc, 0x559cff, 0xed9aff };
    // Primitive ids only. The queue cannot retain a world or player after disconnect.
    private static final int[] ENTITIES = new int[12], HASHES = new int[12], DIM = new int[12], IDS_PENDING = new int[12];
    private static int queued;
    private static boolean installed;
    private int cursor;

    public static void register() {
        if (installed || Boolean.getBoolean("valiermagic.noRegaliaFX")) return;
        installed = true;
        RegaliaFX listener = new RegaliaFX();
        MinecraftForge.EVENT_BUS.register(listener);
        FMLCommonHandler.instance().bus().register(listener);
    }

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre e) {
        if (e.map.getTextureType() != 1) return;
        queued = 0;
        for (int i = 0; i < CUES.length; i++) {
            CUES[i] = e.map.registerIcon("valiermagic:regalia_cue/" + KINDS[i]);
        }
        for (int i = 0; i < SPRITES.length; i++) {
            SPRITES[i] = e.map.registerIcon("valiermagic:regalia_fx/" + IDS[i]);
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer local = mc.thePlayer;
        int count = queued;
        queued = 0;
        if (local == null || mc.theWorld == null || mc.effectRenderer == null || mc.isGamePaused()) return;
        int mode = mc.gameSettings.particleSetting;
        int left = mode == 0 ? 6 : mode == 1 ? 2 : 0;
        if (left == 0) return;
        // Confirmed powers take priority. Spend from the same global allowance as decorative trails.
        for (int i = 0; i < count && left > 0; i++) {
            if (DIM[i] != local.dimension) continue;
            Object who = mc.theWorld.getEntityByID(ENTITIES[i]);
            if (!(who instanceof EntityPlayer)) continue;
            EntityPlayer p = (EntityPlayer) who;
            if (p.isDead || p.isInvisible() || p.getUniqueID().hashCode() != HASHES[i]
                || p.getDistanceSqToEntity(local) > 576 || p.dimension != local.dimension) continue;
            int age = IDS_PENDING[i] / 6, kind = IDS_PENDING[i] % 6;
            if (SPRITES[age] == null || CUES[kind] == null) continue;
            burst(mc, p, age, kind);
            left--;
        }
        if (left == 0) return;
        left = show(mc, local, local, left);
        int n = mc.theWorld.playerEntities.size();
        for (int checked = 0; checked < Math.min(n, 40) && left > 0; checked++) {
            if (cursor >= n) cursor = 0;
            Object who = mc.theWorld.playerEntities.get(cursor++);
            if (who instanceof EntityPlayer && who != local) left = show(mc, local, (EntityPlayer) who, left);
        }
    }

    /** Called from the existing Embers main-thread callback, never the Netty thread. */
    public static void receive(int type, double entity, double dim, double who) {
        if (!installed || type < -84 || type > -1 || entity != (int) entity || dim != (int) dim
            || who != (int) who) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer local = mc.thePlayer;
        if (local == null || mc.theWorld == null || mc.gameSettings.particleSetting >= 2
            || dim != local.dimension || mc.isGamePaused()) return;
        boolean own = entity == local.getEntityId();
        int slot = queued;
        for (int i = 0; i < queued; i++) {
            if (ENTITIES[i] == entity && IDS_PENDING[i] == -1 - type) return;
        }
        if (queued == ENTITIES.length && !own) return;
        if (own) {
            slot = 0;
            if (queued > 0 && queued < ENTITIES.length) {
                ENTITIES[queued] = ENTITIES[0];
                HASHES[queued] = HASHES[0];
                DIM[queued] = DIM[0];
                IDS_PENDING[queued] = IDS_PENDING[0];
            }
        }
        ENTITIES[slot] = (int) entity;
        HASHES[slot] = (int) who;
        DIM[slot] = (int) dim;
        IDS_PENDING[slot] = -1 - type;
        if (queued < ENTITIES.length) queued++;
    }

    private static void burst(Minecraft mc, EntityPlayer p, int age, int kind) {
        double yaw = Math.toRadians(p.rotationYaw);
        boolean action = kind == 0 || kind >= 3;
        double forward = action ? 1.35 : .48;
        double side = (kind == 1 || kind == 2) ? .60 : -.46;
        double x = p.posX - Math.sin(yaw) * forward + Math.cos(yaw) * side;
        double z = p.posZ + Math.cos(yaw) * forward + Math.sin(yaw) * side;
        double y = p.boundingBox.minY + (kind == 1 ? .7 : kind == 2 ? 1.18 : 1.32);
        if (action) y -= .95 * Math.sin(Math.toRadians(p.rotationPitch));
        Trace cue = new Trace(mc.theWorld, x, y, z, age, kind == 0 ? .25f : .185f,
            action ? .008 : .021);
        cue.kind = kind;
        mc.effectRenderer.addEffect(cue);
    }

    private static int show(Minecraft mc, EntityPlayer local, EntityPlayer p, int left) {
        boolean swing = p.isSwingInProgress && p.swingProgressInt == 1;
        boolean step = p.isSprinting() && p.onGround && (p.ticksExisted + p.getEntityId()) % 10 == 0
            && p.motionX * p.motionX + p.motionZ * p.motionZ > .0025;
        if ((!swing && !step) || p.isDead || p.isInvisible() || p.getDistanceSqToEntity(local) > 24 * 24)
            return left;
        int tool = swing ? Regalia.age(p.getHeldItem()) : -1;
        if (tool < 0 && !step) return left;
        int suit = Regalia.age(p.getCurrentArmor(0));
        for (int i = 1; suit >= 0 && i < 4; i++) {
            if (Regalia.age(p.getCurrentArmor(i)) != suit) suit = -1;
        }
        if (tool < 0 && suit < 0) return left;
        double a = p.rotationYaw * Math.PI / 180;
        double x = p.posX, y = p.boundingBox.minY, z = p.posZ, fx = -Math.sin(a), fz = Math.cos(a);
        if (tool >= 0 && tool < SPRITES.length && SPRITES[tool] != null) {
            double pitch = p.rotationPitch * Math.PI / 180;
            double front = 1.14 * Math.cos(pitch);
            double yy = y + 1.29 - .93 * Math.sin(pitch);
            emit(mc, tool, x + fx * front - fz * .37, yy, z + fz * front + fx * .37, .218f, .013);
            left--;
            if (left > 0 && tool == suit) {
                emit(mc, suit, x + fx * front + fz * .37, yy + .1, z + fz * front - fx * .37, .152f, .022);
                left--;
            }
        }
        if (left > 0 && step && suit >= 0 && suit < SPRITES.length && SPRITES[suit] != null) {
            double side = (p.ticksExisted / 10 & 1) == 1 ? .19 : -.19;
            emit(mc, suit, x - fx * .25 + fz * side, y + .2, z - fz * .25 - fx * side, .145f, .009);
            left--;
        }
        return left;
    }

    private static void emit(Minecraft mc, int age, double x, double y, double z, float size, double up) {
        mc.effectRenderer.addEffect(new Trace(mc.theWorld, x, y, z, age, size, up));
    }

    private static final class Trace extends EntityFX {
        private final int tier;
        private int kind = -1;
        private final float radius;
        Trace(World world, double x, double y, double z, int tier, float radius, double up) {
            super(world, x, y, z);
            this.tier = tier;
            this.radius = radius;
            this.motionX = this.motionZ = 0;
            this.motionY = up;
            particleMaxAge = 16;
            noClip = true;
        }
        @Override public int getFXLayer() { return 2; }
        @Override public int getBrightnessForRender(float pt) { return 0xF000F0; }
        @Override public void onUpdate() {
            if (++particleAge >= particleMaxAge) { setDead(); return; }
            prevPosX = posX;
            prevPosY = posY;
            prevPosZ = posZ;
            moveEntity(0, motionY, 0);
            motionY *= .96;
        }
        @Override public void renderParticle(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) {
            IIcon icon = SPRITES[tier];
            if (icon == null || icon.getIconWidth() != 128 || icon.getIconHeight() != 128) return;
            if (kind >= 0) {
                IIcon cue = CUES[kind];
                if (cue != null && cue.getIconWidth() == 128 && cue.getIconHeight() == 128)
                    draw(t, pt, rx, rxz, rz, ryz, rxy, cue, radius * 1.9f, COLORS[tier]);
            }
            draw(t, pt, rx, rxz, rz, ryz, rxy, icon, radius, 0xffffff);
        }
        private void draw(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy,
            IIcon icon, float scale, int color) {
            int frame = Math.min(15, particleAge);
            int u = (frame & 3) * 4, v = (frame >> 2) * 4;
            double u0 = icon.getInterpolatedU(u + .0625), u1 = icon.getInterpolatedU(u + 3.9375);
            double v0 = icon.getInterpolatedV(v + .0625), v1 = icon.getInterpolatedV(v + 3.9375);
            double x = prevPosX + (posX - prevPosX) * pt - interpPosX;
            double y = prevPosY + (posY - prevPosY) * pt - interpPosY;
            double z = prevPosZ + (posZ - prevPosZ) * pt - interpPosZ;
            float s = scale * (.85f + .025f * Math.min(frame, 8));
            t.setColorRGBA_F((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f,
                (color & 255) / 255f, Math.min(1f, (16 - frame - pt) * .24f));
            t.addVertexWithUV(x-rx*s-ryz*s, y-rxz*s, z-rz*s-rxy*s, u1,v1);
            t.addVertexWithUV(x-rx*s+ryz*s, y+rxz*s, z-rz*s+rxy*s, u1,v0);
            t.addVertexWithUV(x+rx*s+ryz*s, y+rxz*s, z+rz*s+rxy*s, u0,v0);
            t.addVertexWithUV(x+rx*s-ryz*s, y-rxz*s, z+rz*s-rxy*s, u0,v1);
        }
    }
}

