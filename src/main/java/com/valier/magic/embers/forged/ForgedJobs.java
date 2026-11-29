package com.valier.magic.embers.forged;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.valier.magic.codex.Codex;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.hybrid.TileHybrid;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.hybrid.TileStarforge;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

/**
 * The two ways the hybrid machines improve parts, added to them as extra job kinds:
 * <ul>
 * <li><b>Etching (Rune Scribe, LV):</b> a part (or a GT rod or ring) in the plate slot and a rune in the stencil slot;
 * the rune is used up and the part holds it as a trait of level tier + 1, without a socket. It costs what cutting that
 * rune costs ({@code runeEmber}/{@code runeStarlight} x 1.6^tier). A part holds one added trait, a binding two.</li>
 * <li><b>Folding (Starforge, MV):</b> a head in the host slot is folded one grade ({@link ToolStats#gradeFactor}),
 * up to {@code maxGrade}, for {@code forgeEmber}/{@code forgeStarlight} x 1.6^grade.</li>
 * </ul>
 * Each fires {@code embers.tool.part.<kind>} for the machine's owner.
 */
final class ForgedJobs {

    private ForgedJobs() {}

    static final TileHybrid.ExtraJob ETCH = new Etch(), FOLD = new Fold(), REINFORCE = new Reinforce();
    /** Self-tests: jobs done. */
    static int etched, folded, reinforced;

    /** The binding one Reinforced level up with this mesh (mesh level = the binding's next level), or null. */
    static ItemStack reinforced(ItemStack binding, ItemStack mesh) {
        int level = ItemReinforcingMesh.level(mesh);
        if (level < 1 || level > ToolParts.MAX_REINFORCED) return null;
        return ToolParts.withReinforcement(binding, level);
    }

    /** The voltage tier a Reinforced level is made at (I MV, II HV, III EV), for its ember and starlight cost. */
    static int reinforceTier(int level) {
        return level + 1;
    }

    static boolean isRune(ItemStack s) {
        SocketType t = SocketTypes.of(s);
        return t != null && t.kind == SocketKind.RUNE;
    }

    /** The part with the rune etched in, or null if it doesn't take it. */
    static ItemStack etched(ItemStack part, ItemStack rune) {
        SocketType t = SocketTypes.of(rune);
        if (t == null || t.kind != SocketKind.RUNE || ToolParts.kind(part) < 0) return null;
        return ToolTraits.with(part, t.id, SocketHosts.tierOf(rune) + 1);
    }

    /** The head folded once more, or null. */
    static ItemStack folded(ItemStack head) {
        if (!ToolParts.isPartItem(head) || !ToolParts.isHead(ToolParts.kind(head))) return null;
        int g = ToolParts.grade(head);
        if (g >= ForgedConfig.maxGrade) return null;
        ItemStack out = head.copy();
        out.stackSize = 1;
        out.getTagCompound()
            .setInteger(ToolParts.GRADE, g + 1);
        return out;
    }

    static double foldEmber(int grade) {
        return EmbersConfig.forgeEmber * SocketPower.tierBase(grade);
    }

    static double foldStarlight(int grade) {
        return EmbersConfig.forgeStarlight * SocketPower.tierBase(grade);
    }

    private static void partEvent(TileHybrid m, ItemStack part) {
        EntityPlayer p = m.ownerOnline();
        int k = ToolParts.kind(part);
        if (p != null && k >= 0) Codex.event(p, "embers.tool.part." + ToolParts.kindName(k));
    }

    static final class Etch implements TileHybrid.ExtraJob {

        @Override
        public boolean accepts(TileHybrid m, int slot, ItemStack s) {
            if (slot == TileRuneScribe.PLATE) return ToolParts.kind(s) >= 0;
            return slot == TileRuneScribe.STENCIL && isRune(s);
        }

        @Override
        public TileHybrid.Job job(TileHybrid m) {
            ItemStack part = m.getStackInSlot(TileRuneScribe.PLATE), rune = m.getStackInSlot(TileRuneScribe.STENCIL);
            if (part == null || rune == null || m.getStackInSlot(TileRuneScribe.OUT) != null) return null;
            ItemStack out = etched(part, rune);
            if (out == null) return null;
            int tier = SocketHosts.tierOf(rune);
            return new TileHybrid.Job(
                "etch",
                out,
                tier,
                TileRuneScribe.emberCost(tier),
                TileRuneScribe.starlightCost(tier));
        }

        @Override
        public void finish(TileHybrid m, TileHybrid.Job j) {
            m.decrStackSize(TileRuneScribe.PLATE, 1);
            m.decrStackSize(TileRuneScribe.STENCIL, 1);
            m.setInventorySlotContents(TileRuneScribe.OUT, j.item.copy());
            etched++;
            partEvent(m, j.item);
        }
    }

    /**
     * Reinforcing (Rune Scribe): a binding in the plate slot and a Reinforcing Mesh in the stencil slot; the mesh is
     * used up and the binding goes one Reinforced level up (I, II, III: the mesh's level must be the next one), for
     * what cutting a rune of that voltage costs. Fires {@code embers.tool.reinforced} for the owner.
     */
    static final class Reinforce implements TileHybrid.ExtraJob {

        @Override
        public boolean accepts(TileHybrid m, int slot, ItemStack s) {
            if (slot == TileRuneScribe.PLATE) return ToolParts.kind(s) == ToolParts.BINDING;
            return slot == TileRuneScribe.STENCIL && ItemReinforcingMesh.level(s) > 0;
        }

        @Override
        public TileHybrid.Job job(TileHybrid m) {
            ItemStack part = m.getStackInSlot(TileRuneScribe.PLATE), mesh = m.getStackInSlot(TileRuneScribe.STENCIL);
            if (part == null || mesh == null || m.getStackInSlot(TileRuneScribe.OUT) != null) return null;
            ItemStack out = reinforced(part, mesh);
            if (out == null) return null;
            int tier = reinforceTier(ItemReinforcingMesh.level(mesh));
            return new TileHybrid.Job(
                "reinforce",
                out,
                ToolParts.reinforcement(out),
                TileRuneScribe.emberCost(tier),
                TileRuneScribe.starlightCost(tier));
        }

        @Override
        public void finish(TileHybrid m, TileHybrid.Job j) {
            m.decrStackSize(TileRuneScribe.PLATE, 1);
            m.decrStackSize(TileRuneScribe.STENCIL, 1);
            m.setInventorySlotContents(TileRuneScribe.OUT, j.item.copy());
            reinforced++;
            EntityPlayer p = m.ownerOnline();
            if (p != null) Codex.event(p, "embers.tool.reinforced");
        }
    }

    static final class Fold implements TileHybrid.ExtraJob {

        @Override
        public boolean accepts(TileHybrid m, int slot, ItemStack s) {
            return slot == TileStarforge.HOST && folded(s) != null;
        }

        @Override
        public TileHybrid.Job job(TileHybrid m) {
            ItemStack head = m.getStackInSlot(TileStarforge.HOST);
            if (head == null || m.getStackInSlot(TileStarforge.OUT) != null) return null;
            ItemStack out = folded(head);
            if (out == null) return null;
            int g = ToolParts.grade(head);
            return new TileHybrid.Job("fold", out, g + 1, foldEmber(g), foldStarlight(g));
        }

        @Override
        public void finish(TileHybrid m, TileHybrid.Job j) {
            m.setInventorySlotContents(TileStarforge.HOST, null);
            m.setInventorySlotContents(TileStarforge.OUT, j.item.copy());
            folded++;
            m.getWorldObj()
                .playSoundEffect(m.xCoord + 0.5, m.yCoord + 1, m.zCoord + 0.5, "random.fizz", 0.6f, 1.2f);
            partEvent(m, j.item);
        }
    }
}
