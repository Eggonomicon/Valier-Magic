package com.valier.magic.embers.uev;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolStats;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.embers.luv.ItemForgedAoe;
import com.valier.magic.embers.luv.LuvConfig;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.perf.Cost;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Forged tools at UEV, through the forged API and nothing else: Starforged Infinity as a part material (its stats are
 * GregTech's, from Valier Sorcery's Werkstoff; its trait is {@code embers.starforged}) and the Grandhammer of the
 * Confluence: a forged hammer (head kind {@link ToolParts#HEAD_HAMMER}, the LuV tool) whose Starforged Infinity head
 * is made with a second trait added to it, {@code embers.confluence_reach}. With it the hammer also breaks the outer
 * ring of the 5x5 around the block hit ({@link #breakRing}), capped, each block paid with ember from carried jars; the
 * hammer's own 3x3 is unchanged. No new part kind (the UEV core kind, 10, stays free).
 */
public final class UevForged {

    private UevForged() {}

    public static final String STARFORGED = "StarforgedInfinity", TRAIT_STARFORGED = "embers.starforged",
        TRAIT_REACH = "embers.confluence_reach";
    public static final UevEffects.Starforged STARFORGED_TRAIT = new UevEffects.Starforged();
    public static final UevEffects.Reach REACH = new UevEffects.Reach();
    static final Events EVENTS = new Events();
    /** Self-tests: outer-ring blocks broken. */
    public static int ringBroken;
    private static boolean busy;

    static void register() {
        ToolTraits.register(TRAIT_STARFORGED, STARFORGED_TRAIT);
        ToolTraits.register(TRAIT_REACH, REACH);
        ForgedMaterials.addTrait(STARFORGED, TRAIT_STARFORGED, UevConfig.starforgedLevel, 1.0);
        ForgedMaterials.addSample(STARFORGED);
        ToolParts.EXTRA_HEAD_SAMPLES.add(STARFORGED);
        MinecraftForge.EVENT_BUS.register(EVENTS);
    }

    /**
     * What the Grandhammer's head is made of: Starforged Infinity; while that Werkstoff isn't in the pack, GregTech's
     * infinity, then cosmic neutronium, then neutronium (null if none has tool stats).
     */
    public static String grandMaterial() {
        for (String m : new String[] { STARFORGED, "Infinity", "CosmicNeutronium", "Neutronium" })
            if (ForgedMaterials.known(m)) return m;
        return null;
    }

    /** The Grandhammer's head: a hammer head of {@code material} with the reach trait added (null without one). */
    public static ItemStack grandHead(String material) {
        if (material == null) return null;
        ItemStack head = ToolParts.make(ToolParts.HEAD_HAMMER, material);
        return ToolTraits.add(head, TRAIT_REACH, UevConfig.reachLevel) ? head : null;
    }

    /** A Grandhammer of the Confluence: the reach head on a binding and handle of the same material. */
    public static ItemStack grandhammer(String material) {
        ItemStack head = grandHead(material);
        if (head == null) return null;
        return ForgedTools
            .assemble(head, ToolParts.make(ToolParts.BINDING, material), ToolParts.make(ToolParts.HANDLE, material));
    }

    /** Is this a forged hammer with the reach trait (a Grandhammer)? */
    public static boolean isGrandhammer(ItemStack s) {
        if (ForgedTools.kind(s) != 4) return false;
        ToolStats st = ForgedTools.stats(s);
        return st != null && st.traits.containsKey(TRAIT_REACH);
    }

    /** Outer-ring blocks this Grandhammer may break a swing (0 if it isn't one). */
    public static int ringOf(ItemStack s) {
        if (!isGrandhammer(s)) return 0;
        Double p = ForgedTools.stats(s).traits.get(TRAIT_REACH);
        return p == null ? 0 : UevEffects.Reach.ring(p);
    }

    /**
     * Breaks the outer ring of the 5x5 around (x, y, z) in the plane of {@code side}, as the player, with the same
     * rules as the hammer's own 3x3 (only blocks the tool works on, of no higher harvest level, no harder than the
     * block hit by {@code aoeHardness}; never bedrock; claims and protection through the break event), each block paid
     * with {@code grandhammerEmber} ember from carried jars. The hammer's own 3x3 is left to the hammer. Returns how
     * many it broke. The player must be holding {@code stack}.
     */
    public static int breakRing(ItemStack stack, EntityPlayerMP p, int x, int y, int z, int side) {
        if (busy || p.playerNetServerHandler == null || ForgedTools.isBroken(stack) || !isGrandhammer(stack)) return 0;
        ItemForgedAoe hammer = (ItemForgedAoe) stack.getItem();
        World w = p.worldObj;
        Block centre = w.getBlock(x, y, z);
        int cm = w.getBlockMetadata(x, y, z);
        if (centre.isAir(w, x, y, z) || !hammer.effectiveOn(centre, cm)) return 0;
        float hard = centre.getBlockHardness(w, x, y, z);
        if (hard < 0) return 0;
        ToolStats st = ForgedTools.stats(stack);
        int left = ringOf(stack), done = 0;
        long t0 = Cost.start();
        boolean sneaking = p.isSneaking();
        busy = true;
        p.setSneaking(true); // so the hammer's own 3x3 doesn't fire again around each ring block
        try {
            for (int a = -2; a <= 2 && left > 0; a++) for (int b = -2; b <= 2 && left > 0; b++) {
                if (Math.abs(a) < 2 && Math.abs(b) < 2) continue; // the 3x3 is the hammer's
                int bx = x, by = y, bz = z;
                if (side <= 1) {
                    bx += a;
                    bz += b;
                } else if (side <= 3) {
                    bx += a;
                    by += b;
                } else {
                    bz += a;
                    by += b;
                }
                if (by < 0 || by > 255 || !w.blockExists(bx, by, bz)) continue;
                Block blk = w.getBlock(bx, by, bz);
                int m = w.getBlockMetadata(bx, by, bz);
                if (blk.isAir(w, bx, by, bz)) continue;
                float h = blk.getBlockHardness(w, bx, by, bz);
                if (h < 0 || h > hard * LuvConfig.aoeHardness + 1) continue;
                if (!hammer.effectiveOn(blk, m) || blk.getHarvestLevel(m) > st.harvestLevel) continue;
                if (ForgedTools.isBroken(stack) || p.getCurrentEquippedItem() != stack) break;
                if (!EmberItems.take(p, UevConfig.grandhammerEmber, true)) break;
                if (p.theItemInWorldManager.tryHarvestBlock(bx, by, bz)) {
                    EmberItems.take(p, UevConfig.grandhammerEmber, false);
                    done++;
                    left--;
                }
            }
        } finally {
            p.setSneaking(sneaking);
            busy = false;
            Cost.add("Sockets", t0);
        }
        ringBroken += done;
        return done;
    }

    /** The Grandhammer's swing and name. */
    public static final class Events {

        /** The world tick of each player's last swing, so the hammer's own 3x3 (same tick) never rings again. */
        private final Map<EntityPlayer, Long> swung = new WeakHashMap<>();

        /** After claims and protection had their say (they cancel before this runs). */
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void breakBlock(BlockEvent.BreakEvent e) {
            if (busy || e.world.isRemote || !(e.getPlayer() instanceof EntityPlayerMP p) || p.isSneaking()) return;
            ItemStack held = p.getCurrentEquippedItem();
            if (!isGrandhammer(held)) return;
            long now = e.world.getTotalWorldTime();
            Long last = swung.get(p);
            if (last != null && last == now) return; // a block of the hammer's own 3x3
            swung.put(p, now);
            breakRing(held, p, e.x, e.y, e.z, ((ItemForgedAoe) held.getItem()).sideHit(p, e.x, e.y, e.z));
        }

        /** Player's computer only: the Grandhammer's own name. */
        @SubscribeEvent
        public void tooltip(ItemTooltipEvent e) {
            if (e.toolTip.isEmpty() || !isGrandhammer(e.itemStack)) return;
            e.toolTip.set(
                0,
                EnumChatFormatting.LIGHT_PURPLE + StatCollector.translateToLocalFormatted(
                    "valiermagic.embers.uev.grandhammer.name",
                    ForgedMaterials.displayName(ForgedTools.stats(e.itemStack).head)));
        }
    }
}
