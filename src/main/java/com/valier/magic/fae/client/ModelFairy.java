package com.valier.magic.fae.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;

import com.valier.magic.fae.look.FairyLook;

/**
 * A fae's body, in one of two builds (the user's choice between them is {@code fairy.model}): the <b>chibi</b>, its
 * head
 * about as big as its body (a 128x64 skin), and the <b>slim</b>, thinner and more realistic (a 64x64 skin). Both are
 * drawn at 32 texels a block, the pack's own block density, and stand about 1.1 blocks tall. Model units are texels,
 * y down, the origin at the neck. The wings, headpiece and prop are the gear sheet's ({@link ModelFairyGear}), the same
 * for both builds; this model says where they attach.
 * <p>
 * Every box and its place on the skin is listed in {@code docs/art-specs/phase2-fae-03.md} (the artist's spec).
 */
public class ModelFairy extends ModelBase {

    public final boolean slim;
    final ModelRenderer head, hair, hairTail, torso, skirt, armR, armL, legR, legL;
    /** Where the wings attach (the upper back, either side of the spine), from the neck. */
    final float wingX, wingY, wingZ;
    /** The hand, down the arm from the shoulder; the headpiece's scale (the gear is drawn for the chibi's head). */
    final float handY, headScale;
    /** From the feet up to the neck. */
    final float neckHeight;

    public ModelFairy(boolean slim) {
        this.slim = slim;
        if (!slim) {
            textureWidth = 128;
            textureHeight = 64;
            head = part(0, 0, -8, -16, -8, 16, 16, 16, 0f, 0, 0, 0, false);
            hair = part(64, 0, -8, -16, -8, 16, 16, 16, 1.0f, 0, 0, 0, false);
            hairTail = part(0, 47, -6, -10, 8, 12, 14, 2, 0f, 0, 0, 0, false);
            torso = part(0, 32, -4, 0, -3, 8, 9, 6, 0f, 0, 0, 0, false);
            skirt = part(28, 32, -7, 0, -6, 14, 7, 12, 0f, 0, 7, 0, false);
            armR = part(80, 32, -2, -1, -2, 4, 9, 4, 0f, -6, 1, 0, false);
            armL = part(80, 32, -2, -1, -2, 4, 9, 4, 0f, 6, 1, 0, true);
            legR = part(96, 32, -2, 0, -2, 4, 8, 4, 0f, -2, 11, 0, false);
            legL = part(96, 32, -2, 0, -2, 4, 8, 4, 0f, 2, 11, 0, true);
            wingX = 1.5f;
            wingY = 2f;
            wingZ = 3f;
            handY = 7f;
            headScale = 1f;
            neckHeight = 19f;
        } else {
            textureWidth = 64;
            textureHeight = 64;
            head = part(0, 0, -5, -10, -5, 10, 10, 10, 0f, 0, 0, 0, false);
            hair = part(0, 20, -5, -10, -5, 10, 10, 10, 0.6f, 0, 0, 0, false);
            hairTail = part(40, 0, -4, -6, 5, 8, 14, 2, 0f, 0, 0, 0, false);
            torso = part(40, 20, -3, 0, -2, 6, 12, 4, 0f, 0, 0, 0, false);
            skirt = part(0, 40, -5, 0, -4, 10, 11, 8, 0f, 0, 9, 0, false);
            armR = part(36, 40, -1.5f, -1, -1.5f, 3, 12, 3, 0f, -4.5f, 1, 0, false);
            armL = part(36, 40, -1.5f, -1, -1.5f, 3, 12, 3, 0f, 4.5f, 1, 0, true);
            legR = part(48, 40, -1.5f, 0, -1.5f, 3, 14, 3, 0f, -1.5f, 12, 0, false);
            legL = part(48, 40, -1.5f, 0, -1.5f, 3, 14, 3, 0f, 1.5f, 12, 0, true);
            wingX = 1f;
            wingY = 3f;
            wingZ = 2f;
            handY = 10f;
            headScale = 10f / 16f;
            neckHeight = 26f;
        }
    }

    private ModelRenderer part(int u, int v, float x, float y, float z, int w, int h, int d, float inflate, float px,
        float py, float pz, boolean mirror) {
        ModelRenderer r = new ModelRenderer(this, u, v);
        r.mirror = mirror;
        r.addBox(x, y, z, w, h, d, inflate);
        r.setRotationPoint(px, py, pz);
        return r;
    }

    /**
     * Poses the body for {@code time} (ticks, with the fae's own seed added): legs dangling, arms by the look's pose,
     * the head turned by {@code headYaw} (radians) and nodding a little.
     */
    void pose(FairyLook look, float time, float headYaw) {
        float sway = (float) Math.sin(time * 0.09f);
        head.rotateAngleY = headYaw;
        head.rotateAngleX = 0.06f * (float) Math.sin(time * 0.07f);
        head.rotateAngleZ = 0.04f * sway;
        copy(head, hair);
        copy(head, hairTail);
        legR.rotateAngleX = 0.18f + 0.14f * sway;
        legL.rotateAngleX = 0.08f - 0.14f * sway;
        legR.rotateAngleZ = 0.06f;
        legL.rotateAngleZ = -0.06f;
        float arm = 0.08f * (float) Math.sin(time * 0.11f);
        switch (look.pose) {
            case FairyLook.TOGETHER -> { // hands together in front (the second reference picture)
                armR.rotateAngleX = -0.55f;
                armL.rotateAngleX = -0.55f;
                armR.rotateAngleY = -0.45f;
                armL.rotateAngleY = 0.45f;
                armR.rotateAngleZ = 0f;
                armL.rotateAngleZ = 0f;
            }
            case FairyLook.HOLD -> { // the right hand holds its prop out; the left floats
                armR.rotateAngleX = -0.75f + arm * 0.5f;
                armR.rotateAngleY = 0.1f;
                armR.rotateAngleZ = 0.05f;
                armL.rotateAngleX = 0.1f + arm;
                armL.rotateAngleY = 0f;
                armL.rotateAngleZ = -0.25f;
            }
            default -> { // arms out a little, as if keeping balance in the air
                armR.rotateAngleX = 0.05f + arm;
                armL.rotateAngleX = 0.05f - arm;
                armR.rotateAngleY = 0f;
                armL.rotateAngleY = 0f;
                armR.rotateAngleZ = 0.3f;
                armL.rotateAngleZ = -0.3f;
            }
        }
    }

    static void copy(ModelRenderer from, ModelRenderer to) {
        to.rotateAngleX = from.rotateAngleX;
        to.rotateAngleY = from.rotateAngleY;
        to.rotateAngleZ = from.rotateAngleZ;
    }

    /** The skin's parts (the skin must be bound): head and hair, body, skirt, arms and legs. */
    void renderBody(float s, FairyLook look) {
        head.render(s);
        hair.render(s);
        if (look.longHair) hairTail.render(s);
        torso.render(s);
        skirt.render(s);
        armR.render(s);
        armL.render(s);
        legR.render(s);
        legL.render(s);
    }
}
