package com.valier.magic.confluence.client;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.valier.magic.confluence.automata.AutomatonParts;
import com.valier.magic.confluence.automata.EntityAutomaton;

/**
 * A mobile automaton: a biped construct at four fifths of a player's size, in its body's metal
 * (textures/entity/confluence/automaton_<body>.png, drawn by tools/gen_textures_automata.py).
 */
public final class RenderAutomaton extends RenderLiving {

    private final ResourceLocation[] textures = new ResourceLocation[AutomatonParts.BODIES.length];

    public RenderAutomaton() {
        super(new ModelBiped(0f), 0.35f);
        for (int i = 0; i < textures.length; i++) textures[i] = new ResourceLocation(
            "valiermagic",
            "textures/entity/confluence/automaton_" + AutomatonParts.BODIES[i].name + ".png");
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(0.8f, 0.8f, 0.8f);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        int i = e instanceof EntityAutomaton a ? a.bodyShown() : 0;
        return textures[Math.max(0, Math.min(textures.length - 1, i))];
    }
}
