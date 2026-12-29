package com.valier.magic.confluence.realm;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fluids.BlockFluidClassic;

import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.alchemy.EmberDistillation;
import com.valier.magic.confluence.block.ItemBlockNamed;
import com.valier.magic.embers.Content;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Confluence Realm's blocks (1.5): realm stone (stone, soil, turf, riverbed, bricks), liquid ember for the rivers,
 * and the gates (the Realm Gate, built inside a Grand Ring, and the Return Gate on the Gate isle).
 */
public final class RealmBlocks {

    private RealmBlocks() {}

    public static final byte STONE = 0, SOIL = 1, TURF = 2, BED = 3, BRICK = 4, CASING = 5;
    static final String[] STONES = { "realm_stone", "realm_soil", "realm_turf", "realm_bed", "realm_bricks",
        "realm_engine_casing" };

    public static Block stone, liquidEmber, gate;

    static void register() {
        stone = Content.block(new BlockRealmStone("realm_stone"), ItemBlockNamed.class);
        stone.setCreativeTab(ConfluenceContent.TAB);
        liquidEmber = Content.block(new BlockLiquidEmber("liquid_ember"), null);
        gate = Content.block(new BlockRealmGate("realm_gate"), ItemBlockNamed.class);
        gate.setCreativeTab(ConfluenceContent.TAB);
    }

    public static final class BlockRealmStone extends Block {

        @Override
        public int getRenderType() {
            return com.valier.magic.confluence.ArtHooks.renderType();
        }

        private final IIcon[] icons = new IIcon[STONES.length];
        private IIcon turfTop;

        BlockRealmStone(String name) {
            super(Material.rock);
            setBlockName("valiermagic." + name);
            setHardness(2.5f);
            setResistance(20f);
            setStepSound(soundTypeStone);
            setHarvestLevel("pickaxe", 2);
        }

        @Override
        public int damageDropped(int meta) {
            return meta == TURF || meta == SOIL ? SOIL : meta;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            for (int i = 0; i < STONES.length; i++) icons[i] = reg.registerIcon("valiermagic:confluence/" + STONES[i]);
            turfTop = reg.registerIcon("valiermagic:confluence/realm_turf_top");
            blockIcon = icons[0];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            int m = Math.max(0, Math.min(icons.length - 1, meta));
            if (m == TURF) return side == 1 ? turfTop : side == 0 ? icons[SOIL] : icons[TURF];
            return icons[m];
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void getSubBlocks(Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < STONES.length; i++) list.add(new ItemStack(item, 1, i));
        }

        @Override
        public int getLightValue(IBlockAccess w, int x, int y, int z) {
            return w.getBlockMetadata(x, y, z) == TURF ? 4 : 0; // the turf glows faintly under the night
        }
    }

    /** Liquid ember: the realm's rivers. It glows, flows slowly, and burns what falls in (4 a second and fire). */
    public static final class BlockLiquidEmber extends BlockFluidClassic {

        BlockLiquidEmber(String name) {
            super(EmberDistillation.liquidEmber, Material.lava);
            setBlockName("valiermagic." + name);
            setLightLevel(1f);
            setQuantaPerBlock(4);
            setTickRate(30);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            blockIcon = reg.registerIcon("valiermagic:confluence/essence_still");
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            IIcon i = side < 2 ? getFluid().getStillIcon() : getFluid().getFlowingIcon();
            return i != null ? i : blockIcon;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public int colorMultiplier(IBlockAccess w, int x, int y, int z) {
            return 0xFF7A20;
        }

        @Override
        public void onEntityCollidedWithBlock(World w, int x, int y, int z, Entity e) {
            if (w.isRemote || !(e instanceof EntityLivingBase l) || l.isImmuneToFire()) return;
            if (w.getTotalWorldTime() % 20 == 0) l.attackEntityFrom(DamageSource.lava, 4);
            l.setFire(3);
        }
    }

    /**
     * Meta 0, the Realm Gate: built inside an active Grand Ring of UIV or later, it takes you into the realm for
     * {@link Realm#gateQuintessence} mB of the ring's Quintessence. Meta 1, the Return Gate: on the Gate isle, it takes
     * you back where you came from.
     */
    public static final class BlockRealmGate extends Block {

        private final IIcon[] icons = new IIcon[2];

        BlockRealmGate(String name) {
            super(Material.rock);
            setBlockName("valiermagic." + name);
            setHardness(5f);
            setResistance(2000f);
            setLightLevel(0.9f);
            setStepSound(soundTypeStone);
            setHarvestLevel("pickaxe", 3);
        }

        @Override
        public int damageDropped(int meta) {
            return 0;
        }

        @Override
        public float getBlockHardness(World w, int x, int y, int z) {
            return w.getBlockMetadata(x, y, z) == 1 ? -1 : super.getBlockHardness(w, x, y, z); // the Return Gate stays
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            icons[0] = reg.registerIcon("valiermagic:confluence/realm_gate");
            icons[1] = reg.registerIcon("valiermagic:confluence/realm_return_gate");
            blockIcon = icons[0];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            return icons[meta == 1 ? 1 : 0];
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void getSubBlocks(Item item, CreativeTabs tab, List list) {
            list.add(new ItemStack(item, 1, 0));
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
            float hz) {
            if (w.isRemote) return true;
            if (!(p instanceof EntityPlayerMP mp)) return true;
            String why = w.getBlockMetadata(x, y, z) == 1 ? Realm.leave(mp) : Realm.enter(mp, w, x, y, z);
            if (why != null) p.addChatMessage(new ChatComponentTranslation(why));
            return true;
        }
    }
}
