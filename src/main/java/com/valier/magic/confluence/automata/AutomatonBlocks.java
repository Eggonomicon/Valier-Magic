package com.valier.magic.confluence.automata;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.ValierMagic;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.block.ItemBlockNamed;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.recipe.EmbersRecipes;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.automata.ItemAutomatonAnima;

import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The automata's blocks (1.4): the Automaton Bench (a body and a kindled anima become a folded automaton, for ember),
 * the Workplace Marker (a worker's box: 17, 33 or 65 blocks) and the Automaton Dock ({@link TileAutomatonDock}).
 */
public final class AutomatonBlocks {

    private AutomatonBlocks() {}

    public static Block bench, marker, dock;
    /** Ember the bench spends on an automaton, per age of its body. */
    public static final double BENCH_EMBER_PER_AGE = 1000;

    /** preInit (from {@link AutomataContent#register}). */
    public static void register() {
        AutomatonParts.body = Content.item(new AutomatonParts.ItemAutomatonBody("automaton_body"));
        AutomatonParts.body.setCreativeTab(ConfluenceContent.TAB);
        AutomatonParts.automaton = Content.item(new AutomatonParts.ItemAutomaton("automaton"));
        AutomatonParts.automaton.setCreativeTab(ConfluenceContent.TAB);
        bench = Content.block(new BlockBench("automaton_bench"), null);
        bench.setCreativeTab(ConfluenceContent.TAB);
        marker = Content.block(new BlockWorkplaceMarker("workplace_marker"), ItemBlockNamed.class);
        marker.setCreativeTab(ConfluenceContent.TAB);
        dock = Content.block(new BlockDock("automaton_dock"), null);
        dock.setCreativeTab(ConfluenceContent.TAB);
        GameRegistry.registerTileEntity(TileBench.class, ValierMagic.MODID + ".automaton_bench");
        GameRegistry.registerTileEntity(TileAutomatonDock.class, ValierMagic.MODID + ".automaton_dock");
        EntityRegistry.registerModEntity(EntityAutomaton.class, "automaton", 41, ValierMagic.instance, 64, 3, true);
        Roster.Events ev = new Roster.Events();
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(ev);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(ev);
        // escorts' sockets work for their owner while they are out
        for (int i = 0; i < 4; i++) {
            final int n = i;
            com.valier.magic.socket.SocketEvents.EXTRA_HOSTS.add(p -> EntityAutomaton.escortStack(p, n));
        }
        EmberKinds.register();
    }

    /** init: recipes. */
    public static void crafting() {
        ItemStack glass = new ItemStack(AthanorContent.emberglass);
        for (int i = 0; i < AutomatonParts.BODIES.length; i++) {
            AutomatonParts.Body b = AutomatonParts.BODIES[i];
            EmbersRecipes.shaped(
                new ItemStack(AutomatonParts.body, 1, i),
                "PGP",
                "PCP",
                "P P",
                'P',
                "plate" + b.alloy,
                'G',
                glass,
                'C',
                b.circuit);
        }
        EmbersRecipes.shaped(
            new ItemStack(bench),
            "PPP",
            "CTC",
            "P P",
            'P',
            "plateSunsteel",
            'C',
            "circuitData",
            'T',
            new ItemStack(Blocks.crafting_table));
        String[][] markers = { { "plateSunsteel", "circuitData" }, { "plateDawnforgedSteel", "circuitMaster" },
            { "plateEventide", "circuitSuperconductor" } };
        for (int m = 0; m < 3; m++) EmbersRecipes.shaped(
            new ItemStack(marker, 1, m),
            " G ",
            "GCG",
            " P ",
            'G',
            glass,
            'C',
            markers[m][1],
            'P',
            markers[m][0]);
        EmbersRecipes.shaped(
            new ItemStack(dock),
            "PCP",
            "GHG",
            "PCP",
            'P',
            "plateSunsteel",
            'C',
            "circuitData",
            'G',
            glass,
            'H',
            new ItemStack(Blocks.chest));
    }

    // ---- the bench

    public static final class TileBench extends TileBase implements IEmberStorage, IEmberPacketTarget {

        ItemStack body, anima;
        /** Self-tests: automata made. */
        public static long made;

        public TileBench() {
            ember = new EmberStorage(20_000);
        }

        @Override
        public String costPart() {
            return "Automata";
        }

        @Override
        protected int serverWork(long now) {
            return MagicScheduler.SLEEP;
        }

        @Override
        protected void onEmberChanged() {}

        @Override
        public double receivePacket(double amount) {
            return addEmber(amount, false);
        }

        @Override
        public boolean wantsPacket() {
            return getEmber() < getEmberCapacity();
        }

        /** Puts a body or a kindled anima in; returns the lang key why not, or null. */
        public String insert(ItemStack held) {
            if (held.getItem() == AutomatonParts.body) {
                if (body != null) return "valiermagic.automaton.bench.full";
                body = held.splitStack(1);
            } else if (held.getItem() instanceof ItemAutomatonAnima) {
                if (!ItemAutomatonAnima.isKindled(held)) return "valiermagic.automaton.why.unkindled";
                if (anima != null) return "valiermagic.automaton.bench.full";
                anima = held.splitStack(1);
            } else return "valiermagic.automaton.bench.what";
            markDirty();
            syncSoon();
            return null;
        }

        /** With a body and a kindled anima in and the ember for it, makes the automaton; else null. */
        public ItemStack assemble() {
            if (body == null || anima == null) return null;
            int bi = Math.max(0, Math.min(AutomatonParts.BODIES.length - 1, body.getItemDamage()));
            double cost = BENCH_EMBER_PER_AGE * AutomatonParts.BODIES[bi].age;
            if (getEmber() + 1e-9 < cost) return null;
            removeEmber(cost, false);
            ItemStack out = AutomatonParts.fold(
                bi,
                ItemAutomatonAnima.kind(anima),
                anima.getTagCompound()
                    .getString(AutomatonParts.EMBER));
            body = anima = null;
            made++;
            markDirty();
            syncSoon();
            return out;
        }

        /** Gives back what's in it (body first). */
        public ItemStack takeBack() {
            ItemStack s = body != null ? body : anima;
            if (body != null) body = null;
            else anima = null;
            if (s != null) {
                markDirty();
                syncSoon();
            }
            return s;
        }

        @Override
        public void wailaData(NBTTagCompound t) {
            t.setBoolean("Body", body != null);
            t.setBoolean("Anima", anima != null);
            super.wailaData(t);
        }

        @Override
        public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
            tip.add(
                StatCollector.translateToLocalFormatted(
                    "valiermagic.automaton.bench.holds",
                    StatCollector.translateToLocal(t.getBoolean("Body") ? "gui.yes" : "gui.no"),
                    StatCollector.translateToLocal(t.getBoolean("Anima") ? "gui.yes" : "gui.no")));
            super.wailaLines(t, tip, sneaking);
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            if (body != null) tag.setTag("BodyItem", body.writeToNBT(new NBTTagCompound()));
            if (anima != null) tag.setTag("AnimaItem", anima.writeToNBT(new NBTTagCompound()));
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            body = tag.hasKey("BodyItem") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("BodyItem")) : null;
            anima = tag.hasKey("AnimaItem") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("AnimaItem")) : null;
        }
    }

    abstract static class Base extends BlockContainer {

        @Override
        public boolean isOpaqueCube() {
            return false; // its model doesn't fill the cell
        }

        @Override
        public int getRenderType() {
            return com.valier.magic.confluence.ArtHooks.renderType();
        }

        protected IIcon top, side;
        final String name;

        Base(String name) {
            super(Material.iron);
            this.name = name;
            setBlockName("valiermagic." + name);
            setLightOpacity(255); // light as the full cube it was
            useNeighborBrightness = true;
            setHardness(3f);
            setResistance(15f);
            setStepSound(soundTypeMetal);
            setHarvestLevel("pickaxe", 1);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            top = reg.registerIcon("valiermagic:confluence/" + name + "_top");
            side = reg.registerIcon("valiermagic:confluence/" + name + "_side");
            blockIcon = side;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int s, int meta) {
            return s <= 1 ? top : side;
        }

        @Override
        public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase by, ItemStack s) {
            if (by instanceof EntityPlayer p && w.getTileEntity(x, y, z) instanceof TileBase t)
                t.owner = p.getUniqueID();
        }

        static void drop(World w, int x, int y, int z, ItemStack s) {
            if (s != null) w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 1.1, z + 0.5, s));
        }
    }

    static final class BlockBench extends Base {

        BlockBench(String name) {
            super(name);
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) {
            return new TileBench();
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int s, float hx, float hy,
            float hz) {
            if (!(w.getTileEntity(x, y, z) instanceof TileBench t)) return false;
            if (w.isRemote) return true;
            ItemStack held = p.getHeldItem();
            if (held == null) {
                ItemStack back = t.takeBack();
                if (back != null && !p.inventory.addItemStackToInventory(back)) drop(w, x, y, z, back);
                return true;
            }
            String why = t.body != null && t.anima != null ? null : t.insert(held);
            if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
            if (why != null) {
                p.addChatMessage(new ChatComponentTranslation(why));
                return true;
            }
            if (t.body != null && t.anima != null) {
                ItemStack out = t.assemble();
                if (out == null) p.addChatMessage(new ChatComponentTranslation("valiermagic.automaton.bench.ember"));
                else {
                    if (!p.inventory.addItemStackToInventory(out)) drop(w, x, y, z, out);
                    p.addChatMessage(new ChatComponentTranslation("valiermagic.automaton.bench.made"));
                    com.valier.magic.codex.Codex.event(p, "confluence.automaton.made");
                }
            }
            return true;
        }

        @Override
        public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
            if (w.getTileEntity(x, y, z) instanceof TileBench t) {
                drop(w, x, y, z, t.body);
                drop(w, x, y, z, t.anima);
            }
            super.breakBlock(w, x, y, z, b, meta);
        }
    }

    static final class BlockDock extends Base {

        BlockDock(String name) {
            super(name);
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) {
            return new TileAutomatonDock();
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int s, float hx, float hy,
            float hz) {
            if (!(w.getTileEntity(x, y, z) instanceof TileAutomatonDock t)) return false;
            if (!w.isRemote) p.displayGUIChest(t);
            return true;
        }

        @Override
        public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
            if (w.getTileEntity(x, y, z) instanceof TileAutomatonDock t)
                for (int i = 0; i < t.getSizeInventory(); i++) drop(w, x, y, z, t.getStackInSlotOnClosing(i));
            super.breakBlock(w, x, y, z, b, meta);
        }
    }

    /** The Workplace Marker: meta 0, 1, 2 mark boxes of 17, 33 and 65 blocks around it. */
    public static final class BlockWorkplaceMarker extends Block {

        @Override
        public boolean isOpaqueCube() {
            return false; // its model doesn't fill the cell
        }

        @Override
        public int getRenderType() {
            return com.valier.magic.confluence.ArtHooks.renderType();
        }

        private final IIcon[] icons = new IIcon[3];

        BlockWorkplaceMarker(String name) {
            super(Material.iron);
            setBlockName("valiermagic." + name);
            setLightOpacity(255); // light as the full cube it was
            useNeighborBrightness = true;
            setHardness(2f);
            setResistance(10f);
            setStepSound(soundTypeMetal);
            setLightLevel(0.4f);
            setHarvestLevel("pickaxe", 1);
        }

        public static int radius(int meta) {
            return meta >= 2 ? 32 : meta == 1 ? 16 : 8;
        }

        @Override
        public int damageDropped(int meta) {
            return meta;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            for (int i = 0; i < 3; i++) icons[i] = reg.registerIcon("valiermagic:confluence/workplace_marker_" + i);
            blockIcon = icons[0];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int s, int meta) {
            return icons[Math.max(0, Math.min(2, meta))];
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void getSubBlocks(Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < 3; i++) list.add(new ItemStack(item, 1, i));
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int s, float hx, float hy,
            float hz) {
            if (p.getHeldItem() != null) return false;
            int r = radius(w.getBlockMetadata(x, y, z));
            if (w.isRemote) {
                // the box's edges in sparks, once
                int step = Math.max(1, r / 8);
                for (int i = -r; i <= r; i += step) for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) {
                    w.spawnParticle("fireworksSpark", x + 0.5 + i, y + 0.5 + a * r, z + 0.5 + b * r, 0, 0, 0);
                    w.spawnParticle("fireworksSpark", x + 0.5 + a * r, y + 0.5 + i, z + 0.5 + b * r, 0, 0, 0);
                    w.spawnParticle("fireworksSpark", x + 0.5 + a * r, y + 0.5 + b * r, z + 0.5 + i, 0, 0, 0);
                }
            } else p.addChatMessage(new ChatComponentTranslation("valiermagic.automaton.marker.box", 2 * r + 1));
            return true;
        }
    }
}
