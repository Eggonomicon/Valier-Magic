package com.valier.magic.codex;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.oredict.OreDictionary;

import com.mojang.authlib.GameProfile;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;

import cpw.mods.fml.common.FMLCommonHandler;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/**
 * {@code vmagic selftest core.codex}: the research map's rules on a test tab, with a real (fake) player: research that
 * needs nothing is done at login; an unlock fired before its requirements is remembered and lights up later;
 * crafting through the real crafting event, picking up, holding and GregTech tiers unlock; a requirement on another
 * tab gates; revoke takes what needs it too; grant (ops) brings what it needs; the data survives the player's save;
 * the sync message round-trips. Then the real registry: every requirement exists and no two research share a cell.
 */
final class CodexSelfTest extends SelfTestStep {

    static void register() {
        if (SelfTests.ENABLED) SelfTests.register("core.codex", CodexSelfTest::new);
    }

    final List<String> added = new ArrayList<>();
    final List<String> addedTabs = new ArrayList<>();
    FakePlayer p;

    @Override
    public void begin() throws Exception {
        WorldServer w = DimensionManager.getWorld(0);
        p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-00000000c0de"), "vmagic_scholar"));
        p.getEntityData()
            .removeTag(net.minecraft.entity.player.EntityPlayer.PERSISTED_NBT_TAG);
        tab("t.one", School.SORCERY);
        tab("t.two", School.EMBERS);
        add(Codex.research("t.a", "t.one", 0, 0, new ItemStack(Items.book), "t.a"));
        add(
            Codex.research("t.b", "t.one", 2, 0, new ItemStack(Items.paper), "t.b")
                .requires("t.a")
                .unlock(Unlock.crafted(new ItemStack(Items.paper))));
        add(
            Codex.research("t.c", "t.one", 4, 0, new ItemStack(Items.feather), "t.c")
                .requires("t.b")
                .unlock(Unlock.event("test.codex.event")));
        add(
            Codex.research("t.d", "t.one", 6, 0, new ItemStack(Items.ender_pearl), "t.d")
                .requires("t.c")
                .unlock(Unlock.pickedUp(new ItemStack(Items.ender_pearl))));
        add(
            Codex.research("t.e", "t.two", 0, 0, new ItemStack(Blocks.furnace), "t.e")
                .requires("t.b"));
        add(
            Codex.research("t.f", "t.two", 2, 0, new ItemStack(Items.diamond), "t.f")
                .requires("t.e")
                .unlock(Unlock.seen("gemDiamond")));
        add(
            Codex.research("t.g", "t.two", 4, 0, new ItemStack(Items.redstone), "t.g")
                .requires("t.e")
                .unlock(Unlock.gtTier(2)));
        add(
            Codex.research("t.h", "t.two", 6, 0, new ItemStack(Items.map), "t.h")
                .requires("t.a")
                .unlock(Unlock.quest("test.codex.quest")));
        add(
            Codex.research("t.i", "t.two", 8, 0, new ItemStack(Items.compass), "t.i")
                .requires("t.a")
                .unlock(Unlock.gtnhQuest(160)));
        Codex.index();

        Codex.login(p);
        Set<String> d = ResearchData.of(p).done;
        check(d.contains("t.a") && !d.contains("t.b"), "at login, research that needs nothing is done, the rest waits");
        check(
            Codex.state(d, Codex.get("t.b")) == Codex.State.AVAILABLE
                && Codex.state(d, Codex.get("t.c")) == Codex.State.LOCKED,
            "the next one is available, the one after locked");

        Codex.event(p, "test.codex.event");
        ResearchData rd = ResearchData.of(p);
        check(
            !rd.done.contains("t.c") && rd.pending.contains("t.c"),
            "an event before its requirements is remembered, not done");

        InventoryCrafting grid = new InventoryCrafting(new net.minecraft.inventory.Container() {

            @Override
            public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        FMLCommonHandler.instance()
            .firePlayerCraftingEvent(p, new ItemStack(Items.paper, 3), grid);
        d = ResearchData.of(p).done;
        check(d.contains("t.b"), "crafting paper (the real crafting event) unlocks t.b");
        check(d.contains("t.c"), "and the remembered event lights t.c straight after");
        check(d.contains("t.e"), "a requirement on another tab gates: t.e (on tab two, needs t.b) is done now");

        Codex.item(p, new ItemStack(Items.ender_pearl), Unlock.Kind.SEEN);
        check(!ResearchData.of(p).done.contains("t.d"), "holding an ender pearl isn't picking it up");
        Codex.item(p, new ItemStack(Items.ender_pearl), Unlock.Kind.PICKED_UP);
        check(ResearchData.of(p).done.contains("t.d"), "picking it up unlocks t.d");

        p.inventory.mainInventory[5] = new ItemStack(Items.diamond);
        List<ItemStack> good = OreDictionary.getOres("circuitGood");
        boolean gt = !good.isEmpty();
        if (gt) {
            ItemStack c = good.get(0)
                .copy();
            if (c.getItemDamage() == OreDictionary.WILDCARD_VALUE) c.setItemDamage(0);
            p.inventory.mainInventory[6] = c;
            check(Unlock.circuitTier(c) == 2, "a Good Circuit is MV (tier 2): " + c.getDisplayName());
        }
        Codex.scan(p);
        d = ResearchData.of(p).done;
        check(d.contains("t.f"), "a diamond in the inventory (ore name gemDiamond) unlocks t.f at the scan");
        if (gt) check(d.contains("t.g"), "an MV circuit in the inventory reaches MV: t.g");
        p.inventory.mainInventory[5] = p.inventory.mainInventory[6] = null;

        check(Codex.revoke(p, "t.b") >= 4, "revoking t.b also forgets what needs it (" + ResearchData.of(p).done + ")");
        d = ResearchData.of(p).done;
        check(d.contains("t.a") && !d.contains("t.c") && !d.contains("t.e"), "t.a stays; t.c and t.e are gone");
        check(
            Codex.force(p, "t.d") >= 3 && ResearchData.of(p).done.contains("t.c"),
            "granting t.d brings t.b and t.c with it");

        NBTTagCompound save = new NBTTagCompound();
        p.writeToNBT(save);
        FakePlayer q = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-00000000c0df"), "vmagic_scholar2"));
        q.getEntityData()
            .removeTag(net.minecraft.entity.player.EntityPlayer.PERSISTED_NBT_TAG);
        // A copy: Entity.writeToNBT puts the player's own ForgeData compound into the save, so reading the same tag
        // object would make the two players share it.
        q.readFromNBT((NBTTagCompound) save.copy());
        Set<String> mine = ResearchData.of(p).done, read = ResearchData.of(q).done;
        check(
            mine.size() >= 5 && read.equals(mine),
            "the research is in the player's save (" + read.size() + " of " + mine.size() + " read back)");
        q.getEntityData()
            .removeTag(net.minecraft.entity.player.EntityPlayer.PERSISTED_NBT_TAG);
        check(ResearchData.of(p).done.equals(mine), "the first player still has it");

        List<String> ids = new ArrayList<>(ResearchData.of(p).done);
        ByteBuf buf = Unpooled.buffer();
        new ResearchMessage(true, ids).toBytes(buf);
        ResearchMessage back = new ResearchMessage();
        back.fromBytes(buf);
        check(
            back.full && !ids.isEmpty() && back.ids.equals(ids),
            "the sync message round-trips (" + ids.size() + " ids)");

        // BetterQuesting: our quests by key (UUIDv5, as the quest generator makes them), GTNH's by number.
        check(
            QuestBridge.questId("test.codex.quest")
                .toString()
                .equals("7dc9ae2c-d835-586d-a5e8-c4abc1bfe4c4"),
            "a quest key's id is UUIDv5(URL namespace, valiermagic:quest:<key>), as Python's uuid5 makes it");
        if (QuestBridge.registered) {
            List<UUID> quests = new ArrayList<>();
            quests.add(QuestBridge.questId("test.codex.quest"));
            quests.add(new UUID(0L, 160L));
            QuestBridge.completed(p, quests);
            d = ResearchData.of(p).done;
            check(
                d.contains("t.h") && d.contains("t.i"),
                "completing our quest test.codex.quest and GTNH's quest 160 (Tier 3) unlocked their research");
        } else log("BetterQuesting isn't loaded: the quest bridge isn't checked");

        Codex.reset(p);
        d = ResearchData.of(p).done;
        check(d.contains("t.a") && !d.contains("t.b"), "reset forgets all but what needs nothing");

        // The real registry: what both schools registered.
        for (String id : added) Codex.RESEARCH.remove(id);
        for (String id : addedTabs) Codex.TABS.remove(id);
        Codex.index();
        int missing = 0, clash = 0;
        for (Research r : Codex.all()) for (String need : r.requires()) if (Codex.get(need) == null) {
            missing++;
            log("  " + r.id + " needs unknown " + need);
        }
        for (ResearchTab t : Codex.tabs()) {
            Set<String> cells = new HashSet<>();
            for (Research r : Codex.inTab(t.id)) if (!cells.add(r.col + "," + r.row)) {
                clash++;
                log("  " + r.id + " shares cell " + r.col + "," + r.row + " on " + t.id);
            }
        }
        check(
            missing == 0,
            "every requirement of the " + Codex.all()
                .size() + " research exists");
        check(
            clash == 0,
            "no two research share a cell on a tab (" + Codex.tabs()
                .size() + " tabs)");
        done();
    }

    void tab(String id, School s) {
        Codex.tab(id, new ItemStack(Items.book), id, s, 900 + addedTabs.size());
        addedTabs.add(id);
    }

    void add(Research r) {
        added.add(r.id);
    }

    @Override
    public void cleanup() {
        for (String id : added) Codex.RESEARCH.remove(id);
        for (String id : addedTabs) Codex.TABS.remove(id);
        Codex.index();
        if (p != null) p.getEntityData()
            .removeTag(net.minecraft.entity.player.EntityPlayer.PERSISTED_NBT_TAG);
    }
}
