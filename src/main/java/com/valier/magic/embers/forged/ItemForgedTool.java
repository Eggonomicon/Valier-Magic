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
import com.valier.magic.forgecraft.ForgedGear;
import com.valier.magic.forgecraft.Regalia;
import com.valier.magic.socket.ISocketHost;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A forged pickaxe, axe, shovel or sword ({@code valiermagic:forged_<kind>}): its numbers come from its parts
 * ({@link ToolStats}), its wear is its own ({@link ForgedTools}; vanilla never destroys it), and it is a socket host
 * whose host tier comes from its parts ({@link ISocketHost}). Drawn in three tinted layers: handle, binding, head.
 */
public class ItemForgedTool extends Item implements ISocketHost {

    /**
     * By tool kind: 0-3 the v1 tools, 4 and 5 the LuV hammer and excavator (their items are the LuV age's), 6 and 7
     * Forgecraft's felling axe and scythe (1.7, LV).
     */
    public static final String[] NAMES = { "forged_pickaxe", "forged_axe", "forged_shovel", "forged_sword",
        "forged_hammer", "forged_excavator", "forged_felling_axe", "forged_scythe" };
    public static final String[] TOOL_CLASS = { "pickaxe", "axe", "shovel", "sword", "pickaxe", "shovel", "axe",
        "scythe" };
    /** The head layer's icon, {@code tool_<icon>_head}. */
    static final String[] ICON = { "pickaxe", "axe", "shovel", "sword", "hammer", "excavator", "felling", "scythe" };
    private static final Material[] ROCK = { Material.rock, Material.iron, Material.anvil, Material.glass, Material.ice,
        Material.packedIce },
        GROUND = { Material.ground, Material.grass, Material.sand, Material.snow, Material.craftedSnow, Material.clay };
    private static final Material[] WOOD = { Material.wood, Material.plants, Material.vine, Material.gourd,
        Material.leaves };
    private static final Material[][] EFFECTIVE = { ROCK, WOOD, GROUND,
        { Material.web, Material.plants, Material.vine, Material.coral, Material.leaves, Material.gourd }, ROCK, GROUND,
        WOOD, { Material.plants, Material.vine, Material.leaves, Material.gourd, Material.cactus, Material.web } };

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
        if (st == null) return 0;
        // 1.7: Thaumium's bridging trait opens one more socket (a host tier)
        return Math.min(10, st.hostTier + (st.traits.containsKey("forge.thaumium") ? 1 : 0));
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
        for (Material e : EFFECTIVE[kind]) if (m == e) return tool == null || kind == 3 || kind == 7;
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
        int age = Regalia.age(s);
        if (age >= 0) lines.add(EnumChatFormatting.GOLD + StatCollector.translateToLocal(
            "item.valiermagic.armour_cut." + ForgedGear.CUT_NAMES[age + Regalia.FIRST] + ".name"));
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

    // ---- the look, layered like a Tinkers tool: three parts tinted by their materials, then overlays

    /**
     * Passes: handle, binding, head (each tinted), the head's white shine, core spark, Reinforced bands, socket pips,
     * starlit glint. A sword has its own shine, sparks, bands (across the blade by the guard), pips (grip and pommel)
     * and core spark (at the guard).
     */
    static final int PASSES = 8;

    static final int PASS_HANDLE = 0, PASS_BINDING = 1, PASS_HEAD = 2, PASS_SHINE = 3, PASS_CORE = 4,
        PASS_REINFORCED = 5, PASS_SOCKETS = 6, PASS_GLINT = 7;

    @SideOnly(Side.CLIENT)
    private IIcon brokenHead, blank, core, starlit, shine, shineBroken;
    @SideOnly(Side.CLIENT)
    private IIcon[] reinforced, sockets;
    @SideOnly(Side.CLIENT)
    private IIcon[][] regalia;

    /** Keep the same tint and condition passes as an undecorated tool. Rebind on each atlas stitch. */
    @SideOnly(Side.CLIENT)
    private void registerRegalia(IIconRegister r) {
        if (!Regalia.supports(kind)) return;
        String[] suffix = { "handle", "binding", "head", "head_broken", "shine", "shine_broken",
            "core", "reinforced_1", "reinforced_2", "reinforced_3", "sockets_1",
            "sockets_2", "sockets_3", "sockets_4", "sockets_5", "sockets_6",
            "sockets_7", "sockets_8", "starlit" };
        regalia = new IIcon[ForgedGear.CUTS - Regalia.FIRST][suffix.length];
        for (int age = 0; age < regalia.length; age++) {
            String path = "valiermagic:forgecraft/regalia/" + ForgedGear.CUT_NAMES[age + Regalia.FIRST]
                + "/" + ICON[kind] + "_";
            for (int layer = 0; layer < suffix.length; layer++)
                regalia[age][layer] = r.registerIcon(path + suffix[layer]);
        }
    }

    @SideOnly(Side.CLIENT)
    private IIcon regaliaIcon(ItemStack stack, int pass, IIcon[] art) {
        switch (pass) {
            case PASS_HANDLE:
            case PASS_BINDING:
                return art[pass];
            case PASS_HEAD:
                return art[ForgedTools.isBroken(stack) ? 3 : 2];
            case PASS_SHINE:
                return art[ForgedTools.isBroken(stack) ? 5 : 4];
            case PASS_CORE:
                return hasCore(stack) ? art[6] : blank;
            case PASS_REINFORCED: {
                int n = ForgedTools.reinforcement(stack);
                return n > 0 ? art[6 + Math.min(n, 3)] : blank;
            }
            case PASS_SOCKETS: {
                int n = com.valier.magic.socket.SocketHosts.gems(stack).size();
                return n > 0 ? art[9 + Math.min(n, 8)] : blank;
            }
            case PASS_GLINT:
                return starlit(stack) ? art[18] : blank;
            default:
                return blank;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderPasses(int meta) {
        return PASSES;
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
        brokenHead = r.registerIcon(p + (kind == 3 ? "sword_blade" : ICON[kind] + "_head") + "_broken");
        String o = "valiermagic:embers/forged/overlay_";
        String ok = kind == 3 ? o + "sword_" : o; // the sword's bands, pips and spark sit elsewhere
        blank = r.registerIcon(o + "blank");
        shine = r.registerIcon(o + "shine_" + ICON[kind]);
        shineBroken = r.registerIcon(o + "shine_" + ICON[kind] + "_broken");
        starlit = r.registerIcon(o + "starlit_" + ICON[kind]);
        core = r.registerIcon(ok + "core");
        reinforced = new IIcon[3];
        for (int i = 0; i < 3; i++) reinforced[i] = r.registerIcon(ok + "reinforced_" + (i + 1));
        sockets = new IIcon[8];
        for (int i = 0; i < 8; i++) sockets[i] = r.registerIcon(ok + "sockets_" + (i + 1));
        itemIcon = layers[2];
        registerRegalia(r);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int meta, int pass) {
        if (pass >= PASS_HANDLE && pass <= PASS_HEAD) return layers[pass - PASS_HANDLE];
        return pass == PASS_SHINE ? shine : blank;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        if (regalia != null) {
            int age = Regalia.age(stack);
            if (age >= 0) return regaliaIcon(stack, pass, regalia[age]);
        }
        switch (pass) {
            case PASS_HANDLE:
            case PASS_BINDING:
                return layers[pass - PASS_HANDLE];
            case PASS_HEAD:
                return ForgedTools.isBroken(stack) ? brokenHead : layers[2];
            case PASS_SHINE:
                return ForgedTools.isBroken(stack) ? shineBroken : shine;
            case PASS_CORE:
                return hasCore(stack) ? core : blank;
            case PASS_REINFORCED: {
                int r = ForgedTools.reinforcement(stack);
                return r > 0 ? reinforced[Math.min(3, r) - 1] : blank;
            }
            case PASS_SOCKETS: {
                int n = com.valier.magic.socket.SocketHosts.gems(stack)
                    .size();
                return n > 0 ? sockets[Math.min(8, n) - 1] : blank;
            }
            case PASS_GLINT:
                return starlit(stack) ? starlit : blank;
            default:
                return blank;
        }
    }

    /** The tool carries a core (ZPM's ember core or a later age's). */
    static boolean hasCore(ItemStack s) {
        net.minecraft.nbt.NBTTagList parts = ForgedTools.parts(s);
        if (parts == null) return false;
        for (int i = 0; i < parts.tagCount(); i++) {
            int k = parts.getCompoundTagAt(i)
                .getInteger(ToolParts.KIND);
            if (k == ToolParts.CORE || ToolParts.isCore(k)) return true;
        }
        return false;
    }

    /** Starlight in it: a starlit material or a Sorcery infusion (any sorcery.* trait). */
    static boolean starlit(ItemStack s) {
        return glintColour(s) >= 0;
    }

    /**
     * The glint's colour: the strongest sorcery.* trait's (a constellation's colour for an attuned part,
     * sorcery.gem.<name>; white, so the sprite's cold blue shows, for starlight); -1 with none.
     */
    static int glintColour(ItemStack s) {
        ToolStats st = ForgedTools.stats(s);
        if (st == null) return -1;
        String best = null;
        double power = -1;
        for (java.util.Map.Entry<String, Double> e : st.traits.entrySet()) if (e.getKey()
            .startsWith("sorcery.") && e.getValue() > power) {
                best = e.getKey();
                power = e.getValue();
            }
        return best == null ? -1 : traitColour(best);
    }

    /** A sorcery.* trait's glint colour. */
    static int traitColour(String id) {
        if (id.startsWith("sorcery.gem.")) {
            try {
                com.valier.magic.sorcery.sky.Constellation c = com.valier.magic.sorcery.sky.Constellations
                    .byName(id.substring("sorcery.gem.".length()));
                if (c != null) return c.colour;
            } catch (Throwable ignored) {} // Sorcery's half not in this build
        }
        return 0xFFFFFF;
    }

    /** Eternal tools shimmer (the enchantment glint over the head). */
    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack s, int pass) {
        return pass == PASS_HEAD && ForgedTools.isUnbreakable(s);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        if (pass == PASS_GLINT) return Math.max(0, glintColour(s)); // the glint takes its trait's colour
        if (pass == PASS_SHINE && ForgedTools.isBroken(s)) return 0x707070; // a broken head's shine is dull too
        if (pass > PASS_HEAD) return 0xFFFFFF; // the shine and overlays keep their own colours
        ToolStats st = ForgedTools.stats(s);
        if (st == null) return 0xFFFFFF;
        String m = pass == PASS_HANDLE ? st.handle : pass == PASS_BINDING ? st.binding : st.head;
        int c = m == null ? 0x966C3E : ForgedMaterials.renderColour(m);
        if (ForgedTools.isBroken(s)) c = (c >> 1) & 0x7F7F7F; // a broken tool looks dull
        return c;
    }
}
