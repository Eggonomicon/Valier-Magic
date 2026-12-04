package com.valier.magic.embers.forged;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import com.google.common.collect.MapMaker;
import com.valier.magic.socket.SocketEffect;

/**
 * A forged tool's numbers, from its parts and GregTech's material data, never above the GregTech tool of the head's
 * material. GregTech in this pack has no pickaxe, axe, shovel or sword, so each kind is held to the GT tool closest to
 * it ({@link #GT_TOOL}): the pickaxe and shovel to the hard hammer (GT's rock tool, 0.75 x speed, 2 x durability in
 * blocks), the axe to the saw (1 x speed), the sword to the hammer's blow (3 + quality).
 * <ul>
 * <li><b>Harvest level:</b> the head's tool quality, as a GT tool's.</li>
 * <li><b>Speed and damage:</b> the GT tool's, times 0.85 for a plain head ({@code plainFactor}); the first two folds at
 * the Starforge bring it to the GT tool's, the third and fourth to 110% ({@code ceiling}), as the user chose: forging
 * costs ember and starlight, and each fold costs 1.6 times the last.</li>
 * <li><b>Uses:</b> head durability x handle factor (1 to 1.5 as the handle's durability nears the head's) + a quarter
 * of the binding's durability (up to the head's), +10% per fold; capped at the ceiling times the GT tool's 2 x
 * durability.</li>
 * <li><b>Host tier</b> (sockets): (2 x head quality + binding quality + handle quality) / 4, rounded down, + the first
 * two folds; so a weak handle costs sockets and folding opens more (the folds past the GT tool add stats only).</li>
 * <li><b>Traits:</b> each part's material traits (the head at full strength, binding and handle at half) and the traits
 * added to each part; the same trait from several parts adds up, as sockets of one type do. An ember core (the fourth
 * part, {@link ToolParts#CORE}, ZPM) adds its material's traits at half and its own added trait in full; later ages'
 * cores ({@link ToolParts.Core}, from part kind 7) add their own trait in full and their material's at half.</li>
 * </ul>
 * Parsed once per tool parts list (the list object changes whenever the parts do), like socket hosts.
 */
public final class ToolStats {

    /**
     * The GT tool (IDMetaTool01 name) each forged kind is held to, for the self-test's comparison (the LuV hammer and
     * excavator as the pickaxe and shovel).
     */
    public static final String[] GT_TOOL = { "HARDHAMMER", "SAW", "HARDHAMMER", "HARDHAMMER", "HARDHAMMER",
        "HARDHAMMER", "SAW", "SENSE" };
    /**
     * GT speed multipliers of those tools (hammer 0.75, saw 1.0; the sword cuts webs and leaves like GT's knife); the
     * LuV hammer and excavator break up to 9 and 25 blocks a swing, so they swing at a third of the pickaxe's speed.
     */
    public static final float[] SPEED = { 0.75f, 1.0f, 0.75f, 0.5f, 0.25f, 0.25f, 0.5f, 0.5f };
    /**
     * Attack damage before the material's quality: below or at the GT tool's (hammer 3, saw 1.75). 1.7: the felling
     * axe (half an axe's swing: it fells the whole tree) and the scythe (GT's sense).
     */
    public static final float[] DAMAGE = { 2.0f, 1.75f, 1.0f, 3.0f, 3.0f, 1.0f, 2.0f, 1.5f };
    /** A GT tool's durability in blocks: 100 x material durability, 50 a block. */
    public static final double GT_USES = 2.0;

    public final int kind;
    public final String head, binding, handle;
    /** The ember core's material, or null for a tool without a core. */
    public final String core;
    public final int harvestLevel, maxUses, hostTier, grade;
    public final float speed, damage;
    /** Trait id -> total power, in the order found (head first). */
    public final Map<String, Double> traits;
    /** The traits with an effect, for the event hooks. */
    public final List<Active> actives;

    /** One trait that runs for this tool. */
    public static final class Active {

        public final String id;
        public final SocketEffect effect;
        public final double power;

        public Active(String id, SocketEffect effect, double power) {
            this.id = id;
            this.effect = effect;
            this.power = power;
        }
    }

    private ToolStats(int kind, String head, String binding, String handle, String core, int harvestLevel, int maxUses,
        int hostTier, int grade, float speed, float damage, Map<String, Double> traits, List<Active> actives) {
        this.kind = kind;
        this.head = head;
        this.binding = binding;
        this.handle = handle;
        this.core = core;
        this.harvestLevel = harvestLevel;
        this.maxUses = maxUses;
        this.hostTier = hostTier;
        this.grade = grade;
        this.speed = speed;
        this.damage = damage;
        this.traits = traits;
        this.actives = actives;
    }

    /** The most folds a head can take (the config's {@code maxGrade} may allow fewer). */
    public static final int MAX_GRADE = 4;

    /**
     * Speed and damage factor of a head folded {@code grade} times: {@code plainFactor} (0.85) unfolded, the GT tool's
     * (1.0) at two folds, {@code ceiling} (1.10) at four.
     */
    public static double gradeFactor(int grade) {
        int g = Math.max(0, Math.min(MAX_GRADE, grade));
        double plain = ForgedConfig.plainFactor, top = Math.max(1.0, ForgedConfig.ceiling);
        return g <= 2 ? plain + (1.0 - plain) * g / 2.0 : 1.0 + (top - 1.0) * (g - 2) / 2.0;
    }

    /** The most a forged tool's uses reach, as a share of the GT tool's: the ceiling. */
    public static double usesCeiling() {
        return Math.max(1.0, ForgedConfig.ceiling);
    }

    private static final Map<NBTTagList, ToolStats> CACHE = new MapMaker().weakKeys()
        .makeMap();

    /** The stats of a tool's parts list ({@code ValierMagic.Tool.Parts}); null if it lacks a known head. */
    static ToolStats of(int kind, NBTTagList parts) {
        if (parts == null) return null;
        ToolStats s = CACHE.get(parts);
        if (s != null) return s;
        s = compute(kind, parts);
        if (s != null) CACHE.put(parts, s);
        return s;
    }

    static ToolStats compute(int kind, NBTTagList parts) {
        NBTTagCompound head = null, binding = null, handle = null, core = null;
        for (int i = 0; i < parts.tagCount(); i++) {
            NBTTagCompound p = parts.getCompoundTagAt(i);
            int k = p.getInteger(ToolParts.KIND);
            if (ToolParts.isHead(k)) head = p;
            else if (k == ToolParts.BINDING) binding = p;
            else if (k == ToolParts.HANDLE) handle = p;
            else if (k == ToolParts.CORE) core = p;
        }
        if (head == null) return null;
        ForgedMaterials.Stats h = ForgedMaterials.stats(head.getString(ToolParts.MATERIAL));
        if (h == null) return null;
        ForgedMaterials.Stats b = binding == null ? null : ForgedMaterials.stats(binding.getString(ToolParts.MATERIAL));
        ForgedMaterials.Stats ha = handle == null ? null : ForgedMaterials.stats(handle.getString(ToolParts.MATERIAL));
        int k = Math.max(0, Math.min(GT_TOOL.length - 1, kind));
        int grade = Math.max(0, Math.min(MAX_GRADE, head.getInteger(ToolParts.GRADE)));
        double gf = gradeFactor(grade);

        int harvest = h.quality;
        float speed = (float) (SPEED[k] * h.speed * gf);
        float damage = (float) ((DAMAGE[k] + h.quality) * gf);
        double handleFactor = ha == null ? 1.0 : 1.0 + 0.5 * Math.min(1.0, ha.durability / (double) h.durability);
        double bindingBonus = b == null ? 0 : 0.25 * Math.min(b.durability, h.durability);
        double raw = (h.durability * handleFactor + bindingBonus) * (1 + 0.1 * grade);
        // uses are held to the GT tool's up to two folds and reach the ceiling with the last folds, as speed does
        double usesCap = Math.floor(GT_USES * h.durability * Math.max(1.0, gradeFactor(grade)));
        int uses = (int) Math.max(1, Math.min(usesCap, Math.round(raw)));
        int hostTier = (2 * h.quality + (b == null ? 0 : b.quality) + (ha == null ? 0 : ha.quality)) / 4
            + Math.min(2, grade);
        hostTier = Math.max(0, Math.min(10, hostTier));

        Map<String, Double> traits = new LinkedHashMap<>();
        addTraits(traits, head, 1.0, hostTier);
        if (binding != null) addTraits(traits, binding, 0.5, hostTier);
        if (handle != null) addTraits(traits, handle, 0.5, hostTier);
        String coreMaterial = core == null ? null : core.getString(ToolParts.MATERIAL);
        if (coreMaterial != null && !ForgedMaterials.known(coreMaterial)) coreMaterial = null;
        if (coreMaterial != null) addTraits(traits, core, 0.5, hostTier);
        // later ages' cores (registered part kinds from 7, e.g. UHV's starlight core): own trait in full, material at
        // half
        for (int i = 0; i < parts.tagCount(); i++) {
            NBTTagCompound p = parts.getCompoundTagAt(i);
            ToolParts.Core lc = ToolParts.core(p.getInteger(ToolParts.KIND));
            if (lc == null) continue;
            traits.merge(lc.traitId, ToolTraits.power(lc.level, hostTier), Double::sum);
            addTraits(traits, p, 0.5, hostTier);
        }
        List<Active> actives = new ArrayList<>();
        for (Map.Entry<String, Double> e : traits.entrySet()) {
            SocketEffect eff = ToolTraits.effect(e.getKey());
            if (eff != null) actives.add(new Active(e.getKey(), eff, e.getValue()));
        }
        return new ToolStats(
            k,
            h.name,
            b == null ? null : b.name,
            ha == null ? null : ha.name,
            coreMaterial,
            harvest,
            uses,
            hostTier,
            grade,
            speed,
            damage,
            Collections.unmodifiableMap(traits),
            Collections.unmodifiableList(actives));
    }

    /** A part's traits into the map: its material's (times {@code share}) and its own added ones (in full). */
    private static void addTraits(Map<String, Double> into, NBTTagCompound part, double share, int hostTier) {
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
