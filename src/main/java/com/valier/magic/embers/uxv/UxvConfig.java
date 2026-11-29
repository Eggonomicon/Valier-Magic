package com.valier.magic.embers.uxv;

import net.minecraftforge.common.config.Configuration;

/**
 * The UXV age's settings: config category {@code embers.uxv} of valiermagic.cfg. UXV is GT tier 13, the last tier, so
 * a socketable's power is about 1.6^13 = 450 times a Steam one's (x grade and host): every effect below is capped far
 * below that, and the ember numbers follow the network's x4 a tier (a UXV relay burst is 40 x 4^11 = 167,772,160).
 */
public final class UxvConfig {

    private UxvConfig() {}

    // The Eternal Forge and its Eternal Store: a fixed output with no fuel, into a store 256 times the Singularity's
    public static double storeCapacity = 256e9, storeRate = 335_544_320, forgeOutput = 1_048_576,
        forgePush = 16_777_216, forgeChargeRate = 10_485_760;
    public static int forgeSingularities = 4, forgePlates = 16;

    // The Stellar Hearth: ember and starlight fused into UXV power, at most hearthAmps a tick
    public static int hearthAmps = 1;
    public static double hearthEmberShare = 0.5, hearthEfficiency = 0.8, hearthUpkeepEmber = 1_048_576,
        hearthUpkeepStarlight = 65_536, hearthEmberCapacity = 200_000_000, hearthStarlightCapacity = 12_000_000;

    // The Confluence Ascendant: three tier-13 sockets a piece; the four together wake every hybrid set, capped
    public static int ascendantSockets = 3;
    public static double ascendantSetPower = 40, ascendantShare = 0.5, ascendantAttackCap = 1.0,
        ascendantDefendCap = 0.5, ascendantSpeedCap = 1.0;

    // runes of Nova, Hearth and Eternity (per point of power; a grade-I UXV rune reaches every cap)
    public static double novaPerPower = 0.001, novaCap = 0.6, novaRadius = 4, hearthPerPower = 0.002,
        hearthHealCap = 1.0, hearthHpPerFood = 4, eternityPerPower = 0.001, eternityCap = 0.5;
    public static int novaCharge = 100, novaTargets = 8;

    // forged tools: Starmatter Eventide, Confluent Magmatter, the confluence core and the Last Hammer
    public static double starmatterPerPower = 0.001, starmatterCap = 0.4, confluentStep = 0.05, confluentCap = 0.5,
        lastHammerTraitPower = 30, lastHammerSpeedCap = 1.0, lastHammerDamageCap = 1.0;
    public static int traitLevel = 14, coreLevel = 14;

    public static void load(Configuration c) {
        String k = "embers.uxv";
        c.setCategoryComment(
            k,
            "Valier Embers, UXV age (the last): the Eternal Forge and its Eternal Store, the Stellar Hearth, the Confluence Ascendant armour, socket tier XIV, the runes of Nova, Hearth and Eternity, Starmatter Eventide and Confluent Magmatter forged parts, the confluence core and the Last Hammer.");
        storeCapacity = Math.max(
            1e9,
            c.get(k, "storeCapacity", storeCapacity, "Ember the Eternal Store (in the Eternal Forge) holds.")
                .getDouble());
        storeRate = Math.max(
            1,
            c.get(
                k,
                "storeRate",
                storeRate,
                "Most ember a second that goes into the Eternal Store, and the most that comes out (each way).")
                .getDouble());
        forgeOutput = Math.max(
            0,
            c.get(
                k,
                "forgeOutput",
                forgeOutput,
                "Ember a tick the Eternal Forge makes into its store, with no fuel, while loaded.")
                .getDouble());
        forgePush = Math.max(
            0,
            c.get(k, "forgePush", forgePush, "Most ember a tick it pushes into the ember stores beside it.")
                .getDouble());
        forgeChargeRate = Math.max(
            0,
            c.get(
                k,
                "forgeChargeRate",
                forgeChargeRate,
                "Most ember a second it puts into the ember items in its two slots.")
                .getDouble());
        forgeSingularities = c
            .getInt("forgeSingularities", k, forgeSingularities, 1, 16, "Ember Singularities in an Eternal Forge.");
        forgePlates = c.getInt("forgePlates", k, forgePlates, 1, 64, "Confluent Magmatter plates (its one-time cost).");
        hearthAmps = c.getInt(
            "hearthAmps",
            k,
            hearthAmps,
            1,
            4,
            "Most amps a tick the Stellar Hearth sends at UXV (536,870,912 V), out of its centre's top and bottom.");
        hearthEmberShare = clamp(
            c.get(k, "hearthEmberShare", hearthEmberShare, "Share of each EU paid in ember (the rest in starlight).")
                .getDouble(),
            0.05,
            0.95);
        hearthEfficiency = clamp(
            c.get(
                k,
                "hearthEfficiency",
                hearthEfficiency,
                "1 = each energy at the Ember Dynamo's and the Starlight Generator's own rate; never above 1, so the hearth is never cheaper than those two routes.")
                .getDouble(),
            0.1,
            1.0);
        hearthUpkeepEmber = Math.max(
            0,
            c.get(k, "hearthUpkeepEmber", hearthUpkeepEmber, "Ember its containment burns each tick it sends power.")
                .getDouble());
        hearthUpkeepStarlight = Math.max(
            0,
            c.get(
                k,
                "hearthUpkeepStarlight",
                hearthUpkeepStarlight,
                "Starlight its containment burns each tick it sends power.")
                .getDouble());
        hearthEmberCapacity = c
            .get(k, "hearthEmberCapacity", hearthEmberCapacity, "Ember the Stellar Hearth holds (at least one amp's).")
            .getDouble();
        hearthStarlightCapacity = c
            .get(
                k,
                "hearthStarlightCapacity",
                hearthStarlightCapacity,
                "Starlight the Stellar Hearth holds (at least one amp's).")
            .getDouble();
        ascendantSockets = c.getInt(
            "ascendantSockets",
            k,
            ascendantSockets,
            3,
            8,
            "Sockets a new Confluence Ascendant piece has open, at socket tier XIV (one for each family).");
        ascendantSetPower = c
            .get(
                k,
                "ascendantSetPower",
                ascendantSetPower,
                "Most power a hybrid set woken by the four pieces runs with.")
            .getDouble();
        ascendantShare = c
            .get(
                k,
                "ascendantShare",
                ascendantShare,
                "Share of the pieces' mean socket power a woken set runs with (at most ascendantSetPower).")
            .getDouble();
        ascendantAttackCap = c
            .get(
                k,
                "ascendantAttackCap",
                ascendantAttackCap,
                "Most the woken sets together raise a blow dealt (1 = double).")
            .getDouble();
        ascendantDefendCap = clamp(
            c.get(
                k,
                "ascendantDefendCap",
                ascendantDefendCap,
                "Most the woken sets together take off a blow taken (0.5 = half).")
                .getDouble(),
            0,
            0.9);
        ascendantSpeedCap = c
            .get(
                k,
                "ascendantSpeedCap",
                ascendantSpeedCap,
                "Most the woken sets together raise mining speed (1 = double).")
            .getDouble();
        novaCap = c.get(k, "novaCap", novaCap, "Rune of Nova: most share of the blow its burst deals around.")
            .getDouble();
        novaRadius = c.get(k, "novaRadius", novaRadius, "Rune of Nova: blocks around the target its burst reaches.")
            .getDouble();
        novaCharge = c.getInt("novaCharge", k, novaCharge, 1, 2400, "Rune of Nova: ticks it charges between bursts.");
        novaTargets = c.getInt("novaTargets", k, novaTargets, 0, 32, "Rune of Nova: most monsters a burst hits.");
        hearthHealCap = c
            .get(k, "hearthHealCap", hearthHealCap, "Rune of Hearth: most health a second it gives back (2 = a heart).")
            .getDouble();
        hearthHpPerFood = Math.max(
            0.1,
            c.get(
                k,
                "hearthHpPerFood",
                hearthHpPerFood,
                "Rune of Hearth: health-worth of healing for each point of food it gives.")
                .getDouble());
        eternityCap = c
            .get(
                k,
                "eternityCap",
                eternityCap,
                "Rune of Eternity: most extra growth for the host's socketables (0.5 = +50%).")
            .getDouble();
        starmatterCap = c
            .get(k, "starmatterCap", starmatterCap, "Starmatter trait: most extra damage against the strongest foes.")
            .getDouble();
        confluentStep = c
            .get(
                k,
                "confluentStep",
                confluentStep,
                "Confluent trait: extra mining speed and damage for each other trait the tool carries.")
            .getDouble();
        confluentCap = c.get(k, "confluentCap", confluentCap, "Confluent trait: most extra mining speed and damage.")
            .getDouble();
        lastHammerTraitPower = c
            .get(
                k,
                "lastHammerTraitPower",
                lastHammerTraitPower,
                "Confluence core (the Last Hammer): the power each forged trait it carries runs with.")
            .getDouble();
        lastHammerSpeedCap = c
            .get(
                k,
                "lastHammerSpeedCap",
                lastHammerSpeedCap,
                "Confluence core: most its traits together raise mining speed (1 = double).")
            .getDouble();
        lastHammerDamageCap = c
            .get(
                k,
                "lastHammerDamageCap",
                lastHammerDamageCap,
                "Confluence core: most its traits together raise a blow (1 = double).")
            .getDouble();
        traitLevel = c.getInt(
            "traitLevel",
            k,
            traitLevel,
            1,
            15,
            "Trait level of Starmatter Eventide and Confluent Magmatter parts.");
        coreLevel = c.getInt("coreLevel", k, coreLevel, 1, 15, "Trait level of the confluence core.");
    }

    static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
