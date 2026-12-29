package com.valier.magic.confluence.automata;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.valier.magic.ValierMagic;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.alchemy.AlchemyTiles;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.block.ItemBlockNamed;
import com.valier.magic.embers.Content;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Automata's content (1.4, Embers' part): the Spirit Lantern and Embers' spirit jobs. */
public final class AutomataContent {

    private AutomataContent() {}

    public static Block lantern;
    /** Lantern ages by meta: MV (2) to UHV (9). */
    public static final String[] AGES = { "mv", "hv", "ev", "iv", "luv", "zpm", "uv", "uhv" };

    /** preInit. */
    public static void register() {
        lantern = Content.block(new BlockSpiritLantern("spirit_lantern"), ItemBlockNamed.class);
        lantern.setCreativeTab(ConfluenceContent.TAB);
        GameRegistry.registerTileEntity(TileSpiritLantern.class, ValierMagic.MODID + ".spirit_lantern");
        Companions.register();
        AutomatonBlocks.register();
        Automata.registerJob(Aspect.VICIO, Aspect.COPPER, new Courier());
        Automata.registerJob(Aspect.OCTANS, Aspect.COPPER, new EmberSpirits.Pourer());
        Automata.registerJob(Aspect.FORNAX, Aspect.DAWNSTONE, new EmberSpirits.Stoker());
        Automata.registerJob(Aspect.HOROLOGIUM, Aspect.IRON, new EmberSpirits.Hand());
        Automata.registerJob(Aspect.EVORSIO, Aspect.LEAD, new EmberSpirits.Breaker());
    }

    /** init: recipes; WAILA's entity lines for automata and the companion. */
    public static void init() {
        crafting();
        if (cpw.mods.fml.common.Loader.isModLoaded("Waila")) cpw.mods.fml.common.event.FMLInterModComms
            .sendMessage("Waila", "register", "com.valier.magic.confluence.compat.AutomataWaila.callbackRegister");
    }

    /** The lantern's and the bell's recipes, and the automata's. */
    static void crafting() {
        ItemStack glass = new ItemStack(AthanorContent.emberglass), q = new ItemStack(ConfluenceContent.crystal);
        com.valier.magic.embers.recipe.EmbersRecipes
            .shaped(new ItemStack(Companions.bell), "DGD", "GQG", " D ", 'D', "plateDawnstone", 'G', glass, 'Q', q);
        String[] plates = { "plateAluminium", "plateStainlessSteel", "plateTitanium", "plateTungstenSteel", "plateHSSG",
            "plateNaquadahAlloy", "plateNeutronium", "plateCosmicNeutronium" };
        String[] circuits = { "circuitGood", "circuitAdvanced", "circuitData", "circuitElite", "circuitMaster",
            "circuitUltimate", "circuitSuperconductor", "circuitInfinite" };
        for (int m = 0; m < AGES.length; m++) com.valier.magic.embers.recipe.EmbersRecipes
            .shaped(new ItemStack(lantern, 1, m), "PGP", "GCG", "PGP", 'P', plates[m], 'G', glass, 'C', circuits[m]);
        AutomatonBlocks.crafting();
    }

    /** The Spirit Lantern block; meta = age - 2. */
    public static final class BlockSpiritLantern extends BlockContainer {

        @Override
        public int getRenderType() {
            return com.valier.magic.confluence.ArtHooks.renderType();
        }

        private IIcon[] icons;

        BlockSpiritLantern(String name) {
            super(Material.iron);
            setBlockName("valiermagic." + name);
            setHardness(2f);
            setResistance(10f);
            setStepSound(soundTypeMetal);
            setLightLevel(0.7f);
            setHarvestLevel("pickaxe", 1);
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) {
            return new TileSpiritLantern();
        }

        @Override
        public int damageDropped(int meta) {
            return meta;
        }

        @Override
        public boolean isOpaqueCube() {
            return false;
        }

        @Override
        public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase by, ItemStack s) {
            if (by instanceof EntityPlayer p && w.getTileEntity(x, y, z) instanceof TileSpiritLantern t)
                t.owner = p.getUniqueID();
        }

        @Override
        public void onNeighborBlockChange(World w, int x, int y, int z, Block b) {
            if (w.getTileEntity(x, y, z) instanceof TileSpiritLantern t) t.neighborChanged();
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
            float hz) {
            ItemStack held = p.getHeldItem();
            if (held == null || !(w.getTileEntity(x, y, z) instanceof TileSpiritLantern t)) return false;
            if (w.isRemote) return true;
            if (AlchemyTiles.saltAspect(held) != null) {
                p.inventory.setInventorySlotContents(p.inventory.currentItem, t.insertSalt(held));
                return true;
            }
            if (held.getItem() == AthanorContent.anima) {
                String why = t.bind();
                if (why == null
                    || !why.equals("valiermagic.lantern.why.salts") && !why.equals("valiermagic.lantern.why.bound")) {
                    held.stackSize--; // spent on a binding or a failed pair
                    if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
                }
                p.addChatMessage(new ChatComponentTranslation(why == null ? "valiermagic.lantern.bound" : why));
                if (why == null) com.valier.magic.codex.Codex.event(p, "confluence.lantern.bound");
                return true;
            }
            return false;
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void getSubBlocks(Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < AGES.length; i++) list.add(new ItemStack(item, 1, i));
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            icons = new IIcon[AGES.length];
            for (int i = 0; i < AGES.length; i++)
                icons[i] = reg.registerIcon("valiermagic:confluence/spirit_lantern_" + AGES[i]);
            blockIcon = icons[0];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            return icons[Math.max(0, Math.min(icons.length - 1, meta))];
        }
    }

    /**
     * The Courier (Vicio + Copper, MV): moves items from the inventory under the lantern into inventories in reach that
     * already hold that item (each target chest is its own filter), 4 items an age a second, 2 ember an item. It looks
     * for targets 64 blocks a wake and remembers up to 16.
     */
    public static final class Courier implements ISpiritJob {

        public static final double EMBER_PER_ITEM = 2;
        /** Self-tests: items moved. */
        public static long moved;

        @Override
        public String id() {
            return "confluence.courier";
        }

        @Override
        public int opens() {
            return 2;
        }

        @Override
        public int work(ILanternView l, long now) {
            World w = l.world();
            if (!(w.getTileEntity(l.x(), l.y() - 1, l.z()) instanceof IInventory src)) return 100;
            // what the source holds decides which inventories are targets (each target is its own filter)
            List<ItemStack> kinds = new ArrayList<>();
            for (int s = 0; s < src.getSizeInventory(); s++) {
                ItemStack st = src.getStackInSlot(s);
                if (st != null && !holdsIn(kinds, st)) kinds.add(st);
            }
            if (kinds.isEmpty()) return 60;
            List<int[]> targets = Automata
                .targets(l, "Targets", te -> te != src && te instanceof IInventory inv && holdsAny(inv, kinds));
            int budget = 4 * l.age(), did = 0;
            for (int s = 0; s < src.getSizeInventory() && did < budget; s++) {
                ItemStack st = src.getStackInSlot(s);
                if (st == null) continue;
                for (int[] t : targets) {
                    if (did >= budget || st.stackSize <= 0) break;
                    if (!w.blockExists(t[0], t[1], t[2])
                        || !(w.getTileEntity(t[0], t[1], t[2]) instanceof IInventory dst)
                        || dst == src) continue;
                    int put = Math.min(budget - did, st.stackSize);
                    if (!holds(dst, st)) continue;
                    if (!l.take(EMBER_PER_ITEM * put, 0, 0, true)) return 40; // waits for ember
                    int n = insert(dst, st, put);
                    if (n > 0) {
                        l.take(EMBER_PER_ITEM * n, 0, 0, false);
                        src.decrStackSize(s, n);
                        did += n;
                        moved += n;
                        st = src.getStackInSlot(s);
                        if (st == null) break;
                    }
                }
            }
            return did > 0 ? 20 : 40;
        }

        static boolean holdsIn(List<ItemStack> list, ItemStack like) {
            for (ItemStack s : list) if (s.isItemEqual(like) && ItemStack.areItemStackTagsEqual(s, like)) return true;
            return false;
        }

        /** Whether the inventory holds any of these (inventories of more than 216 slots are never targets). */
        static boolean holdsAny(IInventory inv, List<ItemStack> kinds) {
            int n = inv.getSizeInventory();
            if (n > 216) return false;
            for (int i = 0; i < n; i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s != null && holdsIn(kinds, s)) return true;
            }
            return false;
        }

        static boolean holds(IInventory inv, ItemStack like) {
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s != null && s.isItemEqual(like) && ItemStack.areItemStackTagsEqual(s, like)) return true;
            }
            return false;
        }

        /** Puts up to {@code n} of {@code like} into stacks of it that have room; returns how many went in. */
        static int insert(IInventory inv, ItemStack like, int n) {
            int left = n;
            for (int i = 0; i < inv.getSizeInventory() && left > 0; i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s == null || !s.isItemEqual(like) || !ItemStack.areItemStackTagsEqual(s, like)) continue;
                int room = Math.min(s.getMaxStackSize(), inv.getInventoryStackLimit()) - s.stackSize;
                int k = Math.min(room, left);
                if (k <= 0) continue;
                s.stackSize += k;
                left -= k;
            }
            if (left < n) inv.markDirty();
            return n - left;
        }
    }
}
