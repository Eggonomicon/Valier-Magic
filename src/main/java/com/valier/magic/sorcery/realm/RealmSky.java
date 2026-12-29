package com.valier.magic.sorcery.realm;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.valier.magic.codex.Codex;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.realm.RealmBlocks;
import com.valier.magic.confluence.realm.RealmProvider;
import com.valier.magic.sorcery.item.ItemComponent;

import cpw.mods.fml.common.IWorldGenerator;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Sorcery in the Confluence Realm (1.5): the realm's sky is always night with every constellation up, at 1.5 times the
 * Overworld's starlight (SkyDims, Discovery, Starlight). Realm crystals grow on its turf: a charged crystal gives a
 * Realm Shard to a hand and grows another in about twenty minutes. Eight shards around a Starmetal Lens make a Realm
 * Lens, a piece of that sky: set on a Star Retort or an Athanor lens hatch, it lets them distil any star aspect at any
 * hour, anywhere, and gathers starlight as a clear night would.
 */
public final class RealmSky {

    private RealmSky() {}

    /** Starlight a tick a Realm Lens gives what it covers: a clear, full-moon night at an average spot. */
    public static final double RATE = 1.0;

    public static BlockRealmCrystal crystal;
    public static Block lens;
    public static Item shard;

    public static boolean isRealm(World w) {
        return RealmProvider.isRealm(w);
    }

    /** True if a Realm Lens sits on the block at (x, y, z): it stands under the realm's sky. */
    public static boolean under(World w, int x, int y, int z) {
        return lens != null && y < 255 && w.blockExists(x, y + 1, z) && w.getBlock(x, y + 1, z) == lens;
    }

    public static void preInit() {
        crystal = new BlockRealmCrystal();
        GameRegistry.registerBlock(crystal, "realm_crystal");
        lens = new Block(Material.glass) {

            @Override
            public int getRenderType() {
                return com.valier.magic.confluence.ArtHooks.renderType();
            }

            @Override
            public boolean isOpaqueCube() {
                return false;
            }

            @Override
            public int getRenderBlockPass() {
                return 1;
            }
        }.setBlockName("valiermagic.realm_lens")
            .setBlockTextureName("valiermagic:sorcery/realm_lens")
            .setHardness(2.0F)
            .setLightLevel(0.6F)
            .setStepSound(Block.soundTypeGlass)
            .setCreativeTab(ConfluenceContent.TAB);
        GameRegistry.registerBlock(lens, "realm_lens");
        shard = new Item().setUnlocalizedName("valiermagic.realm_shard")
            .setTextureName("valiermagic:sorcery/realm_shard")
            .setCreativeTab(ConfluenceContent.TAB);
        GameRegistry.registerItem(shard, "realm_shard");
    }

    public static void init() {
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(lens),
                "SSS",
                "SLS",
                "SSS",
                'S',
                shard,
                'L',
                ItemComponent.make(ItemComponent.STARMETAL_LENS, 1)));
        GameRegistry.registerWorldGenerator(new Gen(), 50);
        // the Last Light is an Ascension token (Embers' rite needs one of every trophy; the Warden Keys are Embers')
        com.valier.magic.confluence.realm.Ascension.registerToken("trophyLastLight");
        Ascendant.init(); // the star half of the Ascendant state
    }

    /** Realm crystals on the realm's turf: a few a chunk, only in the realm. */
    static final class Gen implements IWorldGenerator {

        @Override
        public void generate(Random rnd, int cx, int cz, World w, IChunkProvider gen, IChunkProvider prov) {
            if (!isRealm(w) || RealmBlocks.stone == null) return;
            for (int i = 0; i < 3; i++) {
                int x = (cx << 4) + 8 + rnd.nextInt(16), z = (cz << 4) + 8 + rnd.nextInt(16);
                if (!w.blockExists(x, 64, z)) continue;
                int y = w.getTopSolidOrLiquidBlock(x, z);
                if (y < 2 || y > 254 || !w.isAirBlock(x, y, z)) continue;
                if (w.getBlock(x, y - 1, z) != RealmBlocks.stone || w.getBlockMetadata(x, y - 1, z) != 2) continue; // turf
                w.setBlock(x, y, z, crystal, 0, 2);
            }
        }
    }

    /**
     * A realm crystal: meta 0 charged, 1 spent. A hand takes a shard from a charged one; random ticks grow it back
     * (about twenty minutes). It can't be mined, so the shared realm never runs out.
     */
    public static final class BlockRealmCrystal extends Block {

        @SideOnly(Side.CLIENT)
        private IIcon spent;

        BlockRealmCrystal() {
            super(Material.glass);
            setBlockName("valiermagic.realm_crystal");
            setBlockTextureName("valiermagic:sorcery/realm_crystal");
            setBlockUnbreakable();
            setResistance(6_000_000F);
            setLightLevel(0.8F);
            setTickRandomly(true);
            setStepSound(soundTypeGlass);
            setBlockBounds(0.2F, 0F, 0.2F, 0.8F, 0.8F, 0.8F);
            setCreativeTab(ConfluenceContent.TAB);
        }

        @Override
        public boolean isOpaqueCube() {
            return false;
        }

        @Override
        public boolean renderAsNormalBlock() {
            return false;
        }

        @Override
        public int getRenderType() {
            return 1; // crossed, like a plant
        }

        @Override
        public java.util.ArrayList<ItemStack> getDrops(World w, int x, int y, int z, int meta, int fortune) {
            return new java.util.ArrayList<>();
        }

        @Override
        public void updateTick(World w, int x, int y, int z, Random rnd) {
            if (!w.isRemote && w.getBlockMetadata(x, y, z) == 1 && rnd.nextInt(18) == 0)
                w.setBlockMetadataWithNotify(x, y, z, 0, 3);
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
            float hz) {
            if (w.isRemote) return true;
            if (w.getBlockMetadata(x, y, z) != 0) return true; // still growing back
            ItemStack s = new ItemStack(shard);
            if (!p.inventory.addItemStackToInventory(s)) p.dropPlayerItemWithRandomChoice(s, false);
            w.setBlockMetadataWithNotify(x, y, z, 1, 3);
            w.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.glass", 0.6F, 1.6F);
            Codex.event(p, "sorcery.realm.shard");
            return true;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister r) {
            blockIcon = r.registerIcon(getTextureName());
            spent = r.registerIcon(getTextureName() + "_spent");
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            return meta == 1 ? spent : blockIcon;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void randomDisplayTick(World w, int x, int y, int z, Random rnd) {
            if (w.getBlockMetadata(x, y, z) == 0 && rnd.nextInt(3) == 0) w.spawnParticle(
                "fireworksSpark",
                x + 0.3 + rnd.nextDouble() * 0.4,
                y + 0.5 + rnd.nextDouble() * 0.3,
                z + 0.3 + rnd.nextDouble() * 0.4,
                0,
                0.02,
                0);
        }
    }
}
