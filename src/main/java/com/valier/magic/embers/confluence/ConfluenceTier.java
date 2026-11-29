package com.valier.magic.embers.confluence;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Page;
import com.valier.magic.codex.Unlock;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersTier;
import com.valier.magic.embers.codex.EmbersResearch;
import com.valier.magic.embers.hybrid.BlockHybrid;
import com.valier.magic.embers.item.ItemSimple;
import com.valier.magic.embers.recipe.EmbersRecipes;
import com.valier.magic.test.SelfTests;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;

/**
 * Batch 4 (EV), the Confluence pieces both arts share, built by Embers: the Confluence Codex (the one book), the
 * Celestial Socketing Altar (socket tiers V and up) and the Astral Forge (ember and starlight, celestial parts and a
 * dearer Sunsteel route). Loaded by name as an age ({@link EmbersTier}).
 */
public class ConfluenceTier implements EmbersTier {

    public static Item confluenceCodex, celestialCore;
    public static Block astralForge, astralEdge, celestialAltar;

    @Override
    public void register(Configuration config) {
        confluenceCodex = Content.item(new ItemConfluenceCodex());
        celestialCore = Content.item(new ItemSimple("celestial_core", "aspectus_iron"));
        astralForge = Content.block(new BlockAstralForge(), null);
        astralEdge = Content.block(new BlockAstralForge.Edge(), null);
        celestialAltar = Content.block(
            new BlockHybrid(
                Material.iron,
                "celestial_socketing_altar",
                "celestial_socketing_altar",
                "table_parts",
                TileCelestialSocketingAltar::new),
            null);
        Content.tile(TileAstralForge.class, "astral_forge");
        Content.tile(TileCelestialSocketingAltar.class, "celestial_socketing_altar");
    }

    static String plate(String name, String fallback) {
        return EmbersRecipes.ore("plate" + name, fallback);
    }

    @Override
    public void init() {
        String ev = OrePrefixes.circuit.get(Materials.EV)
            .toString();
        String sun = plate("Sunsteel", "plateTitanium"),
            star = plate("Starmetal", plate("Duskmetal", "plateDawnstone"));
        EmbersRecipes.shaped(
            new ItemStack(astralForge),
            "SPS",
            "RHR",
            "SCS",
            'S',
            sun,
            'P',
            star,
            'R',
            Content.receiver,
            'H',
            ItemList.Hull_EV.get(1),
            'C',
            ev);
        EmbersRecipes.shaped(
            new ItemStack(celestialAltar),
            "CTC",
            "SHS",
            "CXC",
            'C',
            celestialCore,
            'T',
            Content.socketingTable,
            'S',
            sun,
            'H',
            ItemList.Hull_EV.get(1),
            'X',
            ev);
        // the Confluence Codex: from the Ancient Codex (the Astral Tome turns into it when used)
        GameRegistry.addShapelessRecipe(new ItemStack(confluenceCodex), new ItemStack(Content.codex));
    }

    @Override
    public void postInit() {
        // Astral Forge recipes: celestial parts, and Sunsteel dearer than the blast furnace's
        String sun = plate("Sunsteel", "plateTitanium");
        TileAstralForge.RECIPES.add(
            new TileAstralForge.Recipe(
                new ItemStack(celestialCore),
                8000,
                400,
                300,
                sun,
                2,
                "gemAquamarine",
                1,
                Content.crystalEmber,
                1));
        List<ItemStack> sunIngots = OreDictionary.getOres("ingotSunsteel");
        if (!sunIngots.isEmpty() && !OreDictionary.getOres("ingotStarmetal")
            .isEmpty()) {
            ItemStack out = sunIngots.get(0)
                .copy();
            out.stackSize = 2;
            TileAstralForge.RECIPES.add(
                new TileAstralForge.Recipe(
                    out,
                    6000,
                    300,
                    400,
                    "ingotDawnstone",
                    1,
                    "ingotStarmetal",
                    1,
                    "ingotTitanium",
                    1));
        }
        // research, on the Confluence tab (EV column)
        Codex
            .research(
                "confluence.codex",
                EmbersResearch.CONFLUENCE,
                -2,
                0,
                new ItemStack(confluenceCodex),
                "item.valiermagic.confluence_codex.name")
            .round()
            .requires("basics.codex")
            .unlock(Unlock.seen(new ItemStack(confluenceCodex)))
            .pages(Page.text("valiermagic.research.confluence.codex.1"));
        Codex
            .research(
                "confluence.astral_forge",
                EmbersResearch.CONFLUENCE,
                10,
                -2,
                new ItemStack(astralForge),
                "tile.valiermagic.astral_forge.name")
            .round()
            .requires("confluence.hybrid_sets", "basics.ev")
            .unlock(Unlock.seen(new ItemStack(astralForge)))
            .pages(
                Page.text("valiermagic.research.confluence.astral_forge.1"),
                Page.note("valiermagic.research.confluence.astral_forge.note"),
                Page.recipe(new ItemStack(astralForge)));
        Codex
            .research(
                "confluence.celestial_altar",
                EmbersResearch.CONFLUENCE,
                12,
                -1,
                new ItemStack(celestialAltar),
                "tile.valiermagic.celestial_socketing_altar.name")
            .round()
            .requires("confluence.astral_forge")
            .unlock(Unlock.seen(new ItemStack(celestialAltar)))
            .pages(
                Page.text("valiermagic.research.confluence.celestial_altar.1"),
                Page.recipe(new ItemStack(celestialAltar)));
    }

    /** Dev client: the Astral Forge and the Celestial Socketing Altar on a brick floor. */
    @Override
    public void devShots() {
        com.valier.magic.client.dev.DevClient.add(new com.valier.magic.client.dev.DevClient.Shot() {

            @Override
            public String file() {
                return "embers-ev-2-confluence.png";
            }

            @Override
            public void build(net.minecraft.world.WorldServer w, net.minecraft.entity.player.EntityPlayerMP p, int x,
                int y, int z) {
                w.setWorldTime(6000);
                for (int dx = -4; dx <= 4; dx++) for (int dz = -2; dz <= 4; dz++) w.setBlock(
                    x + dx,
                    y - 1,
                    z + dz,
                    (dx + dz & 1) == 0 ? Content.archaicBricks : Content.caminiteBricks,
                    0,
                    3);
                w.setBlock(x - 1, y, z + 2, astralForge, 0, 3);
                BlockAstralForge.placeEdges(w, x - 1, y, z + 2);
                w.setBlock(x + 3, y, z + 1, celestialAltar, 0, 3);
                w.setBlock(x + 3, y, z + 3, Content.socketingTable, 0, 3);
            }

            @Override
            public boolean client(net.minecraft.client.Minecraft mc, int t, int x, int y, int z) {
                com.valier.magic.client.dev.DevClient.camera(mc, x + 1.0, y + 3.0, z - 3.5, 0F, 28F);
                return t >= 120 && mc.theWorld.getBlock(x - 1, y, z + 2) == astralForge || t >= 300;
            }
        });
    }

    @Override
    public void selfTests() {
        SelfTests.register("embers.confluence", ConfluenceTests.Step::new);
    }
}
