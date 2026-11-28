package com.valier.magic.sorcery.machine;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.fluid.SorceryFluids;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Valier Sorcery's last ages: meta 0 the Celestial Engine (UMV), 1 the Firmament Ward (UMV), 2 the Throne of Stars
 * (UXV, the endgame; one per world: a second one won't stay). Right-click with an empty hand: what it is doing. The
 * Engine also
 * takes
 * a bucket of liquid starlight by hand.
 */
public class BlockEndgameMachine extends BlockContainer {

    public static final int ENGINE = 0, WARD = 1, THRONE = 2;
    static final String[] NAMES = { "celestial_engine", "firmament_ward", "throne_of_stars" };
    @SideOnly(Side.CLIENT)
    private IIcon[] top, side;

    public BlockEndgameMachine() {
        super(Material.rock);
        setHardness(8F);
        setResistance(2000F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 3);
        setLightLevel(1.0F);
        setBlockName("valiersorcery.endgame_machine");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return meta == ENGINE ? new TileCelestialEngine() : new TileSkyField();
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        if (w.isRemote || w.getBlockMetadata(x, y, z) != THRONE) return;
        ThroneRegistry r = ThroneRegistry.of(w);
        if (r.has && !(r.x == x && r.y == y && r.z == z)
            && w.getBlock(r.x, r.y, r.z) == this
            && w.getBlockMetadata(r.x, r.y, r.z) == THRONE) {
            w.setBlockToAir(x, y, z);
            w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.5, z + 0.5, new ItemStack(this, 1, THRONE)));
            if (placer instanceof EntityPlayer) ((EntityPlayer) placer)
                .addChatMessage(new ChatComponentTranslation("valiersorcery.throne.one", r.x, r.y, r.z));
            return;
        }
        r.set(x, y, z);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        if (!w.isRemote && meta == THRONE) {
            ThroneRegistry r = ThroneRegistry.of(w);
            if (r.has && r.x == x && r.y == y && r.z == z) r.clear();
        }
        super.breakBlock(w, x, y, z, b, meta);
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer player, int s, float hx, float hy,
        float hz) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (w.isRemote) return te instanceof TileCelestialEngine || te instanceof TileSkyField;
        ItemStack held = player.getHeldItem();
        if (te instanceof TileCelestialEngine) {
            TileCelestialEngine e = (TileCelestialEngine) te;
            if (held != null && held.getItem() == SorceryFluids.bucket) {
                if (e.fill(ForgeDirection.UNKNOWN, SorceryFluids.stack(1000), true) == 1000
                    && !player.capabilities.isCreativeMode)
                    player.inventory
                        .setInventorySlotContents(player.inventory.currentItem, new ItemStack(Items.bucket));
                return true;
            }
            if (held != null) return false;
            player.addChatMessage(
                new ChatComponentTranslation(
                    "valiersorcery.engine.status",
                    e.tank.getFluidAmount(),
                    TileCelestialEngine.TANK,
                    e.tank.getFluidAmount() / TileCelestialEngine.MB_PER_TICK / 20));
            return true;
        }
        if (te instanceof TileSkyField) {
            if (held != null) return false;
            TileSkyField f = (TileSkyField) te;
            player.addChatMessage(
                new ChatComponentTranslation(
                    f.isThrone() ? "valiersorcery.throne.status" : "valiersorcery.ward.status",
                    new ChatComponentTranslation(f.active ? "valiersorcery.ritual.active" : "valiersorcery.field.cold"),
                    f.range(),
                    (int) f.ember.getEmber()));
            return true;
        }
        return false;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < 3; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        top = new IIcon[3];
        side = new IIcon[3];
        for (int i = 0; i < 3; i++) {
            top[i] = reg.registerIcon("valiermagic:sorcery/" + NAMES[i] + "_top");
            side[i] = reg.registerIcon("valiermagic:sorcery/" + NAMES[i] + "_side");
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int face, int meta) {
        int m = Math.max(0, Math.min(2, meta));
        return face == 1 || face == 0 ? top[m] : side[m];
    }

    public static class EndgameItem extends ItemBlock {

        public EndgameItem(Block b) {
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
            return "tile.valiersorcery." + NAMES[Math.max(0, Math.min(2, stack.getItemDamage()))];
        }
    }

    /** Where this world's Throne of Stars stands (one per world). */
    public static final class ThroneRegistry extends WorldSavedData {

        public static final String NAME = "valiermagic_throne";
        public boolean has;
        public int x, y, z;

        public ThroneRegistry(String name) {
            super(name);
        }

        public static ThroneRegistry of(World w) {
            ThroneRegistry r = (ThroneRegistry) w.perWorldStorage.loadData(ThroneRegistry.class, NAME);
            if (r == null) {
                r = new ThroneRegistry(NAME);
                w.perWorldStorage.setData(NAME, r);
            }
            return r;
        }

        void set(int x, int y, int z) {
            has = true;
            this.x = x;
            this.y = y;
            this.z = z;
            markDirty();
        }

        void clear() {
            has = false;
            markDirty();
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            has = tag.getBoolean("Has");
            x = tag.getInteger("X");
            y = tag.getInteger("Y");
            z = tag.getInteger("Z");
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            tag.setBoolean("Has", has);
            tag.setInteger("X", x);
            tag.setInteger("Y", y);
            tag.setInteger("Z", z);
        }
    }
}
