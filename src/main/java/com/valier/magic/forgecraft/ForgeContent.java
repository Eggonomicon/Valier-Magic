package com.valier.magic.forgecraft;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.valier.magic.ValierMagic;
import com.valier.magic.confluence.rite.Workings;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTier;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ItemForgedTool;
import com.valier.magic.embers.forged.ItemToolPart;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.hybrid.TileDawnstoneAnvil;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Forgecraft (Valier Magic 1.7): forged armour, shields, bows and crossbows built from parts, the felling axe and
 * scythe, a trait for every GT metal, mastery marks and the Grand Forge. Loaded by the Confluence module.
 * <p>
 * Names: items {@code valiermagic:forged_<piece>}, {@code armour_lining}, {@code armour_brace}, {@code forge_pattern},
 * {@code forged_ammo}, the tools {@code forged_felling_axe} and {@code forged_scythe}; blocks {@code forge_casing},
 * {@code forge_core}, {@code grand_forge}; icons {@code valiermagic:forgecraft/*}; lang {@code valiermagic.forge.*}
 * ({@code src/main/lang/forgecraft.lang}); config category {@code forgecraft}; entity id 45; self-tests
 * {@code forge.*}. Everything GregTech is in {@code forgecraft.gt}, reached through {@link ForgeBridge}.
 */
public final class ForgeContent {

    private ForgeContent() {}

    public static final CreativeTabs TAB = new CreativeTabs("valiermagic.forgecraft") {

        @Override
        public Item getTabIconItem() {
            return ForgedGear.ITEMS[ForgedGear.CHEST] != null ? ForgedGear.ITEMS[ForgedGear.CHEST]
                : Items.iron_chestplate;
        }
    };

    public static Block forgeCasing, forgeCore, forgeController;
    /** The anvil cores' ages (meta 0 ... 4): HV, IV, LuV, ZPM, UEV. */
    public static final int[] CORE_AGES = { ForgeAges.HV, ForgeAges.IV, ForgeAges.LUV, ForgeAges.ZPM, ForgeAges.UEV };
    /** Sample metals for the creative tab and NEI, low to high. */
    public static final List<String> SAMPLE_METALS = new ArrayList<>();

    /** Registers an item under its name (as {@code Content.item} would) on Forgecraft's tab. */
    static Item reg(Item i, String name) {
        i.setCreativeTab(TAB);
        GameRegistry.registerItem(i, name);
        return i;
    }

    /** preInit (from the Confluence module, after the Embers ages). */
    public static void register(Configuration config) {
        ForgeConfig.load(config);
        if (Loader.isModLoaded("gregtech")) {
            try {
                Class.forName("com.valier.magic.forgecraft.gt.GtForge")
                    .getMethod("install")
                    .invoke(null);
            } catch (ReflectiveOperationException e) {
                ForgeLog.LOG.error("Forgecraft: the GregTech bridge would not load", e);
            }
        }
        Item[] armour = new Item[4];
        for (int t = 0; t < 4; t++) armour[t] = ForgeBridge.get()
            .armourItem(t);
        ForgedGear.ITEMS[ForgedGear.HELMET] = reg(armour[0], "forged_helmet");
        ForgedGear.ITEMS[ForgedGear.CHEST] = reg(armour[1], "forged_chestplate");
        ForgedGear.ITEMS[ForgedGear.LEGS] = reg(armour[2], "forged_leggings");
        ForgedGear.ITEMS[ForgedGear.BOOTS] = reg(armour[3], "forged_boots");
        ForgedGear.ITEMS[ForgedGear.SHIELD] = reg(new ItemForgedShield(), "forged_shield");
        ForgedGear.ITEMS[ForgedGear.BOW] = reg(new ItemForgedBow(), "forged_bow");
        ForgedGear.ITEMS[ForgedGear.CROSSBOW] = reg(new ItemForgedCrossbow(), "forged_crossbow");
        ItemForgedAmmo.item = reg(new ItemForgedAmmo(), "forged_ammo");
        ItemLining.item = reg(new ItemLining(), "armour_lining");
        ItemBrace.item = reg(new ItemBrace(), "armour_brace");
        ItemForgePattern.item = reg(new ItemForgePattern(), "forge_pattern");
        ItemArmourCut.item = reg(new ItemArmourCut(), "armour_cut"); // 1.7.1
        ForgedTools.TOOLS[6] = reg(new ItemForgedTool(6), "forged_felling_axe");
        ForgedTools.TOOLS[7] = reg(new ItemForgedTool(7), "forged_scythe");
        forgeCasing = Content.block(new ForgeBlocks.Part("forge_casing", "grand_forge_casing"), null);
        forgeCore = Content.block(new ForgeBlocks.Core(), ForgeBlocks.CoreItem.class);
        forgeController = Content.block(new ForgeBlocks.Controller(), null);
        for (Block b : new Block[] { forgeCasing, forgeCore, forgeController }) b.setCreativeTab(TAB);
        Content.tile(TileGrandForge.class, "grand_forge");
        EntityRegistry
            .registerModEntity(EntityForgedArrow.class, "forged_arrow", 45, ValierMagic.instance, 64, 20, true);
        MetalTraits.register();
        // 1.7.1: forged armour plated in SpaceTime Astralite counts as Spacetime armour for Worldline (UMV)
        try {
            com.valier.magic.embers.umv.UmvEffects.Worldline.COUNTS_AS.add(ForgeContent::spacetimePlated);
        } catch (Throwable ignored) {} // the UMV age isn't in this build
        TileDawnstoneAnvil.EXTENSIONS.add(new ForgeAnvil());
        for (String m : new String[] { "Bronze", "Iron", "Dawnstone", "Steel", "Aluminium", "StainlessSteel",
            "Titanium", "TungstenSteel", "Sunsteel", "Astralite", "NovaAlloy", "CosmicSunsteel" }) SAMPLE_METALS.add(m);
        ItemToolPart.FORGE_SAMPLES.addAll(SAMPLE_METALS);
    }

    /** init: events and the crafting-table recipes. */
    public static void init() {
        RegaliaPowers.init();
        MinecraftForge.EVENT_BUS.register(ForgeEvents.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(ForgeEvents.INSTANCE);
        stamps();
        linings();
    }

    /** postInit: traits from the platform's material data, its machine recipes, ammo by metal. */
    public static void postInit() {
        ForgeAges.clear(); // the later ages have added their metals
        ForgeBridge.get()
            .traits();
        ForgeBridge.get()
            .recipes();
        ammo();
        ForgeResearch.register();
    }

    /** Every mod's recipes exist: the braces copy GT's frames. */
    public static void loadComplete() {
        ForgeBridge.get()
            .lateRecipes();
    }

    /** The metals Forgecraft makes parts of: the Stamper's, each age's GT plate metal and alloy, the assembled ones. */
    public static List<String> metals() {
        Set<String> s = new LinkedHashSet<>();
        for (String m : ForgeAges.CAST_METALS) s.add(m);
        for (int t = 1; t < ForgeAges.AGES; t++) {
            s.add(Workings.GT_MAT[t]);
            s.add(Workings.ALLOY[t]);
        }
        s.addAll(ForgedMaterials.assembledMetals());
        List<String> out = new ArrayList<>();
        for (String m : s) if (m != null && ForgedMaterials.known(m) && ForgeAges.age(m) >= 0) out.add(m);
        return out;
    }

    /** Part stamps for the new kinds, from caminite blend, fired in a furnace (each shape unlike the others). */
    static void stamps() {
        Object[][] shapes = { { ToolParts.HEAD_FELLING, "BBB", "BB " }, { ToolParts.HEAD_SCYTHE, "BBB", "  B" },
            { ToolParts.PLATING_HELMET, "BBB", "B B" }, { ToolParts.PLATING_CHEST, "B B", "BBB", "BBB" },
            { ToolParts.PLATING_LEGS, "BBB", "B B", "B B" }, { ToolParts.PLATING_BOOTS, "B B", "B B" },
            { ToolParts.SHIELD_PLATE, "BBB", "BBB", " B " }, { ToolParts.LIMBS, "B  ", " B ", "B  " } };
        for (Object[] sh : shapes) {
            int k = (Integer) sh[0];
            Object[] r = new Object[sh.length + 1];
            System.arraycopy(sh, 1, r, 0, sh.length - 1);
            r[sh.length - 1] = 'B';
            r[sh.length] = new ItemStack(Content.blendCaminite);
            GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ForgedTier.partStampRaw, 1, k), r));
            GameRegistry.addSmelting(
                new ItemStack(ForgedTier.partStampRaw, 1, k),
                new ItemStack(ForgedTier.partStamp, 1, k),
                0.35f);
        }
    }

    /** The wool lining (Steam) and the Ashen lining (EV, from Ashen Cloth); sealed linings are the platform's. */
    static void linings() {
        Regalia.recipes();
        // 1.7.1: the armour cuts, paper patterns: Knight (an iron plate's outline), Robed (a cloth's), Mage (a
        // feather's)
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                ItemArmourCut.of(ForgedGear.CUT_KNIGHT),
                " P ",
                "PIP",
                " P ",
                'P',
                Items.paper,
                'I',
                "ingotIron"));
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                ItemArmourCut.of(ForgedGear.CUT_ROBED),
                " P ",
                "PWP",
                " P ",
                'P',
                Items.paper,
                'W',
                "blockWool"));
        GameRegistry.addRecipe( // Mage: Robed's robe under a wide hat (a feather's outline)
            new ShapedOreRecipe(
                ItemArmourCut.of(ForgedGear.CUT_MAGE),
                " P ",
                "PFP",
                " P ",
                'P',
                Items.paper,
                'F',
                Items.feather));
        if (Content.shardEmber != null) GameRegistry.addRecipe(
            new ShapedOreRecipe(
                ItemArmourCut.of(ForgedGear.CUT_ASTERWING),
                " P ",
                "PSP",
                " P ",
                'P',
                Items.paper,
                'S',
                Content.shardEmber));
        GameRegistry.addRecipe(
            new ShapedOreRecipe(ItemLining.of(ItemLining.WOOL), "S S", "WWW", 'S', Items.string, 'W', "blockWool"));
        // 1.7.1: dyeing armour in a crafting grid (the plate; with a gold nugget the trim, with a string the cloth)
        net.minecraftforge.oredict.RecipeSorter.register(
            "valiermagic:forge_dye",
            RecipeForgeDye.class,
            net.minecraftforge.oredict.RecipeSorter.Category.SHAPELESS,
            "after:minecraft:shapeless");
        GameRegistry.addRecipe(new RecipeForgeDye());
        Item ashen = com.valier.magic.embers.ev.EvContent.ashenCloth;
        if (ashen != null) GameRegistry.addRecipe(
            new ShapedOreRecipe(
                ItemLining.of(ItemLining.ASHEN),
                "ACA",
                'A',
                new ItemStack(ashen),
                'C',
                ItemLining.of(ItemLining.WOOL)));
    }

    /** Arrows (a GT arrowhead, a stick, a feather: 4) and bolts (a GT bolt, a stick, a feather: 2), by metal. */
    static void ammo() {
        int n = 0;
        for (String m : metals()) {
            if (!OreDictionary.getOres("toolHeadArrow" + m)
                .isEmpty()) {
                GameRegistry.addRecipe(
                    new ShapedOreRecipe(
                        ItemForgedAmmo.of(ItemForgedAmmo.ARROW, m, 4),
                        "H",
                        "S",
                        "F",
                        'H',
                        "toolHeadArrow" + m,
                        'S',
                        "stickWood",
                        'F',
                        Items.feather));
                n++;
            }
            if (!OreDictionary.getOres("bolt" + m)
                .isEmpty()) {
                GameRegistry.addRecipe(
                    new ShapedOreRecipe(
                        ItemForgedAmmo.of(ItemForgedAmmo.BOLT, m, 2),
                        "B",
                        "S",
                        "F",
                        'B',
                        "bolt" + m,
                        'S',
                        "stickWood",
                        'F',
                        Items.feather));
                n++;
            }
        }
        ammoRecipes = n;
        ForgeLog.LOG.info("Forgecraft: {} arrow and bolt recipes", n);
    }

    /** The SpaceTime Astralite plating of the UMV age (Workings' UMV alloy). */
    public static final String SPACETIME = "SpaceTimeAstralite";

    /** A working forged armour piece plated in SpaceTime Astralite. */
    public static boolean spacetimePlated(net.minecraft.item.ItemStack s) {
        if (!ForgedGear.isArmour(s) || ForgedGear.isBroken(s)) return false;
        PieceStats st = ForgedGear.stats(s);
        return st != null && SPACETIME.equals(st.face);
    }

    /** Self-tests: ammo recipes. */
    public static int ammoRecipes;

    static void serverStopped() {
        RegaliaControls.serverStopped();
        ForgeWork.clear();
        ForgeEvents.clear();
    }
}
