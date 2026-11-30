package com.valier.magic.confluence;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.magic.ValierMagic;
import com.valier.magic.confluence.block.BlockConfluenceHatch;
import com.valier.magic.confluence.block.BlockConfluenceStone;
import com.valier.magic.confluence.block.BlockFocusPlinth;
import com.valier.magic.confluence.block.BlockRingPart;
import com.valier.magic.confluence.block.ItemBlockNamed;
import com.valier.magic.confluence.item.ItemConfluenceFocus;
import com.valier.magic.confluence.item.ItemHeartstone;
import com.valier.magic.confluence.item.ItemMeta;
import com.valier.magic.confluence.quintessence.Quintessence;
import com.valier.magic.confluence.tile.TileConfluenceHatch;
import com.valier.magic.confluence.tile.TileConfluenceStone;
import com.valier.magic.confluence.tile.TilePlinth;
import com.valier.magic.embers.Content;
import com.valier.magic.test.SelfTests;

import cpw.mods.fml.common.registry.GameRegistry;

/** Confluence Circles' blocks and items ({@code valiermagic:<name>}, textures {@code valiermagic:confluence/...}). */
public final class ConfluenceContent {

    private ConfluenceContent() {}

    public static final CreativeTabs TAB = new CreativeTabs("valiermagic.confluence") {

        @Override
        public Item getTabIconItem() {
            return Item.getItemFromBlock(stone);
        }
    };

    public static Block stone, emberInlay, plinth, joint, hatch, cluster, testStarInlay;
    public static Item heartstone, sigil, focus, wardFocus, crystal, coldStarShard, aspectSalt;

    /** Embers' rite sigils, by metadata. */
    public static final String[] SIGILS = { "fusion", "hearthward", "tempering", "greening", "lodestar", "kindling",
        "veinsight", "confluence_link", "stillness", "sanctuary", "earthshaping", "biome_shaping", "eventide_watch",
        "ore_seeding", "confluence_field", "calling", "worldbridge", "ascension" };

    public static void register() {
        // through Embers' registration helpers (names from the unlocalised names; the quest builder reads these calls)
        stone = tab(Content.block(new BlockConfluenceStone(), null));
        emberInlay = tab(
            Content.block(
                new BlockRingPart("ember_inlay", IInlay.EMBER, 0.0625f, "ember_inlay", "ember_inlay_2"),
                ItemBlockNamed.class));
        joint = tab(
            Content.block(
                new BlockRingPart(
                    "ring_joint",
                    0,
                    0.125f,
                    "joint_starmetal",
                    "joint_astralite",
                    "joint_nova",
                    "joint_cosmic_sunsteel"),
                ItemBlockNamed.class));
        plinth = tab(Content.block(new BlockFocusPlinth(), null));
        hatch = tab(Content.block(new BlockConfluenceHatch(), null));
        cluster = tab(Content.block(new BlockQuintessenceCluster(), null));
        heartstone = tab(Content.item(new ItemHeartstone()));
        sigil = tab(Content.item(new ItemMeta("rite_sigil", "sigil_", SIGILS) {

            @Override
            @SuppressWarnings({ "rawtypes", "unchecked" })
            public void addInformation(ItemStack s, net.minecraft.entity.player.EntityPlayer p, java.util.List lines,
                boolean adv) {
                lines.add(
                    net.minecraft.util.StatCollector
                        .translateToLocal("valiermagic.confluence.rite." + name(s.getItemDamage()) + ".tip"));
            }
        }.setMaxStackSize(16)));
        focus = tab(Content.item(new ItemConfluenceFocus()));
        wardFocus = tab(
            Content.item(
                new Item().setUnlocalizedName("valiermagic.ward_focus")
                    .setTextureName("valiermagic:confluence/ward_focus")
                    .setMaxStackSize(1)
                    .setMaxDamage(16)));
        crystal = tab(
            Content.item(
                new Item().setUnlocalizedName("valiermagic.quintessence_crystal")
                    .setTextureName("valiermagic:confluence/quintessence_crystal")));
        coldStarShard = tab(
            Content.item(
                new Item().setUnlocalizedName("valiermagic.cold_star_shard")
                    .setTextureName("valiermagic:confluence/cold_star_shard")));
        // 1.2: one salt per aspect (meta = Aspect ordinal); ember salts from Calcination, star salts from Distillation
        aspectSalt = tab(Content.item(new ItemMeta("aspect_salt", "salt_", aspectIds())));
        Quintessence.register();
        // until Sorcery's star inlays are in this build, the self-tests lay rings with a stand-in
        if (SelfTests.ENABLED && GameRegistry.findBlock(ValierMagic.MODID, "star_inlay") == null) testStarInlay = tab(
            Content.block(
                new BlockRingPart(
                    "confluence_test_star_inlay",
                    IInlay.STAR,
                    0.0625f,
                    "test_star_inlay",
                    "test_star_inlay"),
                ItemBlockNamed.class));
        GameRegistry.registerTileEntity(TileConfluenceStone.class, ValierMagic.MODID + ".confluence_stone");
        GameRegistry.registerTileEntity(TilePlinth.class, ValierMagic.MODID + ".focus_plinth");
        GameRegistry.registerTileEntity(TileConfluenceHatch.class, ValierMagic.MODID + ".confluence_hatch");
    }

    static String[] aspectIds() {
        com.valier.magic.confluence.alchemy.Aspect[] v = com.valier.magic.confluence.alchemy.Aspect.values();
        String[] out = new String[v.length];
        for (int i = 0; i < v.length; i++) out[i] = v[i].id;
        return out;
    }

    /** Sorcery's star inlay block, or the self-tests' stand-in, or null. */
    public static Block starInlay() {
        Block b = GameRegistry.findBlock(ValierMagic.MODID, "star_inlay");
        return b != null ? b : testStarInlay;
    }

    static Item tab(Item item) {
        item.setCreativeTab(TAB);
        return item;
    }

    static Block tab(Block block) {
        block.setCreativeTab(TAB);
        return block;
    }

    /** A Quintessence Cluster: nine crystals, 1,296 mB, a glowing storage block. */
    public static final class BlockQuintessenceCluster extends Block {

        public BlockQuintessenceCluster() {
            super(net.minecraft.block.material.Material.glass);
            setBlockName("valiermagic.quintessence_cluster");
            setBlockTextureName("valiermagic:confluence/quintessence_cluster");
            setHardness(2f);
            setResistance(10f);
            setStepSound(soundTypeGlass);
            setLightLevel(0.9f);
            setHarvestLevel("pickaxe", 1);
        }
    }
}
