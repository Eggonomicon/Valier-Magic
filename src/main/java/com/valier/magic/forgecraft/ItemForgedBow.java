package com.valier.magic.forgecraft;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.ArrowNockEvent;

import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.socket.ISocketHost;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Forged Bow ({@code valiermagic:forged_bow}, LV): limbs, a grip and a string. The limbs' age sets its draw (22
 * ticks at Steam, one less an age) and speed (4% an age, 5% a fold); a fine-wire string draws 2 ticks faster. It shoots
 * forged arrows first, then plain arrows; a forged arrow's damage comes from its head. One use a shot.
 */
public class ItemForgedBow extends ItemBow implements ISocketHost, ForgedGear.IForgedPiece {

    /** Self-tests: shots fired. */
    public static long shots;

    public ItemForgedBow() {
        setUnlocalizedName("valiermagic.forged_bow");
        setTextureName("valiermagic:forgecraft/bow_limbs");
        setMaxStackSize(1);
        setMaxDamage(0);
    }

    @Override
    public int piece() {
        return ForgedGear.BOW;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack s) {
        return EnumAction.bow;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack s) {
        return 72000;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (ForgedGear.isBroken(s)) return s;
        ArrowNockEvent e = new ArrowNockEvent(p, s);
        MinecraftForge.EVENT_BUS.post(e);
        if (e.isCanceled()) return e.result;
        if (p.capabilities.isCreativeMode || Ranged.ammoSlot(p, ItemForgedAmmo.ARROW) >= 0)
            p.setItemInUse(s, getMaxItemUseDuration(s));
        return s;
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack s, World w, EntityPlayer p, int left) {
        int charge = getMaxItemUseDuration(s) - left;
        ArrowLooseEvent e = new ArrowLooseEvent(p, s, charge);
        MinecraftForge.EVENT_BUS.post(e);
        if (e.isCanceled()) return;
        charge = e.charge;
        shoot(s, w, p, charge);
    }

    /** Fires one arrow after {@code charge} ticks of draw; false if it didn't. */
    public static boolean shoot(ItemStack s, World w, EntityPlayer p, int charge) {
        if (ForgedGear.isBroken(s)) return false;
        int slot = Ranged.ammoSlot(p, ItemForgedAmmo.ARROW);
        if (slot < 0 && !p.capabilities.isCreativeMode) return false;
        float f = charge / (float) Ranged.drawTicks(s);
        f = (f * f + f * 2) / 3;
        if (f < 0.1f) return false;
        if (f > 1) f = 1;
        ItemStack ammo = slot >= 0 ? Ranged.peek(p, slot) : null;
        float speed = (float) Math.min(Ranged.MAX_SPEED, f * 3.0 * Ranged.power(s));
        EntityForgedArrow a = new EntityForgedArrow(w, p, speed / 1.5f); // the arrow multiplies its speed by 1.5
        a.setDamage(ammo == null ? 2.0 : Ranged.damage(ammo));
        if (ammo != null && ammo.getItem() == ItemForgedAmmo.item) a.ammo = ammo;
        if (f == 1) a.setIsCritical(true);
        if (p.capabilities.isCreativeMode) a.canBePickedUp = 2;
        a.bowSlot = p.inventory.currentItem;
        a.executioner = Mastery.executioner(Mastery.power(s, Mastery.EXECUTIONER));
        w.playSoundAtEntity(p, "random.bow", 1.0f, 1.0f / (itemRand.nextFloat() * 0.4f + 1.2f) + f * 0.5f);
        if (slot >= 0) Ranged.take(p, slot);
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
        String str = ForgedGear.string(s);
        lines.add(
            EnumChatFormatting.AQUA + StatCollector.translateToLocalFormatted(
                "valiermagic.forge.bow.stats",
                Ranged.drawTicks(s),
                Math.round(Ranged.power(s) * 100),
                str == null || str.isEmpty() ? StatCollector.translateToLocal("valiermagic.forge.bow.string")
                    : StatCollector
                        .translateToLocalFormatted("valiermagic.forge.bow.wire", ForgedMaterials.displayName(str))));
        Tooltips.wear(s, st, lines);
        Tooltips.traits(st, lines, s);
        Mastery.tooltip(s, lines);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (String m : ForgeContent.SAMPLE_METALS) {
            ItemStack a = ForgedGear.sample(ForgedGear.BOW, m, m);
            if (a != null) list.add(a);
        }
    }

    // ---- the look: limbs and grip (tinted), string, a nocked arrow while drawing

    @SideOnly(Side.CLIENT)
    private IIcon grip;
    @SideOnly(Side.CLIENT)
    private IIcon[] limbs, string, arrow;
    @SideOnly(Side.CLIENT)
    private IIcon blank;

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
        String n = "valiermagic:forgecraft/bow_";
        limbs = new IIcon[] { r.registerIcon(n + "limbs"), r.registerIcon(n + "limbs_pulling_0"),
            r.registerIcon(n + "limbs_pulling_1"), r.registerIcon(n + "limbs_pulling_2") };
        string = new IIcon[] { r.registerIcon(n + "string"), r.registerIcon(n + "string_pulling_0"),
            r.registerIcon(n + "string_pulling_1"), r.registerIcon(n + "string_pulling_2") };
        arrow = new IIcon[] { null, r.registerIcon(n + "arrow_pulling_0"), r.registerIcon(n + "arrow_pulling_1"),
            r.registerIcon(n + "arrow_pulling_2") };
        grip = r.registerIcon(n + "grip");
        blank = r.registerIcon("valiermagic:embers/forged/overlay_blank");
        itemIcon = limbs[0];
    }

    /** The draw stage: 0 resting, 1-3 pulling. */
    @SideOnly(Side.CLIENT)
    private int stage(ItemStack s, EntityPlayer p, ItemStack using, int left) {
        if (p == null || using != s) return 0;
        int drawn = getMaxItemUseDuration(s) - left;
        int full = Ranged.drawTicks(s);
        if (drawn >= full * 0.9) return 3;
        if (drawn > full * 0.65) return 2;
        return drawn > 0 ? 1 : 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack s, int pass, EntityPlayer p, ItemStack using, int left) {
        int st = stage(s, p, using, left);
        switch (pass) {
            case 0:
                return limbs[st];
            case 1:
                return grip;
            case 2:
                return string[st];
            default:
                return st > 0 ? arrow[st] : blank;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack s, int pass) {
        return getIcon(s, pass, null, null, 0);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int meta, int pass) {
        return pass == 0 ? limbs[0] : pass == 1 ? grip : pass == 2 ? string[0] : blank;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getItemIconForUseDuration(int stage) {
        return limbs[Math.max(0, Math.min(2, stage)) + 1];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        if (pass >= 2) return 0xFFFFFF;
        PieceStats st = ForgedGear.stats(s);
        if (st == null) return 0xFFFFFF;
        String m = pass == 0 ? st.face : st.third;
        int c = m == null ? 0x966C3E : ForgedMaterials.renderColour(m);
        return ForgedGear.isBroken(s) ? (c >> 1) & 0x7F7F7F : c;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack s, int pass) {
        return pass == 0 && ForgedGear.isEternal(s);
    }
}
