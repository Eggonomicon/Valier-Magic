package com.valier.magic.sorcery.compat;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.altar.AltarRecipe;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.machine.TileEmberLens;
import com.valier.magic.sorcery.machine.TileLightwell;
import com.valier.magic.sorcery.machine.TileStarlightGenerator;
import com.valier.magic.sorcery.sky.Gathering;

/**
 * What WAILA shows for Valier Sorcery's blocks. The server adds a block's state to the data WAILA asks for while a
 * player looks at it ({@link #data}; only plain fields the server tick keeps up to date, as WAILA may ask from its own
 * thread); the player's computer turns it into lines ({@link #lines}), with more while sneaking. No WAILA classes here,
 * so self-tests call both halves without WAILA; {@code SorceryWailaProvider} hands them to WAILA.
 */
public final class SorceryWaila {

    public static final String TAG = "ValierSorcery";
    static final String GREY = EnumChatFormatting.GRAY.toString(), WHITE = EnumChatFormatting.WHITE.toString(),
        AQUA = EnumChatFormatting.AQUA.toString(), GOLD = EnumChatFormatting.GOLD.toString(),
        YELLOW = EnumChatFormatting.YELLOW.toString();

    private SorceryWaila() {}

    /** Server: the state of {@code te} for a player looking at it, under {@link #TAG}; null if it isn't ours. */
    public static NBTTagCompound data(TileEntity te) {
        NBTTagCompound s = new NBTTagCompound();
        if (te instanceof com.valier.magic.sorcery.fallen.TileFallenStar star) {
            s.setInteger("Fades", star.minutesLeft());
            s.setBoolean("Cooled", star.cooled);
        } else if (te instanceof TileLuminousTable) {
            TileLuminousTable t = (TileLuminousTable) te;
            s.setDouble("Starlight", t.starlight);
            s.setDouble("Max", t.maxStarlight());
            s.setInteger("Gather", t.lastGather);
            com.valier.magic.sorcery.altar.TileCelestialAltar ca = t instanceof com.valier.magic.sorcery.altar.TileCelestialAltar
                ? (com.valier.magic.sorcery.altar.TileCelestialAltar) t
                : null;
            if (ca != null) {
                s.setBoolean("Pillars", ca.pillarsSeen());
                if (ca.ember.getEmber() > 0 || ca.eternal) s.setDouble("Ember", ca.ember.getEmber());
            }
            AltarRecipe r = t.currentRecipe();
            if (ca != null && ca.eternal) {
                ItemStack tool = ca.getStackInSlot(com.valier.magic.sorcery.altar.EternalCraft.TOOL);
                s.setString("Recipe", "eternal");
                s.setString("Makes", tool == null ? "" : tool.getDisplayName());
                s.setInteger("Progress", t.progress);
                s.setInteger("Ticks", com.valier.magic.sorcery.altar.EternalCraft.TICKS);
                s.setString("Eternal", ca.eternalWaiting);
            } else if (r != null) {
                s.setString("Recipe", r.id);
                ItemStack out = r.output();
                if (out != null) s.setString("Makes", out.getDisplayName());
                s.setInteger("Progress", t.progress);
                s.setInteger("Ticks", r.ticks);
                s.setDouble("Needs", r.starlight);
            }
        } else if (te instanceof TileStarlightGenerator) {
            TileStarlightGenerator t = (TileStarlightGenerator) te;
            s.setInteger("Tier", t.tier());
            s.setLong("Volts", t.volts());
            s.setDouble("Starlight", t.bank.getStarlight());
            s.setDouble("Max", t.capacity());
            s.setDouble("Gather", t.lastGather);
            s.setLong("EuOut", t.euOut);
            s.setBoolean(
                "Sending",
                t.lastSentAt >= 0 && te.getWorldObj() != null
                    && te.getWorldObj()
                        .getTotalWorldTime() - t.lastSentAt <= 40);
        } else if (te instanceof TileLightwell) {
            TileLightwell t = (TileLightwell) te;
            s.setInteger("Fluid", t.tank.getFluidAmount());
            s.setInteger("Charge", t.charge);
            s.setDouble("Fed", t.fed.getStarlight());
            s.setDouble("Gather", t.lastGather);
            s.setLong("Made", t.made);
            ItemStack c = t.getStackInSlot(0);
            if (c != null) {
                s.setString("Catalyst", c.getDisplayName());
                s.setInteger("Count", c.stackSize);
            }
        } else if (te instanceof com.valier.magic.sorcery.machine.TileAttunementAltar) {
            com.valier.magic.sorcery.machine.TileAttunementAltar t = (com.valier.magic.sorcery.machine.TileAttunementAltar) te;
            int ci = t.target >= 0 ? t.target : t.working;
            com.valier.magic.sorcery.sky.Constellation c = ci >= 0 && ci < 16
                ? com.valier.magic.sorcery.sky.Constellations.ALL.get(ci)
                : null;
            if (c != null) s.setString("Target", c.name);
            s.setInteger("Progress", t.progress);
            s.setDouble("Ember", t.ember.getEmber());
            s.setDouble("EmberMax", t.ember.getEmberCapacity());
            s.setDouble("Starlight", t.starlight.getStarlight());
            s.setDouble("Max", t.starlight.getMaxStarlight());
            s.setString("Waiting", t.waiting);
            s.setString("Attuner", t.attunerName);
            ItemStack in = t.getStackInSlot(0);
            if (in != null) s.setString("Crystal", in.getDisplayName());
        } else if (te instanceof com.valier.magic.sorcery.machine.TileRitualPedestal) {
            com.valier.magic.sorcery.machine.TileRitualPedestal t = (com.valier.magic.sorcery.machine.TileRitualPedestal) te;
            com.valier.magic.sorcery.sky.Constellation c = t.constellation();
            if (c != null) s.setString("Ritual", c.name);
            s.setInteger("Radius", t.radius());
            s.setBoolean("Active", t.active);
            s.setDouble("Starlight", t.starlight.getStarlight());
            s.setDouble("Max", t.starlight.getMaxStarlight());
            s.setDouble("Ember", t.ember.getEmber());
            s.setDouble("EmberMax", t.ember.getEmberCapacity());
            s.setString("Owner", t.ownerName);
        } else if (te instanceof com.valier.magic.sorcery.machine.TileStarlightNode) {
            com.valier.magic.sorcery.machine.TileStarlightNode t = (com.valier.magic.sorcery.machine.TileStarlightNode) te;
            s.setDouble("Starlight", t.store.getStarlight());
            s.setDouble("Max", t.store.getMaxStarlight());
            s.setInteger("Targets", t.targetCount);
            s.setDouble("Sent", t.lastSent);
            if (t instanceof com.valier.magic.sorcery.machine.TileStarlightCollector)
                s.setDouble("Gather", ((com.valier.magic.sorcery.machine.TileStarlightCollector) t).lastGather);
        } else if (te instanceof com.valier.magic.sorcery.machine.TileCrystalPool) {
            com.valier.magic.sorcery.machine.TileCrystalPool t = (com.valier.magic.sorcery.machine.TileCrystalPool) te;
            s.setInteger("Fluid", t.tank.getFluidAmount());
            s.setInteger("Progress", t.progress);
            ItemStack c = t.crystal();
            com.valier.magic.sorcery.item.ItemRockCrystal.Props p = com.valier.magic.sorcery.item.ItemRockCrystal
                .get(c);
            if (c != null) s.setString("Crystal", c.getDisplayName());
            if (com.valier.magic.sorcery.socket.SorceryTraits.isPart(c))
                s.setInteger("Starlit", com.valier.magic.sorcery.socket.SorceryTraits.starlit(c));
            else if (p != null) {
                s.setInteger("Size", p.size);
                s.setInteger("Purity", p.purity);
                s.setInteger("Cut", p.cut);
            }
        } else if (te instanceof com.valier.magic.sorcery.machine.TileObservatory) {
            com.valier.magic.sorcery.machine.TileObservatory t = (com.valier.magic.sorcery.machine.TileObservatory) te;
            s.setDouble("Starlight", t.starlight.getStarlight());
            s.setDouble("Max", t.starlight.getMaxStarlight());
            ItemStack paper = t.getStackInSlot(0), out = t.getStackInSlot(1);
            s.setInteger("Paper", paper == null ? 0 : paper.stackSize);
            s.setInteger("Charts", out == null ? 0 : out.stackSize);
            s.setInteger("Progress", t.progress);
        } else if (te instanceof com.valier.magic.sorcery.machine.TileAstralGateway) {
            com.valier.magic.sorcery.machine.TileAstralGateway t = (com.valier.magic.sorcery.machine.TileAstralGateway) te;
            s.setDouble("Starlight", t.starlight.getStarlight());
            s.setDouble("Max", t.starlight.getMaxStarlight());
            if (t.constellation >= 0)
                s.setString("Tuned", com.valier.magic.sorcery.sky.Constellations.ALL.get(t.constellation).name);
            s.setString("Owner", t.ownerName);
        } else if (te instanceof com.valier.magic.sorcery.athanor.TileLensHatch t) {
            s.setDouble("Starlight", t.store.getStarlight());
            s.setDouble("Max", t.store.getMaxStarlight());
            s.setDouble("Sky", t.lastSky);
        } else if (te instanceof com.valier.magic.sorcery.athanor.TileStarRetort t) {
            s.setDouble("Starlight", t.store.getStarlight());
            s.setDouble("Max", t.store.getMaxStarlight());
            com.valier.magic.sorcery.sky.Constellation c = t.constellation();
            if (c != null) s.setString("Picks", c.name);
            s.setString("Wait", t.waiting);
            s.setInteger("Progress", t.progress);
            s.setInteger("Fluid", t.tank.getFluidAmount());
        } else if (te instanceof TileEmberLens) {
            TileEmberLens t = (TileEmberLens) te;
            s.setDouble("Ember", t.getEmber());
            s.setDouble("Max", t.getEmberCapacity());
        } else return null;
        return s;
    }

    /**
     * Player's computer: the lines for {@code block} (meta {@code meta}) from the server's {@code tag} (may be null
     * when
     * WAILA hasn't heard yet, or for blocks without a tile entity), added to {@code out}.
     */
    public static void lines(Block block, int meta, NBTTagCompound tag, List<String> out, boolean sneaking) {
        if (block == SorceryBlocks.luminousTable || block == SorceryBlocks.starlightAltar
            || block == SorceryBlocks.celestialAltar) table(tag, out, sneaking);
        else if (block == com.valier.magic.sorcery.fallen.FallenStars.block) star(tag, out);
        else if (block == SorceryBlocks.starlightGenerator) generator(tag, out, sneaking);
        else if (block == SorceryBlocks.lightwell) lightwell(tag, out, sneaking);
        else if (block == SorceryBlocks.lens) lens(meta, tag, out, sneaking);
        else if (block == SorceryBlocks.attunementAltar) attunement(tag, out, sneaking);
        else if (block == SorceryBlocks.ritualPedestal) ritual(tag, out, sneaking);
        else if (block == SorceryBlocks.starlightNode) node(tag, out, sneaking);
        else if (block == SorceryBlocks.luvMachine) luv(meta, tag, out, sneaking);
        else if (block == SorceryBlocks.astralGateway) gateway(tag, out, sneaking);
        else if (block == com.valier.magic.sorcery.athanor.SorceryAthanor.lensHatch) lensHatch(tag, out);
        else if (block == com.valier.magic.sorcery.athanor.SorceryAthanor.retort) retort(tag, out, sneaking);
        else if (block == SorceryBlocks.rockCrystalOre || block == SorceryBlocks.aquamarineOre) {
            if (sneaking) out.add(GREY + tr("valiersorcery.waila.ore_hint"));
        }
    }

    /** 1.2: the Starlight Lens Hatch: its starlight, and what the sky gives it now. */
    static void lensHatch(NBTTagCompound t, List<String> out) {
        if (t == null) return;
        out.add(starlight(t.getDouble("Starlight"), t.getDouble("Max")));
        double sky = t.getDouble("Sky");
        out.add(
            sky > 0 ? GREY + tr("valiersorcery.waila.lens_sky", WHITE + whole(sky) + GREY)
                : GREY + tr("valiersorcery.waila.no_sky"));
    }

    /** 1.2: the Star Retort: the constellation its paper picks, its progress or why it waits, its starlight. */
    static void retort(NBTTagCompound t, List<String> out, boolean sneaking) {
        if (t == null) return;
        String picks = t.getString("Picks"), wait = t.getString("Wait");
        if (!picks.isEmpty()) out.add(
            GREY + tr(
                "valiersorcery.waila.retort",
                AQUA + tr("valiersorcery.constellation." + picks) + GREY,
                WHITE + (100 * t.getInteger("Progress") / com.valier.magic.sorcery.athanor.TileStarRetort.TICKS)
                    + "%"));
        if (!wait.isEmpty()) out.add(YELLOW + tr("valiersorcery.retort.why." + wait));
        out.add(starlight(t.getDouble("Starlight"), t.getDouble("Max")));
        if (sneaking || t.getInteger("Fluid") > 0) out.add(
            GREY + tr(
                "valiersorcery.waila.fraction",
                WHITE + String.format("%,d", t.getInteger("Fluid")) + GREY,
                String.format("%,d", com.valier.magic.sorcery.athanor.TileStarRetort.TANK)));
    }

    private static void star(NBTTagCompound tag, List<String> out) {
        boolean cool = tag != null && tag.getBoolean("Cooled");
        out.add(
            (cool ? AQUA : GOLD)
                + StatCollector.translateToLocal("valiersorcery.fallen_star." + (cool ? "cooled" : "how")));
        if (tag != null) out.add(
            GREY + StatCollector.translateToLocalFormatted("valiersorcery.fallen_star.fades", tag.getInteger("Fades")));
    }

    static void table(NBTTagCompound t, List<String> out, boolean sneaking) {
        if (t == null) return;
        out.add(starlight(t.getDouble("Starlight"), t.getDouble("Max")));
        if (t.hasKey("Pillars") && !t.getBoolean("Pillars")) out.add(YELLOW + tr("valiersorcery.waila.pillars"));
        if (t.hasKey("Ember")) out.add(
            GREY + tr(
                "valiersorcery.waila.ember",
                WHITE + whole(t.getDouble("Ember")) + GREY,
                whole(com.valier.magic.sorcery.altar.EternalCraft.EMBER)));
        if (t.hasKey("Eternal")) {
            int ticks = Math.max(1, t.getInteger("Ticks"));
            String wait = t.getString("Eternal");
            out.add(
                GREY + tr("valiersorcery.waila.eternal", AQUA + t.getString("Makes") + GREY)
                    + " "
                    + (wait.isEmpty() ? WHITE + (100 * t.getInteger("Progress") / ticks) + "%"
                        : YELLOW + tr("valiersorcery.eternal.wait." + wait)));
        } else if (t.hasKey("Recipe")) {
            int ticks = Math.max(1, t.getInteger("Ticks"));
            boolean waiting = t.getDouble("Starlight") < t.getDouble("Needs");
            out.add(
                GREY + tr("valiersorcery.waila.crafting", AQUA + t.getString("Makes") + GREY)
                    + " "
                    + (waiting ? YELLOW + tr("valiersorcery.waila.needs", whole(t.getDouble("Needs")))
                        : WHITE + (100 * t.getInteger("Progress") / ticks) + "%"));
        } else out.add(GREY + tr("valiersorcery.waila.idle"));
        if (sneaking) out.add(gathering(t.getInteger("Gather") / 1000.0));
    }

    static void generator(NBTTagCompound t, List<String> out, boolean sneaking) {
        if (t == null) return;
        long v = t.getLong("Volts");
        out.add(
            GREY + tr("valiersorcery.waila.generator", WHITE + String.format("%,d", v) + GREY, volt(v))
                + " "
                + (t.getBoolean("Sending") ? EnumChatFormatting.GREEN + tr("valiersorcery.waila.sending")
                    : YELLOW + tr("valiersorcery.waila.not_sending")));
        out.add(starlight(t.getDouble("Starlight"), t.getDouble("Max")));
        if (!sneaking) return;
        out.add(gathering(t.getDouble("Gather")));
        out.add(
            GREY + tr(
                "valiersorcery.waila.eu_total",
                WHITE + String.format("%,d", t.getLong("EuOut")) + GREY,
                x(SorceryConfig.euPerStarlight)));
    }

    static void lightwell(NBTTagCompound t, List<String> out, boolean sneaking) {
        if (t == null) return;
        out.add(
            GREY + tr(
                "valiersorcery.waila.fluid",
                WHITE + String.format("%,d", t.getInteger("Fluid")) + GREY,
                String.format("%,d", TileLightwell.TANK)));
        if (t.hasKey("Catalyst")) out.add(
            GREY + tr(
                "valiersorcery.waila.catalyst",
                AQUA + t.getInteger("Count") + " " + t.getString("Catalyst") + GREY));
        else if (t.getInteger("Charge") <= 0) out.add(YELLOW + tr("valiersorcery.waila.no_catalyst"));
        if (t.getInteger("Charge") > 0) out
            .add(GREY + tr("valiersorcery.waila.charge", WHITE + String.format("%,d", t.getInteger("Charge")) + GREY));
        if (!sneaking) return;
        out.add(gathering(t.getDouble("Gather")));
        if (t.getDouble("Fed") >= 0.5) out.add(GREY + tr("valiersorcery.waila.fed", WHITE + whole(t.getDouble("Fed"))));
        out.add(
            GREY + tr(
                "valiersorcery.waila.made",
                WHITE + String.format("%,d", t.getLong("Made")) + GREY,
                TileLightwell.MB_PER_STARLIGHT));
    }

    static void lens(int meta, NBTTagCompound t, List<String> out, boolean sneaking) {
        if (meta == 1) {
            if (t != null) out.add(
                GOLD + tr(
                    "valiersorcery.waila.ember",
                    WHITE + whole(t.getDouble("Ember")) + GOLD,
                    whole(t.getDouble("Max"))));
            if (sneaking) out.add(
                GREY + tr(
                    "valiersorcery.waila.ember_lens",
                    x(Gathering.EMBER_LENS),
                    x(Gathering.EMBER_DAY),
                    x(Gathering.EMBER_PER_TICK)));
        } else if (sneaking) out.add(GREY + tr("valiersorcery.waila.dawn_lens", x(Gathering.DAWN_LENS)));
    }

    static void attunement(NBTTagCompound t, List<String> out, boolean sneaking) {
        if (t == null) return;
        String target = t.hasKey("Target") ? tr("valiersorcery.constellation." + t.getString("Target"))
            : tr("valiersorcery.attunement.no_target");
        out.add(GREY + tr("valiersorcery.waila.attuning", AQUA + target + GREY));
        String w = t.getString("Waiting");
        if (w.isEmpty())
            out.add(
                GREY + tr(
                    "valiersorcery.waila.progress",
                    WHITE
                        + (100 * t.getInteger("Progress") / com.valier.magic.sorcery.machine.TileAttunementAltar.TICKS)
                        + "%"));
        else out.add(YELLOW + tr("valiersorcery.attunement.wait." + w));
        out.add(
            GOLD + tr(
                "valiersorcery.waila.ember",
                WHITE + whole(t.getDouble("Ember")) + GOLD,
                whole(t.getDouble("EmberMax"))));
        out.add(starlight(t.getDouble("Starlight"), t.getDouble("Max")));
        if (!sneaking) return;
        if (t.hasKey("Crystal"))
            out.add(GREY + tr("valiersorcery.waila.crystal", AQUA + t.getString("Crystal") + GREY));
        if (!t.getString("Attuner")
            .isEmpty()) out.add(GREY + tr("valiersorcery.waila.attuner", WHITE + t.getString("Attuner")));
    }

    static void ritual(NBTTagCompound t, List<String> out, boolean sneaking) {
        if (t == null) return;
        if (!t.hasKey("Ritual")) {
            out.add(YELLOW + tr("valiersorcery.ritual.empty"));
            return;
        }
        out.add(
            GREY + tr("valiersorcery.waila.ritual", AQUA + tr("valiersorcery.ritual." + t.getString("Ritual")) + GREY)
                + " "
                + (t.getBoolean("Active") ? EnumChatFormatting.GREEN + tr("valiersorcery.ritual.active")
                    : YELLOW + tr("valiersorcery.ritual.resting")));
        out.add(GREY + tr("valiersorcery.waila.radius", WHITE + t.getInteger("Radius") + GREY));
        out.add(starlight(t.getDouble("Starlight"), t.getDouble("Max")));
        if (!sneaking) return;
        out.add(
            GOLD + tr(
                "valiersorcery.waila.ember",
                WHITE + whole(t.getDouble("Ember")) + GOLD,
                whole(t.getDouble("EmberMax"))));
        if (!t.getString("Owner")
            .isEmpty()) out.add(GREY + tr("valiersorcery.waila.owner", WHITE + t.getString("Owner")));
    }

    static void node(NBTTagCompound t, List<String> out, boolean sneaking) {
        if (t == null) return;
        out.add(starlight(t.getDouble("Starlight"), t.getDouble("Max")));
        out.add(
            GREY + tr(
                "valiersorcery.waila.node",
                WHITE + t.getInteger("Targets") + GREY,
                com.valier.magic.sorcery.machine.TileStarlightNode.RANGE,
                WHITE + whole(t.getDouble("Sent")) + GREY));
        if (sneaking && t.hasKey("Gather")) out.add(gathering(t.getDouble("Gather")));
    }

    static void luv(int meta, NBTTagCompound t, List<String> out, boolean sneaking) {
        if (t == null) return;
        if (meta == 0) { // the pool
            out.add(
                GREY + tr(
                    "valiersorcery.waila.fluid",
                    WHITE + String.format("%,d", t.getInteger("Fluid")) + GREY,
                    String.format("%,d", com.valier.magic.sorcery.machine.TileCrystalPool.TANK)));
            if (!t.hasKey("Crystal")) {
                out.add(YELLOW + tr("valiersorcery.waila.pool_empty"));
                return;
            }
            out.add(GREY + tr("valiersorcery.waila.crystal", AQUA + t.getString("Crystal") + GREY));
            if (t.hasKey("Starlit")) out.add(
                GREY + tr(
                    "valiersorcery.waila.starlit_level",
                    WHITE + t.getInteger("Starlit") + GREY,
                    String.valueOf(com.valier.magic.sorcery.socket.SorceryTraits.POOL_MAX)));
            else out.add(
                GREY + tr(
                    "valiersorcery.waila.grown",
                    WHITE + t.getInteger("Size") + GREY,
                    WHITE + t.getInteger("Purity") + GREY,
                    WHITE + t.getInteger("Cut") + GREY));
            if (sneaking)
                out.add(
                    GREY + tr(
                        "valiersorcery.waila.progress",
                        WHITE
                            + (100 * t.getInteger("Progress") / com.valier.magic.sorcery.machine.TileCrystalPool.CYCLE)
                            + "%"));
        } else { // the observatory
            out.add(starlight(t.getDouble("Starlight"), t.getDouble("Max")));
            out.add(
                GREY + tr(
                    "valiersorcery.waila.observatory",
                    WHITE + t.getInteger("Paper") + GREY,
                    WHITE + t.getInteger("Charts") + GREY));
        }
    }

    static void gateway(NBTTagCompound t, List<String> out, boolean sneaking) {
        if (t == null) return;
        out.add(
            t.hasKey("Tuned")
                ? GREY
                    + tr("valiersorcery.waila.tuned", AQUA + tr("valiersorcery.constellation." + t.getString("Tuned")))
                : YELLOW + tr("valiersorcery.waila.untuned"));
        out.add(starlight(t.getDouble("Starlight"), t.getDouble("Max")));
        if (sneaking && !t.getString("Owner")
            .isEmpty()) out.add(GREY + tr("valiersorcery.waila.owner", WHITE + t.getString("Owner")));
    }

    static String starlight(double have, double max) {
        return GREY + tr("valiersorcery.waila.starlight", AQUA + whole(have) + GREY, whole(max));
    }

    static String gathering(double perTick) {
        return perTick <= 0 ? GREY + tr("valiersorcery.waila.no_sky")
            : GREY + tr("valiersorcery.waila.gathering", WHITE + String.format("%.2f", perTick * 20) + GREY);
    }

    static String volt(long v) {
        for (int i = 0; i < TileStarlightGenerator.VOLTS.length; i++)
            if (v <= TileStarlightGenerator.VOLTS[i]) return TileStarlightGenerator.VOLT_NAMES[i];
        return "MAX";
    }

    static String whole(double d) {
        return String.format("%,d", (long) Math.floor(d));
    }

    static String x(double d) {
        return (d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d));
    }

    static String tr(String key, Object... args) {
        return StatCollector.translateToLocalFormatted(key, args);
    }
}
