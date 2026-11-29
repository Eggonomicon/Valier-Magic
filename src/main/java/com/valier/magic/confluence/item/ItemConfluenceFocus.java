package com.valier.magic.confluence.item;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.valier.magic.confluence.tile.TileConfluenceStone;

/**
 * The bound foci some Vigils take on a plinth, each set by hand once:
 * <ul>
 * <li>{@link #SOUL_LENS}: right-click a monster to seal its kind (not bosses), for the mob Calling;</li>
 * <li>{@link #SHAPING}: sneak-use to switch between levelling and filling, for Earthshaping;</li>
 * <li>{@link #BIOME}: sneak-use to take the biome you stand in, for Biome Shaping;</li>
 * <li>{@link #LINK}: use on a Confluence Stone to bind it as the target, for Confluence Link;</li>
 * <li>{@link #ORE}: use on an ore block to take its kind, for Ore Seeding.</li>
 * </ul>
 */
public class ItemConfluenceFocus extends ItemMeta {

    public static final int SOUL_LENS = 0, SHAPING = 1, BIOME = 2, LINK = 3, ORE = 4;

    public ItemConfluenceFocus() {
        super("confluence_focus", "focus_", "soul_lens", "shaping", "biome", "link", "ore_seed");
        setMaxStackSize(1);
    }

    public static NBTTagCompound tag(ItemStack s) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        return s.getTagCompound();
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack s, EntityPlayer p, EntityLivingBase e) {
        if (s.getItemDamage() != SOUL_LENS || p.worldObj.isRemote) return false;
        if (!(e instanceof IMob) || e instanceof IBossDisplayData) {
            p.addChatMessage(new ChatComponentTranslation("valiermagic.confluence.lens.no"));
            return true;
        }
        String id = EntityList.getEntityString(e);
        if (id == null) return false;
        ItemStack held = p.getHeldItem();
        if (held == null || held.getItem() != this) return false;
        tag(held).setString("Mob", id);
        p.addChatMessage(new ChatComponentTranslation("valiermagic.confluence.lens.sealed", e.getCommandSenderName()));
        return true;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (w.isRemote || !p.isSneaking()) return s;
        if (s.getItemDamage() == SHAPING) {
            boolean fill = !tag(s).getBoolean("Fill");
            tag(s).setBoolean("Fill", fill);
            p.addChatMessage(
                new ChatComponentTranslation(
                    fill ? "valiermagic.confluence.shaping.fill" : "valiermagic.confluence.shaping.level"));
        } else if (s.getItemDamage() == BIOME) {
            BiomeGenBase b = w.getBiomeGenForCoords((int) Math.floor(p.posX), (int) Math.floor(p.posZ));
            tag(s).setInteger("Biome", b.biomeID);
            p.addChatMessage(new ChatComponentTranslation("valiermagic.confluence.biome.set", b.biomeName));
        }
        return s;
    }

    @Override
    public boolean onItemUseFirst(ItemStack s, EntityPlayer p, World w, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        if (w.isRemote) return false;
        if (s.getItemDamage() == LINK && w.getTileEntity(x, y, z) instanceof TileConfluenceStone) {
            NBTTagCompound t = tag(s);
            t.setInteger("Dim", w.provider.dimensionId);
            t.setInteger("X", x);
            t.setInteger("Y", y);
            t.setInteger("Z", z);
            p.addChatMessage(new ChatComponentTranslation("valiermagic.confluence.link.set", x, y, z));
            return true;
        }
        if (s.getItemDamage() == ORE) {
            Block b = w.getBlock(x, y, z);
            int meta = w.getBlockMetadata(x, y, z);
            if (!com.valier.magic.confluence.rite.OreSeeding.isSeedable(w, x, y, z)) {
                p.addChatMessage(new ChatComponentTranslation("valiermagic.confluence.ore.no"));
                return true;
            }
            NBTTagCompound t = tag(s);
            t.setString("Block", Block.blockRegistry.getNameForObject(b));
            t.setInteger("Meta", meta);
            t.setInteger("Dim", w.provider.dimensionId);
            p.addChatMessage(
                new ChatComponentTranslation(
                    "valiermagic.confluence.ore.set",
                    new ItemStack(b, 1, b.damageDropped(meta)).getDisplayName()));
            return true;
        }
        return false;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        NBTTagCompound t = s.getTagCompound();
        switch (s.getItemDamage()) {
            case SOUL_LENS:
                lines.add(
                    t != null && t.hasKey("Mob")
                        ? StatCollector.translateToLocalFormatted(
                            "valiermagic.confluence.lens.tip",
                            StatCollector.translateToLocal("entity." + t.getString("Mob") + ".name"))
                        : StatCollector.translateToLocal("valiermagic.confluence.lens.empty"));
                break;
            case SHAPING:
                lines.add(
                    StatCollector.translateToLocal(
                        t != null && t.getBoolean("Fill") ? "valiermagic.confluence.shaping.fill"
                            : "valiermagic.confluence.shaping.level"));
                break;
            case BIOME:
                if (t != null && t.hasKey("Biome")) {
                    BiomeGenBase b = BiomeGenBase.getBiome(t.getInteger("Biome"));
                    lines.add(
                        StatCollector.translateToLocalFormatted(
                            "valiermagic.confluence.biome.tip",
                            b == null ? "?" : b.biomeName));
                } else lines.add(StatCollector.translateToLocal("valiermagic.confluence.biome.empty"));
                break;
            case LINK:
                lines
                    .add(
                        t != null && t.hasKey("X")
                            ? StatCollector.translateToLocalFormatted(
                                "valiermagic.confluence.link.tip",
                                t.getInteger("X"),
                                t.getInteger("Y"),
                                t.getInteger("Z"),
                                t.getInteger("Dim"))
                            : StatCollector.translateToLocal("valiermagic.confluence.link.empty"));
                break;
            default:
                lines.add(
                    t != null && t.hasKey("Block")
                        ? StatCollector.translateToLocalFormatted(
                            "valiermagic.confluence.ore.tip",
                            t.getString("Block") + ":" + t.getInteger("Meta"))
                        : StatCollector.translateToLocal("valiermagic.confluence.ore.empty"));
        }
    }
}
