package com.valier.magic.fae.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;

import com.valier.magic.fae.look.FairyLook;

/**
 * A fae's gear, one 128x128 sheet a species, shared by both body builds: two pairs of wings (flat, both faces drawn,
 * the left ones mirrored), its headpiece and its prop. Wings sit in rows 0-24, the headpiece in rows 32-95, the prop in
 * rows 96-127; each headpiece and prop kind has its own boxes in its band, so a species' sheet holds only its own.
 * Units are texels (32 a block); the headpiece is built for the chibi's 16-texel head and scaled down for the slim.
 * Every box and its place on the sheet is in {@code docs/art-specs/phase2-fae-03.md}.
 */
public class ModelFairyGear extends ModelBase {

    final ModelRenderer wingUR, wingUL, wingLR, wingLL;
    final ModelRenderer[][] headpieces = new ModelRenderer[FairyLook.HEADPIECES.length][];
    final ModelRenderer[][] props = new ModelRenderer[FairyLook.PROPS.length][];
    /** Each prop's tilt in the hand (radians about x): upright props lean forward, hanging ones hang. */
    static final float[] PROP_TILT = { 0f, 1.1f, 0.75f, 0.9f, 0.9f, 0.75f, 0.75f };

    public ModelFairyGear() {
        textureWidth = 128;
        textureHeight = 128;
        // wings: the upper pair 24x24, the lower pair 18x18; the root is each texture's right edge (front face)
        wingUR = part(0, 0, -24, -20, 0, 24, 24, 0, false);
        wingUL = part(0, 0, 0, -20, 0, 24, 24, 0, true);
        wingLR = part(48, 0, -18, -2, 0, 18, 18, 0, false);
        wingLL = part(48, 0, 0, -2, 0, 18, 18, 0, true);
        // headpieces, in the head's frame (origin at the neck; the chibi's head is -8..8 across, -16..0 up)
        headpieces[FairyLook.NO_HEADPIECE] = new ModelRenderer[0];
        headpieces[FairyLook.CROWN] = new ModelRenderer[] { part(0, 32, -6, -22, -6, 12, 6, 12, false) };
        ModelRenderer brim = part(0, 32, -11, -18, -11, 22, 1, 22, false);
        ModelRenderer cone1 = at(part(0, 55, -6, -7, -6, 12, 7, 12, false), 0, -18, 0, -0.12f, 0, 0);
        ModelRenderer cone2 = at(part(48, 55, -4, -6, -4, 8, 6, 8, false), 0, -7, 0, -0.3f, 0, 0);
        ModelRenderer tip = at(part(80, 55, -2, -6, -2, 4, 6, 4, false), 0, -6, 0, -0.45f, 0, 0.1f);
        cone1.addChild(cone2);
        cone2.addChild(tip);
        ModelRenderer hatFlower = at(part(96, 32, -4, -4, 0, 8, 8, 0, false), -4, -21, -6.6f, 0, 0, 0);
        headpieces[FairyLook.WITCH_HAT] = new ModelRenderer[] { brim, cone1, hatFlower };
        headpieces[FairyLook.HOOD] = new ModelRenderer[] { part(0, 32, -10, -18, -10, 20, 18, 20, false),
            at(part(80, 32, -3, -3, -3, 6, 6, 6, false), 0, -16, 8, 0.55f, 0, 0) };
        headpieces[FairyLook.CAP] = new ModelRenderer[] { part(0, 32, -11, -23, -11, 22, 6, 22, false),
            at(part(88, 32, -2, -3, -2, 4, 3, 4, false), 0, -23, 0, 0, 0, 0) };
        headpieces[FairyLook.CIRCLET] = new ModelRenderer[] { part(0, 32, -10, -14, -10, 20, 4, 20, false),
            at(part(80, 32, -3, -6, 0, 6, 6, 0, false), 0, -11, -10.6f, 0, 0, 0) };
        headpieces[FairyLook.ANTENNAE] = new ModelRenderer[] {
            at(part(0, 32, -2, -12, 0, 4, 12, 0, false), -3, -16, -3, -0.25f, 0, -0.35f),
            at(part(0, 32, -2, -12, 0, 4, 12, 0, true), 3, -16, -3, -0.25f, 0, 0.35f) };
        headpieces[FairyLook.BLOOM] = new ModelRenderer[] {
            at(part(0, 32, -5, -5, 0, 10, 10, 0, false), -9, -13, -3, 0, 0.785f, 0),
            at(part(0, 32, -5, -5, 0, 10, 10, 0, false), -9, -13, -3, 0, -0.785f, 0) };
        headpieces[FairyLook.HALO] = new ModelRenderer[] {
            at(part(0, 32, -10, -10, 0, 20, 20, 0, false), 0, -11, 11, 0.1f, 0, 0) };
        // props, in the hand's frame, built upright (up the -y axis) from the fist
        props[FairyLook.NO_PROP] = new ModelRenderer[0];
        props[FairyLook.WAND] = new ModelRenderer[] { part(0, 96, -1, -12, -1, 2, 14, 2, false),
            at(part(8, 96, -4, -4, 0, 8, 8, 0, false), 0, -13, 0, 0, 0, 0) };
        props[FairyLook.LANTERN] = new ModelRenderer[] { part(40, 96, -2, -2, 0, 4, 3, 0, false),
            part(24, 96, -2, 1, -2, 4, 2, 4, false), part(0, 96, -3, 3, -3, 6, 7, 6, false) };
        props[FairyLook.MUSHROOM] = new ModelRenderer[] { part(0, 96, -1.5f, -7, -1.5f, 3, 8, 3, false),
            at(part(12, 96, -4.5f, -3, -4.5f, 9, 3, 9, false), 0, -7, 0, 0, 0, 0) };
        props[FairyLook.FLOWER] = new ModelRenderer[] { part(0, 96, -1, -14, -1, 2, 16, 2, false),
            at(part(8, 96, -5, -5, 0, 10, 10, 0, false), 0, -15, 0, 0, 0.785f, 0),
            at(part(8, 96, -5, -5, 0, 10, 10, 0, false), 0, -15, 0, 0, -0.785f, 0) };
        props[FairyLook.STAFF] = new ModelRenderer[] { part(0, 96, -1, -20, -1, 2, 28, 2, false),
            at(part(8, 96, -2, -6, -2, 4, 6, 4, false), 0, -20, 0, 0, 0, 0) };
        props[FairyLook.ORB] = new ModelRenderer[] { part(0, 96, -3, -7, -3, 6, 6, 6, false) };
    }

    private ModelRenderer part(int u, int v, float x, float y, float z, int w, int h, int d, boolean mirror) {
        ModelRenderer r = new ModelRenderer(this, u, v);
        r.mirror = mirror;
        r.addBox(x, y, z, w, h, d);
        return r;
    }

    private static ModelRenderer at(ModelRenderer r, float px, float py, float pz, float rx, float ry, float rz) {
        r.setRotationPoint(px, py, pz);
        r.rotateAngleX = rx;
        r.rotateAngleY = ry;
        r.rotateAngleZ = rz;
        return r;
    }

    /** Wings at the body's back, beating: fast while it flies, slower while it hovers ({@code beat} 0..1). */
    void poseWings(ModelFairy m, float time, float beat) {
        float speed = 0.55f + 0.45f * beat, amp = 0.32f + 0.18f * beat;
        float f = (float) Math.sin(time * speed), g = (float) Math.sin(time * speed - 0.5f);
        wingUR.setRotationPoint(-m.wingX, m.wingY, m.wingZ);
        wingUL.setRotationPoint(m.wingX, m.wingY, m.wingZ);
        wingLR.setRotationPoint(-m.wingX, m.wingY + 1, m.wingZ);
        wingLL.setRotationPoint(m.wingX, m.wingY + 1, m.wingZ);
        wingUR.rotateAngleY = 0.5f + amp * f;
        wingUL.rotateAngleY = -wingUR.rotateAngleY;
        wingLR.rotateAngleY = 0.45f + amp * g;
        wingLL.rotateAngleY = -wingLR.rotateAngleY;
        wingUR.rotateAngleZ = 0.12f;
        wingUL.rotateAngleZ = -0.12f;
        wingLR.rotateAngleZ = -0.1f;
        wingLL.rotateAngleZ = 0.1f;
    }

    void renderWings(float s) {
        wingUR.render(s);
        wingUL.render(s);
        wingLR.render(s);
        wingLL.render(s);
    }

    void renderHeadpiece(int kind, float s) {
        if (kind < 0 || kind >= headpieces.length) return;
        for (ModelRenderer r : headpieces[kind]) r.render(s);
    }

    void renderProp(int kind, float s) {
        if (kind <= 0 || kind >= props.length) return;
        org.lwjgl.opengl.GL11.glRotatef(PROP_TILT[kind] * (180f / (float) Math.PI), 1f, 0f, 0f);
        for (ModelRenderer r : props[kind]) r.render(s);
    }
}
