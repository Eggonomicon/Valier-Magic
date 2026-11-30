package com.valier.magic.sorcery.item;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.sorcery.sky.Discovery;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A Constellation Paper: an old star chart of one constellation (damage = its index), its stars drawn on it. Read
 * (right-click), it discovers that constellation and is used up. Found in old places; also the icons of the
 * constellations on the codex map.
 */
public class ItemConstellationPaper extends Item {

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemConstellationPaper() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
        setUnlocalizedName("valiersorcery.constellation_paper");
        setCreativeTab(SorceryItems.TAB);
    }

    public static ItemStack of(Constellation c) {
        return new ItemStack(SorceryItems.constellationPaper, 1, c.index);
    }

    public static Constellation of(ItemStack s) {
        int i = s.getItemDamage();
        return i >= 0 && i < Constellations.ALL.size() ? Constellations.ALL.get(i) : null;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        Constellation c = of(stack);
        if (c == null || world.isRemote) return stack;
        if (Discovery.knows(player, c)) {
            player.addChatMessage(new net.minecraft.util.ChatComponentTranslation("valiersorcery.paper.known"));
            return stack;
        }
        Discovery.discover(player, c);
        if (!player.capabilities.isCreativeMode) stack.stackSize--;
        return stack;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        Constellation c = of(stack);
        String name = c == null ? "?" : StatCollector.translateToLocal("valiersorcery.constellation." + c.name);
        return StatCollector.translateToLocalFormatted("item.valiersorcery.constellation_paper.name", name);
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        Constellation c = of(stack);
        if (c != null) lines.add(
            StatCollector.translateToLocal(
                "valiersorcery.paper.kind." + c.kind.name()
                    .toLowerCase()));
        lines.add(StatCollector.translateToLocal("valiersorcery.paper.hint"));
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (Constellation c : Constellations.ALL) list.add(new ItemStack(item, 1, c.index));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        icons = new IIcon[Constellations.ALL.size()];
        for (Constellation c : Constellations.ALL)
            icons[c.index] = reg.registerIcon("valiermagic:sorcery/constellation_" + c.name);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return icons[damage >= 0 && damage < icons.length ? damage : 0];
    }
}
