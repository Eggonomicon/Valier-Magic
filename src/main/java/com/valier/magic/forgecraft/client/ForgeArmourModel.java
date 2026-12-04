package com.valier.magic.forgecraft.client;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.valier.magic.forgecraft.ArmourLook;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * One forged-armour piece's 3D model (1.7.1): a cut (Knight, Robed, Mage) and a slot (helmet, chestplate, leggings,
 * boots), read once from {@code models/forgecraft/armour_<cut>.json} (written by {@code tools/gen_armour_models.py}).
 * <ul>
 * <li><b>Layers:</b> the boxes are drawn once per layer, each layer with its own sheet and tint: metal (tinted by the
 * plating's metal), cloth (the lining, or a dye), trim (the fittings' metal), detail (untinted) and glow (untinted, at
 * full brightness). Each pixel of the art belongs to one layer, so a single plate can carry dark metal, a bright trim
 * outline and an ember rune. One drawing serves every metal and colourway.</li>
 * <li><b>Pose:</b> the biped's own angles, copied onto the six roots after vanilla works them out; skirt panels follow
 * the legs and a cape swings with the walk. Some boxes sit at a fixed angle (pauldron lames, a plume).</li>
 * <li><b>Cost:</b> built once per cut and slot (display lists after the first draw). Each pass draws only the boxes
 * with pixels on its layer (worked out once from the sheets), and a layer with none is skipped. A draw sets the
 * angles, five colours and the boxes' hidden flags, and allocates nothing. Forge only draws armour for entities in
 * view.</li>
 * </ul>
 */
@SideOnly(Side.CLIENT)
public final class ForgeArmourModel extends ModelBiped {

    public static final int METAL = ArmourLook.METAL, CLOTH = ArmourLook.CLOTH, TRIM = ArmourLook.TRIM,
        DETAIL = ArmourLook.DETAIL, GLOW = ArmourLook.GLOW, LAYERS = ArmourLook.LAYERS;
    static final String[] LAYER_NAMES = ArmourLook.LAYER_NAMES;
    static final String[] BIPED = { "head", "body", "right_arm", "left_arm", "right_leg", "left_leg" };
    static final int SWING_FRONT = 0, SWING_BACK = 1, SWING_CAPE = 2;
    private static final float DEG = (float) (Math.PI / 180);

    /** The sheet these models draw from ({@code <sheet>_<layer>.png}): Mage shares Robed's. */
    public final String sheet;
    private final ResourceLocation[] textures = new ResourceLocation[LAYERS];
    /** The layers this cut has art for (a missing glow sheet is skipped). */
    private final boolean[] present = new boolean[LAYERS];
    /** The six biped roots (null where this slot has no box). */
    private final ModelRenderer[] roots = new ModelRenderer[6];
    /** The swinging pivots and how each swings (lists while building, arrays to draw). */
    private final List<ModelRenderer> swingList = new ArrayList<>();
    private final List<Integer> kindList = new ArrayList<>();
    private ModelRenderer[] swings;
    private int[] swingKinds;
    /** The vanilla biped parts whose angles the roots copy (set once). */
    private final ModelRenderer[] biped;
    /** The cloth sheet for this draw (a lining's pattern sheet), or null for the plain cloth sheet. */
    public ResourceLocation clothSheet;
    /** Each layer's tint (0xRRGGBB), set before each draw. */
    public final int[] colours = { 0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF };
    /** Boxes in this model, for the self-check. */
    public int boxes;
    /** The boxes in file order, and per layer which of them have pixels on it (hidden in that layer's pass). */
    private final List<ModelRenderer> leafList = new ArrayList<>();
    private ModelRenderer[] leaves;
    private boolean[][] drawn;
    /** Per layer, how many boxes it draws (0: the pass is skipped); per frame, the passes and box draws. */
    private final int[] layerDraws = new int[LAYERS];
    public int passes, draws;

    private ForgeArmourModel(String sheet, int slot, JsonObject model, int tw, int th, boolean[] present) {
        super(0f, 0f, tw, th);
        this.sheet = sheet;
        System.arraycopy(present, 0, this.present, 0, LAYERS);
        biped = new ModelRenderer[] { bipedHead, bipedBody, bipedRightArm, bipedLeftArm, bipedRightLeg, bipedLeftLeg };
        for (int l = 0; l < LAYERS; l++) textures[l] = texture(sheet, l);
        JsonObject pivots = model.getAsJsonObject("pivots");
        Map<String, ModelRenderer> pivotOf = new HashMap<>();
        for (JsonElement e : model.getAsJsonArray("parts")) {
            JsonObject p = e.getAsJsonObject();
            if (p.get("slot")
                .getAsInt() != slot) continue;
            String parent = p.get("parent")
                .getAsString();
            ModelRenderer holder;
            int b = indexOf(BIPED, parent);
            if (b >= 0) holder = root(b);
            else {
                holder = pivotOf.get(parent);
                if (holder == null) {
                    JsonObject pv = pivots.getAsJsonObject(parent);
                    float[] at = floats(pv.getAsJsonArray("at"));
                    holder = new ModelRenderer(this);
                    holder.setRotationPoint(at[0], at[1], at[2]);
                    root(
                        indexOf(
                            BIPED,
                            pv.get("parent")
                                .getAsString())).addChild(holder);
                    String swing = pv.get("swing")
                        .getAsString();
                    swingList.add(holder);
                    kindList.add("front".equals(swing) ? SWING_FRONT : "back".equals(swing) ? SWING_BACK : SWING_CAPE);
                    pivotOf.put(parent, holder);
                }
            }
            float[] box = floats(p.getAsJsonArray("box"));
            int[] uv = { p.getAsJsonArray("uv")
                .get(0)
                .getAsInt(),
                p.getAsJsonArray("uv")
                    .get(1)
                    .getAsInt() };
            ModelRenderer r = new ModelRenderer(this, uv[0], uv[1]);
            r.setTextureSize(tw, th);
            r.mirror = p.get("mirror")
                .getAsBoolean();
            float px = 0, py = 0, pz = 0;
            if (p.has("rot")) { // a fixed angle about a pivot: the box is placed relative to it
                float[] at = floats(p.getAsJsonArray("pivot")), rot = floats(p.getAsJsonArray("rot"));
                px = at[0];
                py = at[1];
                pz = at[2];
                r.setRotationPoint(px, py, pz);
                r.rotateAngleX = rot[0] * DEG;
                r.rotateAngleY = rot[1] * DEG;
                r.rotateAngleZ = rot[2] * DEG;
            }
            r.addBox(
                box[0] - px,
                box[1] - py,
                box[2] - pz,
                (int) box[3],
                (int) box[4],
                (int) box[5],
                p.get("inflate")
                    .getAsFloat());
            holder.addChild(r);
            leafList.add(r);
            boxes++;
        }
        leaves = leafList.toArray(new ModelRenderer[0]);
        swings = swingList.toArray(new ModelRenderer[0]);
        swingKinds = new int[kindList.size()];
        for (int i = 0; i < swingKinds.length; i++) swingKinds[i] = kindList.get(i);
    }

    static ResourceLocation texture(String sheet, int layer) {
        return new ResourceLocation(
            "valiermagic",
            "textures/models/armor/forgecraft/" + sheet + "_" + LAYER_NAMES[layer] + ".png");
    }

    private static float[] floats(JsonArray a) {
        float[] f = new float[a.size()];
        for (int i = 0; i < f.length; i++) f[i] = a.get(i)
            .getAsFloat();
        return f;
    }

    private ModelRenderer root(int b) {
        ModelRenderer r = roots[b];
        if (r == null) {
            r = new ModelRenderer(this);
            roots[b] = r;
        }
        return r;
    }

    private static int indexOf(String[] a, String s) {
        for (int i = 0; i < a.length; i++) if (a[i].equals(s)) return i;
        return -1;
    }

    /** Reads a cut's model file and builds the four slots' models; null if it can't be read. */
    static ForgeArmourModel[] load(String cut) {
        ResourceLocation rl = new ResourceLocation("valiermagic", "models/forgecraft/armour_" + cut + ".json");
        try (InputStream in = Minecraft.getMinecraft()
            .getResourceManager()
            .getResource(rl)
            .getInputStream()) {
            JsonObject model = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8))
                .getAsJsonObject();
            JsonArray tex = model.getAsJsonArray("texture");
            int tw = tex.get(0)
                .getAsInt(),
                th = tex.get(1)
                    .getAsInt();
            String sheet = model.has("sheet") ? model.get("sheet")
                .getAsString() : cut;
            boolean[] present = new boolean[LAYERS];
            for (int l = 0; l < LAYERS; l++) present[l] = exists(texture(sheet, l));
            java.awt.image.BufferedImage[] sheets = new java.awt.image.BufferedImage[LAYERS];
            for (int l = 0; l < LAYERS; l++) if (present[l]) sheets[l] = image(texture(sheet, l));
            ForgeArmourModel[] out = new ForgeArmourModel[4];
            for (int slot = 0; slot < 4; slot++) {
                out[slot] = new ForgeArmourModel(sheet, slot, model, tw, th, present);
                out[slot].setDrawn(ArmourLook.drawn(model, slot, sheets), sheets);
            }
            return out;
        } catch (Exception e) {
            com.valier.magic.forgecraft.ForgeLog.LOG.error("Forgecraft: the {} armour model would not load", cut, e);
            return null;
        }
    }

    /** A sheet's pixels (read once, to see which boxes each layer draws); null if it won't read. */
    private static java.awt.image.BufferedImage image(ResourceLocation r) {
        try (InputStream in = Minecraft.getMinecraft()
            .getResourceManager()
            .getResource(r)
            .getInputStream()) {
            return javax.imageio.ImageIO.read(in);
        } catch (Exception e) {
            return null;
        }
    }

    /** Which boxes each layer draws; a layer with art that can't be read draws them all. */
    private void setDrawn(boolean[][] d, java.awt.image.BufferedImage[] sheets) {
        drawn = d;
        passes = 0;
        draws = 0;
        for (int l = 0; l < LAYERS; l++) {
            int n = 0;
            for (int i = 0; i < leaves.length; i++) {
                if (present[l] && sheets[l] == null) d[l][i] = true; // a sheet that won't read: draw every box
                if (d[l][i]) n++;
            }
            layerDraws[l] = present[l] ? n : 0;
            if (layerDraws[l] > 0) passes++;
            draws += layerDraws[l];
        }
    }

    static boolean exists(ResourceLocation r) {
        try {
            Minecraft.getMinecraft()
                .getResourceManager()
                .getResource(r);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void setRotationAngles(float swing, float amount, float age, float yaw, float pitch, float scale,
        Entity entity) {
        // what vanilla's renderers set on their own armour models, for ours
        heldItemRight = 0;
        aimedBow = false;
        isSneak = false;
        if (entity instanceof EntityLivingBase e) {
            isSneak = e.isSneaking();
            ItemStack held = e.getHeldItem();
            heldItemRight = held != null ? 1 : 0;
            if (e instanceof EntityPlayer p && held != null && p.getItemInUseCount() > 0) {
                EnumAction a = held.getItemUseAction();
                if (a == EnumAction.block) heldItemRight = 3;
                else if (a == EnumAction.bow) aimedBow = true;
            }
        }
        super.setRotationAngles(swing, amount, age, yaw, pitch, scale, entity);
        for (int b = 0; b < 6; b++) {
            ModelRenderer r = roots[b];
            if (r == null) continue;
            ModelRenderer v = biped[b];
            r.rotationPointX = v.rotationPointX;
            r.rotationPointY = v.rotationPointY;
            r.rotationPointZ = v.rotationPointZ;
            r.rotateAngleX = v.rotateAngleX;
            r.rotateAngleY = v.rotateAngleY;
            r.rotateAngleZ = v.rotateAngleZ;
        }
        float front = Math.min(0, Math.min(bipedRightLeg.rotateAngleX, bipedLeftLeg.rotateAngleX)) * 0.9f,
            back = Math.max(0, Math.max(bipedRightLeg.rotateAngleX, bipedLeftLeg.rotateAngleX)) * 0.9f,
            cape = 0.08f + Math.min(1f, amount) * 0.45f + (isSneak ? 0.3f : 0f);
        for (int i = 0; i < swings.length; i++) {
            int k = swingKinds[i];
            swings[i].rotateAngleX = k == SWING_FRONT ? front : k == SWING_BACK ? back : cape;
        }
    }

    @Override
    public void render(Entity entity, float swing, float amount, float age, float yaw, float pitch, float scale) {
        setRotationAngles(swing, amount, age, yaw, pitch, scale, entity);
        TextureManager tm = Minecraft.getMinecraft()
            .getTextureManager();
        float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
        for (int l = 0; l < LAYERS; l++) {
            if (layerDraws[l] == 0) continue;
            boolean[] d = drawn[l];
            for (int i = 0; i < leaves.length; i++) leaves[i].isHidden = !d[i];
            tm.bindTexture(l == CLOTH && clothSheet != null ? clothSheet : textures[l]);
            int c = colours[l];
            GL11.glColor4f((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1f);
            if (l == GLOW) OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240f, 240f);
            if (isChild) {
                GL11.glPushMatrix();
                GL11.glScalef(0.75f, 0.75f, 0.75f);
                GL11.glTranslatef(0f, 16f * scale, 0f);
                if (roots[0] != null) roots[0].render(scale);
                GL11.glPopMatrix();
                GL11.glPushMatrix();
                GL11.glScalef(0.5f, 0.5f, 0.5f);
                GL11.glTranslatef(0f, 24f * scale, 0f);
                for (int b = 1; b < 6; b++) if (roots[b] != null) roots[b].render(scale);
                GL11.glPopMatrix();
            } else for (int b = 0; b < 6; b++) if (roots[b] != null) roots[b].render(scale);
        }
        for (int i = 0; i < leaves.length; i++) leaves[i].isHidden = false;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }
}
