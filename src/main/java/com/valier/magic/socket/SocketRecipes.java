package com.valier.magic.socket;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.RecipeSorter;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;

/**
 * Crafting-grid socket work, until the schools' own stations take over (the Dawnstone Anvil for augments, an attunement
 * altar for gems); both will write the same NBT.
 * <ul>
 * <li>{@link Socket}: a host with a free socket + one Steam-tier socketable = the host with it socketed.</li>
 * <li>{@link Unsocket}: a host whose last socketed item is Steam tier + a GregTech hammer = the host without it, and
 * the item goes back to the player (the hammer takes its usual wear).</li>
 * <li>Anything above Steam tier is socketed and taken out at a school's station that costs ember and starlight (the
 * Socketing Table).</li>
 * <li>{@link HostRecipe}: a base for a school's own host recipes (Embers: an Ancient Motive Core lets a host take heat;
 * ember crystals temper it).</li>
 * </ul>
 */
public final class SocketRecipes {

    private SocketRecipes() {}

    public static final SocketRecipes.Events EVENTS = new Events();

    public static void register() {
        RecipeSorter
            .register("valiermagic:socket", Socket.class, RecipeSorter.Category.SHAPELESS, "after:minecraft:shapeless");
        RecipeSorter.register(
            "valiermagic:unsocket",
            Unsocket.class,
            RecipeSorter.Category.SHAPELESS,
            "after:minecraft:shapeless");
        add(new Socket());
        add(new Unsocket());
    }

    @SuppressWarnings("unchecked")
    public static void add(IRecipe r) {
        CraftingManager.getInstance()
            .getRecipeList()
            .add(r);
    }

    /** The grid's non-empty stacks. */
    static List<ItemStack> stacks(InventoryCrafting inv) {
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null) l.add(s);
        }
        return l;
    }

    public static boolean isHammer(ItemStack s) {
        if (s == null) return false;
        for (int id : OreDictionary.getOreIDs(s))
            if ("craftingToolHardHammer".equals(OreDictionary.getOreName(id))) return true;
        return false;
    }

    /** Host + socketable. */
    public static final class Socket implements IRecipe {

        private static ItemStack[] find(InventoryCrafting inv) {
            List<ItemStack> l = stacks(inv);
            if (l.size() != 2) return null;
            for (int i = 0; i < 2; i++) {
                ItemStack host = l.get(i), gem = l.get(1 - i);
                // the grid only does Steam-tier socketables; anything higher goes to the Socketing Table
                if (SocketTypes.of(gem) != null && SocketHosts.tierOf(gem) == 0 && SocketHosts.canInsert(host, gem))
                    return new ItemStack[] { host, gem };
            }
            return null;
        }

        @Override
        public boolean matches(InventoryCrafting inv, World w) {
            return find(inv) != null;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack[] f = find(inv);
            if (f == null) return null;
            ItemStack out = f[0].copy();
            return SocketHosts.insert(out, f[1]) ? out : null;
        }

        @Override
        public int getRecipeSize() {
            return 2;
        }

        @Override
        public ItemStack getRecipeOutput() {
            return null;
        }
    }

    /** Host with something socketed + GregTech hammer. */
    public static final class Unsocket implements IRecipe {

        private static ItemStack findHost(InventoryCrafting inv) {
            List<ItemStack> l = stacks(inv);
            if (l.size() != 2) return null;
            for (int i = 0; i < 2; i++) {
                ItemStack host = l.get(i), hammer = l.get(1 - i);
                if (isHammer(hammer) && SocketHosts.lastTier(host) == 0) return host;
            }
            return null;
        }

        @Override
        public boolean matches(InventoryCrafting inv, World w) {
            return findHost(inv) != null;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack host = findHost(inv);
            if (host == null) return null;
            ItemStack out = host.copy();
            return SocketHosts.removeLast(out) != null ? out : null;
        }

        @Override
        public int getRecipeSize() {
            return 2;
        }

        @Override
        public ItemStack getRecipeOutput() {
            return null;
        }
    }

    /**
     * A school's host recipe: exactly one host plus other items. The host is the one stack {@link #acceptsHost}
     * accepts; the rest must satisfy {@link #acceptsOthers}. The others are used up as in any recipe.
     */
    public abstract static class HostRecipe implements IRecipe {

        protected abstract boolean acceptsHost(ItemStack host);

        protected abstract boolean acceptsOthers(ItemStack host, List<ItemStack> others);

        /** Changes {@code out} (a copy of the host); false if it can't be done after all. */
        protected abstract boolean apply(ItemStack out, List<ItemStack> others);

        /** One example output for NEI-less displays; may be null. */
        @Override
        public ItemStack getRecipeOutput() {
            return null;
        }

        private ItemStack[] split(InventoryCrafting inv, List<ItemStack> others) {
            List<ItemStack> l = stacks(inv);
            if (l.size() < 2) return null;
            ItemStack host = null;
            for (ItemStack s : l) {
                if (host == null && acceptsHost(s)) host = s;
                else others.add(s);
            }
            if (host == null || !acceptsOthers(host, others)) return null;
            return new ItemStack[] { host };
        }

        @Override
        public boolean matches(InventoryCrafting inv, World w) {
            return split(inv, new ArrayList<>()) != null;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            List<ItemStack> others = new ArrayList<>();
            ItemStack[] h = split(inv, others);
            if (h == null) return null;
            ItemStack out = h[0].copy();
            return apply(out, others) ? out : null;
        }

        @Override
        public int getRecipeSize() {
            return 9;
        }
    }

    /** Gives the unsocketed item back to the player. */
    public static final class Events {

        private Events() {}

        @SubscribeEvent
        public void crafted(PlayerEvent.ItemCraftedEvent e) {
            if (e.player == null || e.player.worldObj.isRemote || !(e.craftMatrix instanceof InventoryCrafting inv))
                return;
            if (!new Unsocket().matches(inv, e.player.worldObj)) return;
            ItemStack host = Unsocket.findHost(inv);
            if (host == null) return;
            ItemStack back = SocketHosts.removeLast(host.copy());
            if (back != null) give(e.player, back);
        }

        static void give(EntityPlayer p, ItemStack s) {
            if (!p.inventory.addItemStackToInventory(s)) p.dropPlayerItemWithRandomChoice(s, false);
        }
    }

    /** Self-tests: runs a recipe on a grid of the given stacks without a player. */
    public static ItemStack craft(IRecipe r, ItemStack... grid) {
        InventoryCrafting inv = grid(grid);
        return r.matches(inv, null) ? r.getCraftingResult(inv) : null;
    }

    /** Self-tests: what the game's own recipe list makes from these stacks in a crafting grid. */
    public static ItemStack craftAny(World w, ItemStack... grid) {
        return CraftingManager.getInstance()
            .findMatchingRecipe(grid(grid), w);
    }

    private static InventoryCrafting grid(ItemStack... grid) {
        InventoryCrafting inv = new InventoryCrafting(new net.minecraft.inventory.Container() {

            @Override
            public boolean canInteractWith(EntityPlayer p) {
                return true;
            }

            @Override
            public void onCraftMatrixChanged(IInventory i) {}
        }, 3, 3);
        for (int i = 0; i < grid.length; i++) inv.setInventorySlotContents(i, grid[i]);
        return inv;
    }
}
