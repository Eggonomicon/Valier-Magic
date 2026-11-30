package com.valier.magic.confluence.gear;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.hybrid.TileHybrid;
import com.valier.magic.embers.hybrid.TileRuneScribe;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * How gauntlet plates are made (1.3): 26 glyphs, one for each star Form and each ember Force, then an Invocation
 * Stencil (paper, a Form glyph and a Force glyph), which the Rune Scribe keeps while it cuts Gauntlet Plates from two
 * GT
 * plates, as it cuts runes (the same ember and starlight). 12 Forms x 14 Forces = 168 plates from 26 glyphs.
 */
public final class InvocationItems {

    private InvocationItems() {}

    public static final String KIND = "Kind", ID = "Id", FORM = "form", FORCE = "force";
    public static Item glyph, stencil;
    /** Self-tests: plates cut. */
    public static long cut;

    /** The 12 Forms (Sorcery's ids) with the star salt and key item of their glyph's recipe. */
    static final Object[][] FORMS = { { "sorcery.bolt", Aspect.VICIO, Items.arrow },
        { "sorcery.touch", Aspect.AEVITAS, Items.leather }, { "sorcery.beam", Aspect.LUCERNA, Blocks.glass_pane },
        { "sorcery.ward", Aspect.ARMARA, Blocks.iron_bars }, { "sorcery.burst", Aspect.FORNAX, Items.gunpowder },
        { "sorcery.mark", Aspect.VORUX, Items.dye }, { "sorcery.wave", Aspect.OCTANS, Blocks.waterlily },
        { "sorcery.skyfall", Aspect.ULTERIA, Items.feather }, { "sorcery.chain", Aspect.HOROLOGIUM, Items.string },
        { "sorcery.snare", Aspect.GELU, Blocks.web }, { "sorcery.orbit", Aspect.ALCARA, Items.clock },
        { "sorcery.nova", Aspect.MINERALIS, Blocks.glowstone } };
    /** The 14 Forces (Embers') with the ember salt and key item of their glyph's recipe. */
    static final Object[][] FORCES = { { "confluence.flame", Aspect.DAWNSTONE, Items.blaze_powder },
        { "confluence.mending", Aspect.SILVER, Items.speckled_melon },
        { "confluence.concussion", Aspect.LEAD, Blocks.tnt },
        { "confluence.light", Aspect.SILVER, Items.glowstone_dust },
        { "confluence.heat", Aspect.COPPER, Items.magma_cream }, { "confluence.pull", Aspect.IRON, Items.fishing_rod },
        { "confluence.binding", Aspect.LEAD, Blocks.web }, { "confluence.lift", Aspect.COPPER, Items.feather },
        { "confluence.shatter", Aspect.IRON, Items.flint },
        { "confluence.recall", Aspect.DAWNSTONE, Items.ender_pearl },
        { "confluence.quench", Aspect.COPPER, Items.snowball },
        { "confluence.siphon", Aspect.LEAD, Items.fermented_spider_eye },
        { "confluence.phase", Aspect.SILVER, Items.ender_eye },
        { "confluence.gravity", Aspect.IRON, Blocks.obsidian } };

    public static void register() {
        glyph = GearContent.tab(Content.item(new ItemGlyph()));
        stencil = GearContent.tab(Content.item(new ItemInvocationStencil()));
        TileRuneScribe.EXTRA_JOBS.add(new PlateJob());
    }

    public static ItemStack glyphOf(String kind, String id) {
        ItemStack s = new ItemStack(glyph);
        NBTTagCompound t = new NBTTagCompound();
        t.setString(KIND, kind);
        t.setString(ID, id);
        s.setTagCompound(t);
        return s;
    }

    public static ItemStack stencilOf(String form, String force) {
        ItemStack s = new ItemStack(stencil);
        NBTTagCompound t = new NBTTagCompound();
        t.setString(ItemConfluenceGauntlet.FORM, form);
        t.setString(ItemConfluenceGauntlet.FORCE, force);
        s.setTagCompound(t);
        return s;
    }

    static String tag(ItemStack s, String key) {
        return s != null && s.hasTagCompound() ? s.getTagCompound()
            .getString(key) : "";
    }

    /** init: a recipe for each glyph, and the stencil's. */
    public static void crafting() {
        for (Object[] f : FORMS) glyphRecipe(glyphOf(FORM, (String) f[0]), (Aspect) f[1], f[2]);
        for (Object[] f : FORCES) glyphRecipe(glyphOf(FORCE, (String) f[0]), (Aspect) f[1], f[2]);
        GameRegistry.addRecipe(new StencilRecipe());
    }

    static void glyphRecipe(ItemStack out, Aspect salt, Object key) {
        Object k = key instanceof net.minecraft.block.Block b ? new ItemStack(b) : new ItemStack((Item) key);
        GameRegistry.addShapelessRecipe(
            out,
            new ItemStack(Items.paper),
            new ItemStack(ConfluenceContent.aspectSalt, 1, salt.ordinal()),
            k);
    }

    /** A glyph: one Form or one Force. NBT {@code Kind, Id}. */
    public static final class ItemGlyph extends Item {

        ItemGlyph() {
            setUnlocalizedName("valiermagic.invocation_glyph");
            setTextureName("valiermagic:confluence/invocation_glyph");
            setMaxStackSize(16);
        }

        @Override
        public String getItemStackDisplayName(ItemStack s) {
            String id = tag(s, ID);
            if (id.isEmpty()) return super.getItemStackDisplayName(s);
            return StatCollector.translateToLocalFormatted(
                FORM.equals(tag(s, KIND)) ? "valiermagic.invocation_glyph.form" : "valiermagic.invocation_glyph.force",
                ItemConfluenceGauntlet.name(id));
        }
    }

    /** An Invocation Stencil: one Form and one Force. Kept by the Rune Scribe. */
    public static final class ItemInvocationStencil extends Item {

        ItemInvocationStencil() {
            setUnlocalizedName("valiermagic.invocation_stencil");
            setTextureName("valiermagic:confluence/invocation_stencil");
            setMaxStackSize(1);
        }

        @Override
        public String getItemStackDisplayName(ItemStack s) {
            String f = tag(s, ItemConfluenceGauntlet.FORM), k = tag(s, ItemConfluenceGauntlet.FORCE);
            if (f.isEmpty()) return super.getItemStackDisplayName(s);
            return StatCollector.translateToLocalFormatted(
                "valiermagic.invocation_stencil.named",
                ItemConfluenceGauntlet.name(f),
                ItemConfluenceGauntlet.name(k));
        }

        @Override
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
            lines.add(StatCollector.translateToLocal("valiermagic.invocation_stencil.tip"));
        }
    }

    /** Paper, a Form glyph and a Force glyph, in any order: the stencil of that pair. */
    public static final class StencilRecipe implements IRecipe {

        @Override
        public boolean matches(InventoryCrafting grid, World w) {
            return getCraftingResult(grid) != null;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting grid) {
            String form = null, force = null;
            int paper = 0, other = 0;
            for (int i = 0; i < grid.getSizeInventory(); i++) {
                ItemStack s = grid.getStackInSlot(i);
                if (s == null) continue;
                if (s.getItem() == Items.paper) paper++;
                else if (s.getItem() == glyph && FORM.equals(tag(s, KIND)) && form == null) form = tag(s, ID);
                else if (s.getItem() == glyph && FORCE.equals(tag(s, KIND)) && force == null) force = tag(s, ID);
                else other++;
            }
            if (paper != 1 || other != 0 || form == null || force == null) return null;
            return stencilOf(form, force);
        }

        @Override
        public int getRecipeSize() {
            return 3;
        }

        @Override
        public ItemStack getRecipeOutput() {
            return new ItemStack(stencil);
        }
    }

    /** The Rune Scribe cuts a Gauntlet Plate: an Invocation Stencil (kept) and two plates of a rune tier. */
    static final class PlateJob implements TileHybrid.ExtraJob {

        @Override
        public boolean accepts(TileHybrid machine, int slot, ItemStack s) {
            return slot == TileRuneScribe.STENCIL && s != null && s.getItem() == stencil;
        }

        @Override
        public TileHybrid.Job job(TileHybrid m) {
            ItemStack st = m.getStackInSlot(TileRuneScribe.STENCIL), plates = m.getStackInSlot(TileRuneScribe.PLATE);
            if (st == null || st.getItem() != stencil
                || plates == null
                || plates.stackSize < TileRuneScribe.PLATES_PER_RUNE) return null;
            int tier = TileRuneScribe.tierOf(plates);
            if (tier < 0) return null;
            ItemStack plate = ItemGauntletPlate
                .of(GearContent.plate, tag(st, ItemConfluenceGauntlet.FORM), tag(st, ItemConfluenceGauntlet.FORCE));
            ItemStack out = m.getStackInSlot(TileRuneScribe.OUT);
            if (out != null
                && (!ItemStack.areItemStacksEqual(withSize(out, 1), plate) || out.stackSize >= out.getMaxStackSize()))
                return null;
            return new TileHybrid.Job(
                "plate",
                plate,
                tier,
                TileRuneScribe.emberCost(tier),
                TileRuneScribe.starlightCost(tier));
        }

        static ItemStack withSize(ItemStack s, int n) {
            ItemStack c = s.copy();
            c.stackSize = n;
            return c;
        }

        @Override
        public void finish(TileHybrid m, TileHybrid.Job j) {
            m.decrStackSize(TileRuneScribe.PLATE, TileRuneScribe.PLATES_PER_RUNE);
            ItemStack out = m.getStackInSlot(TileRuneScribe.OUT);
            if (out == null) m.setInventorySlotContents(TileRuneScribe.OUT, j.item.copy());
            else out.stackSize++;
            cut++;
        }
    }
}
