package com.valier.magic.embers.forged;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * {@code valiermagic:tool_part}: a forged tool's head, binding or handle (damage value = kind, see {@link ToolParts}),
 * drawn as a grey shape tinted in its material's colour.
 */
public class ItemToolPart extends Item {

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;
    /** Core kinds' icons (later ages' cores, {@link ToolParts#addCore}). */
    @SideOnly(Side.CLIENT)
    private java.util.Map<Integer, IIcon> coreIcons;

    public ItemToolPart() {
        setUnlocalizedName("valiermagic.tool_part");
        setTextureName("valiermagic:embers/forged/part_head_pickaxe");
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        int k = ToolParts.isCore(s.getItemDamage()) ? s.getItemDamage()
            : Math.max(0, Math.min(ToolParts.ALL_KINDS - 1, s.getItemDamage()));
        String m = s.hasTagCompound() ? s.getTagCompound()
            .getString(ToolParts.MATERIAL) : "";
        String name = StatCollector.translateToLocalFormatted(
            "item.valiermagic.tool_part." + ToolParts.kindName(k) + ".of",
            m.isEmpty() ? "?" : ForgedMaterials.displayName(m));
        return ToolParts.grade(s) > 0
            ? StatCollector.translateToLocalFormatted("valiermagic.embers.forged.folded_name", name, ToolParts.grade(s))
            : name;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        int k = ToolParts.kind(s);
        String m = ToolParts.material(s);
        if (k < 0 || m == null) {
            lines.add(EnumChatFormatting.RED + StatCollector.translateToLocal("valiermagic.embers.forged.unknown"));
            return;
        }
        ForgedMaterials.Stats st = ForgedMaterials.stats(m);
        if (ToolParts.isFace(k)) {
            lines.add(
                EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                    "valiermagic.embers.forged.part.head",
                    st.quality,
                    String.format("%.1f", st.speed),
                    st.durability));
            if (ToolParts.grade(s) > 0) lines.add(
                EnumChatFormatting.AQUA + StatCollector
                    .translateToLocalFormatted("valiermagic.embers.forged.part.grade", ToolParts.grade(s)));
            // 1.7.1: layering
            String layer = ToolParts.layer(s), pending = ToolParts.layerPending(s);
            if (layer != null) lines.add(
                EnumChatFormatting.AQUA + StatCollector
                    .translateToLocalFormatted("valiermagic.forge.part.layer", ForgedMaterials.displayName(layer)));
            if (pending != null) lines.add(
                EnumChatFormatting.YELLOW + StatCollector.translateToLocalFormatted(
                    "valiermagic.forge.part.layer_pending",
                    ForgedMaterials.displayName(pending)));
        } else if (ToolParts.isCore(k)) {
            // a core: its own trait, and that trait's own lines (a starlight core's charge)
            ToolParts.Core c = ToolParts.core(k);
            lines.add(
                EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                    "valiermagic.embers.forged.core.tip",
                    ToolTraits.name(c.traitId),
                    c.level));
            com.valier.magic.socket.SocketEffect eff = ToolTraits.effect(c.traitId);
            if (eff != null) eff.tooltip(s, ToolTraits.power(c.level, 0), lines);
        } else if (k == ToolParts.BINDING || k == ToolParts.FITTINGS || k == ToolParts.SPRING) lines.add(
            EnumChatFormatting.GRAY
                + StatCollector.translateToLocalFormatted("valiermagic.embers.forged.part.binding", st.durability / 4));
        else lines.add(
            EnumChatFormatting.GRAY
                + StatCollector.translateToLocalFormatted("valiermagic.embers.forged.part.handle", st.durability));
        traitLines(s, lines);
        double worn = ToolParts.worn(s);
        if (worn > 0) lines.add(
            EnumChatFormatting.DARK_RED + StatCollector
                .translateToLocalFormatted("valiermagic.embers.forged.part.worn", Math.round(worn * 100)));
    }

    /** The part's material traits and added traits, one line each. */
    static void traitLines(ItemStack s, List<String> lines) {
        String m = ToolParts.material(s);
        for (ForgedMaterials.MaterialTrait mt : ForgedMaterials.traits(m)) lines.add(
            EnumChatFormatting.GOLD + StatCollector.translateToLocalFormatted(
                "valiermagic.embers.forged.part.material_trait",
                ToolTraits.name(mt.id),
                mt.level,
                mt.scale < 1 ? StatCollector.translateToLocal("valiermagic.embers.forged.half") : ""));
        NBTTagList own = ToolParts.traits(s);
        for (int i = 0; i < own.tagCount(); i++) lines.add(
            EnumChatFormatting.LIGHT_PURPLE + StatCollector.translateToLocalFormatted(
                "valiermagic.embers.forged.part.trait",
                ToolTraits.name(
                    own.getCompoundTagAt(i)
                        .getString(ToolParts.ID)),
                own.getCompoundTagAt(i)
                    .getInteger(ToolParts.LEVEL)));
        int k = ToolParts.kind(s);
        if (k >= 0) lines.add(
            EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocalFormatted(
                "valiermagic.embers.forged.part.slots",
                own.tagCount(),
                ToolTraits.maxTraits(k)));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int k = 0; k < ToolParts.KINDS; k++)
            for (String m : ForgedMaterials.SAMPLES) if (ForgedMaterials.known(m)) list.add(ToolParts.make(k, m));
        for (CoreSamples c : CORE_SAMPLES) {
            ItemStack s = c.sample();
            if (s != null) list.add(s);
        }
        // 1.7: Forgecraft's parts, in the materials that make them
        for (int k = ToolParts.HEAD_FELLING; k < ToolParts.ALL_KINDS; k++)
            for (String m : FORGE_SAMPLES) if (ForgedMaterials.known(m)) list.add(ToolParts.make(k, m));
        // the later ages' heads (hammer, excavator), only in the materials that make them
        for (int k : new int[] { ToolParts.HEAD_HAMMER, ToolParts.HEAD_EXCAVATOR })
            for (String m : ToolParts.EXTRA_HEAD_SAMPLES)
                if (ForgedMaterials.known(m) && ForgedTools.TOOLS[ForgedTools.toolKind(k)] != null)
                    list.add(ToolParts.make(k, m));
    }

    /** A core's sample for the creative tab and NEI (its age's material), or null while that material is missing. */
    public interface CoreSamples {

        ItemStack sample();
    }

    /** Forgecraft's sample materials for its parts in the creative tab (1.7; set by Forgecraft). */
    public static final java.util.List<String> FORGE_SAMPLES = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Later ages add their cores' samples here. */
    public static final java.util.List<CoreSamples> CORE_SAMPLES = new java.util.ArrayList<>();

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        icons = new IIcon[ToolParts.ALL_KINDS];
        coreIcons = new java.util.HashMap<>();
        for (ToolParts.Core c : ToolParts.cores())
            coreIcons.put(c.kind, r.registerIcon("valiermagic:embers/forged/part_" + c.name));
        for (int k = 0; k < ToolParts.ALL_KINDS; k++) {
            // kinds 6 and 7 are cores: the ember core is its own item, the starlight core has its icon above
            boolean part = ToolParts.isPartKind(k);
            icons[k] = part ? r.registerIcon("valiermagic:embers/forged/part_" + ToolParts.KIND_NAMES[k]) : null;
        }
        for (int k = 0; k < ToolParts.ALL_KINDS; k++) if (icons[k] == null) icons[k] = icons[0];
        itemIcon = icons[0];
        glint = r.registerIcon("valiermagic:embers/forged/overlay_starlit");
        blank = r.registerIcon("valiermagic:embers/forged/overlay_blank");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        IIcon core = coreIcons == null ? null : coreIcons.get(damage);
        if (core != null) return core;
        return icons[Math.max(0, Math.min(ToolParts.ALL_KINDS - 1, damage))];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        if (pass > 0) return Math.max(0, glintColour(s)); // the glint takes its trait's colour
        String m = s.hasTagCompound() ? s.getTagCompound()
            .getString(ToolParts.MATERIAL) : "";
        return m.isEmpty() ? 0xFFFFFF : ForgedMaterials.renderColour(m);
    }

    // ---- a second pass: a starry glint on parts with starlight in them (infused, or a starlit material)

    @SideOnly(Side.CLIENT)
    private IIcon glint, blank;

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderPasses(int meta) {
        return 2;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack s, int pass) {
        if (pass == 0) return getIconFromDamage(s.getItemDamage());
        return starlit(s) ? glint : blank;
    }

    static boolean starlit(ItemStack s) {
        return glintColour(s) >= 0;
    }

    /** The glint's colour from the part's strongest sorcery.* trait (added or its material's); -1 with none. */
    static int glintColour(ItemStack s) {
        String best = null;
        int level = -1;
        net.minecraft.nbt.NBTTagList own = ToolParts.traits(s);
        for (int i = 0; i < own.tagCount(); i++) {
            String id = own.getCompoundTagAt(i)
                .getString(ToolParts.ID);
            int lv = own.getCompoundTagAt(i)
                .getInteger(ToolParts.LEVEL);
            if (id.startsWith("sorcery.") && lv > level) {
                best = id;
                level = lv;
            }
        }
        for (ForgedMaterials.MaterialTrait mt : ForgedMaterials.traits(ToolParts.material(s)))
            if (mt.id.startsWith("sorcery.") && mt.level > level) {
                best = mt.id;
                level = mt.level;
            }
        return best == null ? -1 : ItemForgedTool.traitColour(best);
    }
}
