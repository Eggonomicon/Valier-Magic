package com.valier.magic.embers.forged;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.world.BlockEvent;

import com.mojang.authlib.GameProfile;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.hv.HvContent;
import com.valier.magic.embers.hybrid.TileHybrid;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;
import com.valier.magic.worldgen.OreHelper;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;

/**
 * Self-test {@code embers.forged.reinforced}: unbreakable forged tools (the user's "like Tinkers' Reinforced").
 * <ul>
 * <li>The part API Valier Sorcery's Eternal step uses: bindings only, one level at a time, Eternal only from
 * Reinforced III, a GT ring made a reinforced binding.</li>
 * <li>Wear: 400 uses wear a plain tool 400, Reinforced I 300, II 200, III 100 (counted exactly, odd uses too).</li>
 * <li>An Eternal tool: no wear over three times its uses, 20 stone mined as the player, ten blows in combat, and
 * Starbore vein mining, which still leaves a protected ore (a cancelled break event, as a claim does); socket heat
 * still grows; name and tooltip say Unbreakable.</li>
 * <li>Part swaps: a new head keeps it unbreakable; a new binding makes it breakable and the old binding comes out
 * still Eternal.</li>
 * <li>The Rune Scribe reinforces a binding with a mesh for ember and starlight (WAILA names the job); a mesh that
 * skips a level is refused.</li>
 * </ul>
 * Chunk 880, 900.
 */
final class ForgedReinforceTests {

    private ForgedReinforceTests() {}

    static void register() {
        SelfTests.register("embers.forged.reinforced", Reinforced::new);
    }

    /** A claim stand-in: cancels the break of one block, as ServerUtilities does in claimed land. */
    public static final class Protect {

        int x, y, z;
        int cancelled;

        @SubscribeEvent
        public void onBreak(BlockEvent.BreakEvent e) {
            if (e.x == x && e.y == y && e.z == z) {
                e.setCanceled(true);
                cancelled++;
            }
        }
    }

    static final class Reinforced extends SelfTestStep {

        static final int CX = 880, CZ = 900;
        WorldServer w;
        int x0, z0;
        final List<int[]> placed = new ArrayList<>();
        FakePlayer p;
        TileRuneScribe scribe;
        Protect protect;
        ItemStack plainBinding;

        @Override
        public int timeoutTicks() {
            return 200;
        }

        @Override
        public void begin() throws Exception {
            w = TestArea.overworld();
            TestArea.keepLoaded(w, CX - 1, CZ - 1, CX + 1, CZ + 1);
            x0 = (CX << 4) + 8;
            z0 = (CZ << 4) + 8;
            TestArea.clear(w, x0 - 8, 4, z0 - 8, x0 + 7, 30, z0 + 7);
            TestArea.fill(w, x0 - 8, 3, z0 - 8, x0 + 7, 3, z0 + 7, Blocks.stone, 0);
            p = FakePlayerFactory
                .get(w, new GameProfile(UUID.nameUUIDFromBytes("EmbersReinforced".getBytes()), "[EmbersReinforced]"));
            // block breaking as a player sends packets: a connection that goes nowhere
            if (p.playerNetServerHandler == null) new net.minecraft.network.NetHandlerPlayServer(
                MinecraftServer.getServer(),
                new net.minecraft.network.NetworkManager(false),
                p);
            p.setPosition(x0 + 0.5, 4, z0 + 0.5);
            for (int i = 0; i < p.inventory.mainInventory.length; i++) p.inventory.mainInventory[i] = null;
            p.inventory.currentItem = 0;

            // ---- the part API
            ItemStack b0 = ToolParts.make(ToolParts.BINDING, "Steel");
            plainBinding = b0;
            ItemStack b1 = ToolParts.withReinforcement(b0, 1);
            check(
                b1 != null && ToolParts.reinforcement(b1) == 1 && ToolParts.reinforcement(b0) == 0,
                "withReinforcement gives a Reinforced I copy and leaves the binding as it was");
            check(
                ToolParts.withReinforcement(b0, 2) == null
                    && ToolParts.withReinforcement(b0, ToolParts.ETERNAL) == null,
                "one level at a time: no Reinforced II or Eternal straight from a plain binding");
            check(
                ToolParts.withReinforcement(ToolParts.make(ToolParts.HEAD_PICKAXE, "Steel"), 1) == null
                    && ToolParts.withReinforcement(ToolParts.make(ToolParts.HANDLE, "Steel"), 1) == null,
                "only bindings take reinforcement");
            ItemStack b2 = ToolParts.withReinforcement(b1, 2), b3 = ToolParts.withReinforcement(b2, 3);
            ItemStack eternal = ToolParts.withReinforcement(b3, ToolParts.ETERNAL);
            check(
                eternal != null && ToolParts.reinforcement(eternal) == ToolParts.ETERNAL
                    && ToolParts.withReinforcement(eternal, ToolParts.ETERNAL + 1) == null,
                "Reinforced III becomes Eternal, and nothing goes past it");
            ItemStack ring = GTOreDictUnificator.get(OrePrefixes.ring, Materials.Steel, 1);
            if (ring != null) {
                ItemStack r1 = ToolParts.withReinforcement(ring, 1);
                check(
                    r1 != null && ToolParts.isPartItem(r1) && ToolParts.reinforcement(r1) == 1,
                    "a GT steel ring comes out a Reinforced I steel binding");
            } else log("NOTE no GT steel ring: the ring case is not tested");
            check(
                b2.getDisplayName()
                    .startsWith("Reinforced II")
                    && eternal.getDisplayName()
                        .startsWith("Eternal"),
                "names: \"" + b2.getDisplayName() + "\", \"" + eternal.getDisplayName() + "\"");

            // ---- wear by level, counted exactly
            ItemStack[] bindings = { b0, b1, b2, b3 };
            int n = 400;
            StringBuilder got = new StringBuilder();
            boolean exact = true;
            for (int r = 0; r <= 3; r++) {
                ItemStack tool = ForgedTools.assemble(head("Steel"), bindings[r], handle());
                if (tool == null || ForgedTools.maxUses(tool) <= n) {
                    exact = false;
                    got.append("no tool ");
                    continue;
                }
                for (int i = 0; i < n; i++) ForgedTools.use(tool, 1, null);
                int d = ForgedTools.damage(tool);
                exact &= d == n - n * r / 4;
                got.append(d)
                    .append(r < 3 ? ", " : "");
            }
            check(exact, "400 uses wear a plain tool 400, Reinforced I 300, II 200, III 100 (" + got + ")");
            ItemStack odd = ForgedTools.assemble(head("Steel"), b1, handle());
            for (int i = 0; i < 3; i++) ForgedTools.use(odd, 2, null); // 6 uses x 0.75 = 4.5
            ForgedTools.use(odd, 2, null); // + 1.5 = 6
            check(
                ForgedTools.damage(odd) == 6,
                "the part of a use a Reinforced tool owes carries over (4 blows of 2 at Reinforced I: "
                    + ForgedTools.damage(odd)
                    + " of 8)");

            // ---- an Eternal tool
            ItemStack pick = ForgedTools.assemble(head("Steel"), eternal, handle());
            check(
                pick != null && ForgedTools.isUnbreakable(pick) && ForgedTools.reinforcement(pick) == ToolParts.ETERNAL,
                "a tool with an Eternal binding is unbreakable");
            int max = ForgedTools.maxUses(pick);
            for (int i = 0; i < max * 3; i++) ForgedTools.use(pick, 2, p);
            check(
                ForgedTools.damage(pick) == 0 && !ForgedTools.isBroken(pick),
                "it takes no wear over " + max * 6 + " uses (three times its " + max + ")");
            check(
                pick.getDisplayName()
                    .startsWith("Unbreakable"),
                "its name: \"" + pick.getDisplayName() + "\"");
            List<String> tip = new ArrayList<>();
            ((ItemForgedTool) pick.getItem()).addInformation(pick, p, tip, false);
            boolean says = false;
            for (String s : tip) says |= s.contains("Unbreakable");
            check(says, "and its tooltip says Unbreakable");

            // mining as the player: real breaks, socket heat still grows
            p.inventory.mainInventory[0] = pick;
            int heatBefore = SocketHosts.heat(pick), mined = 0;
            for (int i = 0; i < 20; i++) {
                int x = x0 - 6 + (i % 10), z = z0 - 6 + i / 10;
                put(x, 4, z, Blocks.stone);
                if (p.theItemInWorldManager.tryHarvestBlock(x, 4, z) && w.isAirBlock(x, 4, z)) mined++;
            }
            ItemStack held = p.inventory.mainInventory[0];
            check(
                mined == 20 && held != null && ForgedTools.damage(held) == 0 && !ForgedTools.isBroken(held),
                "it mined " + mined + " stone as the player without wear");
            check(
                held != null && (SocketHosts.heat(held) > heatBefore || SocketHosts.level(held) > 0),
                "socket heat still grows with use (" + heatBefore
                    + " -> "
                    + (held == null ? -1 : SocketHosts.heat(held))
                    + ")");

            // combat
            EntityZombie zombie = new EntityZombie(w);
            zombie.setPosition(x0 + 2.5, 4, z0 + 0.5);
            zombie.func_110163_bv(); // never despawns
            w.spawnEntityInWorld(zombie);
            for (int i = 0; i < 10; i++) {
                zombie.setHealth(zombie.getMaxHealth());
                zombie.hurtResistantTime = 0;
                p.attackTargetEntityWithCurrentItem(zombie);
            }
            held = p.inventory.mainInventory[0];
            check(
                held != null && ForgedTools.damage(held) == 0,
                "ten blows in combat, no wear (" + (held == null ? "lost" : ForgedTools.damage(held)) + ")");
            zombie.setDead();

            // Starbore vein mining with it, next to a protected ore
            veinMining(held);

            // ---- part swaps: the reinforcement lives on the binding
            ItemStack tool = ForgedTools.assemble(head("Steel"), eternal.copy(), handle());
            ItemStack oldHead = ForgedTools.swap(tool, head("Iron"));
            check(
                oldHead != null && ForgedTools.isUnbreakable(tool),
                "a new head keeps the tool unbreakable (the Eternal binding stays)");
            ItemStack oldBinding = ForgedTools.swap(tool, plainBinding.copy());
            ForgedTools.use(tool, 1, null);
            check(
                !ForgedTools.isUnbreakable(tool) && ForgedTools.damage(tool) > 0
                    && ToolParts.reinforcement(oldBinding) == ToolParts.ETERNAL,
                "a new binding makes it breakable again, and the old binding comes out still Eternal");

            // ---- the Rune Scribe reinforces a binding with a mesh
            put(x0 + 4, 4, z0 - 4, Content.runeScribe);
            scribe = tile(x0 + 4, 4, z0 - 4, TileRuneScribe.class);
            ItemStack mesh1 = new ItemStack(ForgedTier.reinforcingMesh, 1, 1),
                mesh2 = new ItemStack(ForgedTier.reinforcingMesh, 1, 2);
            check(
                scribe != null && scribe.isItemValidForSlot(TileRuneScribe.PLATE, b0)
                    && scribe.isItemValidForSlot(TileRuneScribe.STENCIL, mesh1),
                "the Rune Scribe takes a binding and a Reinforcing Mesh");
            if (scribe == null) {
                done();
                return;
            }
            scribe.setInventorySlotContents(TileRuneScribe.PLATE, b0.copy());
            scribe.setInventorySlotContents(TileRuneScribe.STENCIL, mesh2);
            check(scribe.job() == null, "a Reinforcing Mesh II does nothing for a plain binding (one level at a time)");
            scribe.setInventorySlotContents(TileRuneScribe.STENCIL, mesh1);
            TileHybrid.Job j = scribe.job();
            NBTTagCompound wt = new NBTTagCompound();
            scribe.wailaData(wt);
            List<String> lines = new ArrayList<>();
            scribe.wailaLines(wt, lines, false);
            boolean waila = false;
            for (String s : lines) waila |= s.toLowerCase()
                .contains("reinforce");
            check(
                j != null && "reinforce".equals(j.kind) && j.tier == 1 && waila,
                "with a Mesh I it offers Reinforced I, for " + (j == null ? "?" : Math.round(j.ember))
                    + " ember and "
                    + (j == null ? "?" : Math.round(j.starlight))
                    + " starlight (WAILA: "
                    + String.join(" / ", lines)
                    + ")");
            scribe.addEmber(100000, false);
            scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(10000, false);
            scribe.wake();
        }

        void veinMining(ItemStack tool) {
            for (int dx = -1; dx <= 3; dx++) for (int dy = 0; dy <= 2; dy++)
                for (int dz = -1; dz <= 1; dz++) put(x0 - 3 + dx, 20 + dy, z0 + dz, Blocks.stone);
            boolean ores = OreHelper.placeOre(w, x0 - 3, 21, z0, Materials.Copper, false, false)
                && OreHelper.placeOre(w, x0 - 2, 21, z0, Materials.Copper, false, false)
                && OreHelper.placeOre(w, x0 - 1, 21, z0, Materials.Copper, false, false);
            ItemStack ore = GTOreDictUnificator.get(OrePrefixes.ore, Materials.Copper, 1);
            if (!ores || ore == null || tool == null) {
                log("NOTE no GregTech copper ores: Starbore with an Eternal tool is not tested");
                return;
            }
            protect = new Protect();
            protect.x = x0 - 1;
            protect.y = 21;
            protect.z = z0;
            MinecraftForge.EVENT_BUS.register(protect);
            try {
                p.setPosition(x0 - 2.5, 23, z0 + 0.5);
                p.inventory.mainInventory[0] = tool;
                w.setBlockToAir(x0 - 3, 21, z0); // the ore the player broke
                ArrayList<ItemStack> drops = new ArrayList<>();
                drops.add(ore.copy());
                int veined = HvContent.STARBORE.veined;
                HvContent.STARBORE.harvest(
                    p,
                    tool,
                    new BlockEvent.HarvestDropsEvent(x0 - 3, 21, z0, w, Blocks.stone, 0, 0, 1f, drops, p, false),
                    1);
                ItemStack held = p.inventory.mainInventory[0];
                check(
                    HvContent.STARBORE.veined == veined + 1 && w.isAirBlock(x0 - 2, 21, z0)
                        && !w.isAirBlock(x0 - 1, 21, z0)
                        && protect.cancelled > 0,
                    "Starbore with an Eternal tool veins the copper ore next to it and leaves the protected one ("
                        + (HvContent.STARBORE.veined - veined)
                        + " veined)");
                check(
                    held != null && ForgedTools.damage(held) == 0 && !ForgedTools.isBroken(held),
                    "and the tool takes no wear from vein mining");
            } finally {
                MinecraftForge.EVENT_BUS.unregister(protect);
                protect = null;
                p.setPosition(x0 + 0.5, 4, z0 + 0.5);
            }
        }

        @Override
        public void tick(int t) throws Exception {
            if (t < 30) return;
            ItemStack out = scribe.getStackInSlot(TileRuneScribe.OUT);
            check(
                out != null && ToolParts.kind(out) == ToolParts.BINDING
                    && ToolParts.reinforcement(out) == 1
                    && scribe.getStackInSlot(TileRuneScribe.STENCIL) == null
                    && scribe.getStackInSlot(TileRuneScribe.PLATE) == null,
                "the Rune Scribe wove the mesh in: a Reinforced I binding came out (" + ForgedJobs.reinforced
                    + " reinforced)");
            done();
        }

        @Override
        public void cleanup() {
            if (protect != null) MinecraftForge.EVENT_BUS.unregister(protect);
            if (w == null) return;
            for (int[] c : placed) {
                TileEntity te = w.getTileEntity(c[0], c[1], c[2]);
                if (te instanceof net.minecraft.inventory.IInventory inv)
                    for (int i = 0; i < inv.getSizeInventory(); i++) inv.setInventorySlotContents(i, null);
            }
            TestArea.fill(w, x0 - 8, 4, z0 - 8, x0 + 7, 30, z0 + 7, Blocks.air, 0);
            TestArea.killEntities(w, x0 - 8, 0, z0 - 8, x0 + 7, 60, z0 + 7);
            if (p != null)
                for (int i = 0; i < p.inventory.mainInventory.length; i++) p.inventory.mainInventory[i] = null;
        }

        static ItemStack head(String m) {
            return ToolParts.make(ToolParts.HEAD_PICKAXE, m);
        }

        static ItemStack handle() {
            return ToolParts.make(ToolParts.HANDLE, "Steel");
        }

        void put(int x, int y, int z, Block b) {
            w.setBlock(x, y, z, b, 0, 3);
            placed.add(new int[] { x, y, z });
        }

        @SuppressWarnings("unchecked")
        <T extends TileEntity> T tile(int x, int y, int z, Class<T> c) {
            TileEntity te = w.getTileEntity(x, y, z);
            return c.isInstance(te) ? (T) te : null;
        }
    }
}
