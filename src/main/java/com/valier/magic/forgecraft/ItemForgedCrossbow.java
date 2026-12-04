package com.valier.magic.forgecraft;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.socket.ISocketHost;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Forged Crossbow ({@code valiermagic:forged_crossbow}, HV): a forged bow's limbs and string on a stock (a GT rod)
 * with a GT spring, made at the Dawnstone Anvil from a forged bow. Hold use to load a forged bolt (36 ticks at Steam,
 * 20 at its fastest); use again to shoot it, faster and harder than a bow (speed 4, a bolt's damage from its head). One
 * use a shot.
 */
public class ItemForgedCrossbow extends Item implements ISocketHost, ForgedGear.IForgedPiece {

    /** Self-tests: bolts fired. */
    public static long shots;

    public ItemForgedCrossbow() {
        setUnlocalizedName("valiermagic.forged_crossbow");
        setTextureName("valiermagic:forgecraft/crossbow_stock");
        setMaxStackSize(1);
        setMaxDamage(0);
        setFull3D();
    }

    @Override
    public int piece() {
        return ForgedGear.CROSSBOW;
    }

    /** The bolt it holds, or null. */
    public static ItemStack loaded(ItemStack s) {
        NBTTagCompound t = ForgedGear.tag(s);
        return t == null || !t.hasKey(ForgedGear.LOADED) ? null
            : ItemStack.loadItemStackFromNBT(t.getCompoundTag(ForgedGear.LOADED));
    }

    @Override
    public EnumAction getItemUseAction(ItemStack s) {
        return EnumAction.bow;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack s) {
        return Ranged.loadTicks(s);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (ForgedGear.isBroken(s)) return s;
        if (loaded(s) != null) {
            fire(s, w, p);
            return s;
        }
        if (Ranged.ammoSlot(p, ItemForgedAmmo.BOLT) >= 0) p.setItemInUse(s, getMaxItemUseDuration(s));
        return s;
    }

    /** Loading done: a bolt goes from the bag onto the stock. */
    @Override
    public ItemStack onEaten(ItemStack s, World w, EntityPlayer p) {
        load(s, p);
        return s;
    }

    /** Loads a bolt from the player's bag; false with none. */
    public static boolean load(ItemStack s, EntityPlayer p) {
        NBTTagCompound t = ForgedGear.tag(s);
        if (t == null || t.hasKey(ForgedGear.LOADED)) return false;
        int slot = Ranged.ammoSlot(p, ItemForgedAmmo.BOLT);
        if (slot < 0) return false;
        t.setTag(
            ForgedGear.LOADED,
            Ranged.peek(p, slot)
                .writeToNBT(new NBTTagCompound()));
        Ranged.take(p, slot);
        p.worldObj.playSoundAtEntity(p, "random.click", 0.6f, 0.8f);
        return true;
    }

    /** Shoots the loaded bolt; false if none. */
    public static boolean fire(ItemStack s, World w, EntityPlayer p) {
        ItemStack bolt = loaded(s);
        if (bolt == null || ForgedGear.isBroken(s)) return false;
        ForgedGear.tag(s)
            .removeTag(ForgedGear.LOADED);
        PieceStats st = ForgedGear.stats(s);
        double speed = Math.min(Ranged.MAX_BOLT_SPEED, Ranged.BOLT_SPEED * (1 + 0.02 * (st == null ? 0 : st.age)));
        EntityForgedArrow a = new EntityForgedArrow(w, p, (float) (speed / 1.5));
        a.setDamage(Ranged.damage(bolt));
        a.ammo = bolt;
        a.setIsCritical(true);
        if (p.capabilities.isCreativeMode) a.canBePickedUp = 2;
        a.bowSlot = p.inventory.currentItem;
        a.executioner = Mastery.executioner(Mastery.power(s, Mastery.EXECUTIONER));
        w.playSoundAtEntity(p, "random.bow", 1.0f, 0.6f);
        ForgedGear.use(s, 1, p);
        if (!w.isRemote) w.spawnEntityInWorld(a);
        shots++;
        return true;
    }

    @Override
    public int getItemEnchantability() {
        return 0;
    }

    @Override
    public int hostTier(ItemStack s) {
        PieceStats st = ForgedGear.stats(s);
        if (st == null) return 0;
        return Math.min(10, st.hostTier + (st.traits.containsKey(MetalTraits.THAUMIUM) ? 1 : 0));
    }

    @Override
    public boolean socketsWork(ItemStack s) {
        return !ForgedGear.isBroken(s);
    }

    @Override
    public boolean showDurabilityBar(ItemStack s) {
        return ForgedGear.tag(s) != null && (ForgedGear.damage(s) > 0 || ForgedGear.isBroken(s));
    }

    @Override
    public double getDurabilityForDisplay(ItemStack s) {
        if (ForgedGear.isBroken(s)) return 1.0;
        return ForgedGear.damage(s) / (double) Math.max(1, ForgedGear.maxUses(s));
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        return Pieces.name(s, getUnlocalizedName());
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        PieceStats st = ForgedGear.stats(s);
        if (st == null) {
            lines.add(EnumChatFormatting.RED + StatCollector.translateToLocal("valiermagic.embers.forged.unknown"));
            return;
        }
        Tooltips.parts(st, lines);
        lines.add(
            EnumChatFormatting.AQUA
                + StatCollector.translateToLocalFormatted("valiermagic.forge.crossbow.stats", Ranged.loadTicks(s)));
        ItemStack bolt = loaded(s);
        if (bolt != null) lines.add(
            EnumChatFormatting.GRAY
                + StatCollector.translateToLocalFormatted("valiermagic.forge.crossbow.loaded", bolt.getDisplayName()));
        Tooltips.wear(s, st, lines);
        Tooltips.traits(st, lines, s);
        Mastery.tooltip(s, lines);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (String m : ForgeContent.SAMPLE_METALS) {
            ItemStack a = ForgedGear.sample(ForgedGear.CROSSBOW, m, m);
            if (a != null) list.add(a);
        }
    }

    // ---- the look: stock and limbs (tinted), the string slack or drawn, a loaded bolt

    @SideOnly(Side.CLIENT)
    private IIcon stock, limbs, slack, drawn, bolt, blank;

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderPasses(int meta) {
        return 4;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        String n = "valiermagic:forgecraft/crossbow_";
        stock = r.registerIcon(n + "stock");
        limbs = r.registerIcon(n + "limbs");
        slack = r.registerIcon(n + "string");
        drawn = r.registerIcon(n + "string_drawn");
        bolt = r.registerIcon(n + "bolt");
        blank = r.registerIcon("valiermagic:embers/forged/overlay_blank");
        itemIcon = stock;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack s, int pass) {
        boolean l = ForgedGear.tag(s) != null && ForgedGear.tag(s)
            .hasKey(ForgedGear.LOADED);
        switch (pass) {
            case 0:
                return stock;
            case 1:
                return limbs;
            case 2:
                return l ? drawn : slack;
            default:
                return l ? bolt : blank;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int meta, int pass) {
        return pass == 0 ? stock : pass == 1 ? limbs : pass == 2 ? slack : blank;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        if (pass >= 2) return 0xFFFFFF;
        PieceStats st = ForgedGear.stats(s);
        if (st == null) return 0xFFFFFF;
        String m = pass == 0 ? st.third : st.face;
        int c = m == null ? 0x966C3E : ForgedMaterials.renderColour(m);
        return ForgedGear.isBroken(s) ? (c >> 1) & 0x7F7F7F : c;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack s, int pass) {
        return pass == 1 && ForgedGear.isEternal(s);
    }
}
