package com.valier.magic.forgecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import com.google.common.collect.MapMaker;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolStats;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.socket.SocketEffect;

/**
 * A Forgecraft piece's numbers from its parts, as {@link ToolStats} does for tools: the face (an armour plating, the
 * shield plate, bow limbs) carries the piece's metal, age and folds; the other metal parts (fittings, the shield's rim
 * and grip, a bow's grip, a crossbow's stock and spring) add durability, host tier and their traits at half.
 * <ul>
 * <li><b>Uses:</b> armour: the face's GT durability times the piece's share of a set (helmet 11/16, chestplate 1,
 * leggings 15/16, boots 13/16, as vanilla scales armour), plus a quarter of the fittings' (up to the face's); a shield
 * twice a tool's; bows and crossbows the limbs' durability (a crossbow's x1.5) plus a quarter of the grip's; +10% a
 * fold.</li>
 * <li><b>Host tier:</b> as a tool's: (2 x face quality + the two others) / 4 + the first two folds; a piece with one
 * other part counts its face three times.</li>
 * <li><b>Traits:</b> the face's material traits in full, the others' at half, and every part's added traits in
 * full.</li>
 * </ul>
 * The armour figure, shield share and bow numbers are worked out from the face's age and folds ({@link ForgeAges}).
 */
public final class PieceStats {

    public final int piece;
    public final String face, second, third;
    public final int age, grade, quality, maxUses, hostTier;
    /** Trait id -> total power (face first). */
    public final Map<String, Double> traits;
    public final List<ToolStats.Active> actives;
    /** The cores' materials (a chestplate's, 1.7.1). */
    public final List<String> cores;

    private PieceStats(int piece, String face, String second, String third, int age, int grade, int quality,
        int maxUses, int hostTier, Map<String, Double> traits, List<ToolStats.Active> actives, List<String> cores) {
        this.cores = cores;
        this.piece = piece;
        this.face = face;
        this.second = second;
        this.third = third;
        this.age = age;
        this.grade = grade;
        this.quality = quality;
        this.maxUses = maxUses;
        this.hostTier = hostTier;
        this.traits = traits;
        this.actives = actives;
    }

    /** Armour's durability by piece (helmet, chestplate, leggings, boots), as shares of the face's GT durability. */
    public static final double[] ARMOUR_USES = { 11 / 16.0, 1.0, 15 / 16.0, 13 / 16.0 };

    private static final Map<NBTTagList, PieceStats> CACHE = new MapMaker().weakKeys()
        .makeMap();

    static PieceStats of(int piece, NBTTagList parts) {
        if (parts == null) return null;
        PieceStats s = CACHE.get(parts);
        if (s != null && s.piece == piece) return s;
        s = compute(piece, parts);
        if (s != null) CACHE.put(parts, s);
        return s;
    }

    static PieceStats compute(int piece, NBTTagList parts) {
        int faceKind = ForgedGear.faceKind(piece);
        NBTTagCompound face = null, second = null, third = null;
        for (int i = 0; i < parts.tagCount(); i++) {
            NBTTagCompound p = parts.getCompoundTagAt(i);
            int k = p.getInteger(ToolParts.KIND);
            if (k == faceKind) face = p;
            else if (k == ForgedGear.secondKind(piece)) second = p;
            else if (k == ToolParts.HANDLE) third = p;
        }
        if (face == null) return null;
        ForgedMaterials.Stats h = ForgedMaterials.stats(face.getString(ToolParts.MATERIAL));
        if (h == null) return null;
        ForgedMaterials.Stats b = second == null ? null : ForgedMaterials.stats(second.getString(ToolParts.MATERIAL));
        ForgedMaterials.Stats ha = third == null ? null : ForgedMaterials.stats(third.getString(ToolParts.MATERIAL));
        int grade = Math.max(0, Math.min(ToolStats.MAX_GRADE, face.getInteger(ToolParts.GRADE)));
        int age = Math.max(0, ForgeAges.age(h.name));

        double raw;
        double fold = 1 + 0.1 * grade;
        double bindingBonus = b == null ? 0 : 0.25 * Math.min(b.durability, h.durability);
        if (ForgedGear.isArmourPiece(piece)) raw = (h.durability * ARMOUR_USES[piece] + bindingBonus) * fold;
        else if (piece == ForgedGear.SHIELD) {
            double handleFactor = ha == null ? 1.0 : 1.0 + 0.5 * Math.min(1.0, ha.durability / (double) h.durability);
            raw = 2 * (h.durability * handleFactor + bindingBonus) * fold;
        } else {
            double grip = ha == null ? 0 : 0.25 * Math.min(ha.durability, h.durability);
            raw = (h.durability * (piece == ForgedGear.CROSSBOW ? 1.5 : 1.0) + grip + bindingBonus) * fold;
        }
        int uses = (int) Math.max(1, Math.round(raw));

        int bq = b == null ? h.quality : b.quality, hq = ha == null ? h.quality : ha.quality;
        int host;
        if (ForgedGear.isArmourPiece(piece)) host = (3 * h.quality + bq) / 4;
        else if (piece == ForgedGear.BOW) host = (3 * h.quality + hq) / 4;
        else host = (2 * h.quality + bq + hq) / 4;
        host = Math.max(0, Math.min(10, host + Math.min(2, grade)));

        Map<String, Double> traits = new LinkedHashMap<>();
        addTraits(traits, face, 1.0, host);
        if (second != null) addTraits(traits, second, 0.5, host);
        if (third != null) addTraits(traits, third, 0.5, host);
        // 1.7.1: a chestplate's cores, as a tool's: the ember core's material at half and its added trait in full;
        // the later cores' own trait in full and their material at half
        List<String> cores = new ArrayList<>();
        for (int i = 0; i < parts.tagCount(); i++) {
            NBTTagCompound p = parts.getCompoundTagAt(i);
            int k = p.getInteger(ToolParts.KIND);
            if (k == ToolParts.CORE) {
                if (!ForgedMaterials.known(p.getString(ToolParts.MATERIAL))) continue;
                addTraits(traits, p, 0.5, host);
                cores.add(p.getString(ToolParts.MATERIAL));
            } else {
                ToolParts.Core c = ToolParts.core(k);
                if (c == null) continue;
                traits.merge(c.traitId, ToolTraits.power(c.level, host), Double::sum);
                addTraits(traits, p, 0.5, host);
                cores.add(p.getString(ToolParts.MATERIAL));
            }
        }
        List<ToolStats.Active> actives = new ArrayList<>();
        for (Map.Entry<String, Double> e : traits.entrySet()) {
            SocketEffect eff = ToolTraits.effect(e.getKey());
            if (eff != null) actives.add(new ToolStats.Active(e.getKey(), eff, e.getValue()));
        }
        return new PieceStats(
            piece,
            h.name,
            b == null ? null : b.name,
            ha == null ? null : ha.name,
            age,
            grade,
            h.quality,
            uses,
            host,
            Collections.unmodifiableMap(traits),
            Collections.unmodifiableList(actives),
            Collections.unmodifiableList(cores));
    }

    static void addTraits(Map<String, Double> into, NBTTagCompound part, double share, int hostTier) {
        for (ForgedMaterials.MaterialTrait mt : ForgedMaterials.traits(part.getString(ToolParts.MATERIAL)))
            into.merge(mt.id, ToolTraits.power(mt.level, hostTier) * mt.scale * share, Double::sum);
        ToolParts.addLayerTraits(into, part, share, hostTier); // 1.7.1: a layer's traits at half
        NBTTagList own = part.getTagList(ToolParts.TRAITS, 10);
        for (int i = 0; i < own.tagCount(); i++) {
            NBTTagCompound t = own.getCompoundTagAt(i);
            String id = t.getString(ToolParts.ID);
            if (id.isEmpty()) continue;
            into.merge(id, ToolTraits.power(t.getInteger(ToolParts.LEVEL), hostTier), Double::sum);
        }
    }
}
