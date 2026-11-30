package com.valier.magic.sorcery.confluence.client;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import com.valier.magic.embers.client.RenderGolem;
import com.valier.magic.sorcery.confluence.boss.EntityAuroraSerpent;
import com.valier.magic.sorcery.confluence.boss.EntityBossBolt;
import com.valier.magic.sorcery.confluence.boss.EntityCinderWarden;
import com.valier.magic.sorcery.confluence.boss.EntityDissonant;
import com.valier.magic.sorcery.confluence.boss.EntityForgeFather;
import com.valier.magic.sorcery.confluence.boss.EntityHollowColossus;
import com.valier.magic.sorcery.confluence.boss.EntityStarfallenKnight;
import com.valier.magic.sorcery.confluence.boss.EntityStarless;
import com.valier.magic.sorcery.confluence.boss.EntityTwinLight;

import cpw.mods.fml.client.registry.RenderingRegistry;

/** Client registration for Sorcery's 1.1 entities (called from Sorcery's ClientProxy). */
public final class ConfluenceClient {

    private ConfluenceClient() {}

    public static void init() {
        // golem-built: Embers' Ancient Golem model (same mod, MIT) with their own textures and scale
        RenderingRegistry.registerEntityRenderingHandler(
            EntityCinderWarden.class,
            new RenderBoss(new RenderGolem.Model(), "cinder_warden", 1.6f));
        RenderingRegistry.registerEntityRenderingHandler(
            EntityHollowColossus.class,
            new RenderBoss(new RenderGolem.Model(), "hollow_colossus", 2.6f));
        // biped-built
        RenderingRegistry.registerEntityRenderingHandler(
            EntityStarfallenKnight.class,
            new RenderBoss(new ModelBiped(0f), "starfallen_knight", 1.35f));
        RenderingRegistry.registerEntityRenderingHandler(
            EntityStarless.class,
            new RenderBoss(new ModelBiped(0f), "starless", 1.5f, 1.5f, 1.5f, true));
        RenderingRegistry.registerEntityRenderingHandler(
            EntityForgeFather.class,
            new RenderBoss(new ModelBiped(0f), "forge_father", 1.9f, 1.5f, 1.9f, false));
        // floating
        RenderingRegistry.registerEntityRenderingHandler(EntityTwinLight.class, new RenderTwin());
        RenderingRegistry.registerEntityRenderingHandler(
            EntityDissonant.class,
            new RenderBoss(new ModelOrb(true), "dissonant", 1.4f));
        RenderingRegistry.registerEntityRenderingHandler(EntityAuroraSerpent.class, new RenderSerpent());
        RenderingRegistry.registerEntityRenderingHandler(EntityBossBolt.class, new RenderBossBolt());
        // 1.5: the realm's star bosses
        RenderingRegistry.registerEntityRenderingHandler(
            com.valier.magic.sorcery.confluence.boss.EntityDimWarden.class,
            new RenderBoss(new ModelBiped(0f), "dim_warden", 1.4f));
        RenderingRegistry.registerEntityRenderingHandler(
            com.valier.magic.sorcery.confluence.boss.EntityLastLight.class,
            new RenderBoss(new ModelOrb(true), "last_light", 1.8f));
    }

    /** The Twin Lights: one orb model, the texture of each twin's art. */
    static final class RenderTwin extends RenderBoss {

        private final ResourceLocation star = new ResourceLocation(
            "valiermagic",
            "textures/entity/sorcery/twin_star.png");

        RenderTwin() {
            super(new ModelOrb(false), "twin_ember", 1.2f);
        }

        @Override
        protected ResourceLocation getEntityTexture(Entity e) {
            return e instanceof EntityTwinLight t && t.art() == 2 ? star : tex;
        }
    }
}
