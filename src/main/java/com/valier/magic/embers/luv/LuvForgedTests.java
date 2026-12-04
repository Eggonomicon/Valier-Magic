package com.valier.magic.embers.luv;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.hybrid.TileDawnstoneAnvil;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.test.TestArea;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/**
 * {@code embers.luv.forged} (chunk 766, 610): the LuV forged tools.
 * <ul>
 * <li>The hammer and excavator are tool kinds 4 and 5 of the forged-tool API; their heads (kinds 6 and 7) come from the
 * LuV assembler in the LuV material (Dawnforged steel, else HSS-G), as do the four v1 heads of it.</li>
 * <li>The Dawnstone Anvil assembles a hammer with one strike; a pickaxe head doesn't fit a hammer, a hammer head
 * does.</li>
 * <li>Stats against GregTech's hard hammer of the same material: never above, twice folded with the best parts.</li>
 * <li>The hammer breaks the 3x3 in the plane of the face hit, as the player: not bedrock, not a block a claim keeps
 * (a cancelled break event), each block a use; the excavator digs the 5x5 of dirt; sneaking breaks one; the hammer
 * does nothing on dirt. A perf line for a swing.</li>
 * </ul>
 */
public final class LuvForgedTests {

    private LuvForgedTests() {}

    /** A stand-in claim: cancels the break event at one position (public: the event bus calls it). */
    public static final class Claim {

        final int x, y, z;
        int refused;

        Claim(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @SubscribeEvent
        public void onBreak(BlockEvent.BreakEvent e) {
            if (e.x == x && e.y == y && e.z == z) {
                e.setCanceled(true);
                refused++;
            }
        }
    }

    static final class Forged extends LuvStep {

        FakePlayer p;
        String m;

        Forged() {
            super(766, 610);
        }

        @Override
        public int timeoutTicks() {
            return 100;
        }

        static long gtUses(ItemStack gt) {
            try {
                Class<?> c = Class.forName("gregtech.api.items.MetaGeneratedTool");
                long max = (Long) c.getMethod("getToolMaxDamage", ItemStack.class)
                    .invoke(null, gt);
                Object stats = c.getMethod("getToolStats", ItemStack.class)
                    .invoke(gt.getItem(), gt);
                int per = (Integer) stats.getClass()
                    .getMethod("getToolDamagePerBlockBreak")
                    .invoke(stats);
                return per <= 0 ? -1 : max / per;
            } catch (ReflectiveOperationException | RuntimeException e) {
                return -1;
            }
        }

        static boolean headRecipe(int kind, String metal) {
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if (r.mOutputs == null) continue;
                for (ItemStack o : r.mOutputs) if (o != null && ToolParts.isPartItem(o)
                    && ToolParts.kind(o) == kind
                    && metal.equals(ToolParts.material(o))) return true;
            }
            return false;
        }

        void wall(int x0w, int y0w, int z, Block b) {
            for (int dx = 0; dx < 3; dx++) for (int dy = 0; dy < 3; dy++) put(x0w + dx, y0w + dy, z, b, 0);
        }

        void hold(ItemStack s) {
            p.inventory.currentItem = 0;
            p.inventory.mainInventory[0] = s;
        }

        @Override
        void setUp() throws Exception {
            p = player("EmbersLuvForged");
            p.inventory.clearInventory(null, -1);
            p.setSneaking(false);
            m = LuvContent.headMaterial();
            log("LuV forged material: " + m);

            // the API
            check(
                ForgedTools.TOOLS[4] == LuvContent.forgedHammer && ForgedTools.TOOLS[5] == LuvContent.forgedExcavator
                    && LuvContent.forgedHammer instanceof ItemForgedAoe
                    && ToolParts.isHead(ToolParts.HEAD_HAMMER)
                    && ToolParts.isHead(ToolParts.HEAD_EXCAVATOR)
                    && ForgedTools.toolKind(ToolParts.HEAD_HAMMER) == 4
                    && ForgedTools.headKind(5) == ToolParts.HEAD_EXCAVATOR,
                "the hammer and excavator are forged tool kinds 4 and 5, with head kinds 6 and 7");
            check(ForgedMaterials.known(m), m + " has tool stats");
            boolean recipes = headRecipe(ToolParts.HEAD_HAMMER, m) && headRecipe(ToolParts.HEAD_EXCAVATOR, m);
            for (int k = 0; k <= ToolParts.HEAD_SWORD; k++) recipes &= headRecipe(k, m);
            check(
                recipes,
                "LuV assembler recipes for " + m + " hammer, excavator, pickaxe, axe, shovel and sword heads");

            // the anvil: a hammer head, a binding and a handle, one strike
            put(x0, 5, z0 + 6, Content.dawnstoneAnvil, 0);
            TileDawnstoneAnvil anvil = tile(x0, 5, z0 + 6, TileDawnstoneAnvil.class);
            anvil.setInventorySlotContents(TileDawnstoneAnvil.HOST, ToolParts.make(ToolParts.HEAD_HAMMER, m));
            anvil.setInventorySlotContents(TileDawnstoneAnvil.MATERIAL, ToolParts.make(ToolParts.BINDING, m));
            anvil.setInventorySlotContents(TileDawnstoneAnvil.EXTRA, ToolParts.make(ToolParts.HANDLE, m));
            hold(new ItemStack(Content.tinkerHammer));
            boolean struck = anvil.use(p);
            ItemStack made = anvil.getStackInSlot(TileDawnstoneAnvil.HOST);
            check(
                struck && made != null && made.getItem() == LuvContent.forgedHammer && ForgedTools.kind(made) == 4,
                "one strike at the Dawnstone Anvil assembles a " + m + " hammer");
            anvil.setInventorySlotContents(TileDawnstoneAnvil.HOST, null);
            ItemStack hammer = ForgedTools.make(ToolParts.HEAD_HAMMER, m, m, m),
                excavator = ForgedTools.make(ToolParts.HEAD_EXCAVATOR, m, m, m);
            check(
                hammer != null && excavator != null
                    && !ForgedTools.canSwap(hammer, ToolParts.make(ToolParts.HEAD_PICKAXE, m))
                    && ForgedTools.canSwap(hammer, ToolParts.make(ToolParts.HEAD_HAMMER, m))
                    && SocketHosts.isHostItem(hammer)
                    && SocketHosts.hostTier(hammer) == ForgedTools.stats(hammer).hostTier,
                "a pickaxe head doesn't fit a hammer, a hammer head does; it is a socket host (tier "
                    + (hammer == null ? -1 : SocketHosts.hostTier(hammer))
                    + ")");

            stats();
            aoe(hammer, excavator);
        }

        void stats() {
            ForgedMaterials.Stats ms = ForgedMaterials.stats(m);
            Materials gm = ms == null ? null : ms.gt;
            if (gm == null) {
                log("NOTE " + m + " has no GregTech tool material: not compared");
                return;
            }
            ItemStack gt;
            try {
                gt = TestArea.gtTool("HARDHAMMER", gm);
            } catch (IllegalStateException e) {
                log("NOTE no GT hard hammer: " + e.getCause());
                return;
            }
            long gUses = gtUses(gt);
            float gSpeed = gt.getItem()
                .getDigSpeed(gt, Blocks.stone, 0);
            int gLevel = gt.getItem()
                .getHarvestLevel(gt, "pickaxe");
            StringBuilder why = new StringBuilder();
            boolean ok = true;
            for (int k : new int[] { ToolParts.HEAD_HAMMER, ToolParts.HEAD_EXCAVATOR }) {
                ItemStack head = ToolParts.make(k, m);
                head.getTagCompound()
                    .setInteger(ToolParts.GRADE, 2);
                ItemStack tool = ForgedTools
                    .assemble(head, ToolParts.make(ToolParts.BINDING, m), ToolParts.make(ToolParts.HANDLE, m));
                Item fi = tool.getItem();
                boolean shovel = k == ToolParts.HEAD_EXCAVATOR;
                float fSpeed = fi.getDigSpeed(tool, shovel ? Blocks.dirt : Blocks.stone, 0);
                int fLevel = fi.getHarvestLevel(tool, shovel ? "shovel" : "pickaxe");
                boolean good = fLevel <= gLevel && fSpeed <= gSpeed + 1e-3
                    && (gUses < 0 || ForgedTools.maxUses(tool) <= gUses);
                ok &= good;
                why.append(shovel ? "excavator" : "hammer")
                    .append(": level ")
                    .append(fLevel)
                    .append('/')
                    .append(gLevel)
                    .append(", speed ")
                    .append(fSpeed)
                    .append('/')
                    .append(gSpeed)
                    .append(", uses ")
                    .append(ForgedTools.maxUses(tool))
                    .append('/')
                    .append(gUses)
                    .append("; ");
            }
            check(ok, "never above GT's hard hammer of " + m + ", twice folded: " + why);
        }

        void aoe(ItemStack hammer, ItemStack excavator) throws Exception {
            ItemForgedAoe hi = (ItemForgedAoe) LuvContent.forgedHammer, ei = (ItemForgedAoe) LuvContent.forgedExcavator;
            // a 3x3 stone wall facing north, bedrock in one corner, a claimed block in another
            int wz = z0 + 3;
            wall(x0 - 1, 5, wz, Blocks.stone);
            put(x0 + 1, 7, wz, Blocks.bedrock, 0);
            p.setPositionAndRotation(x0 + 0.5, 5, z0 + 0.5, 0, 0); // looking south at the wall
            hold(hammer);
            Claim claim = new Claim(x0 - 1, 5, wz);
            MinecraftForge.EVENT_BUS.register(claim);
            int used0 = ForgedTools.damage(hammer), broken;
            try {
                broken = hi.breakAround(hammer, p, x0, 6, wz, 2);
            } finally {
                MinecraftForge.EVENT_BUS.unregister(claim);
            }
            int air = 0;
            for (int dx = -1; dx <= 1; dx++) for (int dy = 5; dy <= 7; dy++) if (w.isAirBlock(x0 + dx, dy, wz)) air++;
            check(
                broken == 6 && air == 6
                    && w.getBlock(x0 + 1, 7, wz) == Blocks.bedrock
                    && w.getBlock(x0 - 1, 5, wz) == Blocks.stone
                    && claim.refused == 1
                    && w.getBlock(x0, 6, wz) == Blocks.stone,
                "the hammer broke the 3x3 around the block hit as the player: " + broken
                    + " (not the bedrock, not the claimed block, the centre left for the swing)");
            // 1.7: a Hardened head metal (GT tool quality 5 and up) saves a share of each use
            int spent = ForgedTools.damage(hammer) - used0;
            double keep = 1 - ForgedTools.wearSaved(hammer);
            check(
                spent <= broken && spent >= Math.floor(broken * keep),
                "each block cost a use, less what Hardened saves (" + spent
                    + " for "
                    + broken
                    + " blocks, keeps "
                    + String.format("%.2f", keep)
                    + ")");

            // the excavator digs the 5x5 of dirt (24 around the one dug)
            int fz = z0 - 4;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) put(x0 + dx, 4, fz + dz, Blocks.dirt, 0);
            hold(excavator);
            int dug = ei.breakAround(excavator, p, x0, 4, fz, 1);
            int left = 0;
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) if (!w.isAirBlock(x0 + dx, 4, fz + dz)) left++;
            check(
                dug == Math.min(24, LuvConfig.excavatorMax) && left == 25 - dug,
                "the excavator dug " + dug + " dirt around the one dug (5x5)");
            // the hammer does nothing on dirt; sneaking breaks one block
            hold(hammer);
            check(hi.breakAround(hammer, p, x0, 4, fz, 1) == 0, "the hammer does nothing on dirt");
            int wx = x0 + 4;
            wall(wx, 5, wz, Blocks.stone);
            p.setPositionAndRotation(wx + 1.5, 5, z0 + 0.5, 0, 0);
            p.setSneaking(true);
            int e0 = ItemForgedAoe.extra;
            hi.onBlockStartBreak(hammer, wx + 1, 6, wz, p);
            check(ItemForgedAoe.extra == e0, "sneaking, it breaks only the block hit");
            p.setSneaking(false);
            // a full swing through the item's own hook (the face from where the player looks), timed
            long t0 = System.nanoTime();
            hi.onBlockStartBreak(hammer, wx + 1, 6, wz, p);
            double us = us(t0, 1);
            check(
                ItemForgedAoe.extra - e0 == 8,
                "a swing through the hook breaks the 8 around (" + (ItemForgedAoe.extra - e0) + ")");
            check(us < 50_000, "PERF a hammer swing (8 extra blocks) costs " + String.format("%.0f", us) + " us");
            p.inventory.clearInventory(null, -1);
        }

        @Override
        void step(int t) {
            if (t == 2) done();
        }

        @Override
        public void cleanup() {
            if (p != null) {
                p.setSneaking(false);
                p.inventory.clearInventory(null, -1);
            }
            super.cleanup();
        }
    }
}
