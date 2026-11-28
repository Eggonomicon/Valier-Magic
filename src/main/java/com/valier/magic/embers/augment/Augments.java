package com.valier.magic.embers.augment;

import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.RecipeSorter;

import com.valier.magic.embers.Content;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketRecipes;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

/**
 * Embers' augments on the core socket framework, and Embers' way of preparing hosts in the crafting grid until the
 * Dawnstone Anvil and Inferno Forge exist:
 * <ul>
 * <li>tool, weapon or armour + Ancient Motive Core = the host takes heat (as Embers does it, at level 0);</li>
 * <li>host full of heat + (level + 1) Ember Crystals = tempered to the next level, which opens a socket.</li>
 * </ul>
 */
public final class Augments {

    private Augments() {}

    public static SocketType superheater, blastingCore;

    /** preInit, after the items exist. */
    public static void registerTypes(Item superheaterItem, Item blastingCoreItem) {
        superheater = SocketTypes.register(
            new SocketType("embers.superheater", SocketKind.AUGMENT, superheaterItem, new SuperheaterEffect()));
        blastingCore = SocketTypes.register(
            new SocketType("embers.blasting_core", SocketKind.AUGMENT, blastingCoreItem, new BlastingCoreEffect()));
    }

    /** init: the grid recipes for hosts. */
    public static void hostRecipes() {
        RecipeSorter.register(
            "valiermagic:embers_heat",
            EnableHeat.class,
            RecipeSorter.Category.SHAPELESS,
            "after:minecraft:shapeless");
        RecipeSorter.register(
            "valiermagic:embers_temper",
            Temper.class,
            RecipeSorter.Category.SHAPELESS,
            "after:minecraft:shapeless");
        SocketRecipes.add(new EnableHeat());
        SocketRecipes.add(new Temper());
    }

    /** Ember Crystals a host needs to be tempered from its current level. */
    public static int crystalsToTemper(ItemStack host) {
        return SocketHosts.level(host) + 1;
    }

    /** Host + Ancient Motive Core: the host learns to take heat. */
    public static final class EnableHeat extends SocketRecipes.HostRecipe {

        @Override
        protected boolean acceptsHost(ItemStack host) {
            return SocketHosts.isHostItem(host) && !SocketHosts.hasHeat(host);
        }

        @Override
        protected boolean acceptsOthers(ItemStack host, List<ItemStack> others) {
            return others.size() == 1 && others.get(0)
                .getItem() == Content.ancientMotiveCore;
        }

        @Override
        protected boolean apply(ItemStack out, List<ItemStack> others) {
            return SocketHosts.enableHeat(out);
        }
    }

    /** Host full of heat + Ember Crystals: one level up. */
    public static final class Temper extends SocketRecipes.HostRecipe {

        @Override
        protected boolean acceptsHost(ItemStack host) {
            return SocketHosts.canTemper(host);
        }

        @Override
        protected boolean acceptsOthers(ItemStack host, List<ItemStack> others) {
            if (others.size() != crystalsToTemper(host)) return false;
            for (ItemStack s : others) if (s.getItem() != Content.crystalEmber) return false;
            return true;
        }

        @Override
        protected boolean apply(ItemStack out, List<ItemStack> others) {
            return SocketHosts.temper(out);
        }
    }
}
