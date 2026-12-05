package com.valier.magic.confluence.delving;

import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.confluence.rite.Workings;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.recipe.EmberValues;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.energy.ember.IEmberStorage;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Delving Wand (1.6): a mining wand with shapes ({@link DelvingShape}), Steam to UXV by damage value. It is a
 * pickaxe, shovel and axe at once, as a GT tool of its tier's material (Steam Bronze, then the age alloys).
 * <p>
 * The block you break is free: it digs as a tool of its tier, charged or not. Every other block of a shape costs ember
 * from the wand's own charge (NBT {@code Ember}); the charge fills from an ember source when you right-click it (as a
 * Mantle Jar does) and tops itself up from Mantle Jars, then Ember Shards and Crystals, in your inventory. An empty
 * wand digs one block at a time. The chosen shape is NBT {@code Shape}; a tier-up keeps both.
 * <p>
 * It takes no sockets, infusions or augments ({@code SocketHosts.isHostItem} turns it away): its power is its tier.
 */
public class ItemDelvingWand extends Item {

    public static final String SHAPE = "Shape", EMBER = "Ember";
    public static final int AGES = 14;

    @SideOnly(Side.CLIENT)
    private IIcon head;

    public ItemDelvingWand() {
        setUnlocalizedName("valiermagic.delving_wand");
        setTextureName("valiermagic:confluence/delving_wand");
        setMaxStackSize(1);
        setMaxDamage(0);
        setHasSubtypes(true);
        setFull3D();
    }

    public static boolean is(ItemStack s) {
        return s != null && s.getItem() instanceof ItemDelvingWand;
    }

    /** Steam 0, LV 1 ... UXV 13. */
    public static int age(ItemStack s) {
        return s == null ? 0 : Math.max(0, Math.min(AGES - 1, s.getItemDamage()));
    }

    public static ItemStack of(int age) {
        return new ItemStack(DelvingContent.wand, 1, Math.max(0, Math.min(AGES - 1, age)));
    }

    public static String ageName(int age) {
        if (age <= 0) return "Steam";
        return gregtech.api.enums.GTValues.VN[Math.min(age, gregtech.api.enums.GTValues.VN.length - 1)];
    }

    // ---- tier numbers

    private static int[] levels;
    private static float[] speeds;

    /** GregTech's own tool metals for the first ages; from EV the age alloys, built as GT tool metals. */
    static final String[] GT_TOOL_METAL = { "Bronze", "Steel", "StainlessSteel", "Titanium" };

    /**
     * The material a GT tool of this tier is made of, for its harvest level and speed: Steam Bronze, LV Steel, MV
     * Stainless Steel, HV Titanium, then the age alloys (Sunsteel at EV ... Confluent Magmatter at UXV).
     */
    public static String material(int age) {
        if (age < GT_TOOL_METAL.length) return GT_TOOL_METAL[Math.max(0, age)];
        return Workings.ALLOY[Math.min(age, Workings.ALLOY.length - 1)];
    }

    /** The metal the wand of this tier is made with (its head's colour): Bronze, then each age's Valier alloy. */
    public static String alloy(int age) {
        return age <= 0 ? "Bronze" : Workings.ALLOY[Math.min(age, Workings.ALLOY.length - 1)];
    }

    private static synchronized void stats() {
        if (levels != null) return;
        int[] l = new int[AGES];
        float[] s = new float[AGES];
        for (int t = 0; t < AGES; t++) {
            ForgedMaterials.Stats st = ForgedMaterials.stats(material(t));
            int q = st != null ? st.quality : t <= 0 ? 2 : Math.max(3, t);
            float v = st != null ? st.speed : 6 + 2 * t;
            int floor = t <= 0 ? 2 : 3; // a Steam wand mines as iron; from LV, as a steel GT tool at least
            l[t] = Math.max(floor, Math.max(t > 0 ? l[t - 1] : 0, q));
            s[t] = Math.max(t > 0 ? s[t - 1] : 0, v);
        }
        levels = l;
        speeds = s;
    }

    public static int harvestLevel(int age) {
        stats();
        return levels[Math.max(0, Math.min(AGES - 1, age))];
    }

    public static float speed(int age) {
        stats();
        return speeds[Math.max(0, Math.min(AGES - 1, age))];
    }

    // ---- shape

    public static DelvingShape shape(ItemStack s) {
        if (s == null || !s.hasTagCompound()) return DelvingShape.VEIN;
        return DelvingShape.byIndex(
            s.getTagCompound()
                .getInteger(SHAPE));
    }

    public static void setShape(ItemStack s, DelvingShape shape) {
        root(s).setInteger(SHAPE, shape.ordinal());
    }

    // ---- charge

    public static double charge(ItemStack s) {
        return s != null && s.hasTagCompound() ? s.getTagCompound()
            .getDouble(EMBER) : 0;
    }

    public static void setCharge(ItemStack s, double v) {
        root(s).setDouble(EMBER, Math.max(0, Math.min(capacity(s), v)));
    }

    public static double capacity(ItemStack s) {
        return DelvingConfig.capacity(age(s));
    }

    /** True if the wand can pay for one block now (creative: always). */
    public static boolean charged(ItemStack s, EntityPlayer p) {
        return p != null && p.capabilities.isCreativeMode || charge(s) + 1e-9 >= DelvingConfig.emberPerBlock;
    }

    /**
     * Takes one block's ember, topping the charge up first if it is short (server side). False if it can't be paid.
     */
    public static boolean pay(ItemStack s, EntityPlayer p) {
        if (p != null && p.capabilities.isCreativeMode) return true;
        double cost = DelvingConfig.emberPerBlock;
        if (charge(s) + 1e-9 < cost) refill(s, p);
        if (charge(s) + 1e-9 < cost) return false;
        setCharge(s, charge(s) - cost);
        spent += cost;
        return true;
    }

    /** Self-tests: ember spent and refills from the inventory. */
    public static double spent;
    public static int refills;

    /**
     * Tops the charge up from the player's inventory: Mantle Jars first (as much as fits), then, only while the charge
     * can't pay for a block, one Ember Shard or Crystal at a time (the smallest), so shards stay in the bag until
     * needed.
     */
    public static void refill(ItemStack s, EntityPlayer p) {
        if (p == null || p.worldObj == null || p.worldObj.isRemote) return;
        double room = capacity(s) - charge(s);
        if (room <= 1e-9) return;
        double jars = EmberItems.available(p);
        if (jars > 1e-9) {
            double take = Math.min(room, jars);
            if (EmberItems.take(p, take, false)) {
                setCharge(s, charge(s) + take);
                refills++;
                room -= take;
            }
        }
        while (charge(s) + 1e-9 < DelvingConfig.emberPerBlock) {
            int best = -1;
            double bestValue = Double.MAX_VALUE;
            for (int i = 0; i < p.inventory.mainInventory.length; i++) {
                ItemStack it = p.inventory.mainInventory[i];
                double v = EmberValues.get(it);
                if (v > 0 && v < bestValue) {
                    best = i;
                    bestValue = v;
                }
            }
            if (best < 0) break;
            p.inventory.decrStackSize(best, 1);
            setCharge(s, charge(s) + bestValue); // a crystal into a small wand loses what doesn't fit
            refills++;
        }
    }

    static NBTTagCompound root(ItemStack s) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        return s.getTagCompound();
    }

    // ---- a pickaxe, shovel and axe

    /**
     * What it tells other mods it is: a pickaxe only. It still harvests and digs as a shovel and an axe
     * ({@link #getHarvestLevel}, {@link #getDigSpeed}), but Et Futurum turns grass to path and strips logs for any item
     * that says it is a shovel or an axe, before the wand's own right-click (which does both for the whole area).
     */
    private static final Set<String> SAID = java.util.Collections.singleton("pickaxe");

    @Override
    public Set<String> getToolClasses(ItemStack stack) {
        return SAID;
    }

    @Override
    public int getHarvestLevel(ItemStack stack, String toolClass) {
        if (!ShapeSearch.CLASSES.contains(toolClass)) return -1;
        return harvestLevel(age(stack)); // charged or not: the block you break is free (user, 2 Dec)
    }

    public static boolean effectiveOn(Block block, int meta) {
        String tool = block.getHarvestTool(meta);
        if (tool != null) return ShapeSearch.CLASSES.contains(tool);
        Material m = block.getMaterial();
        return m == Material.rock || m == Material.iron
            || m == Material.anvil
            || m == Material.wood
            || m == Material.plants
            || m == Material.vine
            || m == Material.gourd
            || m == Material.ground
            || m == Material.grass
            || m == Material.sand
            || m == Material.clay
            || m == Material.snow
            || m == Material.craftedSnow;
    }

    @Override
    public float getDigSpeed(ItemStack stack, Block block, int meta) {
        if (!effectiveOn(block, meta)) return 1f;
        int age = age(stack);
        if (block.getHarvestLevel(meta) > harvestLevel(age)) return 1f;
        return speed(age);
    }

    @Override
    public float func_150893_a(ItemStack stack, Block block) {
        return getDigSpeed(stack, block, 0);
    }

    @Override
    public boolean canHarvestBlock(Block block, ItemStack stack) {
        Material m = block.getMaterial();
        return m == Material.rock || m == Material.iron
            || m == Material.anvil
            || block == Blocks.snow_layer
            || block == Blocks.snow;
    }

    /** The block you break costs nothing; a job pays for the rest of the shape, once at its end. */
    @Override
    public boolean onBlockDestroyed(ItemStack stack, World w, Block block, int x, int y, int z, EntityLivingBase by) {
        return true;
    }

    /** Keeps a little charge ready while it is carried, so a shape never waits for ember that is in the bag. */
    @Override
    public void onUpdate(ItemStack stack, World w, Entity e, int slot, boolean held) {
        if (w.isRemote || !held || !(e instanceof EntityPlayer p) || (w.getTotalWorldTime() + slot) % 10 != 0) return;
        if (charge(stack) + 1e-9 < DelvingConfig.emberPerBlock && !p.capabilities.isCreativeMode) refill(stack, p);
    }

    /** What the player looks at within reach (Item's own ray trace, right on both sides). */
    public net.minecraft.util.MovingObjectPosition rayTrace(World w, EntityPlayer p) {
        return getMovingObjectPositionFromPlayer(w, p, false);
    }

    // ---- right-click

    /** On an ember source (a Copper Cell, an Activator ...): fills the charge, as a Mantle Jar fills. */
    /**
     * The click's client half on a block this item works on (1.7.2): taken here, after its packet has gone to the
     * server (which does the work in onItemUseFirst), so no second use-item packet follows.
     */
    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer p, World w, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        return w.isRemote && (w.getTileEntity(x, y, z) instanceof com.valier.magic.energy.ember.IEmberStorage src
            && src.givesEmberTo(side));
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer p, World w, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof IEmberStorage src) || !src.givesEmberTo(side)) return false;
        if (w.isRemote) return false; // 1.7.2: true here ended the click before the server heard of it
        double want = capacity(stack) - charge(stack);
        double got = want <= 0 ? 0 : src.removeEmber(want, false);
        setCharge(stack, charge(stack) + got);
        p.addChatComponentMessage(
            new ChatComponentTranslation(
                "valiermagic.delving.filled",
                Math.round(got),
                Math.round(charge(stack)),
                Math.round(capacity(stack))));
        return true;
    }

    /** Sneak + right-click in the air: the next shape (the mouse wheel is the quick way). */
    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (!w.isRemote && p.isSneaking()) {
            DelvingShape next = DelvingShape.byIndex(shape(s).ordinal() + 1);
            setShape(s, next);
            p.addChatComponentMessage(new ChatComponentTranslation("valiermagic.delving.chosen", next.displayName()));
        }
        return s;
    }

    // ---- looks

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        return StatCollector.translateToLocalFormatted(
            "item.valiermagic.delving_wand.tier",
            super.getItemStackDisplayName(s),
            ageName(age(s)));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int t = 0; t < AGES; t++) list.add(new ItemStack(item, 1, t));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        int age = age(s);
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.delving.tip.shape",
                EnumChatFormatting.GOLD + shape(s).displayName() + EnumChatFormatting.GRAY,
                DelvingConfig.cap(age)));
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.delving.tip.charge",
                Math.round(charge(s)),
                Math.round(capacity(s)),
                trim(DelvingConfig.emberPerBlock)));
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.delving.tip.tool",
                harvestLevel(age),
                trim(speed(age)),
                ForgedMaterials.displayName(material(age))));
        lines.add(EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocal("valiermagic.delving.tip.controls"));
    }

    static String trim(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format("%.1f", v);
    }

    @Override
    public boolean showDurabilityBar(ItemStack s) {
        return charge(s) < capacity(s);
    }

    @Override
    public double getDurabilityForDisplay(ItemStack s) {
        return 1 - charge(s) / capacity(s);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        itemIcon = r.registerIcon("valiermagic:confluence/delving_wand");
        head = r.registerIcon("valiermagic:confluence/delving_wand_head");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    public int getRenderPasses(int meta) {
        return 2;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack s, int pass) {
        return pass == 1 ? head : itemIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return pass == 1 ? head : itemIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        return pass == 1 ? tint(age(s)) : 0xFFFFFF;
    }

    /**
     * The head's colour: the alloy it was made with (Valier Magic's own colour for a material GregTech has no tool
     * numbers for, as Starmetal on a client).
     */
    public static int tint(int age) {
        String a = alloy(age);
        if (ForgedMaterials.known(a)) return ForgedMaterials.renderColour(a);
        com.valier.magic.material.MagicMaterial m = com.valier.magic.material.MagicMaterial.byName(a);
        return m != null ? ForgedMaterials.liftColour(m.colour()) : ForgedMaterials.renderColour(a);
    }
}
