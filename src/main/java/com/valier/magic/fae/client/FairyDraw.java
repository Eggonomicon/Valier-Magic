package com.valier.magic.fae.client;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.valier.magic.fae.look.FairyLook;

/**
 * Draws one fae with its feet at the current origin, facing the way the caller has turned it (the same draw for a wild
 * fae and the fae round a Bower): the body from its build's skin, then the wings, headpiece and prop from the species'
 * gear sheet. About twenty boxes from display lists; no state kept between calls.
 */
public final class FairyDraw {

    private FairyDraw() {}

    static final ModelFairy CHIBI = new ModelFairy(false), SLIM = new ModelFairy(true);
    static final ModelFairyGear GEAR = new ModelFairyGear();
    static final float S = 1f / 32f;
    private static final Map<String, ResourceLocation> TEX = new HashMap<>();

    static ResourceLocation tex(String path) {
        ResourceLocation r = TEX.get(path);
        if (r == null) {
            r = new ResourceLocation("valiermagic", path);
            TEX.put(path, r);
        }
        return r;
    }

    public static ModelFairy model(int variant) {
        return variant == FairyLook.SLIM ? SLIM : CHIBI;
    }

    /**
     * One fae. {@code time} is in ticks with the fae's own seed added (its wingbeat and sway), {@code headYaw} turns
     * its
     * head (radians), {@code beat} 0 hovering to 1 flying fast.
     */
    public static void draw(FairyLook look, int variant, float time, float headYaw, float beat) {
        ModelFairy m = model(variant);
        m.pose(look, time, headYaw);
        GEAR.poseWings(m, time, beat);
        Minecraft mc = Minecraft.getMinecraft();
        GL11.glPushMatrix();
        GL11.glScalef(-1f, -1f, 1f);
        GL11.glTranslatef(0f, -m.neckHeight * S, 0f);
        mc.renderEngine.bindTexture(tex(look.skin(variant)));
        m.renderBody(S, look);
        mc.renderEngine.bindTexture(tex(look.gear()));
        GEAR.renderWings(S);
        if (look.headpiece != FairyLook.NO_HEADPIECE) {
            GL11.glPushMatrix();
            m.head.postRender(S);
            GL11.glScalef(m.headScale, m.headScale, m.headScale);
            GEAR.renderHeadpiece(look.headpiece, S);
            GL11.glPopMatrix();
        }
        if (look.prop != FairyLook.NO_PROP) {
            GL11.glPushMatrix();
            m.armR.postRender(S);
            GL11.glTranslatef(0f, m.handY * S, -0.5f * S);
            GEAR.renderProp(look.prop, S);
            GL11.glPopMatrix();
        }
        GL11.glPopMatrix();
    }
}
