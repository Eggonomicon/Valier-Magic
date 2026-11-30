package com.valier.magic.sorcery.machine;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.sky.Constellation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Attunement Altar block. Right-click with a Resonant (tier 3+) Starlit Crystal: it goes in, and you are the
 * attuner. Sneak-right-click with an empty hand: the next constellation in tonight's sky that you know becomes the
 * target. Right-click with an empty hand: take a finished gem, or see what it is doing.
 */
public class BlockAttunementAltar extends BlockContainer implements com.valier.magic.sorcery.machine.StarModel.Block {

    @Override
    public String starModel(int meta) {
        return meta == 1 ? "astral_nexus" : "attunement_altar";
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
    private IIcon top, side, bottom, nexusTop, nexusSide;

    public BlockAttunementAltar() {
        super(Material.rock);
        setHardness(3F);
        setResistance(20F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 2);
        setLightLevel(0.6F);
        setBlockName("valiersorcery.attunement_altar");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return meta == 1 ? new TileAstralNexus() : new TileAttunementAltar();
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

    /** The item: meta 0 the Attunement Altar (HV), 1 the Astral Nexus (UIV). */
    public static class AltarItem extends net.minecraft.item.ItemBlock {

        public AltarItem(Block b) {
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
            return "tile.valiersorcery." + (stack.getItemDamage() == 1 ? "astral_nexus" : "attunement_altar");
        }
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer player, int s, float hx, float hy,
        float hz) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileAttunementAltar)) return false;
        if (w.isRemote) return true;
        TileAttunementAltar a = (TileAttunementAltar) te;
        ItemStack held = player.getHeldItem();
        if (held != null && TileAttunementAltar.isLattice(held)) { // 1.3: a lattice for the gear on the altar
            if (a.getStackInSlot(TileAttunementAltar.LATTICE) != null) return true;
            a.setInventorySlotContents(TileAttunementAltar.LATTICE, held.splitStack(1));
            a.setAttuner(player);
            return true;
        }
        if (held != null && TileAttunementAltar.attunable(held)) {
            ItemStack in = a.getStackInSlot(TileAttunementAltar.INPUT);
            if (in != null && !(in.isItemEqual(held) && ItemStack.areItemStackTagsEqual(in, held))) return true;
            ItemStack one = held.splitStack(1);
            if (in == null) a.setInventorySlotContents(TileAttunementAltar.INPUT, one);
            else {
                in.stackSize++;
                a.markDirty();
            }
            a.setAttuner(player);
            return true;
        }
        if (held != null) return false;
        if (player.isSneaking()) {
            Constellation c = a.cycleTarget(player);
            player.addChatMessage(
                c == null ? new ChatComponentTranslation("valiersorcery.attunement.none_known")
                    : new ChatComponentTranslation(
                        "valiersorcery.attunement.target",
                        new ChatComponentTranslation("valiersorcery.constellation." + c.name)));
            return true;
        }
        ItemStack out = a.getStackInSlot(TileAttunementAltar.OUTPUT);
        if (out != null) {
            a.setInventorySlotContents(TileAttunementAltar.OUTPUT, null);
            if (!player.inventory.addItemStackToInventory(out)) player.dropPlayerItemWithRandomChoice(out, false);
            return true;
        }
        Constellation c = a.constellation();
        player.addChatMessage(
            new ChatComponentTranslation(
                "valiersorcery.attunement.status",
                c == null ? new ChatComponentTranslation("valiersorcery.attunement.no_target")
                    : new ChatComponentTranslation("valiersorcery.constellation." + c.name),
                100 * a.progress / TileAttunementAltar.TICKS,
                (int) a.ember.getEmber(),
                (int) a.starlight.getStarlight(),
                new ChatComponentTranslation(
                    "valiersorcery.attunement.wait." + (a.waiting.isEmpty() ? "working" : a.waiting))));
        return true;
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileAttunementAltar) for (int i = 0; i < 2; i++) {
            ItemStack s = ((TileAttunementAltar) te).getStackInSlotOnClosing(i);
            if (s != null) w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.5, z + 0.5, s));
        }
        super.breakBlock(w, x, y, z, b, meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        top = reg.registerIcon("valiermagic:sorcery/attunement_altar_top");
        side = reg.registerIcon("valiermagic:sorcery/attunement_altar_side");
        bottom = reg.registerIcon("valiermagic:sorcery/attunement_altar_bottom");
        nexusTop = reg.registerIcon("valiermagic:sorcery/astral_nexus_top");
        nexusSide = reg.registerIcon("valiermagic:sorcery/astral_nexus_side");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int face, int meta) {
        if (meta == 1) return face == 1 ? nexusTop : face == 0 ? bottom : nexusSide;
        return face == 1 ? top : face == 0 ? bottom : side;
    }
}
