package com.valier.magic.forgecraft;

import java.util.UUID;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import com.mojang.authlib.GameProfile;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.energy.ember.IEmberItem;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * {@code forge.regalia} (1.10): Codex's Regalia powers on a player of the kind a client plays (never logged in). Who may
 * use a look's powers; flight from one bronze chestplate and one real Aer phial, from arming to landing; flight on ember;
 * the pace, the pair's reaction and the cast of a full suit; the tools' bonuses; the switches.
 */
final class RegaliaTests extends ForgeTests.Base {

    private static final UUID ID = UUID.fromString("00000000-0000-4000-8000-00000000f018");
    private static final int FLIGHT = 2, SPEED = 1, CAST = 0;
    private EntityPlayerMP me;

    @Override
    void run() throws Exception {
        me = new EntityPlayerMP(
            MinecraftServer.getServer(),
            w,
            new GameProfile(ID, "[RegaliaTest]"),
            new ItemInWorldManager(w));
        new NetHandlerPlayServer(MinecraftServer.getServer(), new NetworkManager(false), me);
        me.theItemInWorldManager.setGameType(WorldSettings.GameType.SURVIVAL);
        me.capabilities.isCreativeMode = me.capabilities.allowFlying = me.capabilities.isFlying = false;
        me.setPosition(x0 + 0.5, y, z0 + 0.5);
        me.setHealth(me.getMaxHealth());
        // a player just made can't be hurt for three seconds; the events here are posted by hand
        eligibility();
        aerFlight();
        emberFlight();
        dimensions();
        handovers();
        others();
        pace();
        reaction();
        cast();
        tools();
        done();
    }

    private void wear(ItemStack[] s) {
        for (int i = 0; i < 4; i++) me.inventory.armorInventory[i] = s == null ? null : s[i];
    }

    private static ItemStack cut(ItemStack s, int age) {
        ForgedGear.setCut(s, Regalia.FIRST + age);
        return s;
    }

    private ItemStack[] suit(int age) {
        String metal = age == 0 ? "Bronze" : com.valier.magic.confluence.rite.Workings.GT_MAT[age];
        ItemStack[] s = set(metal, 0, 0);
        if (s != null) for (ItemStack a : s) cut(a, age);
        return s;
    }

    private void tick() {
        FMLCommonHandler.instance()
            .bus()
            .post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, me));
    }

    private void act(int action) {
        RegaliaPowers.action(me, action);
    }

    private void bag(ItemStack... in) {
        for (int i = 0; i < 36; i++) me.inventory.mainInventory[i] = i < in.length ? in[i] : null;
    }

    private void eligibility() {
        int good = 0;
        StringBuilder missing = new StringBuilder();
        for (int age = 0; age < ForgeAges.AGES; age++) {
            ItemStack[] s = suit(age);
            boolean ok = s != null;
            if (ok) for (int i = 0; i < 4; i++) ok &= RegaliaEligibility.armour(s[i], i) == age;
            if (ok) good++;
            else missing.append(ForgeAges.NAMES[age])
                .append(' ');
        }
        check(good == ForgeAges.AGES, "a suit of each age's own plate has that age's powers (" + good + " of 14; not: " + missing + ")");
        ItemStack weak = cut(set("Bronze", 0, 0)[2], ForgeAges.UXV);
        check(
            Regalia.age(weak) == ForgeAges.UXV && RegaliaEligibility.armour(weak, 2) < 0,
            "a bronze chestplate wears the Concord look but gets none of its powers");
        ItemStack fine = cut(set("Bronze", 0, 0)[2], 0);
        ForgedGear.tag(fine)
            .setBoolean(ForgedGear.BROKEN, true);
        check(RegaliaEligibility.armour(fine, 2) < 0, "a broken piece has no powers");
        check(RegaliaEligibility.armour(suit(0)[2], 1) < 0, "nor one worn in the wrong slot");
    }

    private static Item phial() {
        return GameRegistry.findItem("Thaumcraft", "ItemEssence");
    }

    private static ItemStack aer(int amount, int count, String aspect) {
        ItemStack s = new ItemStack(phial(), count, 1);
        NBTTagCompound t = new NBTTagCompound(), a = new NBTTagCompound();
        a.setString("key", aspect);
        a.setInteger("amount", amount);
        NBTTagList l = new NBTTagList();
        l.appendTag(a);
        t.setTag("Aspects", l);
        s.setTagCompound(t);
        return s;
    }

    private boolean flying() {
        return me.capabilities.isFlying && RegaliaMotion.flying(me) >= 0;
    }

    /** Pretend this much time went by since the last bill. */
    private void second() {
        NBTTagCompound root = me.getEntityData();
        if (root.hasKey(RegaliaMotion.WING, 10)) root.getCompoundTag(RegaliaMotion.WING)
            .setLong("bill", RegaliaPowers.now(me));
        tick();
    }

    private void aerFlight() {
        if (phial() == null) {
            log("no Thaumcraft here: the Aer flight is not checked");
            return;
        }
        wear(new ItemStack[] { null, null, suit(0)[2], null });
        bag();
        me.onGround = true;
        act(FLIGHT);
        check(me.getEntityData().hasKey(RegaliaMotion.ARM) && !me.capabilities.allowFlying, "on the ground, Flight only gets ready");
        act(FLIGHT);
        check(!me.getEntityData().hasKey(RegaliaMotion.ARM), "a second press calls it off");
        act(FLIGHT);
        me.onGround = false;
        tick();
        check(!flying(), "a jump with no phial does not fly");
        bag(aer(8, 1, "ignis"), aer(4, 1, "aer"));
        act(FLIGHT);
        check(
            !flying() && me.inventory.mainInventory[0].getItemDamage() == 1 && me.inventory.mainInventory[1].getItemDamage() == 1,
            "the wrong aspect and half a phial are left alone");
        ItemStack[] full = new ItemStack[36];
        for (int i = 0; i < 36; i++) full[i] = new ItemStack(Blocks.stone, 64);
        full[5] = aer(8, 2, "aer");
        bag(full);
        act(FLIGHT);
        check(!flying() && me.inventory.mainInventory[5].stackSize == 2, "with no room for the empty phial it takes nothing");
        bag(aer(8, 1, "aer"));
        act(FLIGHT);
        float pace = me.capabilities.getFlySpeed();
        check(
            flying() && Math.abs(pace - 0.015f) < 1e-6 && me.inventory.mainInventory[0].getItemDamage() == 0
                && me.inventory.mainInventory[0].stackSize == 1,
            "one full Aer phial lifts a bronze chestplate at 30% pace (" + pace + ") and comes back empty");
        int seconds = 1;
        while (flying() && seconds < 40) {
            second();
            if (flying()) seconds++;
        }
        check(seconds == 16, "it lasts 16 seconds (" + seconds + ")");
        check(
            !me.capabilities.allowFlying && Math.abs(me.capabilities.getFlySpeed() - 0.05f) < 1e-6
                && me.getEntityData().hasKey(RegaliaMotion.SAFE),
            "then it lets go, with the usual pace restored and a safe landing");
        LivingFallEvent fall = new LivingFallEvent(me, 40);
        MinecraftForge.EVENT_BUS.post(fall);
        LivingFallEvent again = new LivingFallEvent(me, 40);
        MinecraftForge.EVENT_BUS.post(again);
        check(fall.distance == 0 && again.distance > 0, "that one landing is soft, the next is not (" + fall.distance + ", " + again.distance + ")");
        bag(aer(8, 1, "aer"));
        act(FLIGHT);
        act(FLIGHT);
        int bank = RegaliaPowers.data(me, false).getInteger("aer0");
        act(FLIGHT);
        check(flying() && bank == 15 && RegaliaPowers.data(me, false).getInteger("aer0") == 14, "landing early keeps the other seconds (" + bank + ")");
        wear(null);
        tick();
        check(!flying() && !me.capabilities.allowFlying, "taking the chestplate off ends it");
        me.getEntityData()
            .removeTag(RegaliaMotion.SAFE);
        me.capabilities.allowFlying = true;
        wear(new ItemStack[] { null, null, suit(0)[2], null });
        act(FLIGHT);
        check(RegaliaMotion.flying(me) < 0 && me.capabilities.allowFlying, "someone else's flight is not taken over");
        me.capabilities.allowFlying = false;
        bag();
    }

    private static ItemStack jar(double ember) {
        ItemStack j = new ItemStack(Content.emberJar);
        ((IEmberItem) j.getItem()).addEmber(j, ember, false);
        return j;
    }

    private static double ember(ItemStack j) {
        return ((IEmberItem) j.getItem()).getEmber(j);
    }

    private void emberFlight() {
        int[] cost = { 18, 12, 8, 7, 6, 5, 4, 3, 2, 1 };
        int right = 0;
        for (int age = ForgeAges.EV; age < ForgeAges.AGES; age++) {
            ItemStack[] s = suit(age);
            if (s == null) continue;
            wear(new ItemStack[] { null, null, s[2], null });
            ItemStack j = jar(500);
            double had = ember(j);
            bag(j);
            act(FLIGHT);
            boolean up = flying();
            second();
            double spent = had - ember(j);
            if (up && flying() && Math.abs(spent - 2 * cost[age - ForgeAges.EV]) < 1e-6) right++;
            else log(ForgeAges.NAMES[age] + ": up " + up + ", spent " + spent);
            act(FLIGHT);
        }
        check(right == cost.length, "from EV a chestplate flies on ember, cheaper with each age (" + right + " of 10)");
        wear(new ItemStack[] { null, null, suit(ForgeAges.EV)[2], null });
        bag(jar(20));
        act(FLIGHT);
        second();
        check(!flying(), "an empty jar ends it");
        me.getEntityData()
            .removeTag(RegaliaMotion.SAFE);
        bag();
    }

    /** Flight works in every dimension unless the config names it; transfers preserve the paid interval. */
    private void dimensions() {
        int home = me.dimension;
        int[] banned = ForgeConfig.regaliaNoFlightDimensions;
        try {
            wear(new ItemStack[] { null, null, suit(ForgeAges.EV)[2], null });
            ItemStack j = jar(500);
            bag(j);
            int up = 0;
            int[] ids = { 0, -1, 1, 7, 42, -77, 1004 };
            for (int id : ids) {
                me.dimension = id;
                act(FLIGHT);
                if (flying()) up++;
                second();
                if (!flying()) up--;
                act(FLIGHT);
            }
            check(up == ids.length, "flight works in the Overworld, the Nether, the End and other dimensions (" + up + " of 7)");
            me.dimension = 0;
            act(FLIGHT);
            double had = ember(j);
            long bill = me.getEntityData().getCompoundTag(RegaliaMotion.WING).getLong("bill");
            me.dimension = -1;
            RegaliaMotion.travel(me, 0, -1, RegaliaPowers.now(me));
            check(flying() && ember(j) == had
                && me.getEntityData().getCompoundTag(RegaliaMotion.WING).getLong("bill") == bill,
                "a permitted portal keeps the original flight and payment deadline");
            second();
            check(flying() && ember(j) == had - RegaliaRules.SET[ForgeAges.EV].burn(),
                "the original flight renews exactly once after the portal");
            me.dimension = 0;
            RegaliaMotion.travel(me, -1, 0, RegaliaPowers.now(me));
            ForgeConfig.regaliaNoFlightDimensions = new int[] { -1 };
            had = ember(j);
            me.dimension = -1;
            RegaliaMotion.travel(me, 0, -1, RegaliaPowers.now(me));
            check(!flying() && !me.capabilities.allowFlying && ember(j) == had,
                "a prohibited portal ends the flight without another charge");
            act(FLIGHT);
            me.onGround = true;
            act(FLIGHT);
            check(
                !flying() && !me.getEntityData()
                    .hasKey(RegaliaMotion.ARM) && ember(j) == had,
                "a dimension named in the config allows none and takes no ember");
            me.onGround = false;
            me.dimension = 0;
            act(FLIGHT);
            boolean before = flying();
            had = ember(j);
            ForgeConfig.regaliaNoFlightDimensions = new int[] { 0 };
            second();
            check(before && !flying() && ember(j) == had, "a ban made during the flight ends it before the next charge");
        } finally {
            ForgeConfig.regaliaNoFlightDimensions = banned;
            me.dimension = home;
            me.getEntityData()
                .removeTag(RegaliaMotion.SAFE);
            bag();
        }
    }

    /** What takes flight away, and what else may be flying the player: each leaves the other's permission alone. */
    private void handovers() {
        wear(new ItemStack[] { null, null, suit(ForgeAges.EV)[2], null });
        bag(jar(500));
        NBTTagCompound root = me.getEntityData();
        act(FLIGHT);
        boolean up = flying();
        MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingDeathEvent(me, DamageSource.generic));
        check(up && !flying() && !me.capabilities.allowFlying && !root.hasKey(RegaliaMotion.SAFE), "death ends the flight, with nothing left over");
        act(FLIGHT);
        up = flying();
        FMLCommonHandler.instance()
            .bus()
            .post(new cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent(me));
        check(up && !flying() && !me.capabilities.allowFlying && near(me.capabilities.getFlySpeed(), 0.05f), "so does leaving the server; the usual pace is saved");
        root.removeTag(RegaliaMotion.SAFE);
        act(FLIGHT);
        up = flying();
        net.minecraft.entity.item.EntityMinecart cart = new net.minecraft.entity.item.EntityMinecartEmpty(w);
        me.ridingEntity = cart;
        second();
        boolean down = !flying();
        act(FLIGHT);
        check(up && down && !flying(), "and getting on a mount; none starts on one");
        me.ridingEntity = null;
        root.removeTag(RegaliaMotion.SAFE);
        act(FLIGHT);
        up = flying();
        root.setBoolean("ValierSkyward", true);
        second();
        check(up && RegaliaMotion.flying(me) < 0 && me.capabilities.allowFlying && me.capabilities.isFlying && near(me.capabilities.getFlySpeed(), 0.05f),
            "a Skyward rite takes over in the air, at its own pace");
        double had = ember(me.inventory.mainInventory[0]);
        act(FLIGHT);
        check(RegaliaMotion.flying(me) < 0 && near(had, ember(me.inventory.mainInventory[0])), "and the armour then takes no ember");
        root.removeTag("ValierSkyward");
        me.capabilities.allowFlying = me.capabilities.isFlying = false;
        act(FLIGHT);
        up = flying();
        me.capabilities.isCreativeMode = true;
        second();
        check(up && RegaliaMotion.flying(me) < 0 && me.capabilities.allowFlying, "creative keeps its own flight");
        me.capabilities.isCreativeMode = me.capabilities.allowFlying = me.capabilities.isFlying = false;
        root.setTag(RegaliaMotion.WING, new net.minecraft.nbt.NBTTagString("bad"));
        root.setTag(RegaliaMotion.ARM, new net.minecraft.nbt.NBTTagInt(3));
        root.setInteger(RegaliaPowers.SPELL, 9);
        tick();
        tick();
        check(!root.hasKey(RegaliaMotion.WING) && !root.hasKey(RegaliaMotion.ARM) && !root.hasKey(RegaliaPowers.SPELL), "damaged saved data is dropped");
        root.removeTag(RegaliaMotion.SAFE);
        wear(null);
        bag();
    }

    /** Bosses and players are left alone; a longer potion stays; standing about costs next to nothing. */
    private void others() {
        check(!RegaliaCombat.mob(me) && !RegaliaCombat.mob(new net.minecraft.entity.boss.EntityWither(w)) && RegaliaCombat.mob(new EntityZombie(w)),
            "the powers work on monsters, not on players or bosses");
        me.clearActivePotions();
        me.addPotionEffect(new PotionEffect(Potion.nightVision.id, 20_000, 2));
        RegaliaPowers.data(me, true)
            .removeTag("cast");
        wear(suit(ForgeAges.MV));
        bag(jar(100));
        act(CAST);
        PotionEffect kept = me.getActivePotionEffect(Potion.nightVision);
        check(kept != null && kept.getAmplifier() == 2 && kept.getDuration() == 20_000, "a stronger, longer potion is not replaced");
        me.clearActivePotions();
        me.getEntityData()
            .removeTag(RegaliaPowers.SPELL);
        RegaliaPowers.data(me, true)
            .removeTag("cast");
        TickEvent.PlayerTickEvent e = new TickEvent.PlayerTickEvent(TickEvent.Phase.END, me);
        RegaliaPowers powers = new RegaliaPowers();
        for (int i = 0; i < 20_000; i++) powers.tick(e);
        long t = System.nanoTime();
        for (int i = 0; i < 100_000; i++) powers.tick(e);
        double idle = (System.nanoTime() - t) / 100_000.0;
        bag(jar(500));
        wear(new ItemStack[] { null, null, suit(ForgeAges.EV)[2], null });
        act(FLIGHT);
        boolean up = flying();
        t = System.nanoTime();
        for (int i = 0; i < 100_000; i++) powers.tick(e);
        double fly = (System.nanoTime() - t) / 100_000.0;
        check(idle < 1000 && up && fly < 20_000, "a player costs " + (int) idle + " ns a tick standing in a suit, " + (int) fly + " ns flying");
        act(FLIGHT);
        me.getEntityData()
            .removeTag(RegaliaMotion.SAFE);
        wear(null);
        bag();
    }

    private double walk() {
        return me.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .getAttributeValue();
    }

    private void pace() {
        double plain = walk();
        ItemStack[] s = suit(ForgeAges.LV);
        ItemStack boots = s[0];
        s[0] = null;
        wear(s);
        act(SPEED);
        check(near(walk(), plain), "three pieces give no pace");
        s[0] = boots;
        wear(s);
        act(SPEED);
        double fast = walk();
        s[0] = null;
        wear(s);
        tick();
        check(near(fast - plain, 0.003) && near(walk(), plain), "four give 3% more, and it goes with the first piece taken off");
    }

    static boolean near(double a, double b) {
        return Math.abs(a - b) < 1e-7;
    }

    private EntityZombie zombie() {
        EntityZombie z = new EntityZombie(w);
        z.setPosition(me.posX + 1, me.posY, me.posZ);
        w.spawnEntityInWorld(z);
        return z;
    }

    private float hurt(net.minecraft.entity.EntityLivingBase who, DamageSource by, float n) {
        LivingHurtEvent e = new LivingHurtEvent(who, by, n);
        MinecraftForge.EVENT_BUS.post(e);
        return e.ammount;
    }

    private void reaction() {
        ItemStack[] s = suit(0);
        EntityZombie z = zombie();
        RegaliaPowers.data(me, true)
            .removeTag("pair");
        wear(new ItemStack[] { s[0], null, null, null });
        me.setFire(10);
        hurt(me, DamageSource.causeMobDamage(z), 1);
        boolean one = me.isBurning();
        wear(new ItemStack[] { s[0], s[1], null, null });
        act(RegaliaRules.PAIR);
        hurt(me, DamageSource.causeMobDamage(z), 1);
        boolean off = me.isBurning();
        act(RegaliaRules.PAIR);
        hurt(me, DamageSource.causeMobDamage(z), 1);
        boolean two = me.isBurning();
        me.setFire(10);
        hurt(me, DamageSource.causeMobDamage(z), 1);
        check(one && off && !two && me.isBurning(), "two Kilnward pieces douse you when a monster hits; one piece, the switch and the recovery do not");
        me.extinguish();
        z.setDead();
    }

    private void cast() {
        RegaliaPowers.data(me, true)
            .removeTag("cast");
        ItemStack[] s = suit(ForgeAges.MV);
        wear(s);
        bag(jar(30));
        act(CAST);
        check(!me.getEntityData().hasKey(RegaliaPowers.SPELL), "Moon Mantle needs 40 ember, 30 won't do");
        ItemStack j = jar(100);
        double had = ember(j);
        bag(j);
        act(CAST);
        check(
            me.getEntityData().hasKey(RegaliaPowers.SPELL) && near(had - ember(j), 40)
                && me.isPotionActive(Potion.nightVision),
            "with 100 it costs 40 and gives night vision");
        act(CAST);
        check(near(had - ember(j), 40), "a second cast must wait, and costs nothing");
        EntityZombie z = zombie();
        hurt(z, DamageSource.causePlayerDamage(me), 5);
        PotionEffect slow = z.getActivePotionEffect(Potion.moveSlowdown);
        z.removePotionEffect(Potion.moveSlowdown.id);
        hurt(z, DamageSource.causePlayerDamage(me), 5);
        check(slow != null && !z.isPotionActive(Potion.moveSlowdown), "its one charged blow slows a monster, the next is a plain one");
        z.setDead();
        RegaliaPowers.data(me, true)
            .removeTag("cast");
        act(CAST);
        wear(null);
        tick();
        check(!me.getEntityData().hasKey(RegaliaPowers.SPELL), "taking the suit off clears a waiting charge");
        me.clearActivePotions();
    }

    private void tools() {
        ItemStack sword = ForgedTools.make(3, "Bronze", "Bronze", "Bronze"), pick = ForgedTools.make(0, "Bronze", "Bronze", "Bronze");
        if (!check2(sword != null && pick != null, "a bronze sword and pickaxe")) return;
        for (ItemStack t : new ItemStack[] { sword, pick }) ForgedTools.tag(t)
            .setInteger(ForgedGear.CUT, Regalia.FIRST);
        EntityZombie z = zombie();
        bag(sword);
        me.inventory.currentItem = 0;
        RegaliaPowers.data(me, true)
            .removeTag("blade");
        me.setSneaking(false);
        float standing = hurt(z, DamageSource.causePlayerDamage(me), 10);
        ItemStack plain = sword.copy();
        ForgedTools.tag(plain)
            .removeTag(ForgedGear.CUT);
        me.setSneaking(true);
        bag(plain);
        float base = hurt(z, DamageSource.causePlayerDamage(me), 10);
        bag(sword);
        float alone = hurt(z, DamageSource.causePlayerDamage(me), 10), soon = hurt(z, DamageSource.causePlayerDamage(me), 10);
        ItemStack[] s = suit(0);
        wear(new ItemStack[] { s[0], s[1], null, null });
        RegaliaPowers.data(me, true)
            .removeTag("blade");
        float pair = hurt(z, DamageSource.causePlayerDamage(me), 10);
        check(
            standing <= base + 1e-4 && alone > base && soon <= base + 1e-4 && pair > alone && pair - base <= 0.5f + 1e-4,
            "the Kilnward sword hits harder when sneaking, more with a pair, at most half a point, then recovers (" + base + ", " + alone + ", " + pair + ")");
        z.setDead();
        me.setSneaking(false);
        // the pickaxe: rock below Y 48, faster with a pair; its switch
        bag(pick);
        float low = mine(20), high = mine(60);
        act(RegaliaRules.PICK);
        float off = mine(20);
        act(RegaliaRules.PICK);
        check(low > high && near2(off, high), "the pickaxe is faster on rock below Y 48, unless switched off (" + low + ", " + high + ", " + off + ")");
        wear(null);
        bag();
    }

    private boolean check2(boolean ok, String what) {
        check(ok, what);
        return ok;
    }

    private static boolean near2(float a, float b) {
        return Math.abs(a - b) < 1e-4;
    }

    private float mine(int height) {
        me.setPosition(me.posX, height, me.posZ);
        PlayerEvent.BreakSpeed e = new PlayerEvent.BreakSpeed(me, Blocks.stone, 0, 6f, x0, height, z0);
        MinecraftForge.EVENT_BUS.post(e);
        me.setPosition(me.posX, y, me.posZ);
        return e.newSpeed;
    }

    @Override
    public void cleanup() {
        super.cleanup();
        if (me != null) {
            RegaliaMotion.stopStep(me);
            me.getEntityData()
                .removeTag(RegaliaMotion.WING);
        }
    }
}
