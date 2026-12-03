package com.valier.magic.confluence.delving;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.rite.Workings;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.recipe.EmbersRecipes;
import com.valier.magic.socket.SocketHosts;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * The Delving Wand (Valier Magic 1.6, Embers' part of the Confluence): a mining wand with shapes, Steam to UXV.
 * <p>
 * Names: item {@code valiermagic:delving_wand} (damage = tier), icons {@code valiermagic:confluence/delving_wand*},
 * lang {@code valiermagic.delving.*} ({@code src/main/lang/delving.lang}), config category {@code delving}, network
 * channel {@code vm_delving}, self-tests {@code delving.*}.
 */
public final class DelvingContent {

    private DelvingContent() {}

    public static Item wand;

    /** preInit. */
    public static void register(Configuration config) {
        DelvingConfig.load(config);
        wand = Content.item(new ItemDelvingWand());
        wand.setCreativeTab(ConfluenceContent.TAB);
        // its power is its tier: no sockets, infusions or augments (and so no Starbore or Evorsio area mining on top)
        SocketHosts.NOT_HOSTS.add(wand);
        DelvingNet.register();
    }

    /** init: events and recipes. */
    public static void init() {
        MinecraftForge.EVENT_BUS.register(DelvingJobs.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(DelvingJobs.INSTANCE);
        recipes();
    }

    static void recipes() {
        // Steam: Dawnstone (Embers' Mixer) round an Ember Crystal, on bronze rods
        EmbersRecipes.shaped(
            ItemDelvingWand.of(0),
            " PC",
            " RP",
            "R  ",
            'P',
            "plateDawnstone",
            'C',
            new ItemStack(Content.crystalEmber),
            'R',
            "stickBronze");
        // each GT age: the wand before it, that age's Kindled Core and alloy plates; the shape and charge stay
        for (int t = 1; t < ItemDelvingWand.AGES; t++) {
            String plate = "plate" + Workings.ALLOY[t];
            GameRegistry.addRecipe(
                new UpgradeRecipe(
                    ItemDelvingWand.of(t),
                    t,
                    " K ",
                    "PWP",
                    " P ",
                    'K',
                    new ItemStack(AthanorContent.kindledCore, 1, t - 1),
                    'P',
                    plate,
                    'W',
                    ItemDelvingWand.of(t - 1)));
        }
    }

    /** A tier-up: the result keeps the wand's NBT (shape and charge). */
    public static final class UpgradeRecipe extends ShapedOreRecipe {

        public final int age;

        public UpgradeRecipe(ItemStack out, int age, Object... recipe) {
            super(out, recipe);
            this.age = age;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting grid) {
            ItemStack out = getRecipeOutput().copy();
            for (int i = 0; i < grid.getSizeInventory(); i++) {
                ItemStack s = grid.getStackInSlot(i);
                if (ItemDelvingWand.is(s) && s.hasTagCompound()) {
                    out.setTagCompound(
                        (NBTTagCompound) s.getTagCompound()
                            .copy());
                    break;
                }
            }
            return out;
        }
    }
}
