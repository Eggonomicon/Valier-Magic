package com.valier.magic.fae;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.fae.bower.BlockFaeBower;
import com.valier.magic.fae.bower.TileFaeBower;
import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.item.ItemFae;
import com.valier.magic.fae.item.ItemFaeDust;
import com.valier.magic.fae.item.ItemFaeLens;
import com.valier.magic.fae.item.ItemFairyNet;
import com.valier.magic.fae.wild.EntityWildFairy;
import com.valier.magic.fae.world.BlockFaeHollow;
import com.valier.magic.fae.world.ItemFaeHollow;

import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * The fae's blocks and items. Registry names {@code valiermagic:fae_*} (the fae themselves {@code valiermagic:fae}),
 * textures {@code valiermagic:fairy/...}, lang {@code src/main/lang/fae.lang}. Ore names: {@code dustFae} and
 * {@code dustFae<Species>} for the dust.
 */
public final class FaeContent {

    private FaeContent() {}

    public static BlockFaeBower bower;
    /** 1.9: the powered Bowers (the Arcane one only with Thaumcraft loaded; null otherwise). */
    public static BlockFaeBower bowerArcane, bowerElectric;
    public static BlockFaeHollow hollow;
    public static ItemFae fae;
    public static ItemFaeDust dust;
    public static ItemFaeLens lens;
    public static ItemFairyNet net;
    /** The wild fairy's entity id (Valier Magic's ids: 0-2 Embers, 20-31 bosses, 39-52 others, 70-71 Hedgecraft). */
    public static final int ENTITY_WILD_FAE = 80;

    public static final CreativeTabs TAB = new CreativeTabs("valiermagic.fairy") {

        @Override
        public Item getTabIconItem() {
            return Item.getItemFromBlock(bower);
        }
    };

    /** preInit. */
    public static void register() {
        bower = new BlockFaeBower();
        bower.setCreativeTab(TAB);
        GameRegistry.registerBlock(bower, "fairy_bower");
        if (cpw.mods.fml.common.Loader.isModLoaded("Thaumcraft")) {
            bowerArcane = new BlockFaeBower(TileFaeBower.ARCANE);
            bowerArcane.setCreativeTab(TAB);
            GameRegistry.registerBlock(bowerArcane, "fairy_bower_arcane");
        }
        bowerElectric = new BlockFaeBower(TileFaeBower.ELECTRIC);
        bowerElectric.setCreativeTab(TAB);
        GameRegistry.registerBlock(bowerElectric, "fairy_bower_electric");
        hollow = new BlockFaeHollow();
        hollow.setCreativeTab(TAB);
        GameRegistry.registerBlock(hollow, ItemFaeHollow.class, "fairy_hollow");
        fae = new ItemFae();
        fae.setCreativeTab(TAB);
        GameRegistry.registerItem(fae, "fairy");
        dust = new ItemFaeDust();
        dust.setCreativeTab(TAB);
        GameRegistry.registerItem(dust, "fairy_dust");
        lens = new ItemFaeLens();
        lens.setCreativeTab(TAB);
        GameRegistry.registerItem(lens, "fairy_lens");
        net = new ItemFairyNet();
        net.setCreativeTab(TAB);
        GameRegistry.registerItem(net, "fairy_net");
        // tracked within 64 blocks, a position every 3 ticks (the client interpolates), no velocity packets
        EntityRegistry.registerModEntity(
            EntityWildFairy.class,
            "wild_fairy",
            ENTITY_WILD_FAE,
            com.valier.magic.ValierMagic.instance,
            64,
            3,
            false);
        // renamed from "valiermagic.fae.bower" (4 Dec): saved Bowers load under the old id too
        GameRegistry
            .registerTileEntityWithAlternatives(TileFaeBower.class, "valiermagic.fairy.bower", "valiermagic.fae.bower");
        if (bowerArcane != null) GameRegistry
            .registerTileEntity(com.valier.magic.fae.bower.TileFaeBowerArcane.class, "valiermagic.fairy.bower_arcane");
        GameRegistry.registerTileEntity(
            com.valier.magic.fae.bower.TileFaeBowerElectric.class,
            "valiermagic.fairy.bower_electric");
        for (FaeSpecies s : FaeSpecies.all()) {
            ItemStack d = new ItemStack(dust, 1, s.index);
            OreDictionary.registerOre("dustFairy", d);
            OreDictionary.registerOre("dustFairy" + Character.toUpperCase(s.key.charAt(0)) + s.key.substring(1), d);
        }
    }

    public static ItemStack dust(FaeSpecies s, int n) {
        return new ItemStack(dust, n, s.index);
    }
}
