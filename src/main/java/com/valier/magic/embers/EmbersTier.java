package com.valier.magic.embers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One GT age's Embers content, in its own package ({@code com.valier.magic.embers.<age>.<Age>Tier}, e.g.
 * {@code embers.ev.EvTier}), loaded by name if present, so each age is built and merged on its own. Each age keeps its
 * own lang part ({@code src/main/lang/embers_<age>.lang}), its own config category ({@code embers.<age>}) and its own
 * self-test steps ({@code embers.<age>*}). Registers through the public helpers of {@link Content} and
 * {@code EmbersRecipes}.
 */
public interface EmbersTier {

    /** preInit, after {@link Content#register}: items, blocks, tile entities, socket types and sets, config. */
    default void register(net.minecraftforge.common.config.Configuration config) {}

    /** init: crafting-grid recipes. */
    default void init() {}

    /** postInit: GregTech machine recipes (ore names exist now), research entries. */
    default void postInit() {}

    /** preInit when self-tests are on: {@code SelfTests.register(...)} for this age's steps. */
    default void selfTests() {}

    /** Client, NEI loaded: this age's NEI handlers. */
    default void nei() {}

    /** Client, dev client: this age's screenshots ({@code DevClient.add}). */
    default void devShots() {}

    /** The ages after HV, in order (UXV is the last), with "forged" (forged tools, from EV on) after EV. */
    String[] AGES = { "ev", "forged", "confluence", "iv", "luv", "zpm", "uv", "uhv", "uev", "uiv", "umv", "uxv" };

    /** The ages present in this build, in order. */
    static List<EmbersTier> loaded() {
        return Holder.LOADED;
    }

    final class Holder {

        private Holder() {}

        static final List<EmbersTier> LOADED;

        static {
            List<EmbersTier> l = new ArrayList<>();
            for (String age : AGES) {
                String cls = "com.valier.magic.embers." + age
                    + "."
                    + Character.toUpperCase(age.charAt(0))
                    + age.substring(1)
                    + "Tier";
                try {
                    l.add(
                        (EmbersTier) Class.forName(cls)
                            .getConstructor()
                            .newInstance());
                } catch (ClassNotFoundException e) {
                    // not built yet
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException("Embers age " + age + " failed to load", e);
                }
            }
            LOADED = Collections.unmodifiableList(l);
        }
    }
}
