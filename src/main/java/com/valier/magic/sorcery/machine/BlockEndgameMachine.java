package com.valier.magic.sorcery.machine;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
 * (UXV, the endgame; one per team: a second one won't stay). Right-click with an empty hand: what it is doing. The
 * Engine also
 * takes
 * a bucket of liquid starlight by hand.
 */
public class BlockEndgameMachine extends BlockContainer implements com.valier.magic.sorcery.machine.StarModel.Block {

    @Override
    public String starModel(int meta) {
        return meta == 2 ? "throne_of_stars" : meta == 1 ? "firmament_ward" : "celestial_engine";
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

    /**
     * One Throne of Stars per team (a ServerUtilities team; a player without one is a team of their own), across all
     * dimensions. A second one placed for the same team drops back as an item; one placed by no player too.
     */
    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        if (w.isRemote || w.getBlockMetadata(x, y, z) != THRONE) return;
        int dim = w.provider.dimensionId;
        String team = placer instanceof EntityPlayer ? teamOf((EntityPlayer) placer) : null;
        ThroneRegistry r = ThroneRegistry.of(w);
        int[] at = team == null ? null : r.get(team);
        if (team == null || at != null && !(at[0] == dim && at[1] == x && at[2] == y && at[3] == z) && stands(at)) {
            w.setBlockToAir(x, y, z);
            w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.5, z + 0.5, new ItemStack(this, 1, THRONE)));
            if (placer instanceof EntityPlayer) ((EntityPlayer) placer).addChatMessage(
                team == null ? new ChatComponentTranslation("valiersorcery.throne.no_owner")
                    : new ChatComponentTranslation("valiersorcery.throne.one", at[1], at[2], at[3], at[0]));
            return;
        }
        r.set(team, dim, x, y, z);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        if (!w.isRemote && meta == THRONE) ThroneRegistry.of(w)
            .clearAt(w.provider.dimensionId, x, y, z);
        super.breakBlock(w, x, y, z, b, meta);
    }

    /** Whether the Throne at {dim, x, y, z} still stands (assumed so while its dimension isn't loaded). */
    private boolean stands(int[] at) {
        World w = net.minecraftforge.common.DimensionManager.getWorld(at[0]);
        return w == null
            || w.getBlock(at[1], at[2], at[3]) == this && w.getBlockMetadata(at[1], at[2], at[3]) == THRONE;
    }

    /** Self-tests: players put in the same team without ServerUtilities (uuid -> team key). */
    public static final Map<UUID, String> TEST_TEAMS = new HashMap<>();

    /** The key a player's Throne is kept under: their ServerUtilities team, else the player themself. */
    public static String teamOf(EntityPlayer p) {
        UUID id = p.getGameProfile() == null ? null
            : p.getGameProfile()
                .getId();
        if (id == null) return null;
        String test = TEST_TEAMS.get(id);
        if (test != null) return test;
        if (cpw.mods.fml.common.Loader.isModLoaded("serverutilities")) {
            String t = com.valier.magic.sorcery.compat.ServerUtilitiesTeams.key(id);
            if (t != null) return t;
        }
        return "player:" + id;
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

    /** Where each team's Throne of Stars stands, {dim, x, y, z} by team key (one save for all dimensions). */
    public static final class ThroneRegistry extends WorldSavedData {

        public static final String NAME = "valiermagic_thrones";
        private final Map<String, int[]> thrones = new HashMap<>();

        public ThroneRegistry(String name) {
            super(name);
        }

        public static ThroneRegistry of(World w) {
            ThroneRegistry r = (ThroneRegistry) w.mapStorage.loadData(ThroneRegistry.class, NAME);
            if (r == null) {
                r = new ThroneRegistry(NAME);
                w.mapStorage.setData(NAME, r);
            }
            return r;
        }

        /** The team's Throne, {dim, x, y, z}, or null. */
        public int[] get(String team) {
            int[] at = thrones.get(team);
            return at == null ? null : at.clone();
        }

        public int size() {
            return thrones.size();
        }

        void set(String team, int dim, int x, int y, int z) {
            thrones.put(team, new int[] { dim, x, y, z });
            markDirty();
        }

        /** Forgets the Throne at the place; true if one was kept there. */
        boolean clearAt(int dim, int x, int y, int z) {
            boolean removed = thrones.values()
                .removeIf(a -> a[0] == dim && a[1] == x && a[2] == y && a[3] == z);
            if (removed) markDirty();
            return removed;
        }

        /** Self-tests: forget a team's Throne. */
        public void forget(String team) {
            if (thrones.remove(team) != null) markDirty();
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            thrones.clear();
            net.minecraft.nbt.NBTTagList l = tag.getTagList("Thrones", 10);
            for (int i = 0; i < l.tagCount(); i++) {
                NBTTagCompound t = l.getCompoundTagAt(i);
                thrones.put(
                    t.getString("Team"),
                    new int[] { t.getInteger("Dim"), t.getInteger("X"), t.getInteger("Y"), t.getInteger("Z") });
            }
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            net.minecraft.nbt.NBTTagList l = new net.minecraft.nbt.NBTTagList();
            for (Map.Entry<String, int[]> e : thrones.entrySet()) {
                NBTTagCompound t = new NBTTagCompound();
                t.setString("Team", e.getKey());
                t.setInteger("Dim", e.getValue()[0]);
                t.setInteger("X", e.getValue()[1]);
                t.setInteger("Y", e.getValue()[2]);
                t.setInteger("Z", e.getValue()[3]);
                l.appendTag(t);
            }
            tag.setTag("Thrones", l);
        }
    }
}
