package com.valier.magic.confluence.gear;

import net.minecraft.item.Item;
import net.minecraftforge.common.MinecraftForge;

import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.embers.Content;

import cpw.mods.fml.common.FMLCommonHandler;

/** Combined gear's items (1.3, Embers' part): Confluence Plate, the weapons, the Gauntlet and its plates. */
public final class GearContent {

    private GearContent() {}

    public static Item helmet, chestplate, leggings, boots, blade, glaive, bow, gauntlet, plate;

    /** preInit. */
    public static void register() {
        helmet = tab(Content.item(new ItemConfluencePlate(0)));
        chestplate = tab(Content.item(new ItemConfluencePlate(1)));
        leggings = tab(Content.item(new ItemConfluencePlate(2)));
        boots = tab(Content.item(new ItemConfluencePlate(3)));
        blade = tab(Content.item(new ConfluenceWeapons.Blade("confluence_blade", false)));
        glaive = tab(Content.item(new ConfluenceWeapons.Blade("confluence_glaive", true)));
        bow = tab(Content.item(new ConfluenceWeapons.Bow("confluence_bow")));
        gauntlet = tab(Content.item(new ItemConfluenceGauntlet()));
        plate = tab(Content.item(new ItemGauntletPlate()));
        InvocationItems.register();
        Homeward.register();
        EmberBaubles.register();
    }

    /** init: the Forces and the set and trait events. */
    public static void init() {
        ConfluenceForces.register();
        GearRecipes.crafting();
        InvocationItems.crafting();
        baubleRecipes();
        com.valier.magic.embers.recipe.EmbersRecipes.shaped(
            new net.minecraft.item.ItemStack(Homeward.waymarkStone),
            "OEO",
            "EQE",
            "OEO",
            'O',
            new net.minecraft.item.ItemStack(net.minecraft.init.Blocks.obsidian),
            'E',
            new net.minecraft.item.ItemStack(net.minecraft.init.Items.ender_pearl),
            'Q',
            new net.minecraft.item.ItemStack(ConfluenceContent.crystal));
        MinecraftForge.EVENT_BUS.register(ConfluenceArmour.INSTANCE);
        MinecraftForge.EVENT_BUS.register(GearMining.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(ConfluenceArmour.INSTANCE);
    }

    static void baubleRecipes() {
        net.minecraft.item.ItemStack q = new net.minecraft.item.ItemStack(ConfluenceContent.crystal),
            glass = new net.minecraft.item.ItemStack(com.valier.magic.confluence.athanor.AthanorContent.emberglass);
        com.valier.magic.embers.recipe.EmbersRecipes.shaped(
            new net.minecraft.item.ItemStack(EmberBaubles.signet),
            " D ",
            "SQS",
            " D ",
            'D',
            "plateDawnstone",
            'S',
            "plateStarmetal",
            'Q',
            q);
        com.valier.magic.embers.recipe.EmbersRecipes.shaped(
            new net.minecraft.item.ItemStack(EmberBaubles.vial),
            "GRG",
            "GQG",
            " G ",
            'G',
            glass,
            'R',
            "ringStainlessSteel",
            'Q',
            q);
        com.valier.magic.embers.recipe.EmbersRecipes.shaped(
            new net.minecraft.item.ItemStack(EmberBaubles.orrery),
            "LAL",
            "SCS",
            "LAL",
            'L',
            new net.minecraft.item.ItemStack(net.minecraft.init.Items.leather),
            'A',
            new net.minecraft.item.ItemStack(com.valier.magic.confluence.alchemy.AlchemyContent.ampoule),
            'S',
            "plateStainlessSteel",
            'C',
            "circuitAdvanced");
        com.valier.magic.embers.recipe.EmbersRecipes.shaped(
            new net.minecraft.item.ItemStack(EmberBaubles.charm),
            "TKT",
            "KCK",
            "TKT",
            'T',
            "plateTitanium",
            'K',
            new net.minecraft.item.ItemStack(com.valier.magic.confluence.athanor.AthanorContent.kindledCore, 1, 3),
            'C',
            "circuitData");
        com.valier.magic.embers.recipe.EmbersRecipes.shaped(
            new net.minecraft.item.ItemStack(EmberBaubles.runeCharm),
            "TCT",
            "CKC",
            "TCT",
            'T',
            "plateTungstenSteel",
            'C',
            "circuitElite",
            'K',
            new net.minecraft.item.ItemStack(com.valier.magic.confluence.athanor.AthanorContent.kindledCore, 1, 4));
    }

    static Item tab(Item i) {
        i.setCreativeTab(ConfluenceContent.TAB);
        return i;
    }
}
