package com.valier.magic.embers.forged;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.mojang.authlib.GameProfile;
import com.valier.magic.codex.Codex;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.hybrid.TileDawnstoneAnvil;
import com.valier.magic.embers.hybrid.TileHybrid;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.hybrid.TileStarforge;
import com.valier.magic.embers.recipe.MeltingRecipes;
import com.valier.magic.embers.recipe.StampingRecipes;
import com.valier.magic.embers.tile.TileBin;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.embers.tile.TileStampBase;
import com.valier.magic.embers.tile.TileStamper;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/**
 * {@code embers.forged}: forged tools v1, end to end.
 * <ul>
 * <li>Parts: the Stamper casts a bronze pickaxe head, binding and handle from molten bronze (288, 72, 144 mB); the
 * GregTech assembler has head recipes from plates over the stamp (not used up); GT rods and rings count as parts.</li>
 * <li>The Dawnstone Anvil takes a head, a binding and a wooden stick by hand and assembles a tool with one strike of
 * the Tinker's Hammer; it swaps the handle for a steel rod (the old one comes back worn); it repairs a broken tool
 * with plates of its head's material.</li>
 * <li>Stats against the GregTech tool of the same material (by reflection: hammer for the pickaxe and shovel, saw for
 * the axe, the hammer's blow for the sword): never above it twice folded with the best parts, never above 110% of it
 * folded four times.</li>
 * <li>Broken, not lost: no harvest level, hand speed, no damage bonus, sockets resting but kept.</li>
 * <li>Traits from materials (Dawnstone, Starmetal, Duskmetal at half, Sunsteel); kindling smelts through the real
 * harvest event; radiant hurts the undead.</li>
 * <li>Rune Scribe etching and Starforge folding, as extra jobs, for ember and starlight; WAILA lines.</li>
 * <li>The tool as a socket host: host tier from its parts, heat, a socketed augment.</li>
 * <li>Codex events {@code embers.tool.part.*} and {@code embers.tool.made}.</li>
 * </ul>
 * Chunk 700, 620 (the Embers test area's second row).
 */
final class ForgedTests {

    private ForgedTests() {}

    static void register() {
        SelfTests.register("embers.forged", Forged::new);
    }

    static final class Forged extends SelfTestStep {

        static final int CX = 700, CZ = 620;
        WorldServer w;
        int x0, z0;
        final List<int[]> placed = new ArrayList<>();
        FakePlayer p;
        TileStamper stamper;
        TileStampBase base;
        TileBin bin;
        TileRuneScribe scribe;
        TileStarforge forge;
        TileDawnstoneAnvil anvil;
        int phase;
        boolean stampTest;

        @Override
        public int timeoutTicks() {
            return 900;
        }

        @Override
        public void begin() throws Exception {
            w = TestArea.overworld();
            TestArea.keepLoaded(w, CX - 2, CZ - 2, CX + 2, CZ + 2);
            x0 = (CX << 4) + 8;
            z0 = (CZ << 4) + 8;
            TestArea.clear(w, x0 - 8, 4, z0 - 8, x0 + 7, 40, z0 + 7);
            p = FakePlayerFactory
                .get(w, new GameProfile(UUID.nameUUIDFromBytes("EmbersForged".getBytes()), "[EmbersForged]"));
            p.setPosition(x0 + 0.5, 5, z0 + 0.5);
            Codex.reset(p); // so the research events below are seen to unlock
            for (int i = 0; i < p.inventory.mainInventory.length; i++) p.inventory.mainInventory[i] = null;

            api();
            assemblerRecipes();
            anvil();
            stats();
            hostAndBreaking();
            traits();
            machines();
        }

        // ---- the part API

        void api() {
            check(
                ForgedTier.toolPart != null && ForgedTier.partStamp != null
                    && ForgedTier.partStampRaw != null
                    && ForgedTools.TOOLS[3] != null,
                "tool part, part stamps and the four tools are registered");
            ItemStack head = ToolParts.make(ToolParts.HEAD_PICKAXE, "Iron");
            check(
                ToolParts.kind(head) == ToolParts.HEAD_PICKAXE && "Iron".equals(ToolParts.material(head))
                    && head.getTagCompound()
                        .hasKey(ToolParts.TRAITS),
                "a part's NBT: {Kind, Material, Traits}");
            check(
                ToolParts.kind(new ItemStack(Items.stick)) == ToolParts.HANDLE
                    && "Wood".equals(ToolParts.material(new ItemStack(Items.stick))),
                "a wooden stick is a Wood handle");
            ItemStack rod = ore("stickSteel"), ring = ore("ringSteel");
            if (rod != null) check(
                ToolParts.kind(rod) == ToolParts.HANDLE && "Steel".equals(ToolParts.material(rod)),
                "a GT steel rod is a steel handle");
            if (ring != null) check(
                ToolParts.kind(ring) == ToolParts.BINDING && "Steel".equals(ToolParts.material(ring)),
                "a GT steel ring is a steel binding");
            check(ToolParts.kind(new ItemStack(Items.iron_ingot)) < 0, "an ingot is not a part");
            check(
                ToolTraits.effect(TraitEffects.KINDLING) != null && ToolTraits.effect(TraitEffects.STARLIT) != null
                    && ToolTraits.effect(TraitEffects.RADIANT) != null
                    && ToolTraits.effect("embers.rune_haste") != null,
                "traits: kindling, starlit, radiant, and runes through their socket type");
            ItemStack b = ToolParts.make(ToolParts.BINDING, "Iron");
            boolean two = ToolTraits.add(b, "embers.rune_haste", 2) && ToolTraits.add(b, TraitEffects.KINDLING, 1);
            check(
                two && !ToolTraits.add(b, TraitEffects.RADIANT, 1) && ToolTraits.level(b, "embers.rune_haste") == 2,
                "a binding holds two added traits, no more");
            ItemStack h = ToolParts.make(ToolParts.HANDLE, "Iron");
            ItemStack etched = ToolTraits.with(h, "embers.rune_haste", 2);
            check(
                etched != null && ToolTraits.level(etched, "embers.rune_haste") == 2
                    && ToolTraits.level(h, "embers.rune_haste") == 0
                    && ToolTraits.with(etched, "embers.rune_haste", 2) == null,
                "ToolTraits.with gives a new part, leaves the old one, and refuses the same level twice");
        }

        void assemblerRecipes() {
            int ours = 0;
            boolean steel = false;
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if (r.mOutputs == null || r.mOutputs.length == 0
                    || r.mOutputs[0] == null
                    || r.mOutputs[0].getItem() != ForgedTier.toolPart) continue;
                ours++;
                if (r.mOutputs[0].getItemDamage() == ToolParts.HEAD_PICKAXE
                    && "Steel".equals(ToolParts.material(r.mOutputs[0]))) {
                    int plates = 0;
                    boolean mould = false;
                    for (ItemStack in : r.mInputs) {
                        if (in == null) continue;
                        if (in.getItem() == ForgedTier.partStamp && in.stackSize == 0) mould = true;
                        for (int id : OreDictionary.getOreIDs(in))
                            if ("plateSteel".equals(OreDictionary.getOreName(id))) plates += in.stackSize;
                    }
                    steel = plates == 3 && mould && r.mEUt <= 30;
                }
            }
            check(
                ours >= ForgedRecipes.assembled && ours >= 4,
                "GT assembler head recipes: " + ours + " (" + ForgedRecipes.assembled + " added)");
            check(steel, "a steel pickaxe head: 3 steel plates over the stamp (kept), LV");
        }

        // ---- the anvil: assembling by hand, swapping, repairing

        void anvil() {
            put(x0, 5, z0 + 4, Content.dawnstoneAnvil);
            anvil = tile(x0, 5, z0 + 4, TileDawnstoneAnvil.class);
            ItemStack head = ToolParts.make(ToolParts.HEAD_PICKAXE, "Bronze");
            ItemStack binding = ToolParts.make(ToolParts.BINDING, "Bronze");
            p.inventory.currentItem = 0;
            boolean in = hand(head) && hand(binding) && hand(new ItemStack(Items.stick));
            check(
                in && anvil.getStackInSlot(TileDawnstoneAnvil.HOST) != null
                    && anvil.getStackInSlot(TileDawnstoneAnvil.MATERIAL) != null
                    && anvil.getStackInSlot(TileDawnstoneAnvil.EXTRA) != null,
                "a head, a binding and a stick go onto the anvil by hand");
            check(
                "assemble".equals(
                    EmbersWaila.data(anvil)
                        .getString("Hint")),
                "WAILA: ready to assemble");
            p.inventory.mainInventory[0] = new ItemStack(Content.tinkerHammer);
            boolean struck = anvil.use(p);
            ItemStack tool = anvil.getStackInSlot(TileDawnstoneAnvil.HOST);
            ToolStats st = ForgedTools.stats(tool);
            check(
                struck && ForgedTools.kind(tool) == 0
                    && st != null
                    && "Bronze".equals(st.head)
                    && "Bronze".equals(st.binding)
                    && "Wood".equals(st.handle)
                    && anvil.getStackInSlot(TileDawnstoneAnvil.MATERIAL) == null
                    && anvil.getStackInSlot(TileDawnstoneAnvil.EXTRA) == null,
                "one strike of the Tinker's Hammer assembles a forged bronze pickaxe (wood handle)");
            check(Codex.unlocked(p, "confluence.forged_tools"), "embers.tool.made unlocks Forged Tools");

            // swap the handle for a steel rod: the old handle comes back worn, the spent share is kept
            ItemStack rod = ore("stickSteel");
            if (rod == null) rod = ToolParts.make(ToolParts.HANDLE, "Steel");
            int usesBefore = ForgedTools.maxUses(tool);
            ForgedTools.tag(tool)
                .setInteger(ForgedTools.DAMAGE, usesBefore * 3 / 10);
            anvil.setInventorySlotContents(TileDawnstoneAnvil.MATERIAL, rod);
            check(
                "swap".equals(
                    EmbersWaila.data(anvil)
                        .getString("Hint")),
                "WAILA: ready to swap");
            p.inventory.mainInventory[1] = null;
            anvil.use(p);
            tool = anvil.getStackInSlot(TileDawnstoneAnvil.HOST);
            st = ForgedTools.stats(tool);
            ItemStack back = null;
            for (ItemStack s : p.inventory.mainInventory) if (ToolParts.isPartItem(s)) back = s;
            check(
                st != null && "Steel".equals(st.handle) && ForgedTools.maxUses(tool) > usesBefore,
                "the steel rod is the new handle (" + usesBefore + " -> " + ForgedTools.maxUses(tool) + " uses)");
            check(
                back != null && ToolParts.kind(back) == ToolParts.HANDLE
                    && "Wood".equals(ToolParts.material(back))
                    && ToolParts.worn(back) >= 0.29,
                "the old wooden handle comes back to the striker, worn "
                    + (back == null ? "?" : Math.round(ToolParts.worn(back) * 100) + "%"));
            double spent = ForgedTools.damage(tool) / (double) ForgedTools.maxUses(tool);
            check(Math.abs(spent - 0.3) < 0.02, "the tool keeps its spent share of uses (" + spent + ")");

            // break it, then repair it with bronze plates
            ForgedTools.use(tool, ForgedTools.maxUses(tool), p);
            check(ForgedTools.isBroken(tool) && tool.stackSize == 1, "used up, it breaks and is not destroyed");
            check(
                "broken".equals(
                    EmbersWaila.data(anvil)
                        .getString("Hint")),
                "WAILA: broken");
            ItemStack plates = ore("plateBronze");
            if (plates == null) plates = ore("ingotBronze");
            if (plates == null) {
                log("NOTE no bronze plates or ingots: repair is not tested here");
                return;
            }
            plates.stackSize = 4;
            anvil.setInventorySlotContents(TileDawnstoneAnvil.MATERIAL, plates);
            check(anvil.use(p) && !ForgedTools.isBroken(tool), "one bronze plate mends it at the anvil");
            int left = ForgedTools.maxUses(tool) - ForgedTools.damage(tool);
            check(
                Math.abs(left - Math.round(ForgedTools.maxUses(tool) * ForgedConfig.repairShare)) <= 1
                    && anvil.getStackInSlot(TileDawnstoneAnvil.MATERIAL).stackSize == 3,
                "a quarter of its uses back for one plate (" + left + ")");
            List<String> lines = new ArrayList<>();
            EmbersWaila.lines(anvil, EmbersWaila.data(anvil), lines, true);
            check(!lines.isEmpty(), "WAILA lines for the anvil with a forged tool");
            // a GT ring and rod make a tool too
            ItemStack ring = ore("ringSteel");
            if (ring != null && rod != null) check(
                ForgedTools.assemble(ToolParts.make(ToolParts.HEAD_AXE, "Steel"), ring, ore("stickSteel")) != null,
                "a steel head, a GT steel ring and rod make an axe");
        }

        boolean hand(ItemStack s) {
            p.inventory.mainInventory[0] = s;
            return TileInventory.handClick(w, x0, 5, z0 + 4, p) && p.inventory.mainInventory[0] == null;
        }

        // ---- stats against GregTech's tools of the same material, never above

        void stats() {
            String[] mats = { "Bronze", "Iron", "Steel", "StainlessSteel", "Titanium" };
            int compared = 0;
            boolean allBelow = true, beyond = false;
            StringBuilder why = new StringBuilder();
            for (String m : mats) {
                Materials gm = Materials.get(m);
                if (gm == null || gm == Materials._NULL || !ForgedMaterials.known(m)) continue;
                for (int pass = 0; pass < 8; pass++) {
                    // the best this material can do with a binding and a handle of it: twice folded (never above
                    // the GT tool), then folded as far as it goes (never above the ceiling, 110%)
                    int k = pass % 4, g = pass < 4 ? 2 : ForgedConfig.maxGrade;
                    double bound = pass < 4 ? 1.0 : ToolStats.usesCeiling();
                    ItemStack head = ToolParts.make(k, m);
                    head.getTagCompound()
                        .setInteger(ToolParts.GRADE, g);
                    ItemStack tool = ForgedTools
                        .assemble(head, ToolParts.make(ToolParts.BINDING, m), ToolParts.make(ToolParts.HANDLE, m));
                    ItemStack gt;
                    try {
                        gt = TestArea.gtTool(ToolStats.GT_TOOL[k], gm);
                    } catch (IllegalStateException e) {
                        log("NOTE no GT " + ToolStats.GT_TOOL[k] + ": " + e.getCause());
                        continue;
                    }
                    String cls = ItemForgedTool.TOOL_CLASS[k];
                    Item fi = tool.getItem(), gi = gt.getItem();
                    Block on = k == 1 ? Blocks.log : Blocks.stone;
                    float fSpeed = k == 2 ? fi.getDigSpeed(tool, Blocks.dirt, 0) : fi.getDigSpeed(tool, on, 0);
                    float gSpeed = gi.getDigSpeed(gt, on, 0);
                    int fLevel = fi.getHarvestLevel(tool, cls),
                        gLevel = gi.getHarvestLevel(gt, k == 1 ? "axe" : "pickaxe");
                    long gUses = gtUses(gt);
                    float fDmg = attack(tool), gDmg = gtCombat(gt);
                    boolean ok = fLevel <= gLevel && fSpeed <= gSpeed * bound + 1e-3
                        && (gUses < 0 || ForgedTools.maxUses(tool) <= gUses * bound + 1)
                        && (gDmg < 0 || fDmg <= gDmg * bound + 1e-3);
                    if (k == 3) ok = (gDmg < 0 || fDmg <= gDmg * bound + 1e-3)
                        && ForgedTools.maxUses(tool) <= gUses * bound + 1;
                    if (pass >= 4 && k != 3 && fSpeed > gSpeed + 1e-3) beyond = true;
                    if (!ok) {
                        allBelow = false;
                        why.append(m)
                            .append(" x")
                            .append(g)
                            .append(' ')
                            .append(cls)
                            .append(": level ")
                            .append(fLevel)
                            .append('/')
                            .append(gLevel)
                            .append(", speed ")
                            .append(fSpeed)
                            .append('/')
                            .append(gSpeed)
                            .append(", uses ")
                            .append(ForgedTools.maxUses(tool))
                            .append('/')
                            .append(gUses)
                            .append(", damage ")
                            .append(fDmg)
                            .append('/')
                            .append(gDmg)
                            .append("; ");
                    }
                    compared++;
                }
            }
            check(
                compared >= 24 && allBelow,
                "twice folded never above GT's tool of the same material, folded " + ForgedConfig.maxGrade
                    + " times never above "
                    + Math.round(ToolStats.usesCeiling() * 100)
                    + "% of it, "
                    + compared
                    + " compared "
                    + why);
            check(
                beyond || ForgedConfig.maxGrade <= 2,
                "a head folded " + ForgedConfig.maxGrade + " times digs faster than GT's tool of its material");
            check(
                Math.abs(ToolStats.gradeFactor(0) - ForgedConfig.plainFactor) < 1e-9
                    && Math.abs(ToolStats.gradeFactor(2) - 1.0) < 1e-9
                    && Math.abs(ToolStats.gradeFactor(4) - ToolStats.usesCeiling()) < 1e-9,
                "a plain head is " + Math.round(ForgedConfig.plainFactor * 100)
                    + "% of the GT tool, two folds 100%, four "
                    + Math.round(ToolStats.usesCeiling() * 100)
                    + "%");
            ItemStack plain = ForgedTools.make(0, "Steel", "Steel", "Steel"), folded = ForgedTools
                .assemble(fold(ToolParts.make(0, "Steel")), ToolParts.make(4, "Steel"), ToolParts.make(5, "Steel"));
            check(
                ForgedTools.stats(folded).speed > ForgedTools.stats(plain).speed
                    && ForgedTools.stats(folded).maxUses > ForgedTools.stats(plain).maxUses,
                "a folded head is faster and lasts longer");
            ItemStack wood = ForgedTools.make(0, "Steel", "Steel", "Wood");
            check(
                ForgedTools.maxUses(wood) < ForgedTools.maxUses(plain),
                "a wooden handle gives fewer uses than a steel one");
        }

        static ItemStack fold(ItemStack head) {
            head.getTagCompound()
                .setInteger(ToolParts.GRADE, 1);
            return head;
        }

        static float attack(ItemStack s) {
            float d = 0;
            for (Object o : s.getItem()
                .getAttributeModifiers(s)
                .get(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName()))
                d += (float) ((AttributeModifier) o).getAmount();
            return d;
        }

        /** A GT tool's durability in blocks (max damage / damage a block), by reflection; -1 if unknown. */
        static long gtUses(ItemStack gt) {
            try {
                Class<?> c = Class.forName("gregtech.api.items.MetaGeneratedTool");
                long max = (Long) c.getMethod("getToolMaxDamage", ItemStack.class)
                    .invoke(null, gt);
                Object stats = c.getMethod("getToolStats", ItemStack.class)
                    .invoke(gt.getItem(), gt);
                int per = (Integer) stats.getClass()
                    .getMethod("getToolDamagePerBlockBreak")
                    .invoke(stats);
                return per <= 0 ? -1 : max / per;
            } catch (ReflectiveOperationException | RuntimeException e) {
                return -1;
            }
        }

        static float gtCombat(ItemStack gt) {
            try {
                return (Float) Class.forName("gregtech.api.items.MetaGeneratedTool")
                    .getMethod("getToolCombatDamage", ItemStack.class)
                    .invoke(gt.getItem(), gt);
            } catch (ReflectiveOperationException | RuntimeException e) {
                return -1;
            }
        }

        // ---- a socket host whose tier comes from its parts; broken, not lost

        void hostAndBreaking() {
            ItemStack tool = ForgedTools.make(0, "Steel", "Steel", "Steel");
            ItemStack weak = ForgedTools.make(0, "Steel", "Steel", "Wood");
            int q = ForgedMaterials.stats("Steel").quality;
            check(SocketHosts.isHostItem(tool), "a forged tool is a socket host");
            check(
                SocketHosts.hostTier(tool) == q && SocketHosts.hostTier(weak) == (3 * q) / 4,
                "host tier from the parts: steel all through " + SocketHosts.hostTier(tool)
                    + ", with a wooden handle "
                    + SocketHosts.hostTier(weak));
            check(
                SocketHosts.maxSlotsEver(tool) >= SocketHosts.maxSlotsEver(weak),
                "better parts, more sockets (" + SocketHosts.maxSlotsEver(tool)
                    + " vs "
                    + SocketHosts.maxSlotsEver(weak)
                    + ")");
            SocketHosts.enableHeat(tool);
            SocketHosts.addHeat(tool, SocketHosts.heatToTemper(0));
            SocketHosts.temper(tool);
            boolean in = SocketHosts.insert(tool, new ItemStack(Content.superheater, 1, 0));
            check(
                in && SocketHosts.effects(tool)
                    .size() == 1,
                "it takes heat, is tempered and holds a Superheater");
            ForgedTools.use(tool, ForgedTools.maxUses(tool), p);
            Item it = tool.getItem();
            check(
                ForgedTools.isBroken(tool) && it.getHarvestLevel(tool, "pickaxe") < 0
                    && it.getDigSpeed(tool, Blocks.stone, 0) == 1f
                    && attack(tool) == 0,
                "broken: no harvest level, hand speed, no damage bonus");
            check(
                SocketHosts.effects(tool)
                    .isEmpty()
                    && SocketHosts.gems(tool)
                        .size() == 1
                    && SocketHosts.level(tool) == 1,
                "broken: its socket rests but the Superheater and its level stay");
            int heat = SocketHosts.heat(tool);
            SocketHosts.addHeat(tool, 5);
            check(SocketHosts.heat(tool) == heat, "a broken tool gains no heat");
            ForgedTools.repairOnce(tool);
            check(
                !ForgedTools.isBroken(tool) && SocketHosts.effects(tool)
                    .size() == 1,
                "repaired, the socket works again");
        }

        // ---- traits from materials, through the real events

        void traits() {
            ItemStack dawn = ForgedTools.make(0, "Dawnstone", "Dawnstone", "Dawnstone");
            if (dawn != null) check(
                ForgedTools.stats(dawn).traits.containsKey(TraitEffects.KINDLING),
                "Dawnstone parts are kindling (" + ForgedTools.stats(dawn).traits + ")");
            else log("NOTE no Dawnstone tool stats here");
            ItemStack star = ForgedTools.make(0, "Starmetal", "Iron", "Wood");
            if (star != null)
                check(ForgedTools.stats(star).traits.containsKey(TraitEffects.STARLIT), "a Starmetal head is starlit");
            ItemStack dusk = ForgedTools.make(0, "Duskmetal", "Iron", "Wood");
            if (dusk != null) {
                ToolStats ds = ForgedTools.stats(dusk);
                double full = ToolTraits.power(3, ds.hostTier);
                Double k = ds.traits.get(TraitEffects.KINDLING), s = ds.traits.get(TraitEffects.STARLIT);
                check(
                    k != null && s != null && Math.abs(k - full / 2) < 1e-6 && Math.abs(s - full / 2) < 1e-6,
                    "a Duskmetal head is both kindling and starlit, at half strength");
            }
            ItemStack sun = ForgedTools.make(0, "Sunsteel", "Sunsteel", "Sunsteel");
            boolean radiantListed = false;
            for (ForgedMaterials.MaterialTrait mt : ForgedMaterials.traits("Sunsteel"))
                radiantListed |= TraitEffects.RADIANT.equals(mt.id);
            if (sun != null)
                check(ForgedTools.stats(sun).traits.containsKey(TraitEffects.RADIANT), "Sunsteel is radiant");
            else {
                check(radiantListed, "Sunsteel's material trait is radiant");
                log("NOTE no Sunsteel material in this build: its tool is not made");
            }
            check(
                ForgedTools.stats(ForgedTools.make(0, "Iron", "Iron", "Iron")).traits.isEmpty(),
                "plain GT metals carry no traits");

            // kindling through the real harvest event: a strong kindling trait smelts every drop
            ItemStack head = ToolParts.make(0, "Iron");
            ToolTraits.add(head, TraitEffects.KINDLING, 6);
            ItemStack tool = ForgedTools.assemble(head, ToolParts.make(4, "Iron"), new ItemStack(Items.stick));
            p.inventory.currentItem = 0;
            p.inventory.mainInventory[0] = tool;
            ArrayList<ItemStack> drops = new ArrayList<>();
            drops.add(new ItemStack(Blocks.cobblestone));
            long calls = ForgedEvents.calls;
            MinecraftForge.EVENT_BUS
                .post(new BlockEvent.HarvestDropsEvent(x0, 20, z0, w, Blocks.cobblestone, 0, 0, 1f, drops, p, false));
            check(
                ForgedEvents.calls > calls && drops.size() == 1
                    && drops.get(0)
                        .getItem() == Item.getItemFromBlock(Blocks.stone),
                "kindling smelts a drop through the harvest event (" + drops + ")");
            ForgedTools.use(tool, ForgedTools.maxUses(tool), p);
            drops.set(0, new ItemStack(Blocks.cobblestone));
            MinecraftForge.EVENT_BUS
                .post(new BlockEvent.HarvestDropsEvent(x0, 20, z0, w, Blocks.cobblestone, 0, 0, 1f, drops, p, false));
            check(
                drops.get(0)
                    .getItem() == Item.getItemFromBlock(Blocks.cobblestone),
                "a broken tool's traits rest");
            p.inventory.mainInventory[0] = null;
            EntityZombie z = new EntityZombie(w);
            float hit = new TraitEffects.Radiant().attack(p, tool, z, 10, 2);
            check(hit > 10, "radiant hits the undead harder (" + hit + ")");
        }

        // ---- the Stamper, the Rune Scribe and the Starforge (they work over the next ticks)

        void machines() {
            // part events: a part picked up counts as made
            EntityItem e = new EntityItem(w, x0, 6, z0, ToolParts.make(ToolParts.HANDLE, "Bronze"));
            ForgedEvents.INSTANCE.pickUp(new cpw.mods.fml.common.gameevent.PlayerEvent.ItemPickupEvent(p, e));
            check(Codex.unlocked(p, "confluence.forged_parts"), "embers.tool.part.handle unlocks Forged Parts");
            Fluid bronze = MeltingRecipes.fluidOf("Bronze");
            StampingRecipes.Recipe r = bronze == null ? null
                : StampingRecipes.find(new ItemStack(ForgedTier.partStamp, 1, 0), null, new FluidStack(bronze, 1000));
            check(
                r != null && r.fluidAmount == ForgedConfig.headMb
                    && "embers.tool.part.head_pickaxe".equals(r.event)
                    && ToolParts.kind(r.output) == 0,
                "the pickaxe head stamp: 288 mB of molten bronze, and its research event");
            check(StampingRecipes.isStamp(new ItemStack(ForgedTier.partStamp, 1, 4)), "the Stamper takes part stamps");

            int sx = x0 - 5, sz = z0 - 5;
            put(sx, 6, sz, Content.bin);
            put(sx, 7, sz, Content.stampBase);
            put(sx, 9, sz, Content.stamper);
            put(sx, 10, sz, Blocks.stone);
            stamper = tile(sx, 9, sz, TileStamper.class);
            base = tile(sx, 7, sz, TileStampBase.class);
            bin = tile(sx, 6, sz, TileBin.class);
            stampTest = stamper != null && base != null && bin != null && bronze != null;
            if (stampTest) {
                stamper.setInventorySlotContents(0, new ItemStack(ForgedTier.partStamp, 1, ToolParts.HEAD_PICKAXE));
                stamper.addEmber(8000, false);
                base.fill(ForgeDirection.UP, new FluidStack(bronze, ForgedConfig.headMb), true);
            } else log("NOTE no Stamper setup or molten bronze: casting is not tested");

            // Rune Scribe: a steel binding (a GT ring) and an LV Haste rune
            put(x0 + 4, 5, z0 - 4, Content.runeScribe);
            scribe = tile(x0 + 4, 5, z0 - 4, TileRuneScribe.class);
            ItemStack ring = ore("ringSteel");
            ItemStack part = ring != null ? ring : ToolParts.make(ToolParts.BINDING, "Steel");
            ItemStack rune = new ItemStack(Content.runeHaste, 1, 1);
            check(
                scribe.isItemValidForSlot(TileRuneScribe.PLATE, part)
                    && scribe.isItemValidForSlot(TileRuneScribe.STENCIL, rune),
                "the Rune Scribe takes a part and a rune");
            scribe.setInventorySlotContents(TileRuneScribe.PLATE, part);
            scribe.setInventorySlotContents(TileRuneScribe.STENCIL, rune);
            TileHybrid.Job j = scribe.job();
            check(j != null && "etch".equals(j.kind), "its next job is an etching");
            scribe.addEmber(8000, false);
            scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(400, false);
            scribe.wake();

            // Starforge: a steel pickaxe head
            put(x0 + 4, 5, z0, Content.starforge);
            forge = tile(x0 + 4, 5, z0, TileStarforge.class);
            ItemStack head = ToolParts.make(ToolParts.HEAD_PICKAXE, "Steel");
            check(forge.isItemValidForSlot(TileStarforge.HOST, head), "the Starforge takes a head");
            forge.setInventorySlotContents(TileStarforge.HOST, head);
            TileHybrid.Job fj = forge.job();
            check(fj != null && "fold".equals(fj.kind), "its next job is a fold");
            forge.addEmber(16000, false);
            forge.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(800, false);
            forge.wake();
        }

        @Override
        public void tick(int t) throws Exception {
            TestArea.keepLoaded(w, CX - 2, CZ - 2, CX + 2, CZ + 2);
            if (t == 60) {
                ItemStack out = scribe.getStackInSlot(TileRuneScribe.OUT);
                check(
                    out != null && ToolParts.kind(out) == ToolParts.BINDING
                        && ToolTraits.level(out, "embers.rune_haste") == 2
                        && scribe.getStackInSlot(TileRuneScribe.STENCIL) == null,
                    "the Rune Scribe etched the Haste rune into the binding as a level-2 trait");
                check(
                    Math.abs(8000 - scribe.getEmber() - TileRuneScribe.emberCost(1)) < 1e-6
                        && Math.abs(400 - scribe.getStarlight() - TileRuneScribe.starlightCost(1)) < 1e-6,
                    "for an LV rune's ember and starlight");
                ItemStack folded = forge.getStackInSlot(TileStarforge.OUT);
                check(
                    folded != null && ToolParts.grade(folded) == 1
                        && Math.abs(16000 - forge.getEmber() - ForgedJobs.foldEmber(0)) < 1e-6,
                    "the Starforge folded the head once, for " + ForgedJobs.foldEmber(0) + " ember");
                List<String> lines = new ArrayList<>();
                EmbersWaila.lines(scribe, EmbersWaila.data(scribe), lines, true);
                check(!lines.isEmpty(), "WAILA lines for the Rune Scribe");
                if (!stampTest) done();
            }
            if (!stampTest || t <= 60) return;
            switch (phase) {
                case 0 -> {
                    if (stamper.stamped < 1 && t < 400) return;
                    check(
                        binHas(ToolParts.HEAD_PICKAXE),
                        "the Stamper cast a bronze pickaxe head (" + bin.getStackInSlot(0) + ")");
                    check(base.tank.getFluidAmount() == 0, "from 288 mB");
                    bin.setInventorySlotContents(0, null);
                    stamper.setInventorySlotContents(0, new ItemStack(ForgedTier.partStamp, 1, ToolParts.BINDING));
                    base.fill(
                        ForgeDirection.UP,
                        new FluidStack(MeltingRecipes.fluidOf("Bronze"), ForgedConfig.bindingMb),
                        true);
                    phase = 1;
                }
                case 1 -> {
                    if (stamper.stamped < 2 && t < 650) return;
                    check(binHas(ToolParts.BINDING) && base.tank.getFluidAmount() == 0, "a bronze binding from 72 mB");
                    bin.setInventorySlotContents(0, null);
                    stamper.setInventorySlotContents(0, new ItemStack(ForgedTier.partStamp, 1, ToolParts.HANDLE));
                    base.fill(
                        ForgeDirection.UP,
                        new FluidStack(MeltingRecipes.fluidOf("Bronze"), ForgedConfig.handleMb),
                        true);
                    phase = 2;
                }
                case 2 -> {
                    if (stamper.stamped < 3 && t < 880) return;
                    check(binHas(ToolParts.HANDLE) && base.tank.getFluidAmount() == 0, "a bronze handle from 144 mB");
                    done();
                }
                default -> done();
            }
        }

        boolean binHas(int kind) {
            ItemStack s = bin.getStackInSlot(0);
            return ToolParts.isPartItem(s) && ToolParts.kind(s) == kind && "Bronze".equals(ToolParts.material(s));
        }

        @Override
        public void cleanup() {
            if (w == null) return;
            for (int[] c : placed) {
                TileEntity te = w.getTileEntity(c[0], c[1], c[2]);
                if (te instanceof net.minecraft.inventory.IInventory inv)
                    for (int i = 0; i < inv.getSizeInventory(); i++) inv.setInventorySlotContents(i, null);
            }
            TestArea.fill(w, x0 - 8, 4, z0 - 8, x0 + 7, 40, z0 + 7, Blocks.air, 0);
            TestArea.killEntities(w, x0 - 8, 0, z0 - 8, x0 + 7, 60, z0 + 7);
            if (p != null)
                for (int i = 0; i < p.inventory.mainInventory.length; i++) p.inventory.mainInventory[i] = null;
        }

        void put(int x, int y, int z, Block b) {
            w.setBlock(x, y, z, b, 0, 3);
            placed.add(new int[] { x, y, z });
        }

        @SuppressWarnings("unchecked")
        <T extends TileEntity> T tile(int x, int y, int z, Class<T> c) {
            TileEntity te = w.getTileEntity(x, y, z);
            return c.isInstance(te) ? (T) te : null;
        }

        /** One of the ore dictionary's items, or null. */
        static ItemStack ore(String name) {
            List<ItemStack> l = OreDictionary.getOres(name);
            if (l.isEmpty()) return null;
            ItemStack s = l.get(0)
                .copy();
            s.stackSize = 1;
            if (s.getItemDamage() == OreDictionary.WILDCARD_VALUE) s.setItemDamage(0);
            return s;
        }
    }
}
