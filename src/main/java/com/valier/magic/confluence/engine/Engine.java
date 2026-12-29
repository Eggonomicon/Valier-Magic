package com.valier.magic.confluence.engine;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.config.Configuration;

import com.valier.magic.ValierMagic;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.item.ItemConfluenceFocus;
import com.valier.magic.confluence.realm.RealmBlocks;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.recipe.EmbersRecipes;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Confluence Engine (1.5, UMV): its config, the controller block, the Gyre Heart item it needs, and recipes. See
 * {@link TileConfluenceEngine} for what it does.
 */
public final class Engine {

    private Engine() {}

    public static int quintPerSecond = 100_000;
    public static boolean weatherAllowed = true;
    public static int weatherCooldown = 12_000;
    public static double weatherEmber = 1_000_000;

    public static Block controller;
    public static Item gyreHeart;

    public static void load(Configuration c) {
        String k = "engine";
        quintPerSecond = c.getInt(
            "quintPerSecond",
            k,
            quintPerSecond,
            0,
            10_000_000,
            "mB of Quintessence a Confluence Engine makes a second.");
        weatherAllowed = c.getBoolean(
            "weatherAllowed",
            k,
            weatherAllowed,
            "May a Confluence Engine hold the weather (the server's switch: off stops every Engine's weather).");
        weatherCooldown = c.getInt(
            "weatherCooldown",
            k,
            weatherCooldown,
            1200,
            1_000_000,
            "Ticks between two weather changes by an Engine.");
    }

    public static void register() {
        controller = Content.block(new BlockConfluenceEngine("confluence_engine"), null);
        controller.setCreativeTab(ConfluenceContent.TAB);
        GameRegistry.registerTileEntity(TileConfluenceEngine.class, ValierMagic.MODID + ".confluence_engine");
        gyreHeart = Content.item(new ItemGyreHeart("gyre_heart"));
        gyreHeart.setCreativeTab(ConfluenceContent.TAB);
        net.minecraftforge.oredict.OreDictionary.registerOre("trophyGyre", gyreHeart);
    }

    public static void init() {
        EmbersRecipes.shaped(
            new ItemStack(controller),
            "PCP",
            "QBQ",
            "PCP",
            'P',
            "plateSpaceTimeAstralite",
            'C',
            "circuitExotic",
            'Q',
            new ItemStack(ConfluenceContent.cluster),
            'B',
            new ItemStack(RealmBlocks.stone, 1, RealmBlocks.BRICK));
        EmbersRecipes.shaped(
            new ItemStack(RealmBlocks.stone, 8, RealmBlocks.CASING),
            "BBB",
            "BPB",
            "BBB",
            'B',
            new ItemStack(RealmBlocks.stone, 1, RealmBlocks.BRICK),
            'P',
            "plateSpaceTimeAstralite");
    }

    /**
     * The controller: set the Gyre Heart or a bound Biome focus in it; sneak with an empty hand to change the weather.
     */
    public static final class BlockConfluenceEngine extends BlockContainer {

        @Override
        public boolean isOpaqueCube() {
            return false; // its model doesn't fill the cell
        }

        @Override
        public int getRenderType() {
            return com.valier.magic.confluence.ArtHooks.renderType();
        }

        private IIcon top, side;

        BlockConfluenceEngine(String name) {
            super(Material.iron);
            setBlockName("valiermagic." + name);
            setLightOpacity(255); // light as the full cube it was
            useNeighborBrightness = true;
            setHardness(8f);
            setResistance(2000f);
            setLightLevel(0.8f);
            setStepSound(soundTypeMetal);
            setHarvestLevel("pickaxe", 3);
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) {
            return new TileConfluenceEngine();
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            top = reg.registerIcon("valiermagic:confluence/confluence_engine_top");
            side = reg.registerIcon("valiermagic:confluence/confluence_engine_side");
            blockIcon = side;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int s, int meta) {
            return s == 1 ? top : side;
        }

        @Override
        public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase by, ItemStack s) {
            if (by instanceof EntityPlayer p && w.getTileEntity(x, y, z) instanceof TileConfluenceEngine t)
                t.owner = p.getUniqueID();
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int s, float hx, float hy,
            float hz) {
            if (!(w.getTileEntity(x, y, z) instanceof TileConfluenceEngine t)) return false;
            if (w.isRemote) return true;
            if (t.owner != null && !com.valier.magic.confluence.Teams.same(t.owner, p.getUniqueID())) {
                p.addChatMessage(new ChatComponentTranslation("valiermagic.engine.notyours"));
                return true;
            }
            ItemStack held = p.getHeldItem();
            if (held != null && held.getItem() == gyreHeart && !t.heart) {
                t.heart = true;
                held.stackSize--;
                p.addChatMessage(new ChatComponentTranslation("valiermagic.engine.heart"));
            } else if (held != null && held.getItem() == ConfluenceContent.focus
                && held.getItemDamage() == ItemConfluenceFocus.BIOME
                && held.hasTagCompound()
                && held.getTagCompound()
                    .hasKey("Biome")) {
                        ItemStack old = t.biomeFocus;
                        t.biomeFocus = held.splitStack(1);
                        if (old != null && !p.inventory.addItemStackToInventory(old))
                            w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 1.2, z + 0.5, old));
                        p.addChatMessage(new ChatComponentTranslation("valiermagic.engine.biome"));
                    } else
                if (held == null && p.isSneaking()) {
                    t.weather = (t.weather + 1) % 4;
                    p.addChatMessage(new ChatComponentTranslation("valiermagic.engine.weather." + t.weather));
                } else if (held == null) {
                    p.addChatMessage(
                        new ChatComponentTranslation(
                            t.running() ? "valiermagic.engine.running"
                                : t.why == null ? "valiermagic.engine.why.structure" : t.why));
                } else return false;
            if (held != null && held.stackSize <= 0)
                p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
            t.syncSoon();
            t.wake();
            return true;
        }

        @Override
        public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
            if (w.getTileEntity(x, y, z) instanceof TileConfluenceEngine t) {
                t.broken();
                if (t.heart)
                    w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.5, z + 0.5, new ItemStack(gyreHeart)));
                if (t.biomeFocus != null)
                    w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.5, z + 0.5, t.biomeFocus));
            }
            super.breakBlock(w, x, y, z, b, meta);
        }
    }

    /** The Gyre Heart: the Gyre's drop; the Engine runs on it, and it is a token of Ascension. */
    public static final class ItemGyreHeart extends Item {

        ItemGyreHeart(String name) {
            setUnlocalizedName("valiermagic." + name);
            setTextureName("valiermagic:confluence/" + name);
            setMaxStackSize(16);
        }
    }
}
