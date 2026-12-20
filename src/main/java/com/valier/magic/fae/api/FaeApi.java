package com.valier.magic.fae.api;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.valier.magic.ValierMagic;
import com.valier.magic.fae.FaeContent;
import com.valier.magic.fae.genetics.FaeGenome;
import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.item.ItemFae;

/**
 * What other mods and arts call in the fae, all plain static methods (reflection-friendly):
 * <ul>
 * <li><b>Backlash</b> (Magi-Tech's, built elsewhere): {@link #setBacklashReader} gives the fae a chunk's backlash: the
 * Fairy Lens reads it, and fae grow restless (age twice as fast) from {@code fae.restlessStage} on. Until then the Lens
 * says there is no reading and no fae is restless.</li>
 * <li><b>Separation</b> (Magi-Tech's Ley Engine seal): {@link #separation} is what each species' Fairy Dust should
 * become; {@link #dust} is the dust item.</li>
 * <li><b>The RWG2 fork</b>: {@link #hollowBlock} and {@link #hollowMeta} place a Fairy Hollow (in its hollow trees,
 * say);
 * then {@code FaeWorldGen.setPlacedByTerrain(true)} stands the fae's own decorator down.</li>
 * <li><b>Golems, automata, the Grand Court later</b>: {@link #genome}, {@link #species}.</li>
 * </ul>
 */
public final class FaeApi {

    private FaeApi() {}

    /** A chunk's backlash, as Magi-Tech keeps it. */
    public interface BacklashReader {

        /** The chunk's backlash number (Magi-Tech's own scale). */
        int amount(World w, int chunkX, int chunkZ);

        /** Its stage: 0 none, 1 faint, 2 rising, 3 strong (the design's levels). */
        int stage(World w, int chunkX, int chunkZ);
    }

    private static volatile BacklashReader backlash;

    /**
     * Registers the backlash reader: a {@link BacklashReader}, or (with no compile link to Valier Magic) any object
     * with
     * public methods {@code int amount(World, int, int)} and {@code int stage(World, int, int)}, found once by
     * reflection. Null removes it.
     */
    public static void setBacklashReader(Object reader) {
        if (reader == null || reader instanceof BacklashReader) {
            backlash = (BacklashReader) reader;
            return;
        }
        try {
            MethodType t = MethodType.methodType(int.class, World.class, int.class, int.class);
            MethodHandles.Lookup l = MethodHandles.publicLookup();
            MethodHandle amount = l.findVirtual(reader.getClass(), "amount", t)
                .bindTo(reader);
            MethodHandle stage = l.findVirtual(reader.getClass(), "stage", t)
                .bindTo(reader);
            backlash = new BacklashReader() {

                @Override
                public int amount(World w, int cx, int cz) {
                    try {
                        return (int) amount.invokeExact(w, cx, cz);
                    } catch (Throwable e) {
                        return 0;
                    }
                }

                @Override
                public int stage(World w, int cx, int cz) {
                    try {
                        return (int) stage.invokeExact(w, cx, cz);
                    } catch (Throwable e) {
                        return 0;
                    }
                }
            };
        } catch (ReflectiveOperationException e) {
            ValierMagic.LOG.warn("Fae: the backlash reader {} has no amount/stage methods", reader.getClass(), e);
        }
    }

    public static boolean hasBacklash() {
        return backlash != null;
    }

    /** The registered backlash reader, or null (a self-test puts back what it found). */
    public static Object backlashReader() {
        return backlash;
    }

    /** The chunk's backlash stage, 0 when no reader is registered. Never loads a chunk itself. */
    public static int backlashStage(World w, int cx, int cz) {
        BacklashReader r = backlash;
        return r == null || w == null ? 0 : r.stage(w, cx, cz);
    }

    public static int backlashAmount(World w, int cx, int cz) {
        BacklashReader r = backlash;
        return r == null || w == null ? 0 : r.amount(w, cx, cz);
    }

    /** Species keys, in table order (the dust's damage values). */
    public static List<String> species() {
        List<String> out = new ArrayList<>();
        for (FaeSpecies s : FaeSpecies.all()) out.add(s.key);
        return out;
    }

    /** One Fairy Dust of the species, or null for an unknown key. */
    public static ItemStack dust(String species, int n) {
        FaeSpecies s = FaeSpecies.byKey(species);
        return s == null || FaeContent.dust == null ? null : new ItemStack(FaeContent.dust, n, s.index);
    }

    /**
     * What Magi-Tech's Separation seal should make of one of the species' dust: rows {@code "<ore name> <count>
     * <chance>%"} or {@code "fluid:<name> <mB> <chance>%"} (the merge wires them as recipes; docs/PHASE2-FAE.md has the
     * table).
     */
    public static List<String> separation(String species) {
        FaeSpecies s = FaeSpecies.byKey(species);
        return s == null ? new ArrayList<>() : Arrays.asList(s.separation);
    }

    /** Every species' separation rows, in table order. */
    public static Map<String, List<String>> separationTable() {
        Map<String, List<String>> out = new LinkedHashMap<>();
        for (FaeSpecies s : FaeSpecies.all()) out.put(s.key, Arrays.asList(s.separation));
        return out;
    }

    /** A fae item's genome as NBT (under "FaeGenome"), or null if it isn't a fae. */
    public static net.minecraft.nbt.NBTTagCompound genome(ItemStack st) {
        FaeGenome g = ItemFae.genome(st);
        return g == null ? null : g.toNBT();
    }

    /** A fae item's showing species key, or null. */
    public static String species(ItemStack st) {
        FaeGenome g = ItemFae.genome(st);
        return g == null ? null : g.species().key;
    }

    public static Block hollowBlock() {
        return FaeContent.hollow;
    }

    /** The Fairy Hollow's metadata for a common species key, or -1 if no hollow holds it. */
    public static int hollowMeta(String species) {
        return com.valier.magic.fae.world.BlockFaeHollow.metaOf(FaeSpecies.byKey(species));
    }
}
