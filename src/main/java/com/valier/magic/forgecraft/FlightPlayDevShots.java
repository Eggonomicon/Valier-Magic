package com.valier.magic.forgecraft;

import java.io.File;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.FutureTask;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.play.client.C16PacketClientStatus;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.confluence.realm.Realm;
import com.valier.magic.embers.Content;
import com.valier.magic.energy.ember.IEmberItem;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * 1.10, dev client only ({@code -PvalierPlay -PvalierShots=flightplay}): Regalia flight played by a survival player on a real
 * client. A script thread asks for things on the server's and the client's threads and waits; every tick of both sides is
 * written to {@code flight-play.csv}, and each crossing's before and after to {@code flight-play.txt}, in the run folder.
 */
public final class FlightPlayDevShots implements DevClient.Shot {

    static final int VETO = -8461;
    static volatile boolean veto = true;

    /** A dimension whose provider forbids Regalia flight while {@link #veto} is on. */
    public static final class VetoProvider extends WorldProviderSurface implements RegaliaFlightPolicy {

        @Override
        public boolean disablesRegaliaFlight(EntityPlayer player) {
            return veto;
        }

        @Override
        public String getDimensionName() {
            return "Veto test";
        }
    }

    public static void add() {
        if (!DevClient.asked("flightplay")) return;
        DimensionManager.registerProviderType(VETO, VetoProvider.class, false);
        DimensionManager.registerDimension(VETO, VETO);
        DevClient.add(new FlightPlayDevShots());
    }

    private final ConcurrentLinkedQueue<FutureTask<?>> onServer = new ConcurrentLinkedQueue<>(), onClient = new ConcurrentLinkedQueue<>();
    private volatile int serverTicks;
    private volatile boolean ended;
    private boolean begun;
    private int x, y, z, passed;
    private final List<String> failed = new ArrayList<>();
    private PrintWriter csv, out;
    /** The trace's last payment deadline and credit; what broke its rules. */
    private long lastBill = -1, charges;
    private double lastCredit = -1;
    private int ageNow;
    private volatile boolean strict;
    private final List<String> odd = new ArrayList<>();

    @Override
    public String file() {
        return "flightplay";
    }

    @Override
    public boolean plays() {
        return true;
    }

    @Override
    public boolean savesItself() {
        return true;
    }

    @Override
    public boolean hideGui() {
        return false;
    }

    @Override
    public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public boolean client(Minecraft mc, int t, int x, int y, int z) {
        if (!begun) {
            begun = true;
            FMLCommonHandler.instance()
                .bus()
                .register(this);
            Thread th = new Thread(this::script, "Regalia flight play-test");
            th.setDaemon(true);
            th.start();
        }
        return ended;
    }

    // ---- threads --------------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ended) return;
        serverTicks++;
        run(onServer);
        EntityPlayerMP p = player();
        if (p != null) trace("server", p, p.dimension, RegaliaPowers.now(p), bill(p), credit(p));
    }

    @SubscribeEvent
    public void clientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ended) return;
        run(onClient);
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer != null && mc.theWorld != null) trace("client", mc.thePlayer, mc.theWorld.provider.dimensionId, -1, -1, -1);
    }

    private static void run(ConcurrentLinkedQueue<FutureTask<?>> q) {
        for (int n = q.size(); n > 0; n--) q.poll()
            .run();
    }

    private <T> T server(Callable<T> c) throws Exception {
        FutureTask<T> f = new FutureTask<>(c);
        onServer.add(f);
        return f.get();
    }

    private void onServer(Runnable r) throws Exception {
        server(() -> {
            r.run();
            return null;
        });
    }

    private <T> T client(Callable<T> c) throws Exception {
        FutureTask<T> f = new FutureTask<>(c);
        onClient.add(f);
        return f.get();
    }

    private void onClient(Runnable r) throws Exception {
        client(() -> {
            r.run();
            return null;
        });
    }

    private void ticks(int n) throws Exception {
        for (int i = 0; i < n; i++) {
            onServer(() -> {});
            onClient(() -> {});
        }
    }

    private boolean until(Callable<Boolean> server, int most) throws Exception {
        for (int i = 0; i < most; i++) {
            if (server(server)) return true;
            onClient(() -> {});
        }
        return false;
    }

    private static EntityPlayerMP player() {
        MinecraftServer s = MinecraftServer.getServer();
        if (s == null || s.getConfigurationManager() == null) return null;
        List<?> l = s.getConfigurationManager().playerEntityList;
        return l.isEmpty() ? null : (EntityPlayerMP) l.get(0);
    }

    // ---- what is measured ----------------------------------------------------------------------------------------------

    private static NBTTagCompound wing(EntityPlayer p) {
        return p.getEntityData()
            .hasKey(RegaliaMotion.WING, 10) ? p.getEntityData()
                .getCompoundTag(RegaliaMotion.WING) : null;
    }

    private static long bill(EntityPlayer p) {
        NBTTagCompound w = wing(p);
        return w == null ? -1 : w.getLong("bill");
    }

    /** Seconds of flight it can still pay for: banked and in full phials, or Ember over its price. */
    private double credit(EntityPlayer p) {
        double n = 0;
        if (RegaliaRules.SET[ageNow].aer() > 0) {
            n = RegaliaPowers.data(p, false)
                .getInteger("aer" + ageNow);
            for (ItemStack s : p.inventory.mainInventory) if (s != null && s.getItem() == phial() && s.getItemDamage() == 1)
                n += s.stackSize * RegaliaRules.SET[ageNow].aer();
        } else for (ItemStack s : p.inventory.mainInventory)
            if (s != null && s.getItem() instanceof IEmberItem e) n += e.getEmber(s) / RegaliaRules.SET[ageNow].burn();
        return n;
    }

    private synchronized void trace(String side, EntityPlayer p, int dim, long now, long bill, double credit) {
        if (csv == null) return;
        PlayerCapabilities c = p.capabilities;
        csv.println(
            String.format(
                Locale.ROOT,
                "%d,%s,%d,%b,%b,%.4f,%b,%.2f,%d,%d,%.2f,%b",
                serverTicks,
                side,
                dim,
                c.allowFlying,
                c.isFlying,
                c.getFlySpeed(),
                p.onGround,
                p.posY,
                now,
                bill,
                credit,
                wing(p) != null && wing(p).getBoolean("parked")));
        if (!"server".equals(side) || !strict) {
            if ("server".equals(side)) {
                lastBill = bill;
                lastCredit = credit;
            }
            return;
        }
        // One charge for each new deadline, a second after the last or now; never more than one a tick
        double cost = lastCredit < 0 ? 0 : lastCredit - credit;
        boolean moved = bill != lastBill && bill > 0;
        if (Math.abs(cost) > 1e-6 && Math.abs(cost - 1) > 1e-6) odd.add("tick " + serverTicks + ": " + cost + " seconds charged at once");
        else if (moved != cost > 0.5) odd.add("tick " + serverTicks + ": deadline " + lastBill + " -> " + bill + ", charged " + cost);
        else if (moved && (bill != now + 20 || lastBill > 0 && now < lastBill)) odd.add("tick " + serverTicks + ": paid at " + now + ", due " + lastBill + ", next " + bill);
        if (cost > 0.5) charges++;
        lastBill = bill;
        lastCredit = credit;
    }

    private String server(EntityPlayer p) {
        PlayerCapabilities c = p.capabilities;
        return String.format(
            Locale.ROOT,
            "dim %d allow %b fly %b speed %.4f ground %b y %.1f credit %.2f due in %d parked %b",
            p.dimension,
            c.allowFlying,
            c.isFlying,
            c.getFlySpeed(),
            p.onGround,
            p.posY,
            credit(p),
            bill(p) < 0 ? -1 : bill(p) - RegaliaPowers.now(p),
            wing(p) != null && wing(p).getBoolean("parked"));
    }

    private static String client(Minecraft mc) {
        PlayerCapabilities c = mc.thePlayer.capabilities;
        return String.format(
            Locale.ROOT,
            "dim %d allow %b fly %b speed %.4f ground %b y %.1f",
            mc.theWorld.provider.dimensionId,
            c.allowFlying,
            c.isFlying,
            c.getFlySpeed(),
            mc.thePlayer.onGround,
            mc.thePlayer.posY);
    }

    private void snap(String when) throws Exception {
        say("    " + when + " server: " + server(() -> server(player())));
        say("    " + when + " client: " + client(() -> client(Minecraft.getMinecraft())));
    }

    private void say(String s) {
        out.println(s);
        out.flush();
        DevClient.log("play " + s);
    }

    private void check(boolean ok, String what) {
        if (ok) passed++;
        else failed.add(what);
        say((ok ? "PASS " : "FAIL ") + what);
    }

    // ---- what the player does ------------------------------------------------------------------------------------------

    private static Item phial() {
        return GameRegistry.findItem("Thaumcraft", "ItemEssence");
    }

    private static ItemStack aer(int count) {
        ItemStack s = new ItemStack(phial(), count, 1);
        NBTTagCompound t = new NBTTagCompound(), a = new NBTTagCompound();
        a.setString("key", "aer");
        a.setInteger("amount", 8);
        NBTTagList l = new NBTTagList();
        l.appendTag(a);
        t.setTag("Aspects", l);
        s.setTagCompound(t);
        return s;
    }

    /** A chestplate of that age and its fuel: phials, or a jar with so many seconds of Ember. */
    private void equip(int age, int fuel) throws Exception {
        onServer(() -> {
            EntityPlayerMP p = player();
            strict = false;
            ageNow = age;
            for (int i = 0; i < 36; i++) p.inventory.mainInventory[i] = null;
            RegaliaPowers.data(p, true)
                .removeTag("aer" + age);
            ItemStack c = com.valier.magic.forgecraft.client.ForgeDevShots
                .piece(2, age == 0 ? "Bronze" : com.valier.magic.confluence.rite.Workings.GT_MAT[age], "Steel", 2, 4, ItemLining.WOOL);
            ForgedGear.setCut(c, Regalia.FIRST + age);
            for (int i = 0; i < 4; i++) p.inventory.armorInventory[i] = i == 2 ? c : null;
            if (fuel > 0) if (RegaliaRules.SET[age].aer() > 0) p.inventory.mainInventory[0] = aer(fuel);
            else {
                ItemStack j = new ItemStack(Content.emberJar);
                ((IEmberItem) j.getItem()).addEmber(j, fuel * (double) RegaliaRules.SET[age].burn(), false);
                p.inventory.mainInventory[0] = j;
            }
            p.inventoryContainer.detectAndSendChanges();
        });
        ticks(3);
    }

    /** The hotkey's packet, as the key sends it. */
    private void flightKey() throws Exception {
        onClient(() -> RegaliaControls.request(2));
        ticks(4);
    }

    private void jump() throws Exception {
        int k = Minecraft.getMinecraft().gameSettings.keyBindJump.getKeyCode();
        onClient(() -> KeyBinding.setKeyBindState(k, true));
        ticks(3);
        onClient(() -> KeyBinding.setKeyBindState(k, false));
        ticks(4);
    }

    private void rise(int n) throws Exception {
        int k = Minecraft.getMinecraft().gameSettings.keyBindJump.getKeyCode();
        onClient(() -> KeyBinding.setKeyBindState(k, true));
        ticks(n);
        onClient(() -> KeyBinding.setKeyBindState(k, false));
        ticks(3);
    }

    private void clear(int dim, double px, double py, double pz) throws Exception {
        onServer(() -> {
            WorldServer w = MinecraftServer.getServer()
                .worldServerForDimension(dim);
            int a = (int) Math.floor(px), b = (int) Math.floor(py), c = (int) Math.floor(pz);
            for (int i = -3; i <= 3; i++) for (int j = -3; j <= 5; j++) for (int k = -3; k <= 3; k++) w.setBlock(a + i, b + j, c + k, Blocks.air, 0, 2);
            for (Object o : new ArrayList<>(w.loadedEntityList)) if (o instanceof EntityDragon) ((EntityDragon) o).setDead();
        });
    }

    /** Off the ground, flying on Regalia. */
    private boolean fly() throws Exception {
        if (server(() -> RegaliaMotion.flying(player()) >= 0 && player().capabilities.isFlying)) return true;
        if (server(() -> wing(player()) != null || player().getEntityData()
            .hasKey(RegaliaMotion.ARM))) flightKey();
        for (int i = 0; i < 60 && !client(() -> Minecraft.getMinecraft().thePlayer.onGround); i++) ticks(1);
        flightKey();
        jump();
        rise(6);
        return server(() -> RegaliaMotion.flying(player()) >= 0 && player().capabilities.isFlying);
    }

    private boolean arrived(int dim) throws Exception {
        if (!until(() -> player() != null && player().dimension == dim, 400)) return false;
        for (int i = 0; i < 400; i++) {
            if (client(() -> {
                Minecraft mc = Minecraft.getMinecraft();
                return mc.theWorld != null && mc.thePlayer != null && mc.theWorld.provider.dimensionId == dim && mc.currentScreen == null;
            })) return true;
            ticks(1);
        }
        return false;
    }

    private void air(int dim, double px, double py, double pz) throws Exception {
        onServer(() -> Realm.teleport(player(), dim, px, py, pz));
    }

    private boolean aloft(int age) throws Exception {
        float f = RegaliaRules.flySpeed(age);
        return server(() -> {
            PlayerCapabilities c = player().capabilities;
            return RegaliaMotion.flying(player()) == age && c.allowFlying && c.isFlying && c.getFlySpeed() == f;
        }) && client(() -> {
            PlayerCapabilities c = Minecraft.getMinecraft().thePlayer.capabilities;
            return c.allowFlying && c.isFlying && Math.abs(c.getFlySpeed() - f) < 1e-6;
        });
    }

    private boolean grounded() throws Exception {
        return server(() -> {
            PlayerCapabilities c = player().capabilities;
            return RegaliaMotion.flying(player()) < 0 && !c.allowFlying && !c.isFlying && Math.abs(c.getFlySpeed() - 0.05f) < 1e-6;
        }) && client(() -> {
            PlayerCapabilities c = Minecraft.getMinecraft().thePlayer.capabilities;
            return !c.allowFlying && !c.isFlying && Math.abs(c.getFlySpeed() - 0.05f) < 1e-6;
        });
    }

    /** In mid-air through to that dimension's mid-air, and on. */
    private void across(String what, int age, int dim, double px, double py, double pz) throws Exception {
        clear(dim, px, py, pz);
        say("  " + what);
        long due = server(() -> bill(player()) - RegaliaPowers.now(player()));
        double had = server(() -> credit(player()));
        snap("before");
        air(dim, px, py, pz);
        boolean there = arrived(dim);
        snap("after ");
        ticks(5);
        double left = server(() -> credit(player()));
        check(there && aloft(age), what + ": still flying on both sides, at its own speed (due in " + due + " ticks before, " + (had - left) + " s paid since)");
    }

    private void end(EntityLivingBase e) {
        e.clearActivePotions();
    }

    private double credit() throws Exception {
        return server(() -> credit(player()));
    }

    /** A real portal block where the player is, until it takes them. */
    private boolean through(net.minecraft.block.Block portal, int to) throws Exception {
        onServer(() -> {
            EntityPlayerMP p = player();
            p.timeUntilPortal = 0;
            int a = (int) Math.floor(p.posX), b = (int) Math.floor(p.boundingBox.minY), c = (int) Math.floor(p.posZ);
            for (int i = 0; i < 2; i++) p.worldObj.setBlock(a, b + i, c, portal, 0, 2);
        });
        return arrived(to);
    }

    private void script() {
        File dir = Minecraft.getMinecraft().mcDataDir;
        try (PrintWriter a = new PrintWriter(new File(dir, "flight-play.csv"), "UTF-8"); PrintWriter b = new PrintWriter(new File(dir, "flight-play.txt"), "UTF-8")) {
            a.println("tick,side,dim,allowFlying,isFlying,flySpeed,onGround,y,now,bill,credit_seconds,parked");
            out = b;
            csv = a;
            try {
                play();
            } catch (Throwable t) {
                com.valier.magic.ValierMagic.LOG.error("[DevClient] play", t);
                check(false, "the play-test ran to its end: " + t);
            }
            say("DONE: " + passed + " passed, " + failed.size() + " failed " + failed);
            synchronized (this) {
                csv = null;
            }
        } catch (Exception e) {
            com.valier.magic.ValierMagic.LOG.error("[DevClient] play", e);
        }
        ended = true;
    }

    private void play() throws Exception {
        onServer(() -> {
            MinecraftServer.getServer()
                .func_147139_a(EnumDifficulty.PEACEFUL);
            EntityPlayerMP p = player();
            p.setGameType(WorldSettings.GameType.SURVIVAL);
            p.playerNetServerHandler.setPlayerLocation(x + 0.5, y, z + 0.5, 0, 0);
        });
        ticks(40);
        onClient(() -> Minecraft.getMinecraft()
            .displayGuiScreen(null));
        say("survival: " + server(() -> server(player())));
        check(server(() -> !player().capabilities.isCreativeMode && !player().capabilities.allowFlying), "a survival player on a real client");
        if (phial() != null) flights(ForgeAges.STEAM, 6, "Steam, Aer phials");
        else check(false, "Thaumcraft is here for the Aer phials");
        flights(ForgeAges.EV, 400, "EV, Ember");
        portals();
        denied();
        endings();
    }

    private void flights(int age, int fuel, String name) throws Exception {
        say("== " + name);
        equip(age, fuel);
        double had = credit();
        flightKey();
        check(server(() -> player().getEntityData()
            .hasKey(RegaliaMotion.ARM)) && credit() == had, name + ": the key on the ground only gets ready, at no cost");
        jump();
        rise(8);
        check(aloft(age), name + ": a jump lifts off");
        strict = true;
        odd.clear();
        charges = 0;
        across(name + ", Overworld to Nether", age, -1, 0.5, 90, 0.5);
        across(name + ", Nether to Overworld", age, 0, x + 0.5, y + 8, z + 0.5);
        across(name + ", Overworld to End", age, 1, 100.5, 70, 0.5);
        across(name + ", End to Confluence Realm", age, Realm.dimension, 40.5, 110, 40.5);
        across(name + ", Confluence Realm to Overworld", age, 0, x + 0.5, y + 8, z + 0.5);
        // twice within one payment interval: just after paying, and just before the next is due
        for (int due : new int[] { 18, 3 }) {
            until(() -> bill(player()) - RegaliaPowers.now(player()) == due, 60);
            long[] at = new long[4];
            onServer(() -> {
                EntityPlayerMP p = player();
                at[0] = bill(p);
                at[1] = RegaliaPowers.now(p);
                Realm.teleport(p, -1, 0.5, 90, 0.5);
                at[2] = bill(p);
                Realm.teleport(p, 0, x + 0.5, y + 8, z + 0.5);
                at[3] = bill(p);
            });
            check(at[0] == at[2] && at[0] == at[3], name + ": there and back " + due + " ticks before the next payment keeps its deadline (" + at[0] + ", " + at[2] + ", " + at[3] + "; now " + at[1] + ")");
            arrived(0);
            ticks(10);
            check(aloft(age), name + ": and it still flies on both sides");
        }
        ticks(45);
        check(odd.isEmpty() && charges > 5, name + ": every second was paid once, on its deadline, through all crossings (" + charges + " payments" + (odd.isEmpty() ? "" : "; " + odd) + ")");
        strict = false;
        flightKey();
        check(grounded(), name + ": the key turns it off, and the usual speed is back");
        ticks(40);
    }

    /** Real portal blocks: the Nether's, the End's, and the End's way out with its credits. */
    private void portals() throws Exception {
        say("== Portal blocks");
        equip(ForgeAges.EV, 900);
        check(fly(), "flying again for the portals");
        for (int to : new int[] { -1, 0 }) {
            snap("before");
            strict = true;
            odd.clear();
            boolean there = through(Blocks.portal, to);
            strict = false;
            snap("after ");
            solid("a Nether portal to " + (to == 0 ? "the Overworld" : "the Nether"), there);
            // away from the portal, or it takes them back
            air(to, to == 0 ? x + 0.5 : 0.5, to == 0 ? y + 8 : 90, to == 0 ? z + 0.5 : 0.5);
            ticks(20);
        }
        check(fly(), "still in flight after both portals");
        snap("before");
        boolean there = through(Blocks.end_portal, 1);
        onServer(() -> {
            for (Object o : new ArrayList<>(player().worldObj.loadedEntityList)) if (o instanceof EntityDragon) ((EntityDragon) o).setDead();
        });
        snap("after ");
        solid("the End portal", there);
        rise(5);
        double had = credit();
        snap("before");
        onServer(() -> {
            EntityPlayerMP p = player();
            p.timeUntilPortal = 0;
            int a = (int) Math.floor(p.posX), b = (int) Math.floor(p.boundingBox.minY), c = (int) Math.floor(p.posZ);
            p.worldObj.setBlock(a, b, c, Blocks.end_portal, 0, 2);
        });
        boolean credits = false;
        for (int i = 0; i < 100 && !credits; i++) {
            credits = client(() -> Minecraft.getMinecraft().currentScreen instanceof net.minecraft.client.gui.GuiWinGame);
            ticks(1);
        }
        check(credits, "the way out of the End shows its credits");
        ticks(30);
        double shown = credit();
        onClient(() -> { // what Escape does there
            Minecraft mc = Minecraft.getMinecraft();
            mc.thePlayer.sendQueue.addToSendQueue(new C16PacketClientStatus(C16PacketClientStatus.EnumState.PERFORM_RESPAWN));
            mc.displayGuiScreen(null);
        });
        there = arrived(0);
        ticks(5);
        snap("after ");
        say("    credit " + had + " before, " + shown + " while the credits ran, " + credit() + " after");
        solid("the credits, back home as a new player entity", there);
        flightKey();
        ticks(20);
    }

    /** Arrived: flying if in the air; on the ground, ready for one jump without the key. */
    private void solid(String what, boolean there) throws Exception {
        ticks(6);
        boolean ground = server(() -> player().onGround);
        if (ground) {
            boolean ready = server(() -> wing(player()) != null && player().capabilities.allowFlying && !player().capabilities.isFlying);
            jump();
            ticks(3);
            check(there && ready && aloft(ForgeAges.EV), what + ": a solid exit, ready there, and one jump flies again without the key");
        } else check(there && aloft(ForgeAges.EV), what + ": still flying");
    }

    private void denied() throws Exception {
        say("== Refusals");
        equip(ForgeAges.EV, 500);
        // a launch asked for but not begun doesn't go through
        for (int i = 0; i < 80 && !server(() -> player().onGround); i++) ticks(1);
        onServer(() -> {
            WorldServer w = MinecraftServer.getServer()
                .worldServerForDimension(-1);
            for (int i = -2; i <= 2; i++) for (int k = -2; k <= 2; k++) w.setBlock(i, 88, k, Blocks.obsidian, 0, 2);
        });
        clear(-1, 0.5, 92, 0.5);
        double had = credit();
        flightKey();
        boolean armed = server(() -> player().getEntityData()
            .hasKey(RegaliaMotion.ARM));
        air(-1, 0.5, 89, 0.5);
        arrived(-1);
        ticks(8);
        jump();
        check(armed && server(() -> wing(player()) == null && !player().getEntityData()
            .hasKey(RegaliaMotion.ARM)) && grounded() && credit() == had, "a launch still waiting for its jump does not cross, and costs nothing");
        air(0, x + 0.5, y, z + 0.5);
        arrived(0);
        ticks(20);
        // a listed dimension
        int[] banned = ForgeConfig.regaliaNoFlightDimensions;
        try {
            ForgeConfig.regaliaNoFlightDimensions = new int[] { Realm.dimension };
            refuse("a dimension listed in the config", Realm.dimension);
        } finally {
            ForgeConfig.regaliaNoFlightDimensions = banned;
        }
        veto = true;
        refuse("a dimension whose provider forbids it", VETO);
        // the provider changes its mind while they fly there
        veto = false;
        check(fly(), "flying in the Overworld again");
        across("into the test dimension while it allows flight", ForgeAges.EV, VETO, 8.5, 120, 8.5);
        double before = credit();
        veto = true;
        ticks(3);
        double at = credit();
        check(grounded() && before - at <= 1, "its veto in mid-air ends the flight before the next payment");
        veto = false;
        ticks(45);
        check(grounded() && credit() == at, "allowing it again starts nothing by itself, and takes nothing");
        air(0, x + 0.5, y, z + 0.5);
        arrived(0);
        ticks(20);
        // another mod takes the permission away
        check(fly(), "flying once more");
        onServer(() -> {
            player().capabilities.allowFlying = player().capabilities.isFlying = false;
            player().sendPlayerAbilities();
        });
        double was = credit();
        ticks(45);
        check(grounded() && credit() == was, "a permission taken away by something else is not taken back, or paid for");
        ticks(20);
    }

    private void refuse(String what, int dim) throws Exception {
        check(fly(), "flying before " + what);
        clear(dim, 8.5, 120, 8.5);
        until(() -> bill(player()) - RegaliaPowers.now(player()) == 15, 60);
        double had = credit();
        snap("before");
        air(dim, 8.5, 120, 8.5);
        arrived(dim);
        snap("after ");
        check(grounded() && credit() == had, what + " ends the flight on arrival, with no charge");
        flightKey();
        check(grounded() && credit() == had && server(() -> !player().getEntityData()
            .hasKey(RegaliaMotion.ARM)), what + ": the key does nothing there, at no cost");
        air(0, x + 0.5, y + 6, z + 0.5);
        arrived(0);
        ticks(30);
        check(grounded() && credit() == had, what + ": back home nothing starts by itself");
    }

    /** What ends it besides a dimension. */
    private void endings() throws Exception {
        say("== Endings");
        equip(ForgeAges.EV, 500);
        check(fly(), "flying");
        onServer(() -> player().inventory.armorInventory[2] = null);
        ticks(4);
        check(grounded(), "taking the chestplate off");
        equip(ForgeAges.EV, 2);
        fly();
        ticks(70);
        check(grounded() && credit() < 1e-6, "an empty jar (" + credit() + " s left)");
        equip(ForgeAges.EV, 500);
        check(fly(), "flying");
        onServer(() -> {
            EntityMinecartEmpty c = new EntityMinecartEmpty(player().worldObj, player().posX, player().posY, player().posZ);
            player().worldObj.spawnEntityInWorld(c);
            player().mountEntity(c);
        });
        ticks(6);
        check(server(() -> RegaliaMotion.flying(player()) < 0 && !player().capabilities.allowFlying), "getting into a cart");
        onServer(() -> {
            net.minecraft.entity.Entity c = player().ridingEntity;
            player().mountEntity(null);
            if (c != null) c.setDead();
        });
        ticks(40);
        // creative, then a permission of someone else's
        check(fly(), "flying");
        onServer(() -> player().setGameType(WorldSettings.GameType.CREATIVE));
        ticks(6);
        check(server(() -> RegaliaMotion.flying(player()) < 0 && player().capabilities.allowFlying && Math.abs(player().capabilities.getFlySpeed() - 0.05f) < 1e-6), "creative takes over and keeps its own flight and speed");
        onServer(() -> player().setGameType(WorldSettings.GameType.SURVIVAL));
        ticks(40);
        double had = credit();
        onServer(() -> {
            player().capabilities.allowFlying = true;
            player().sendPlayerAbilities();
        });
        ticks(3);
        flightKey();
        check(server(() -> RegaliaMotion.flying(player()) < 0 && player().capabilities.allowFlying) && credit() == had, "someone else's permission is left alone, at no cost");
        onServer(() -> {
            player().capabilities.allowFlying = player().capabilities.isFlying = false;
            player().sendPlayerAbilities();
            player().setGameType(WorldSettings.GameType.SURVIVAL);
        });
        ticks(40);
        // leaving and coming back
        check(fly(), "flying");
        File save = client(() -> {
            Minecraft mc = Minecraft.getMinecraft();
            String folder = MinecraftServer.getServer()
                .getFolderName();
            mc.theWorld.sendQuittingDisconnectingPacket();
            mc.loadWorld((WorldClient) null);
            mc.displayGuiScreen(new net.minecraft.client.gui.GuiMainMenu());
            return new File(folder);
        });
        for (int i = 0; i < 600 && client(() -> MinecraftServer.getServer() != null && !MinecraftServer.getServer()
            .isServerStopped()); i++) Thread.sleep(50);
        onClient(() -> Minecraft.getMinecraft()
            .launchIntegratedServer(save.getName(), save.getName(), null));
        for (int i = 0; i < 1200 && !client(() -> Minecraft.getMinecraft().thePlayer != null && Minecraft.getMinecraft().theWorld != null && Minecraft.getMinecraft().currentScreen == null); i++) Thread.sleep(50);
        ticks(20);
        snap("after ");
        check(grounded() && server(() -> !player().capabilities.isCreativeMode), "leaving the world and coming back");
        ticks(40);
        // death
        check(fly(), "flying");
        onServer(() -> {
            player().addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 1, 0));
            player().attackEntityFrom(DamageSource.outOfWorld, 10_000);
        });
        ticks(10);
        boolean dead = server(() -> !player().isEntityAlive());
        onClient(() -> {
            Minecraft.getMinecraft().thePlayer.respawnPlayer();
            Minecraft.getMinecraft()
                .displayGuiScreen(null);
        });
        ticks(30);
        snap("after ");
        check(dead && grounded() && server(() -> player().isEntityAlive() && !player().getEntityData()
            .hasKey("VMRegaliaEndReturn")), "death, and nothing flies after the respawn");
    }
}
