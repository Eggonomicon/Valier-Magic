package com.valier.magic.sorcery.athanor;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.athanor.AthanorMode;
import com.valier.magic.confluence.athanor.AthanorRecipe;
import com.valier.magic.confluence.athanor.AthanorRecipes;
import com.valier.magic.confluence.athanor.AthanorRecipesEmbers;
import com.valier.magic.confluence.athanor.IAthanorCondition;
import com.valier.magic.confluence.athanor.IAthanorView;
import com.valier.magic.confluence.item.ItemMeta;
import com.valier.magic.confluence.rite.Workings;
import com.valier.magic.sorcery.fluid.StarFractions;
import com.valier.magic.sorcery.item.ItemComponent;
import com.valier.magic.sorcery.item.ItemConstellationPaper;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.sorcery.sky.Discovery;
import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Sorcery's part of the Athanor (1.2):
 * <ul>
 * <li>the <b>Starlight Lens Hatch</b> ({@link TileLensHatch});</li>
 * <li><b>Distillation</b> (circuit 3): a Rock Crystal of any size into one salt of a constellation, or 250 mB of its
 * fraction into four (Dawn for the major five, Dusk for the weak seven, Midnight for the minor four). A Constellation
 * Paper in an input bus picks the constellation and is never used up. It runs only at night, while that constellation
 * is in the sky over the lens hatch; the aspect's age sets the coil it needs;</li>
 * <li><b>Attunement Lattices</b> (Conjunction): four of an age's alloy plates, two star salts and Quintessence make the
 * starlight attunement of a piece of Confluence gear (1.3), as Kindled Cores are its ember core.</li>
 * </ul>
 */
public final class SorceryAthanor {

    private SorceryAthanor() {}

    public static BlockLensHatch lensHatch;
    public static BlockStarRetort retort;
    public static ItemMeta lattice;

    /** preInit. */
    public static void register() {
        lensHatch = new BlockLensHatch();
        GameRegistry.registerBlock(lensHatch, "starlight_lens_hatch");
        GameRegistry.registerTileEntity(TileLensHatch.class, "valiermagic.starlight_lens_hatch");
        retort = new BlockStarRetort();
        GameRegistry.registerBlock(retort, "star_retort");
        GameRegistry.registerTileEntity(TileStarRetort.class, "valiermagic.star_retort");
        lattice = new ItemMeta("attunement_lattice", "lattice_", AthanorContent.COILS) {

            @Override
            @SuppressWarnings({ "rawtypes", "unchecked" })
            public void addInformation(ItemStack st, net.minecraft.entity.player.EntityPlayer p, List lines,
                boolean adv) {
                String a = st.hasTagCompound() ? st.getTagCompound()
                    .getString("Aspect") : "";
                if (!a.isEmpty()) lines.add(
                    StatCollector.translateToLocalFormatted(
                        "valiersorcery.lattice.aspect",
                        StatCollector.translateToLocal("valiermagic.aspect." + a)));
            }
        };
        lattice.setCreativeTab(ConfluenceContent.TAB);
        GameRegistry.registerItem(lattice, "attunement_lattice");
    }

    /** An Attunement Lattice of an age (LV = 1) and a star aspect. */
    public static ItemStack lattice(int age, Aspect a) {
        ItemStack s = new ItemStack(lattice, 1, age - 1);
        NBTTagCompound t = new NBTTagCompound();
        t.setString("Aspect", a.id);
        s.setTagCompound(t);
        return s;
    }

    /** postInit (GT's ore names and Embers' Athanor content exist). */
    public static void recipes() {
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(lensHatch),
                " L ",
                "PCP",
                " H ",
                'L',
                ItemComponent.make(ItemComponent.GLASS_LENS, 1),
                'P',
                "plateSteel",
                'C',
                "circuitBasic",
                'H',
                new ItemStack(AthanorContent.casing)));
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(retort),
                "GLG",
                "GBG",
                "PCP",
                'G',
                "blockGlass",
                'L',
                ItemComponent.make(ItemComponent.GLASS_LENS, 1),
                'B',
                net.minecraft.init.Items.glass_bottle,
                'P',
                "plateSteel",
                'C',
                "circuitBasic"));
        for (Aspect a : Aspect.values()) {
            if (a.art != Aspect.Art.STAR) continue;
            Constellation c = Constellations.byName(a.id);
            if (c == null) continue;
            ItemStack paper = ItemConstellationPaper.of(c);
            IAthanorCondition sky = new UnderItsSky(c);
            AthanorRecipes.add(
                new AthanorRecipe("sorcery.distill." + a.id, AthanorMode.DISTILLATION).coil(a.age)
                    .ticks(200)
                    .costs(0, DISTILL_STARLIGHT, 0)
                    .in("crystalRock", 1)
                    .in(paper, 0)
                    .out(AthanorRecipesEmbers.salt(a, 1))
                    .when(sky));
            AthanorRecipes.add(
                new AthanorRecipe("sorcery.distill." + a.id + ".fraction", AthanorMode.DISTILLATION).coil(a.age)
                    .ticks(200)
                    .costs(0, DISTILL_STARLIGHT, 0)
                    .in(paper, 0)
                    .in(new FluidStack(fraction(c), FRACTION_MB))
                    .out(AthanorRecipesEmbers.salt(a, 4))
                    .when(sky));
            for (int t = 1; t <= 13; t++) AthanorRecipes.add(
                new AthanorRecipe("sorcery.lattice." + t + "." + a.id, AthanorMode.CONJUNCTION).coil(t)
                    .ticks(200)
                    .costs(ember(t) / 16, ember(t) / 48, quint(t) / 2)
                    .in("plate" + Workings.ALLOY[t], 4)
                    .in(AthanorRecipesEmbers.salt(a, 1), 2)
                    .out(lattice(t, a)));
        }
    }

    public static final double DISTILL_STARLIGHT = 200;
    public static final int FRACTION_MB = 250;

    /** The fraction that holds a constellation's light. */
    public static Fluid fraction(Constellation c) {
        return switch (c.kind) {
            case MAJOR -> StarFractions.dawn;
            case WEAK -> StarFractions.dusk;
            default -> StarFractions.midnight;
        };
    }

    static double ember(int t) {
        return ConfluenceConfig.workEmber * Math.pow(4, t - 1);
    }

    static int quint(int t) {
        return (int) Math.min(Integer.MAX_VALUE / 4, ConfluenceConfig.quintBase * (1L << (t - 1)));
    }

    /** Distillation's rule: at night, with its constellation in tonight's sky, over a lens hatch that sees the sky. */
    public static final class UnderItsSky implements IAthanorCondition {

        public final Constellation c;

        public UnderItsSky(Constellation c) {
            this.c = c;
        }

        @Override
        public String blocked(IAthanorView a) {
            ChunkCoordinates l = a.lensHatch();
            if (l == null) return "valiersorcery.athanor.why.lens";
            World w = a.world();
            if (com.valier.magic.sorcery.realm.RealmSky.under(w, l.posX, l.posY, l.posZ)) return null; // a Realm Lens
            if (!a.skyAboveLens()) return "valiersorcery.athanor.why.sky";
            if (Gathering.rate(w, SkyEvents.seed(w), l.posX, l.posY, l.posZ, 1) <= 0)
                return "valiersorcery.athanor.why.day";
            if (!Discovery.tonight(w)
                .contains(c)) return "valiersorcery.athanor.why.not_tonight";
            return null;
        }
    }
}
