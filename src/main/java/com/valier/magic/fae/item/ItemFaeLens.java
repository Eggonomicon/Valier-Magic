package com.valier.magic.fae.item;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.fae.FaeConfig;
import com.valier.magic.fae.api.FaeApi;
import com.valier.magic.fae.bower.TileFaeBower;
import com.valier.magic.fae.genetics.FaeGenome;
import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.genetics.Trait;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Fairy Lens: reads for a little glimmer, which it holds (up to {@code fairy.lensCapacity}). Used in the air it
 * reads every unread fairy in the player's inventory (their traits then show on hover); on a Fairy Bower, its
 * Sovereign, its mate and what stops it; anywhere, the chunk's backlash once Magi-Tech gives the fairies a reader
 * ({@code FaeApi.setBacklashReader}). Refilled with glowstone dust or redstone (sneak and use it in the air), or by
 * crafting it with them.
 */
public class ItemFaeLens extends Item {

    public ItemFaeLens() {
        setUnlocalizedName("valiermagic.fairy_lens");
        setMaxStackSize(1);
    }

    public static int verdure(ItemStack st) {
        return st != null && st.hasTagCompound() ? st.getTagCompound()
            .getInteger("Verdure") : 0;
    }

    public static void setVerdure(ItemStack st, int v) {
        if (!st.hasTagCompound()) st.setTagCompound(new NBTTagCompound());
        st.getTagCompound()
            .setInteger("Verdure", Math.max(0, Math.min(FaeConfig.lensCapacity, v)));
    }

    /** Takes {@code cost} verdure (free in creative); false (and says so) when the Lens holds too little. */
    static boolean pay(ItemStack lens, int cost, EntityPlayer p) {
        if (cost <= 0 || p != null && p.capabilities.isCreativeMode) return true;
        int v = verdure(lens);
        if (v < cost) {
            if (p != null) say(
                p,
                EnumChatFormatting.RED + StatCollector.translateToLocalFormatted("valiermagic.fairy.lens.empty", cost));
            return false;
        }
        setVerdure(lens, v - cost);
        return true;
    }

    static void say(EntityPlayer p, String s) {
        p.addChatMessage(new ChatComponentText(s));
    }

    static void say(EntityPlayer p, List<String> lines) {
        for (String s : lines) say(p, s);
    }

    // ---- what the Lens reads (plain functions: the self-tests check these texts)
    /** A fae item: its name, then a line per trait; a Sovereign's life and mate. */
    public static List<String> readFae(ItemStack fae) {
        List<String> out = new ArrayList<>();
        FaeGenome g = ItemFae.genome(fae);
        if (g == null) return out;
        out.add(EnumChatFormatting.GOLD + fae.getDisplayName());
        out.addAll(g.describe());
        if (fae.getItemDamage() == ItemFae.SOVEREIGN) {
            out.add(
                EnumChatFormatting.GRAY + StatCollector
                    .translateToLocalFormatted("valiermagic.fairy.tip.life", ItemFae.life(fae), ItemFae.maxLife(fae)));
            FaeGenome m = ItemFae.mate(fae);
            if (m != null) out.add(
                EnumChatFormatting.GRAY
                    + StatCollector.translateToLocalFormatted("valiermagic.fairy.tip.mate", m.speciesPair()));
        }
        return out;
    }

    /** A Bower: whether it works and what stops it, then its Sovereign. */
    public static List<String> readBower(TileFaeBower b) {
        List<String> out = new ArrayList<>();
        out.add(EnumChatFormatting.GOLD + StatCollector.translateToLocal("tile.valiermagic.fairy_bower.name"));
        ItemStack resident = b.getStackInSlot(TileFaeBower.QUEEN);
        if ((b.status & TileFaeBower.SPACE) != 0 || (com.valier.magic.fae.mirror.Mirror.available()
            && com.valier.magic.fae.mirror.MirrorFairies.isMirror(resident))) {
            com.valier.magic.fae.compat.FaeWaila.lines(com.valier.magic.fae.compat.FaeWaila.data(b), out, true);
            return out;
        }
        for (String l : b.targetLines(b.targetIndex())) out.add(StatCollector.translateToLocalFormatted("valiermagic.fairy.target.line", l));
        if (b.sovereign() == null) {
            out.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("valiermagic.fairy.lens.no_sovereign"));
            return out;
        }
        if (b.working())
            out.add(EnumChatFormatting.GREEN + StatCollector.translateToLocal("valiermagic.fairy.lens.working"));
        for (int i = 0; i < TileFaeBower.STATUS_KEYS.length; i++) if ((b.status & (1 << i)) != 0) out.add(
            EnumChatFormatting.YELLOW
                + StatCollector.translateToLocal("valiermagic.fairy.status." + TileFaeBower.STATUS_KEYS[i]));
        out.addAll(readFae(b.getStackInSlot(TileFaeBower.QUEEN)));
        out.add(
            EnumChatFormatting.GRAY + StatCollector
                .translateToLocalFormatted("valiermagic.fairy.lens.record", b.cyclesWorked, b.dustMade, b.broods));
        return out;
    }

    /** The chunk's backlash, or that there is no reading yet (no backlash in this pack build). */
    public static String backlashLine(World w, int x, int z) {
        if (!FaeApi.hasBacklash())
            return EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocal("valiermagic.fairy.lens.no_backlash");
        int stage = FaeApi.backlashStage(w, x >> 4, z >> 4), amount = FaeApi.backlashAmount(w, x >> 4, z >> 4);
        return EnumChatFormatting.LIGHT_PURPLE + StatCollector.translateToLocalFormatted(
            "valiermagic.fairy.lens.backlash",
            amount,
            StatCollector.translateToLocal("valiermagic.fairy.backlash." + Math.max(0, Math.min(3, stage))));
    }

    /** What the Lens shows for a block (no verdure taken: {@link #use} pays). */
    public static List<String> readBlock(World w, int x, int y, int z) {
        List<String> out = new ArrayList<>();
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileFaeBower b) out.addAll(readBower(b));
        out.add(backlashLine(w, x, z));
        return out;
    }

    /** A block's name as its item shows it (subtyped blocks name themselves through their item). */
    static String blockName(World w, int x, int y, int z) {
        net.minecraft.block.Block b = w.getBlock(x, y, z);
        Item it = Item.getItemFromBlock(b);
        if (it != null) {
            ItemStack st = new ItemStack(it, 1, b.damageDropped(w.getBlockMetadata(x, y, z)));
            String n = st.getDisplayName();
            if (n != null && !n.endsWith(".name")) return n;
        }
        return b.getLocalizedName();
    }

    /** Glimmer an item refills: glowstone dust 32, redstone 16 (the 1.8 stand-ins for Verdance's verdure). */
    public static int glimmerOf(ItemStack st) {
        if (st == null) return 0;
        if (st.getItem() == net.minecraft.init.Items.glowstone_dust) return FaeConfig.lensGlowstone;
        if (st.getItem() == net.minecraft.init.Items.redstone) return FaeConfig.lensRedstone;
        return 0;
    }

    /** Refills the Lens from the player's inventory (one item); the verdure added, 0 when full or nothing to use. */
    public static int refill(ItemStack lens, EntityPlayer p) {
        if (FaeConfig.lensCapacity - verdure(lens) <= 0) return 0;
        for (int i = 0; i < p.inventory.mainInventory.length; i++) {
            ItemStack st = p.inventory.mainInventory[i];
            int g = glimmerOf(st);
            if (g <= 0) continue;
            int before = verdure(lens);
            setVerdure(lens, before + g);
            if (!p.capabilities.isCreativeMode && --st.stackSize <= 0) p.inventory.mainInventory[i] = null;
            p.inventoryContainer.detectAndSendChanges();
            return verdure(lens) - before;
        }
        return 0;
    }

    /** Using the Lens on a block (server). */
    public static void use(ItemStack lens, EntityPlayer p, World w, int x, int y, int z, int side) {
        TileEntity te = w.getTileEntity(x, y, z);
        int cost = te instanceof TileFaeBower ? FaeConfig.lensFaeCost
            : FaeApi.hasBacklash() ? FaeConfig.lensBacklashCost : 0;
        if (!pay(lens, cost, p)) return;
        if (te instanceof TileFaeBower b && ItemFae.is(b.getStackInSlot(TileFaeBower.QUEEN), ItemFae.SOVEREIGN))
            ItemFae.setRead(b.getStackInSlot(TileFaeBower.QUEEN));
        say(p, readBlock(w, x, y, z));
    }

    /** Using it in the air: reads every unread fae in the inventory; the number read. */
    public static int readInventory(ItemStack lens, EntityPlayer p) {
        int read = 0;
        for (ItemStack st : p.inventory.mainInventory) {
            if (st == null || st.getItem() != com.valier.magic.fae.FaeContent.fae || ItemFae.isRead(st)) continue;
            if (!pay(lens, FaeConfig.lensFaeCost * (st.getItemDamage() == ItemFae.SPRITE ? 1 : 1), p)) break;
            ItemFae.setRead(st);
            FaeGenome g = ItemFae.genome(st);
            say(p, EnumChatFormatting.GOLD + st.getDisplayName() + EnumChatFormatting.GRAY + ": " + g.summary());
            read++;
        }
        if (read == 0)
            say(p, EnumChatFormatting.GRAY + StatCollector.translateToLocal("valiermagic.fairy.lens.none_unread"));
        else if (p instanceof net.minecraft.entity.player.EntityPlayerMP mp && mp.playerNetServerHandler != null)
            p.inventoryContainer.detectAndSendChanges();
        return read;
    }

    /**
     * The click's client half on any block (the 1.7.2 rule): the Lens reads every block it is used on, so it is taken
     * here, after its packet has gone to the server (which reads in onItemUseFirst), and no use-item packet follows
     * (a click on a block doesn't also read the inventory).
     */
    @Override
    public boolean onItemUse(ItemStack st, EntityPlayer p, World w, int x, int y, int z, int side, float hx, float hy,
        float hz) {
        return w.isRemote;
    }

    @Override
    public boolean onItemUseFirst(ItemStack st, EntityPlayer p, World w, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        if (w.isRemote) return false; // the 1.7.2 rule: true here ended the click before the server heard of it
        use(st, p, w, x, y, z, side);
        return true;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack st, World w, EntityPlayer p) {
        if (w.isRemote) return st;
        if (p.isSneaking()) {
            int got = refill(st, p);
            say(
                p,
                got > 0
                    ? EnumChatFormatting.GREEN
                        + StatCollector.translateToLocalFormatted("valiermagic.fairy.lens.filled", got, verdure(st))
                    : EnumChatFormatting.GRAY
                        + StatCollector.translateToLocal("valiermagic.fairy.lens.nothing_to_fill"));
        } else readInventory(st, p);
        return st;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack st, EntityPlayer p, List lines, boolean advanced) {
        lines.add(
            EnumChatFormatting.GREEN + StatCollector
                .translateToLocalFormatted("valiermagic.fairy.lens.verdure", verdure(st), FaeConfig.lensCapacity));
        lines.add(EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocal("valiermagic.fairy.lens.how"));
    }

    @Override
    public boolean showDurabilityBar(ItemStack st) {
        return verdure(st) < FaeConfig.lensCapacity;
    }

    @Override
    public double getDurabilityForDisplay(ItemStack st) {
        return 1 - verdure(st) / (double) Math.max(1, FaeConfig.lensCapacity);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        itemIcon = reg.registerIcon("valiermagic:fairy/lens");
    }

    /** For the Codex: one species' line of its traits (a species book page). */
    public static String speciesLine(FaeSpecies s) {
        FaeGenome g = s.template();
        return s.localName() + ": " + Trait.HAUNT.alleleName(g.haunt()) + ", " + Trait.HOURS.alleleName(g.hours());
    }
}
