package com.valier.magic.sorcery.confluence;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.ValierMagic;
import com.valier.magic.sorcery.confluence.boss.EntityAuroraSerpent;
import com.valier.magic.sorcery.confluence.boss.EntityBossBolt;
import com.valier.magic.sorcery.confluence.boss.EntityCinderWarden;
import com.valier.magic.sorcery.confluence.boss.EntityConfluenceBoss;
import com.valier.magic.sorcery.confluence.boss.EntityDissonant;
import com.valier.magic.sorcery.confluence.boss.EntityForgeFather;
import com.valier.magic.sorcery.confluence.boss.EntityHollowColossus;
import com.valier.magic.sorcery.confluence.boss.EntityStarfallenKnight;
import com.valier.magic.sorcery.confluence.boss.EntityStarless;
import com.valier.magic.sorcery.confluence.boss.EntityTwinLight;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Sorcery's side of the Confluence Circles (1.1): star inlays, the sky rites, the Callings and their bosses. Called
 * from {@link com.valier.magic.sorcery.SorceryModule}. Entity ids 20 to 39 are Sorcery's (Embers keeps 0 to 19).
 */
public final class SorceryConfluence {

    private SorceryConfluence() {}

    public static BlockStarInlay starInlay;
    public static ItemBossTrophy trophy;
    public static ItemRiteFocus focus;

    public static void preInit(Configuration config) {
        ConfluenceConfig.load(config);
        starInlay = new BlockStarInlay();
        GameRegistry.registerBlock(starInlay, BlockStarInlay.ItemStarInlay.class, "star_inlay");
        trophy = new ItemBossTrophy();
        GameRegistry.registerItem(trophy, "boss_trophy");
        focus = new ItemRiteFocus();
        GameRegistry.registerItem(focus, "rite_focus");
        for (int i = 0; i < ItemBossTrophy.ORES.length; i++)
            OreDictionary.registerOre(ItemBossTrophy.ORES[i], new ItemStack(trophy, 1, i));

        Object mod = ValierMagic.instance;
        int id = 20;
        EntityRegistry.registerModEntity(EntityCinderWarden.class, "boss_cinder_warden", id++, mod, 96, 2, true);
        EntityRegistry
            .registerModEntity(EntityStarfallenKnight.class, "boss_starfallen_knight", id++, mod, 96, 2, true);
        EntityRegistry.registerModEntity(EntityTwinLight.class, "boss_twin_light", id++, mod, 96, 2, true);
        EntityRegistry.registerModEntity(EntityHollowColossus.class, "boss_hollow_colossus", id++, mod, 96, 2, true);
        EntityRegistry.registerModEntity(EntityDissonant.class, "boss_dissonant", id++, mod, 96, 2, true);
        EntityRegistry.registerModEntity(EntityStarless.class, "boss_starless", id++, mod, 96, 2, true);
        EntityRegistry.registerModEntity(EntityAuroraSerpent.class, "boss_aurora_serpent", id++, mod, 128, 2, true);
        EntityRegistry.registerModEntity(EntityForgeFather.class, "boss_forge_father", id++, mod, 96, 2, true);
        EntityRegistry.registerModEntity(EntityBossBolt.class, "boss_bolt", id++, mod, 64, 5, true);
        // 1.5: the realm's star bosses (ids after the bolt's, so saved worlds keep theirs)
        EntityRegistry.registerModEntity(
            com.valier.magic.sorcery.confluence.boss.EntityDimWarden.class,
            "boss_dim_warden",
            id++,
            mod,
            96,
            2,
            true);
        EntityRegistry.registerModEntity(
            com.valier.magic.sorcery.confluence.boss.EntityLastLight.class,
            "boss_last_light",
            id++,
            mod,
            96,
            2,
            true);

        MinecraftForge.EVENT_BUS.register(new Events());
        com.valier.magic.sorcery.confluence.sky.SkyRiteEvents sky = new com.valier.magic.sorcery.confluence.sky.SkyRiteEvents();
        MinecraftForge.EVENT_BUS.register(sky); // falls after Skyward
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(sky); // ticks, logins, dimension changes
        com.valier.magic.sorcery.ValierSorcery.NET.registerMessage(
            com.valier.magic.sorcery.confluence.sky.ClearskyMessage.Handler.class,
            com.valier.magic.sorcery.confluence.sky.ClearskyMessage.class,
            3,
            cpw.mods.fml.relauncher.Side.CLIENT);
    }

    public static void init() {
        ConfluenceRecipes.crafting();
        com.valier.magic.sorcery.confluence.rites.SorceryRites.register(); // the rites and the ring's starlight
    }

    public static void postInit() {
        ConfluenceRecipes.machines();
    }

    public static final class Events {

        /** A boss's minions (the Forge-Father's golems) drop nothing. */
        @SubscribeEvent
        public void onDrops(LivingDropsEvent e) {
            if (EntityConfluenceBoss.isMinion(e.entityLiving)) e.setCanceled(true);
        }
    }
}
