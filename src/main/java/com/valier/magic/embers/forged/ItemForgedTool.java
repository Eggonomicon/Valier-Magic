package com.valier.magic.embers.forged;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.valier.magic.socket.ISocketHost;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A forged pickaxe, axe, shovel or sword ({@code valiermagic:forged_<kind>}): its numbers come from its parts
 * ({@link ToolStats}), its wear is its own ({@link ForgedTools}; vanilla never destroys it), and it is a socket host
 * whose host tier comes from its parts ({@link ISocketHost}). Drawn in three tinted layers: handle, binding, head.
 */
public class ItemForgedTool extends Item implements ISocketHost {

    /** By tool kind: 0-3 the v1 tools, 4 and 5 the LuV hammer and excavator (their items are the LuV age's). */
    public static final String[] NAMES = { "forged_pickaxe", "forged_axe", "forged_shovel", "forged_sword",
        "forged_hammer", "forged_excavator" };
    public static final String[] TOOL_CLASS = { "pickaxe", "axe", "shovel", "sword", "pickaxe", "shovel" };
    /** The head layer's icon, {@code tool_<icon>_head}. */
    static final String[] ICON = { "pickaxe", "axe", "shovel", "sword", "hammer", "excavator" };
    private static final Material[] ROCK = { Material.rock, Material.iron, Material.anvil, Material.glass, Material.ice,
        Material.packedIce },
        GROUND = { Material.ground, Material.grass, Material.sand, Material.snow, Material.craftedSnow, Material.clay };
    private static final Material[][] EFFECTIVE = { ROCK,
        { Material.wood, Material.plants, Material.vine, Material.gourd, Material.leaves }, GROUND,
        { Material.web, Material.plants, Material.vine, Material.coral, Material.leaves, Material.gourd }, ROCK,
        GROUND };

    /** 0 pickaxe, 1 axe, 2 shovel, 3 sword, 4 hammer, 5 excavator ({@link ForgedTools#headKind}: its head). */
    public final int kind;
    private final Set<String> classes;
    @SideOnly(Side.CLIENT)
    private IIcon[] layers;

    public ItemForgedTool(int kind) {
        this.kind = kind;
        this.classes = Collections.singleton(TOOL_CLASS[kind]);
        setUnlocalizedName("valiermagic." + NAMES[kind]);
        setTextureName("valiermagic:embers/forged/tool_" + ICON[kind] + "_head");
        setMaxStackSize(1);
        setMaxDamage(0); // wear is kept in our own NBT, so vanilla never breaks the item
        setFull3D();
    }

    // ---- socket host

    @Override
    public int hostTier(ItemStack stack) {
        ToolStats st = ForgedTools.stats(stack);
        return st == null ? 0 : st.hostTier;
    }

    @Override
    public boolean socketsWork(ItemStack stack) {
        return !ForgedTools.isBroken(stack);
    }

    // ---- mining

    @Override
    public Set<String> getToolClasses(ItemStack stack) {
        return classes;
    }

    @Override
    public int getHarvestLevel(ItemStack stack, String toolClass) {
        if (!TOOL_CLASS[kind].equals(toolClass) || ForgedTools.isBroken(stack)) return -1;
        return ForgedTools.stats(stack).harvestLevel;
    }

    /** Does this tool's kind work on the block (its harvest tool, else its material)? */
    public boolean effectiveOn(Block block, int meta) {
        String tool = block.getHarvestTool(meta);
        if (tool != null && tool.equals(TOOL_CLASS[kind])) return true;
        Material m = block.getMaterial();
        for (Material e : EFFECTIVE[kind]) if (m == e) return tool == null || kind == 3;
        return false;
    }

    @Override
    public float getDigSpeed(ItemStack stack, Block block, int meta) {
        if (ForgedTools.isBroken(stack) || !effectiveOn(block, meta)) return 1f;
        ToolStats st = ForgedTools.stats(stack);
        if (block.getHarvestLevel(meta) > st.harvestLevel) return 1f;
        return st.speed; // as a GT tool of the head's material at most, even below hand speed for weak metals
    }

    @Override
    public float func_150893_a(ItemStack stack, Block block) {
        return getDigSpeed(stack, block, 0);
    }

    @Override
    public boolean canHarvestBlock(Block block, ItemStack stack) {
        if (ForgedTools.isBroken(stack)) return false;
        Material m = block.getMaterial();
        return switch (kind) {
            case 0, 4 -> m == Material.rock || m == Material.iron || m == Material.anvil;
            case 2, 5 -> block == Blocks.snow_layer || block == Blocks.snow;
            case 3 -> block == Blocks.web;
            default -> false;
        };
    }

    @Override
    public boolean onBlockDestroyed(ItemStack stack, World w, Block block, int x, int y, int z, EntityLivingBase by) {
        if (block.getBlockHardness(w, x, y, z) != 0) ForgedTools.use(stack, kind == 3 ? 2 : 1, by);
        return true;
    }

    @Override
    public boolean hitEntity(ItemStack stack, EntityLivingBase target, EntityLivingBase by) {
        ForgedTools.use(stack, kind == 3 ? 1 : 2, by);
        return true;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public Multimap getAttributeModifiers(ItemStack stack) {
        Multimap m = HashMultimap.create();
        ToolStats st = ForgedTools.stats(stack);
        if (st != null && !ForgedTools.isBroken(stack)) m.put(
            SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName(),
            new AttributeModifier(field_111210_e, "Weapon modifier", st.damage, 0));
        return m;
    }

    // ---- the sword blocks, as vanilla's

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return kind == 3 ? EnumAction.block : EnumAction.none;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return kind == 3 ? 72000 : 0;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World w, EntityPlayer p) {
        if (kind == 3) p.setItemInUse(stack, getMaxItemUseDuration(stack));
        return stack;
    }

    @Override
    public int getItemEnchantability() {
        return 0;
    }

    // ---- wear shown as a bar

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return ForgedTools.tag(stack) != null && (ForgedTools.damage(stack) > 0 || ForgedTools.isBroken(stack));
    }

    @Override
    public double getDurabilityForDisplay(ItemStack stack) {
        if (ForgedTools.isBroken(stack)) return 1.0;
        return ForgedTools.damage(stack) / (double) Math.max(1, ForgedTools.maxUses(stack));
    }

    // ---- names and tooltip

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        ToolStats st = ForgedTools.stats(s);
        if (st == null) return super.getItemStackDisplayName(s);
        String name = StatCollector
            .translateToLocalFormatted(getUnlocalizedName() + ".of", ForgedMaterials.displayName(st.head));
        if (ForgedTools.isUnbreakable(s))
            name = StatCollector.translateToLocalFormatted("valiermagic.embers.forged.unbreakable_name", name);
        return ForgedTools.isBroken(s)
            ? StatCollector.translateToLocalFormatted("valiermagic.embers.forged.broken_name", name)
            : name;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        ToolStats st = ForgedTools.stats(s);
        if (st == null) {
            lines.add(EnumChatFormatting.RED + StatCollector.translateToLocal("valiermagic.embers.forged.unknown"));
            return;
        }
        lines.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "valiermagic.embers.forged.tool.parts",
                ForgedMaterials.displayName(st.head) + (st.grade > 0 ? " +" + st.grade : ""),
                st.binding == null ? "-" : ForgedMaterials.displayName(st.binding),
                st.handle == null ? "-" : ForgedMaterials.displayName(st.handle)));
        if (st.core != null) lines.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "valiermagic.embers.forged.tool.core",
                ForgedMaterials.displayName(st.core)));
        int max = st.maxUses, left = ForgedTools.isBroken(s) ? 0 : max - ForgedTools.damage(s);
        int r = ForgedTools.reinforcement(s);
        if (ForgedTools.isUnbreakable(s)) lines.add(
            EnumChatFormatting.GOLD + StatCollector.translateToLocal("valiermagic.embers.forged.tool.unbreakable"));
        else if (r > 0) lines.add(
            EnumChatFormatting.AQUA + StatCollector.translateToLocalFormatted(
                "valiermagic.embers.forged.tool.reinforced",
                StatCollector.translateToLocal("valiermagic.embers.forged.reinforced." + r),
                Math.round((1 - ForgedTools.wearFactor(r)) * 100)));
        lines.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                kind == 3 ? "valiermagic.embers.forged.tool.stats_sword" : "valiermagic.embers.forged.tool.stats",
                st.harvestLevel,
                String.format("%.1f", st.speed),
                left,
                max));
        lines.add(
            EnumChatFormatting.DARK_GRAY
                + StatCollector.translateToLocalFormatted("valiermagic.embers.forged.tool.host", st.hostTier));
        if (ForgedTools.isBroken(s)) lines.add(
            EnumChatFormatting.RED + StatCollector.translateToLocalFormatted(
                "valiermagic.embers.forged.tool.broken",
                ForgedMaterials.displayName(st.head)));
        for (Map.Entry<String, Double> e : st.traits.entrySet()) {
            lines.add(
                EnumChatFormatting.GOLD + StatCollector.translateToLocalFormatted(
                    "valiermagic.embers.forged.tool.trait",
                    ToolTraits.name(e.getKey()),
                    String.format("%.2f", e.getValue())));
            com.valier.magic.socket.SocketEffect eff = ToolTraits.effect(e.getKey());
            if (eff != null) eff.tooltip(s, e.getValue(), lines);
        }
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (String m : ForgedMaterials.SAMPLES) {
            if (!ForgedMaterials.known(m)) continue;
            ItemStack t = ForgedTools.make(ForgedTools.headKind(kind), m, m, m);
            if (t != null) list.add(t);
        }
    }

    // ---- three tinted layers: handle, binding, head

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderPasses(int meta) {
        return 3;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        String p = "valiermagic:embers/forged/tool_";
        layers = kind == 3
            ? new IIcon[] { r.registerIcon(p + "sword_grip"), r.registerIcon(p + "sword_guard"),
                r.registerIcon(p + "sword_blade") }
            : new IIcon[] { r.registerIcon(p + "handle"), r.registerIcon(p + "binding"),
                r.registerIcon(p + ICON[kind] + "_head") };
        itemIcon = layers[2];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int meta, int pass) {
        return layers[Math.max(0, Math.min(2, pass))];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        return layers[Math.max(0, Math.min(2, pass))];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        ToolStats st = ForgedTools.stats(s);
        if (st == null) return 0xFFFFFF;
        String m = pass == 0 ? st.handle : pass == 1 ? st.binding : st.head;
        int c = m == null ? 0x8A6A40 : ForgedMaterials.colour(m);
        if (ForgedTools.isBroken(s)) c = (c >> 1) & 0x7F7F7F; // a broken tool looks dull
        return c;
    }
}
