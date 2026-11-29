package com.valier.magic.embers.zpm;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.embers.item.ItemSimple;

/**
 * Ember Core ({@code valiermagic:ember_core}, ZPM): the fourth part of a forged tool ({@link ToolParts#CORE}), set into
 * a finished tool at the Dawnstone Anvil. It holds one added trait (infused at the Ember Infusion Matrix or etched at
 * the Rune Scribe) at full strength, and gives its material's traits at half: a Nova alloy core brings Nova's
 * ember-fed edge. Part NBT as any forged part: {@code {Kind: 6, Material, Traits}}.
 */
public class ItemEmberCore extends ItemSimple {

    public ItemEmberCore() {
        super("ember_core", "core_stone");
        setMaxStackSize(16);
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        String m = ToolParts.material(s);
        return m == null ? super.getItemStackDisplayName(s)
            : StatCollector.translateToLocalFormatted("item.valiermagic.ember_core.of", ForgedMaterials.displayName(m));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        String m = ToolParts.material(s);
        if (m == null) {
            lines.add(EnumChatFormatting.RED + StatCollector.translateToLocal("valiermagic.embers.forged.unknown"));
            return;
        }
        lines.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("valiermagic.embers.zpm.core.tip"));
        for (ForgedMaterials.MaterialTrait mt : ForgedMaterials.traits(m)) lines.add(
            EnumChatFormatting.GOLD + StatCollector.translateToLocalFormatted(
                "valiermagic.embers.forged.part.material_trait",
                ToolTraits.name(mt.id),
                mt.level,
                StatCollector.translateToLocal("valiermagic.embers.forged.half")));
        NBTTagList own = ToolParts.traits(s);
        for (int i = 0; i < own.tagCount(); i++) lines.add(
            EnumChatFormatting.LIGHT_PURPLE + StatCollector.translateToLocalFormatted(
                "valiermagic.embers.forged.part.trait",
                ToolTraits.name(
                    own.getCompoundTagAt(i)
                        .getString(ToolParts.ID)),
                own.getCompoundTagAt(i)
                    .getInteger(ToolParts.LEVEL)));
        lines.add(
            EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocalFormatted(
                "valiermagic.embers.forged.part.slots",
                own.tagCount(),
                ToolTraits.maxTraits(ToolParts.CORE)));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        String m = ZpmContent.coreMaterial();
        ItemStack s = m == null ? null : ToolParts.make(ToolParts.CORE, m);
        if (s != null) list.add(s);
    }
}
