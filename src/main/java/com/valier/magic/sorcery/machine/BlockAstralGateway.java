package com.valier.magic.sorcery.machine;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.valier.magic.sorcery.SorceryItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Astral Gateway block. Whoever places it owns it. Right-click with a Star Chart: tune it to that constellation.
 * Right-click with an empty hand: step to the next of your gateways tuned the same (sneaking: see its state).
 */
public class BlockAstralGateway extends BlockContainer implements com.valier.magic.sorcery.machine.StarModel.Block {

    @Override
    public String starModel(int meta) {
        return meta == 1 ? "world_gate" : "astral_gateway";
    }

    @Override
    public int getRenderType() {
        return com.valier.magic.sorcery.machine.StarModel.renderType();
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @SideOnly(Side.CLIENT)
    private IIcon top, side, worldTop, worldSide;

    public BlockAstralGateway() {
        super(Material.rock);
        setHardness(5F);
        setResistance(60F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 3);
        setLightLevel(0.7F);
        setBlockName("valiersorcery.astral_gateway");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return meta == 1 ? new TileWorldGate() : new TileAstralGateway();
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(net.minecraft.item.Item item, net.minecraft.creativetab.CreativeTabs tab,
        java.util.List list) {
        list.add(new ItemStack(item, 1, 0));
        list.add(new ItemStack(item, 1, 1));
    }

    /** The item: meta 0 the Astral Gateway (UV), 1 the Gate of Worlds (UEV). */
    public static class GateItem extends net.minecraft.item.ItemBlock {

        public GateItem(Block b) {
            super(b);
            setHasSubtypes(true);
            setMaxDamage(0);
        }

        @Override
        public int getMetadata(int damage) {
            return damage;
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            return "tile.valiersorcery." + (stack.getItemDamage() == 1 ? "world_gate" : "astral_gateway");
        }
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!w.isRemote && te instanceof TileAstralGateway && placer instanceof EntityPlayer)
            ((TileAstralGateway) te).setOwner((EntityPlayer) placer);
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer player, int s, float hx, float hy,
        float hz) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileAstralGateway)) return false;
        if (w.isRemote) return true;
        TileAstralGateway g = (TileAstralGateway) te;
        ItemStack held = player.getHeldItem();
        if (held != null && held.getItem() == SorceryItems.constellationPaper) {
            if (g.owner != null && !g.owner.equals(
                player.getGameProfile()
                    .getId())) {
                player.addChatMessage(new ChatComponentTranslation("valiersorcery.gateway.not_owner"));
                return true;
            }
            g.tune(held.getItemDamage());
            player.addChatMessage(
                new ChatComponentTranslation(
                    "valiersorcery.gateway.tuned",
                    new ChatComponentTranslation(
                        "valiersorcery.constellation."
                            + com.valier.magic.sorcery.sky.Constellations.ALL.get(g.constellation).name),
                    g.linkedCount()));
            return true;
        }
        if (held != null) return false;
        if (player.isSneaking()) {
            player.addChatMessage(
                new ChatComponentTranslation(
                    "valiersorcery.gateway.status",
                    g.ownerName,
                    g.constellation < 0 ? "-" : g.constellation + 1,
                    g.linkedCount(),
                    (int) g.starlight.getStarlight()));
            return true;
        }
        int r = g.jump(player);
        if (r != 0) player.addChatMessage(new ChatComponentTranslation("valiersorcery.gateway.fail." + r));
        return true;
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        if (!w.isRemote) {
            GatewayRegistry.of(w)
                .remove(x, y, z);
            WorldGateRegistry.of(w)
                .remove(w.provider.dimensionId, x, y, z);
        }
        super.breakBlock(w, x, y, z, b, meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        top = reg.registerIcon("valiermagic:sorcery/astral_gateway_top");
        side = reg.registerIcon("valiermagic:sorcery/astral_gateway_side");
        worldTop = reg.registerIcon("valiermagic:sorcery/world_gate_top");
        worldSide = reg.registerIcon("valiermagic:sorcery/world_gate_side");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int face, int meta) {
        if (meta == 1) return face == 1 ? worldTop : worldSide;
        return face == 1 ? top : side;
    }
}
