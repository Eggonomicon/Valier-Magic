package com.valier.magic.embers.forged;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.world.BlockEvent;

import com.mojang.authlib.GameProfile;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.hv.HvContent;
import com.valier.magic.embers.hybrid.TileDawnstoneAnvil;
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
 * Self-test {@code embers.forged.reinforced}: unbreakable forged tools, as the user chose (like Tinkers': it lives on
 * the whole tool; Eternal is Valier Sorcery's UV step).
 * <ul>
 * <li>The API Sorcery's step uses: Reinforced I-III one level at a time on a forged tool (not on parts), Eternal only
 * from Reinforced III, and only once; becoming Eternal mends the tool.</li>
 * <li>Wear: 400 uses wear a plain tool 400, Reinforced I 300, II 200, III 100 (counted exactly, odd uses too).</li>
 * <li>An Eternal tool: no wear over three times its uses, 20 stone mined as the player, ten blows in combat, and
 * Starbore vein mining, which still leaves a protected ore (a cancelled break event, as a claim does); socket heat
 * still grows; name and tooltip say Unbreakable.</li>
 * <li>Part swaps: a new head, binding and handle each leave it Eternal and Reinforced III.</li>
 * <li>The Dawnstone Anvil weaves a mesh into a tool with one strike (WAILA says so); a mesh that skips a level is
 * refused.</li>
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
        Protect protect;

        @Override
        public int timeoutTicks() {
            return 100;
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

            // ---- the API, on the whole tool
            ItemStack t0 = tool();
            ItemStack t1 = ForgedTools.withReinforcement(t0, 1);
            check(
                t1 != null && ForgedTools.reinforcement(t1) == 1 && ForgedTools.reinforcement(t0) == 0,
                "withReinforcement gives a Reinforced I copy of the tool and leaves the tool as it was");
            check(
                ForgedTools.withReinforcement(t0, 2) == null && ForgedTools.withEternal(t0) == null
                    && ForgedTools.withEternal(t1) == null,
                "one level at a time: no Reinforced II straight from a plain tool, and Eternal only from Reinforced III");
            check(
                ForgedTools.withReinforcement(ToolParts.make(ToolParts.BINDING, "Steel"), 1) == null
                    && ForgedTools.withEternal(ToolParts.make(ToolParts.BINDING, "Steel")) == null,
                "parts take neither: it belongs to the whole tool");
            ItemStack t2 = ForgedTools.withReinforcement(t1, 2), t3 = ForgedTools.withReinforcement(t2, 3);
            check(
                t3 != null && ForgedTools.reinforcement(t3) == ForgedTools.MAX_REINFORCED
                    && ForgedTools.withReinforcement(t3, 4) == null,
                "Reinforced III is the last level woven in");
            ItemStack worn = t3.copy();
            ForgedTools.use(worn, ForgedTools.maxUses(worn) * 4, null); // broken, even at a quarter of the wear
            ItemStack eternal = ForgedTools.withEternal(worn);
            check(
                ForgedTools.isBroken(worn) && eternal != null
                    && ForgedTools.isUnbreakable(eternal)
                    && !ForgedTools.isBroken(eternal)
                    && ForgedTools.damage(eternal) == 0
                    && ForgedTools.withEternal(eternal) == null,
                "a Reinforced III tool becomes Eternal (once), mended as it does");
            check(
                t2.getDisplayName()
                    .equals(t0.getDisplayName())
                    && eternal.getDisplayName()
                        .startsWith("Unbreakable"),
                "names: \"" + t2.getDisplayName() + "\", \"" + eternal.getDisplayName() + "\"");
            List<String> tip = new ArrayList<>();
            ((ItemForgedTool) t2.getItem()).addInformation(t2, p, tip, false);
            boolean saysLevel = false;
            for (String s : tip) saysLevel |= s.contains("Reinforced II") && s.contains("50%");
            check(saysLevel, "a Reinforced II tool's tooltip says so (50% less wear)");

            // ---- wear by level, counted exactly
            ItemStack[] tools = { t0, t1, t2, t3 };
            int n = 400;
            StringBuilder got = new StringBuilder();
            boolean exact = true;
            for (int r = 0; r <= 3; r++) {
                ItemStack tool = tools[r].copy();
                if (ForgedTools.maxUses(tool) <= n) {
                    exact = false;
                    got.append("too few uses ");
                    continue;
                }
                for (int i = 0; i < n; i++) ForgedTools.use(tool, 1, null);
                int d = ForgedTools.damage(tool);
                exact &= d == n - n * r / 4;
                got.append(d)
                    .append(r < 3 ? ", " : "");
            }
            check(exact, "400 uses wear a plain tool 400, Reinforced I 300, II 200, III 100 (" + got + ")");
            ItemStack odd = t1.copy();
            for (int i = 0; i < 3; i++) ForgedTools.use(odd, 2, null); // 6 uses x 0.75 = 4.5
            ForgedTools.use(odd, 2, null); // + 1.5 = 6
            check(
                ForgedTools.damage(odd) == 6,
                "the part of a use a Reinforced tool owes carries over (4 blows of 2 at Reinforced I: "
                    + ForgedTools.damage(odd)
                    + " of 8)");

            // ---- an Eternal tool
            ItemStack pick = eternal.copy();
            int max = ForgedTools.maxUses(pick);
            for (int i = 0; i < max * 3; i++) ForgedTools.use(pick, 2, p);
            check(
                ForgedTools.damage(pick) == 0 && !ForgedTools.isBroken(pick),
                "an Eternal tool takes no wear over " + max * 6 + " uses (three times its " + max + ")");
            tip.clear();
            ((ItemForgedTool) pick.getItem()).addInformation(pick, p, tip, false);
            boolean says = false;
            for (String s : tip) says |= s.contains("Unbreakable");
            check(says, "and its tooltip says Unbreakable");

            // mining as the player: real breaks, socket heat still grows
            SocketHosts.enableHeat(pick); // as an Ancient Motive Core at the anvil does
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

            // ---- part swaps: it belongs to the tool
            ItemStack tool = eternal.copy();
            ItemStack oldHead = ForgedTools.swap(tool, ToolParts.make(ToolParts.HEAD_PICKAXE, "Iron"));
            ItemStack oldBinding = ForgedTools.swap(tool, ToolParts.make(ToolParts.BINDING, "Iron"));
            ItemStack oldHandle = ForgedTools.swap(tool, ToolParts.make(ToolParts.HANDLE, "Iron"));
            ForgedTools.use(tool, 50, null);
            check(
                oldHead != null && oldBinding != null
                    && oldHandle != null
                    && ForgedTools.isUnbreakable(tool)
                    && ForgedTools.reinforcement(tool) == ForgedTools.MAX_REINFORCED
                    && ForgedTools.damage(tool) == 0,
                "a new head, binding and handle all leave it Eternal and Reinforced III (no wear after)");

            // ---- the Dawnstone Anvil weaves a mesh in
            put(x0 + 4, 4, z0 - 4, Content.dawnstoneAnvil);
            TileDawnstoneAnvil anvil = tile(x0 + 4, 4, z0 - 4, TileDawnstoneAnvil.class);
            if (anvil == null) {
                check(false, "a Dawnstone Anvil was placed");
                done();
                return;
            }
            ItemStack mesh1 = new ItemStack(ForgedTier.reinforcingMesh, 1, 1),
                mesh2 = new ItemStack(ForgedTier.reinforcingMesh, 1, 2);
            anvil.setInventorySlotContents(TileDawnstoneAnvil.HOST, tool());
            check(
                anvil.isItemValidForSlot(TileDawnstoneAnvil.MATERIAL, mesh1),
                "the anvil takes a Reinforcing Mesh beside a forged tool");
            anvil.setInventorySlotContents(TileDawnstoneAnvil.MATERIAL, mesh2);
            String skip = EmbersWaila.data(anvil)
                .getString("Hint");
            boolean struck = anvil.strike();
            check(
                !struck && "reinforce_level".equals(skip)
                    && ForgedTools.reinforcement(anvil.getStackInSlot(TileDawnstoneAnvil.HOST)) == 0,
                "a Mesh II does nothing for a plain tool (one level at a time; WAILA: " + skip + ")");
            anvil.setInventorySlotContents(TileDawnstoneAnvil.MATERIAL, mesh1);
            String ready = EmbersWaila.data(anvil)
                .getString("Hint");
            int before = ForgedAnvil.reinforced;
            struck = anvil.strike();
            ItemStack out = anvil.getStackInSlot(TileDawnstoneAnvil.HOST);
            check(
                "reinforce".equals(ready) && struck
                    && ForgedAnvil.reinforced == before + 1
                    && ForgedTools.reinforcement(out) == 1
                    && anvil.getStackInSlot(TileDawnstoneAnvil.MATERIAL) == null,
                "one strike weaves a Mesh I in: Reinforced I, the mesh used up (WAILA: " + ready + ")");
            done();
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

        /** A plain steel pickaxe. */
        static ItemStack tool() {
            return ForgedTools.make(ToolParts.HEAD_PICKAXE, "Steel", "Steel", "Steel");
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
