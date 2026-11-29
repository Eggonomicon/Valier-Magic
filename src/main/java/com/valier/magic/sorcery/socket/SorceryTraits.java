package com.valier.magic.sorcery.socket;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.socket.SocketEffect;
import com.valier.magic.sorcery.sky.Constellation;

/**
 * The Starlight art's forged-tool traits, on the Ember art's {@link ToolTraits} API (one interconnected magic: Ember
 * forges the parts, Starlight infuses them).
 * <ul>
 * <li><b>Starlit</b> ({@value #STARLIT}): replaces the Ember art's fallback. Faster mining and harder blows under the
 * night sky, measured by Sorcery's own sky: the moon's phase, the weather and the dimension, a Firmament Ward's sky
 * (full, even underground) and a Throne of Stars (doubled). Starmetal and Duskmetal parts are starlit by their metal;
 * any part soaks it up in a Crystal Growth Pool, a level for each 250 mB of liquid starlight, up to
 * {@value #POOL_MAX}.</li>
 * <li><b>Attuned</b> ({@code sorcery.gem.<constellation>}): a part laid on the Attunement Altar takes the chosen
 * constellation as a trait, the same effect as that constellation's gem. Level {@value #ALTAR_LEVEL} on the altar (as
 * strong as an HV gem), {@value #NEXUS_LEVEL} on the Astral Nexus. The trait id is the gem's socket type, so
 * {@link ToolTraits#effect} uses the gem's effect and name.</li>
 * </ul>
 * A head holds one added trait and a binding two ({@link ToolTraits#maxTraits}); a part with no room is refused.
 */
public final class SorceryTraits {

    private SorceryTraits() {}

    public static final String STARLIT = "sorcery.starlit";
    /** Attuned trait levels: the Attunement Altar's and the Astral Nexus's. */
    public static final int ALTAR_LEVEL = 4, NEXUS_LEVEL = 5;
    /** The highest starlit level a Crystal Growth Pool soaks into a part. */
    public static final int POOL_MAX = 6;

    /** preInit: Sorcery's starlit replaces the Ember art's fallback (either load order). */
    public static void register() {
        ToolTraits.register(STARLIT, new Starlit());
    }

    /** A forged-tool part (ours, or a GT rod or ring)? */
    public static boolean isPart(ItemStack s) {
        return ToolParts.kind(s) >= 0;
    }

    /** The attuned trait's id for a constellation: its gem's socket type. */
    public static String attunedId(Constellation c) {
        return ItemConstellationGem.socketId(c);
    }

    /** The part attuned to {@code c} at {@code level}, as a new one-item part; null if it has no room or has it. */
    public static ItemStack attune(ItemStack part, Constellation c, int level) {
        return c == null ? null : ToolTraits.with(part, attunedId(c), level);
    }

    /** The part's own (soaked) starlit level, 0 if none (its metal's starlit isn't counted). */
    public static int starlit(ItemStack part) {
        return part == null ? 0 : ToolTraits.level(part, STARLIT);
    }

    /** Whether a pool can soak one more starlit level into the part. */
    public static boolean canSoak(ItemStack part) {
        if (!isPart(part)) return false;
        int level = starlit(part);
        return level < POOL_MAX && ToolTraits.with(part, STARLIT, level + 1) != null;
    }

    /** The part one starlit level higher (a new one-item part); null if it can't take more. */
    public static ItemStack soak(ItemStack part) {
        return canSoak(part) ? ToolTraits.with(part, STARLIT, starlit(part) + 1) : null;
    }

    /** Starlit on a forged tool: the Starlit Crystal's effect, with the tool trait's tooltip. */
    static final class Starlit implements SocketEffect {

        @Override
        public float breakSpeed(EntityPlayer player, ItemStack host, Block block, int meta, float speed, double power) {
            double s = StarlitCrystalEffect.strength(player);
            return s <= 0 ? speed : (float) (speed * (1 + StarlitCrystalEffect.MINING * power * s));
        }

        @Override
        public float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
            double s = StarlitCrystalEffect.strength(player);
            return s <= 0 ? damage : (float) (damage * (1 + StarlitCrystalEffect.DAMAGE * power * s));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.tool_trait.sorcery.starlit.tip",
                    Math.round(StarlitCrystalEffect.MINING * power * 100),
                    Math.round(StarlitCrystalEffect.DAMAGE * power * 100)));
        }
    }
}
