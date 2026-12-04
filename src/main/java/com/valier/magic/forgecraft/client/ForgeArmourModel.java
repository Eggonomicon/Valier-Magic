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

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * One forged-armour piece's 3D model (1.7.1): a cut (Robed, Knight) and a slot (helmet, chestplate, leggings, boots),
 * read once from {@code models/forgecraft/armour_<cut>.json} (written by {@code tools/gen_armour_models.py}).
 * <ul>
 * <li><b>Layers:</b> every box is metal, cloth, trim or detail. Each layer has its own sheet and its own tint, set
 * before
 * each draw ({@link #colours}): metal by the plating's metal, cloth by the lining (or a dye), trim by the fittings'
 * metal; detail untinted. One drawing serves every metal and colourway.</li>
 * <li><b>Pose:</b> the biped's own angles, copied onto each layer's roots after vanilla works them out; skirt panels
 * follow the legs and a cape swings with the walk.</li>
 * <li><b>Cost:</b> built once per cut and slot; a draw sets six colours and angles and allocates nothing. Forge only
 * draws armour for entities in view.</li>
 * </ul>
 */
@SideOnly(Side.CLIENT)
public final class ForgeArmourModel extends ModelBiped {

    public static final int METAL = 0, CLOTH = 1, TRIM = 2, DETAIL = 3, LAYERS = 4;
    static final String[] LAYER_NAMES = { "metal", "cloth", "trim", "detail" };
    static final String[] BIPED = { "head", "body", "right_arm", "left_arm", "right_leg", "left_leg" };
    static final int SWING_FRONT = 0, SWING_BACK = 1, SWING_CAPE = 2;

    private final ResourceLocation[] textures = new ResourceLocation[LAYERS];
    /** Per layer, the six biped roots (null where the layer has no box). */
    private final ModelRenderer[][] roots = new ModelRenderer[LAYERS][6];
    private final boolean[] used = new boolean[LAYERS];
    /** The swinging pivots of every layer, and how each swings (lists while building, arrays to draw). */
    private final List<ModelRenderer> swingList = new ArrayList<>();
    private final List<Integer> kindList = new ArrayList<>();
    private ModelRenderer[] swings;
    private int[] swingKinds;
    /** The vanilla biped parts whose angles each layer copies (set once). */
    private final ModelRenderer[] biped;
    /** The cloth sheet for this draw (a lining's pattern sheet), or null for the cut's plain cloth sheet. */
    public ResourceLocation clothSheet;
    /** Each layer's tint (0xRRGGBB), set before each draw. */
    public final int[] colours = { 0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF };
    /** Boxes in this model, for the self-check. */
    public int boxes;

    private ForgeArmourModel(String cut, int slot, JsonObject model, int tw, int th) {
        super(0f, 0f, tw, th);
        biped = new ModelRenderer[] { bipedHead, bipedBody, bipedRightArm, bipedLeftArm, bipedRightLeg, bipedLeftLeg };
        for (int l = 0; l < LAYERS; l++) textures[l] = new ResourceLocation(
            "valiermagic",
            "textures/models/armor/forgecraft/" + cut + "_" + LAYER_NAMES[l] + ".png");
        JsonObject pivots = model.getAsJsonObject("pivots");
        Map<String, ModelRenderer[]> pivotOf = new HashMap<>();
        for (JsonElement e : model.getAsJsonArray("parts")) {
            JsonObject p = e.getAsJsonObject();
            if (p.get("slot")
                .getAsInt() != slot) continue;
            int layer = indexOf(
                LAYER_NAMES,
                p.get("layer")
                    .getAsString());
            String parent = p.get("parent")
                .getAsString();
            ModelRenderer holder;
            int biped = indexOf(BIPED, parent);
            if (biped >= 0) holder = root(layer, biped);
            else {
                ModelRenderer[] perLayer = pivotOf.computeIfAbsent(parent, k -> new ModelRenderer[LAYERS]);
                if (perLayer[layer] == null) {
                    JsonObject pv = pivots.getAsJsonObject(parent);
                    JsonArray at = pv.getAsJsonArray("at");
                    ModelRenderer r = new ModelRenderer(this);
                    r.setRotationPoint(
                        at.get(0)
                            .getAsFloat(),
                        at.get(1)
                            .getAsFloat(),
                        at.get(2)
                            .getAsFloat());
                    root(
                        layer,
                        indexOf(
                            BIPED,
                            pv.get("parent")
                                .getAsString())).addChild(r);
                    String swing = pv.get("swing")
                        .getAsString();
                    swingList.add(r);
                    kindList.add("front".equals(swing) ? SWING_FRONT : "back".equals(swing) ? SWING_BACK : SWING_CAPE);
                    perLayer[layer] = r;
                }
                holder = perLayer[layer];
            }
            JsonArray box = p.getAsJsonArray("box"), uv = p.getAsJsonArray("uv");
            ModelRenderer r = new ModelRenderer(
                this,
                uv.get(0)
                    .getAsInt(),
                uv.get(1)
                    .getAsInt());
            r.setTextureSize(tw, th);
            r.mirror = p.get("mirror")
                .getAsBoolean();
            r.addBox(
                box.get(0)
                    .getAsFloat(),
                box.get(1)
                    .getAsFloat(),
                box.get(2)
                    .getAsFloat(),
                box.get(3)
                    .getAsInt(),
                box.get(4)
                    .getAsInt(),
                box.get(5)
                    .getAsInt(),
                p.get("inflate")
                    .getAsFloat());
            holder.addChild(r);
            used[layer] = true;
            boxes++;
        }
        swings = swingList.toArray(new ModelRenderer[0]);
        swingKinds = new int[kindList.size()];
        for (int i = 0; i < swingKinds.length; i++) swingKinds[i] = kindList.get(i);
    }

    private ModelRenderer root(int layer, int biped) {
        ModelRenderer r = roots[layer][biped];
        if (r == null) {
            r = new ModelRenderer(this);
            roots[layer][biped] = r;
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
            ForgeArmourModel[] out = new ForgeArmourModel[4];
            for (int slot = 0; slot < 4; slot++) out[slot] = new ForgeArmourModel(cut, slot, model, tw, th);
            return out;
        } catch (Exception e) {
            com.valier.magic.forgecraft.ForgeLog.LOG.error("Forgecraft: the {} armour model would not load", cut, e);
            return null;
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
        for (int l = 0; l < LAYERS; l++) for (int b = 0; b < 6; b++) {
            ModelRenderer r = roots[l][b];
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
        for (int l = 0; l < LAYERS; l++) {
            if (!used[l]) continue;
            tm.bindTexture(l == CLOTH && clothSheet != null ? clothSheet : textures[l]);
            int c = colours[l];
            GL11.glColor4f((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1f);
            if (isChild) {
                GL11.glPushMatrix();
                GL11.glScalef(0.75f, 0.75f, 0.75f);
                GL11.glTranslatef(0f, 16f * scale, 0f);
                if (roots[l][0] != null) roots[l][0].render(scale);
                GL11.glPopMatrix();
                GL11.glPushMatrix();
                GL11.glScalef(0.5f, 0.5f, 0.5f);
                GL11.glTranslatef(0f, 24f * scale, 0f);
                for (int b = 1; b < 6; b++) if (roots[l][b] != null) roots[l][b].render(scale);
                GL11.glPopMatrix();
            } else for (int b = 0; b < 6; b++) if (roots[l][b] != null) roots[l][b].render(scale);
        }
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }
}
