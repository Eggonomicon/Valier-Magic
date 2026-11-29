package com.valier.magic.embers.uhv;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.confluence.ConfluenceTier;
import com.valier.magic.embers.confluence.TileAstralForge;
import com.valier.magic.embers.confluence.TileCelestialSocketingAltar;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ItemToolPart;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.embers.hybrid.TileDawnstoneAnvil;
import com.valier.magic.embers.hybrid.TileHybrid;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightStorage;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Forged tools at UHV, through the forged API: Cosmic Sunsteel as a part material (its stats are GregTech's, from the
 * Werkstoff; its trait is {@code embers.cosmic}) and the fifth part, the starlight core ({@link ToolParts#addCore},
 * kind {@link #CORE_STARLIGHT}). A core holds a starlight charge ({@code Starlight} in the part's NBT, kept in the
 * tool's part entry once fitted, up to {@code starlightCoreCapacity}); it is fitted into a finished tool at the
 * Dawnstone Anvil like any part swap, and refilled by right-clicking an Astral Forge or a Celestial Socketing Altar
 * with the core or the tool, which gives it the machine's starlight.
 */
public final class UhvForged {

    private UhvForged() {}

    /** The starlight core's part kind (6 is left for ZPM's ember core). */
    public static final int CORE_STARLIGHT = 7;
    public static final String CHARGE = "Starlight", TRAIT_CORE = "embers.starlight_core",
        TRAIT_COSMIC = "embers.cosmic", COSMIC = "CosmicSunsteel";
    public static final UhvEffects.StarlightCore CORE = new UhvEffects.StarlightCore();
    public static final UhvEffects.Cosmic COSMIC_TRAIT = new UhvEffects.Cosmic();
    static final Events EVENTS = new Events();
    /** Self-tests: starlight given to cores. */
    public static double refilled;

    static void register() {
        ToolParts.addCore(CORE_STARLIGHT, "core_starlight", TRAIT_CORE, UhvConfig.coreLevel);
        ToolTraits.register(TRAIT_CORE, CORE);
        ToolTraits.register(TRAIT_COSMIC, COSMIC_TRAIT);
        ForgedMaterials.addTrait(COSMIC, TRAIT_COSMIC, 10, 1.0);
        ItemToolPart.CORE_SAMPLES.add(() -> {
            String m = coreMaterial();
            return m == null ? null : core(m, 0);
        });
        MinecraftForge.EVENT_BUS.register(EVENTS);
        // first, so the forged swap (which can only exchange a part the tool already has) never sees a new core
        TileDawnstoneAnvil.EXTENSIONS.add(0, new CoreFitting());
    }

    /**
     * Fits a core into a forged tool that has none of its kind, at the Dawnstone Anvil: the tool on the anvil, the
     * core in the material slot, one strike. Swapping a core for another is the forged anvil's own swap.
     */
    static final class CoreFitting implements TileDawnstoneAnvil.Extension {

        /** Self-tests: cores fitted. */
        static int fitted;

        static boolean fits(TileDawnstoneAnvil anvil) {
            ItemStack tool = anvil.getStackInSlot(TileDawnstoneAnvil.HOST),
                core = anvil.getStackInSlot(TileDawnstoneAnvil.MATERIAL);
            int k = ToolParts.kind(core);
            return ForgedTools.isTool(tool) && ToolParts.isCore(k)
                && ForgedTools.part(tool, k) == null
                && ForgedTools.canSwap(tool, core);
        }

        @Override
        public boolean accepts(TileDawnstoneAnvil anvil, int slot, ItemStack s) {
            return slot == TileDawnstoneAnvil.MATERIAL && ToolParts.isCore(ToolParts.kind(s))
                && ForgedTools.isTool(anvil.getStackInSlot(TileDawnstoneAnvil.HOST));
        }

        @Override
        public boolean strike(TileDawnstoneAnvil anvil, EntityPlayer striker) {
            if (!fits(anvil)) return false;
            ItemStack tool = anvil.getStackInSlot(TileDawnstoneAnvil.HOST);
            ForgedTools.swap(tool, anvil.getStackInSlot(TileDawnstoneAnvil.MATERIAL)); // adds it: nothing comes back
            if (ForgedTools.part(tool, ToolParts.kind(anvil.getStackInSlot(TileDawnstoneAnvil.MATERIAL))) == null)
                return false;
            anvil.decrStackSize(TileDawnstoneAnvil.MATERIAL, 1);
            anvil.setInventorySlotContents(TileDawnstoneAnvil.HOST, tool); // syncs the changed tool
            fitted++;
            return true;
        }

        @Override
        public String hint(TileDawnstoneAnvil anvil) {
            return fits(anvil) ? "swap" : null;
        }
    }

    /**
     * What a starlight core is made of: Cosmic Sunsteel; while that Werkstoff isn't in the pack, GregTech's cosmic
     * neutronium, else neutronium (null if none has tool stats).
     */
    public static String coreMaterial() {
        for (String m : new String[] { COSMIC, "CosmicNeutronium", "Neutronium" })
            if (ForgedMaterials.known(m)) return m;
        return null;
    }

    /** A starlight core of {@code material} holding {@code charge} starlight. */
    public static ItemStack core(String material, double charge) {
        ItemStack s = ToolParts.make(CORE_STARLIGHT, material);
        s.getTagCompound()
            .setDouble(CHARGE, Math.max(0, Math.min(UhvConfig.coreCapacity, charge)));
        return s;
    }

    /** The tag that holds the charge: a core part's own, or a forged tool's core entry; null if there is none. */
    static NBTTagCompound coreTag(ItemStack s) {
        if (s == null || s.getItem() == null) return null;
        if (ToolParts.isPartItem(s)) return ToolParts.kind(s) == CORE_STARLIGHT ? s.getTagCompound() : null;
        NBTTagList parts = ForgedTools.parts(s);
        if (parts == null) return null;
        for (int i = 0; i < parts.tagCount(); i++) {
            NBTTagCompound e = parts.getCompoundTagAt(i);
            if (e.getInteger(ToolParts.KIND) == CORE_STARLIGHT) return e; // the list's own entry: changed in place
        }
        return null;
    }

    public static boolean hasCore(ItemStack s) {
        return coreTag(s) != null;
    }

    /** Starlight in the core of a core part or a forged tool (0 without one). */
    public static double charge(ItemStack s) {
        NBTTagCompound t = coreTag(s);
        return t == null ? 0 : t.getDouble(CHARGE);
    }

    /** Takes {@code amount} from the core if it has that much (else nothing); returns what was taken. */
    public static double drain(ItemStack s, double amount) {
        NBTTagCompound t = coreTag(s);
        if (t == null || amount <= 0) return 0;
        double c = t.getDouble(CHARGE);
        if (c + 1e-9 < amount) return 0;
        t.setDouble(CHARGE, Math.max(0, c - amount));
        return amount;
    }

    /** Puts up to {@code amount} into the core (to its capacity); returns what went in. */
    public static double fill(ItemStack s, double amount) {
        NBTTagCompound t = coreTag(s);
        if (t == null || amount <= 0) return 0;
        double c = t.getDouble(CHARGE), in = Math.max(0, Math.min(amount, UhvConfig.coreCapacity - c));
        t.setDouble(CHARGE, c + in);
        return in;
    }

    /** The Astral Forge (any block of it) or Celestial Socketing Altar at x, y, z, or null. */
    public static TileHybrid station(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        if (b == ConfluenceTier.astralEdge) {
            int[] e = BlockEmberBore.EDGES[w.getBlockMetadata(x, y, z) & 7];
            x -= e[0];
            z -= e[1];
        }
        TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof TileAstralForge || te instanceof TileCelestialSocketingAltar ? (TileHybrid) te : null;
    }

    /**
     * The player's held core (or tool with one) takes starlight from the station at x, y, z, up to its capacity;
     * returns the starlight moved (0: not a station, no core, full, or the station holds none).
     */
    public static double refill(EntityPlayer p, World w, int x, int y, int z) {
        ItemStack held = p.getCurrentEquippedItem();
        if (coreTag(held) == null) return 0;
        TileHybrid m = station(w, x, y, z);
        if (m == null) return 0;
        IStarlightStorage st = m.getStarlightStorage(ForgeDirection.UNKNOWN);
        if (!(st instanceof StarlightStorage ss)) return 0;
        double room = UhvConfig.coreCapacity - charge(held);
        double move = Math.min(room, ss.getStarlight());
        if (move <= 1e-9) return 0;
        ss.setStarlight(ss.getStarlight() - move);
        fill(held, move);
        m.syncSoon();
        if (p.inventoryContainer != null) p.inventoryContainer.detectAndSendChanges();
        refilled += move;
        return move;
    }

    /** Right-click: a refill instead of the station's own use when there is one. */
    public static final class Events {

        @SubscribeEvent
        public void interact(PlayerInteractEvent e) {
            if (e.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || e.world.isRemote) return;
            double moved = refill(e.entityPlayer, e.world, e.x, e.y, e.z);
            if (moved <= 0) return;
            e.setCanceled(true);
            e.world.playSoundEffect(e.x + 0.5, e.y + 1, e.z + 0.5, "random.orb", 0.6f, 1.8f);
            e.entityPlayer.addChatComponentMessage(
                new ChatComponentTranslation(
                    "valiermagic.embers.uhv.core.refilled",
                    Math.round(moved),
                    Math.round(charge(e.entityPlayer.getCurrentEquippedItem()))));
        }
    }
}
